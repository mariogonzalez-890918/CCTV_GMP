package mx.gmp.cctv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.net.ssl.HttpsURLConnection;

final class UpdateManager {
    private static final String REPO="mariogonzalez-890918/CCTV_GMP";
    private static final String API="https://api.github.com/repos/"+REPO+"/releases/latest";
    private static final String ASSET="GMP_CCTV.apk";
    private static final long MAX_BYTES=150L*1024*1024;
    private final Activity activity;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private boolean busy, closed;
    private long lastCheck;
    private File pending;
    private boolean awaitingPermission;
    private String offeredTag="";
    UpdateManager(Activity a){activity=a;}

    void check(boolean manual) {
        if(closed || busy) return;
        if(!manual && System.currentTimeMillis()-lastCheck<15*60*1000) return;
        lastCheck=System.currentTimeMillis();busy=true;
        if(manual) toast("Buscando actualizaciones…");
        worker.execute(()->{
            try {
                HttpsURLConnection connection=open(API);
                JSONObject release;
                try {
                    if(connection.getResponseCode()==404) {
                        finishCheck(manual?"Aún no hay una versión publicada.":null); return;
                    }
                    if(connection.getResponseCode()!=200) throw new IOException();
                    try(InputStream in=connection.getInputStream()) {release=new JSONObject(new String(readLimited(in,1024*1024),StandardCharsets.UTF_8));}
                } finally {connection.disconnect();}
                String tag=release.getString("tag_name");
                if(release.optBoolean("draft")||release.optBoolean("prerelease")||!Versions.newer(tag,installed().versionName)) {
                    finishCheck(manual?"Ya tienes la versión más reciente.":null);return;
                }
                JSONArray assets=release.getJSONArray("assets");
                String url=null,digest=null;
                for(int i=0;i<assets.length();i++){
                    JSONObject a=assets.getJSONObject(i);
                    if(ASSET.equals(a.optString("name"))) {
                        url=a.optString("browser_download_url");digest=a.optString("digest");break;
                    }
                }
                String expected="https://github.com/"+REPO+"/releases/download/"+tag+"/"+ASSET;
                if(!expected.equals(url) || digest==null || !digest.matches("sha256:[0-9a-fA-F]{64}"))
                    throw new IOException("Paquete sin verificación");
                String assetUrl=url, expectedDigest=digest.substring(7);
                String notes=release.optString("body","").trim();
                if(notes.length()>900) notes=notes.substring(0,900)+"…";
                String message=notes;
                activity.runOnUiThread(()->{
                    busy=false;
                    if(!alive()||(!manual&&offeredTag.equals(tag)))return;
                    offeredTag=tag;
                    new AlertDialog.Builder(activity).setTitle("Actualización disponible: "+tag)
                        .setMessage("Descarga e instala desde GMP CCTV, sin entrar a GitHub.\n\n"+message)
                        .setNegativeButton("Más tarde",null)
                        .setPositiveButton("Actualizar ahora",(d,w)->download(assetUrl,expectedDigest)).show();
                });
            }catch(Exception e){finishCheck(manual?"No se pudo consultar la actualización. Intenta de nuevo.":null);}
        });
    }
    private void download(String url,String digest){
        if(busy||closed)return;
        busy=true;toast("Descargando actualización…");
        worker.execute(()->{
            File tmp=null, apk=null;
            try {
                File dir=new File(activity.getCacheDir(),"updates");
                if(!dir.exists()&&!dir.mkdirs())throw new IOException();
                tmp=new File(dir,"update.download.apk");apk=new File(dir,ASSET);
                MessageDigest md=MessageDigest.getInstance("SHA-256");
                HttpsURLConnection c=open(url);
                try {
                    if(c.getResponseCode()!=200)throw new IOException();
                    long total=0;byte[] buffer=new byte[32768];
                    try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(tmp)){
                        int n;while((n=in.read(buffer))!=-1){total+=n;if(total>MAX_BYTES)throw new IOException();md.update(buffer,0,n);out.write(buffer,0,n);}
                    }
                }finally{c.disconnect();}
                if(!hex(md.digest()).equalsIgnoreCase(digest))throw new IOException();
                verify(tmp);
                if(apk.exists()&&!apk.delete())throw new IOException();
                if(!tmp.renameTo(apk))throw new IOException();
                File ready=apk;
                activity.runOnUiThread(()->{busy=false;if(alive()){pending=ready;installOrAsk();}});
            }catch(Exception e){if(tmp!=null)tmp.delete();finishCheck("No se pudo verificar o descargar la actualización.");}
        });
    }
    void resumed(){
        if(awaitingPermission){
            awaitingPermission=false;
            if(pending!=null&&activity.getPackageManager().canRequestPackageInstalls())installOrAsk();
            else if(pending!=null) toast("Permiso no concedido. Puedes intentar actualizar en Ajustes.");
        }
        if(pending==null)check(false);
    }
    private void installOrAsk(){
        if(!alive()||pending==null)return;
        if(!activity.getPackageManager().canRequestPackageInstalls()){
            new AlertDialog.Builder(activity).setTitle("Autorizar instalación")
                .setMessage("Android necesita tu permiso para instalar la actualización firmada de GMP CCTV. Después podrás confirmar la instalación.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Continuar",(d,w)->{
                    try{
                        awaitingPermission=true;
                        activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+activity.getPackageName())));
                    }catch(Exception e){awaitingPermission=false;toast("No se pudo abrir el permiso de instalación.");}
                }).show();return;
        }
        try{
            Uri uri=FileProvider.getUriForFile(activity,activity.getPackageName()+".updates",pending);
            Intent intent=new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri,"application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(intent);pending=null;
        }catch(Exception e){toast("Android no pudo abrir el instalador.");}
    }
    private PackageInfo installed() throws Exception {return activity.getPackageManager().getPackageInfo(activity.getPackageName(),flags());}
    private int flags(){return Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;}
    private long code(PackageInfo p){return Build.VERSION.SDK_INT>=28?p.getLongVersionCode():p.versionCode;}
    private Signature[] signatures(PackageInfo p){
        return Build.VERSION.SDK_INT>=28?(p.signingInfo==null?null:p.signingInfo.getApkContentsSigners()):p.signatures;
    }
    private void verify(File file)throws Exception{
        PackageInfo candidate=activity.getPackageManager().getPackageArchiveInfo(file.getAbsolutePath(),flags());
        PackageInfo current=installed();
        if(candidate==null||!current.packageName.equals(candidate.packageName)||code(candidate)<=code(current))throw new IOException();
        Signature[] a=signatures(candidate), b=signatures(current);
        if(a==null||b==null||a.length!=b.length||a.length==0||!Arrays.asList(a).containsAll(Arrays.asList(b)))throw new IOException();
    }
    private static HttpsURLConnection open(String address)throws Exception{
        URL url=new URL(address);
        for(int redirects=0;redirects<6;redirects++){
            String host=url.getHost();
            if(!"https".equals(url.getProtocol())||!(host.equals("api.github.com")||host.equals("github.com")||host.equals("release-assets.githubusercontent.com")||host.equals("objects.githubusercontent.com")))throw new IOException();
            HttpsURLConnection c=(HttpsURLConnection)url.openConnection();
            c.setConnectTimeout(12000);c.setReadTimeout(30000);c.setInstanceFollowRedirects(false);
            c.setRequestProperty("User-Agent","GMP-CCTV-Android");
            if(host.equals("api.github.com"))c.setRequestProperty("Accept","application/vnd.github+json");
            int status=c.getResponseCode();
            if(status>=300&&status<400){
                String location=c.getHeaderField("Location");c.disconnect();
                if(location==null)throw new IOException();url=new URL(url,location);continue;
            }
            return c;
        }
        throw new IOException();
    }
    private static byte[] readLimited(InputStream in,int cap)throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;
        while((n=in.read(buf))!=-1){if(out.size()+n>cap)throw new IOException();out.write(buf,0,n);}
        return out.toByteArray();
    }
    private static String hex(byte[] bytes){
        StringBuilder b=new StringBuilder();for(byte v:bytes)b.append(String.format(java.util.Locale.ROOT,"%02x",v&255));return b.toString();
    }
    private boolean alive(){return !closed&&!activity.isFinishing()&&!activity.isDestroyed();}
    private void finishCheck(String message){activity.runOnUiThread(()->{busy=false;if(message!=null&&alive())toast(message);});}
    private void toast(String message){Toast.makeText(activity,message,Toast.LENGTH_LONG).show();}
    void close(){closed=true;worker.shutdownNow();}
}
