package mx.gmp.cctv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.rtsp.RtspMediaSource;
import androidx.media3.ui.PlayerView;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@UnstableApi
public final class MainActivity extends Activity {
    private static final int BG=0xff0B1120, PANEL=0xff162133, BORDER=0xff26374D, TEXT=0xffEDF3F8, MUTED=0xff9DB0C5, ACCENT=0xff38D9B5;
    private final List<ExoPlayer> players=new ArrayList<>();
    private final Handler handler=new Handler(Looper.getMainLooper());
    private CameraStore store;
    private List<CameraStore.Camera> cameras=new ArrayList<>();
    private UpdateManager updates;
    private LinearLayout root;
    private int count=4, page=0;
    private boolean started, storageOk=true;
    private CameraStore.Camera focused;
    private String tab="live";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_SECURE);
        store=new CameraStore(this);
        try{cameras=store.load();}catch(Exception e){storageOk=false;toast("No se pudo abrir el registro cifrado. No se sobrescribirá.");}
        updates=new UpdateManager(this);
        render();
    }
    @Override protected void onStart(){super.onStart();started=true;render();}
    @Override protected void onResume(){super.onResume();updates.resumed();}
    @Override protected void onStop(){started=false;releasePlayers();super.onStop();}
    @Override protected void onDestroy(){releasePlayers();updates.close();super.onDestroy();}
    private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius,int stroke){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;
    }
    private TextView label(String text,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private Button button(String value,boolean active,Runnable action){
        Button b=new Button(this);b.setText(value);b.setAllCaps(false);b.setTextColor(active?BG:TEXT);b.setTextSize(13);b.setMinHeight(dp(42));b.setMinimumHeight(dp(42));b.setPadding(dp(10),dp(6),dp(10),dp(6));b.setBackground(shape(active?ACCENT:PANEL,10,active?0:BORDER));b.setOnClickListener(v->action.run());return b;
    }
    private void addRowButton(LinearLayout row,String text,boolean active,Runnable action){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(44),1);p.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(button(text,active,action),p);
    }
    private void spacer(LinearLayout l,int height){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(height)));}
    private void fullWidth(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(-1,-2));}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private void releasePlayers(){
        handler.removeCallbacksAndMessages(null);
        for(ExoPlayer p:players){try{p.release();}catch(Exception ignored){}}
        players.clear();
    }
    private void render(){
        releasePlayers();
        root=vertical();root.setBackgroundColor(BG);root.setPadding(dp(12),dp(10),dp(12),dp(8));
        LinearLayout top=horizontal();
        ImageView logo=new ImageView(this);
        logo.setImageResource(R.drawable.gmp_logo);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setBackground(shape(Color.WHITE,12,0));
        logo.setPadding(dp(5),dp(5),dp(5),dp(5));
        logo.setContentDescription("Logo de Panadería y Pastelería");
        LinearLayout.LayoutParams logoParams=new LinearLayout.LayoutParams(dp(54),dp(54));
        logoParams.setMargins(0,0,dp(9),0);
        top.addView(logo,logoParams);
        LinearLayout titles=vertical();titles.addView(label("GMP CCTV",23,TEXT,true));titles.addView(label("VIDEOVIGILANCIA",10,ACCENT,true));
        top.addView(titles,new LinearLayout.LayoutParams(0,-2,1));
        top.addView(button("+ Cámara",true,()->edit(null)),new LinearLayout.LayoutParams(-2,dp(44)));
        fullWidth(root,top);spacer(root,8);
        LinearLayout body=vertical();
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        if(tab.equals("live")) live(body);else if(tab.equals("devices")) devices(body);else settings(body);
        LinearLayout nav=horizontal();
        addRowButton(nav,"En vivo",tab.equals("live"),()->switchTab("live"));
        addRowButton(nav,"Equipos",tab.equals("devices"),()->switchTab("devices"));
        addRowButton(nav,"Ajustes",tab.equals("settings"),()->switchTab("settings"));
        fullWidth(root,nav);setContentView(root);
    }
    private void switchTab(String next){tab=next;focused=null;render();}
    private void live(LinearLayout body){
        if(focused!=null){
            fullWidth(body,button("← Volver a cuadrícula",false,()->{focused=null;render();}));
            spacer(body,5);body.addView(tile(focused,true),new LinearLayout.LayoutParams(-1,0,1));
            return;
        }
        LinearLayout head=horizontal();head.addView(label("En vivo",20,TEXT,true),new LinearLayout.LayoutParams(0,-2,1));
        head.addView(label(cameras.size()+" equipos registrados",12,MUTED,false));fullWidth(body,head);spacer(body,6);
        LinearLayout controls=horizontal();
        for(int size:new int[]{1,4,9,16})addRowButton(controls,String.valueOf(size),count==size,()->{count=size;page=0;render();});
        fullWidth(body,controls);
        if(cameras.isEmpty()){
            LinearLayout empty=vertical();empty.setGravity(Gravity.CENTER);empty.setPadding(dp(16),dp(16),dp(16),dp(16));empty.setBackground(shape(PANEL,15,BORDER));
            TextView title=label("Sin cámaras registradas",20,TEXT,true);title.setGravity(Gravity.CENTER);empty.addView(title);
            spacer(empty,8);TextView msg=label("Agrega un equipo con RTSP compatible. Las conexiones de nube están pendientes del SDK de cada fabricante.",14,MUTED,false);msg.setGravity(Gravity.CENTER);empty.addView(msg);spacer(empty,18);
            empty.addView(button("Agregar cámara",true,()->edit(null)));
            body.addView(empty,new LinearLayout.LayoutParams(-1,0,1));return;
        }
        int pages=Math.max(1,(cameras.size()+count-1)/count);page=Math.min(page,pages-1);
        int cols=(int)Math.sqrt(count);
        LinearLayout grid=vertical();body.addView(grid,new LinearLayout.LayoutParams(-1,0,1));
        for(int r=0;r<cols;r++){
            LinearLayout row=horizontal();grid.addView(row,new LinearLayout.LayoutParams(-1,0,1));
            for(int c=0;c<cols;c++){
                int index=page*count+r*cols+c;View view;
                if(index<cameras.size())view=tile(cameras.get(index),false);else {
                    TextView placeholder=label("—",17,MUTED,false);placeholder.setGravity(Gravity.CENTER);placeholder.setBackground(shape(PANEL,8,BORDER));view=placeholder;
                }
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);p.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(view,p);
            }
        }
        LinearLayout nav=horizontal();
        addRowButton(nav,"Anterior",false,()->{if(page>0){page--;render();}});
        TextView indicator=label((page+1)+" / "+pages,13,MUTED,true);indicator.setGravity(Gravity.CENTER);nav.addView(indicator,new LinearLayout.LayoutParams(0,-2,1));
        addRowButton(nav,"Siguiente",false,()->{if(page+1<pages){page++;render();}});fullWidth(body,nav);
    }
    private View tile(CameraStore.Camera camera, boolean single){
        LinearLayout box=vertical();box.setPadding(dp(5),dp(4),dp(5),dp(5));box.setBackground(shape(PANEL,9,BORDER));
        TextView title=label(camera.name,count==16&&!single?10:13,TEXT,true);title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);fullWidth(box,title);
        FrameLayout video=new FrameLayout(this);video.setBackgroundColor(Color.BLACK);box.addView(video,new LinearLayout.LayoutParams(-1,0,1));
        TextView status=label("Conectando…",count==16&&!single?9:12,MUTED,true);status.setGravity(Gravity.CENTER);status.setPadding(dp(4),dp(4),dp(4),dp(4));
        if(started){
            try{
                PlayerView view=new PlayerView(this);view.setUseController(false);video.addView(view,new FrameLayout.LayoutParams(-1,-1));
                ExoPlayer player=new ExoPlayer.Builder(this).build();players.add(player);view.setPlayer(player);player.setVolume(0f);
                player.setMediaSource(new RtspMediaSource.Factory().setForceUseRtpTcp(true).createMediaSource(MediaItem.fromUri(Uri.parse(camera.uri))));
                video.addView(status,new FrameLayout.LayoutParams(-1,-1));
                player.addListener(new Player.Listener(){
                    int retries=0;
                    @Override public void onPlaybackStateChanged(int state){
                        if(state==Player.STATE_READY){status.setVisibility(View.GONE);}
                        else if(state==Player.STATE_BUFFERING){status.setText("Conectando…");status.setVisibility(View.VISIBLE);}
                        else if(state==Player.STATE_ENDED){status.setText("Sin transmisión");status.setVisibility(View.VISIBLE);}
                    }
                    @Override public void onPlayerError(PlaybackException error){
                        status.setVisibility(View.VISIBLE);
                        if(retries<2){retries++;status.setText("Reconectando…");handler.postDelayed(()->{if(started&&players.contains(player)){player.prepare();player.play();}},3000L*retries);}
                        else status.setText("Sin señal");
                    }
                });
                player.prepare();player.play();
                if(single){
                    LinearLayout actions=horizontal();
                    addRowButton(actions,"Audio",false,()->{boolean muted=player.getVolume()==0;player.setVolume(muted?1f:0f);toast(muted?"Audio activado":"Audio silenciado");});
                    addRowButton(actions,"Reintentar",false,()->{player.prepare();player.play();});fullWidth(box,actions);
                }
            }catch(Exception e){status.setText("No se pudo abrir");if(status.getParent()==null)video.addView(status,new FrameLayout.LayoutParams(-1,-1));}
        }else{status.setText("En pausa");video.addView(status,new FrameLayout.LayoutParams(-1,-1));}
        if(!single){View tap=new View(this);tap.setContentDescription("Ampliar "+camera.name);video.addView(tap,new FrameLayout.LayoutParams(-1,-1));tap.setOnClickListener(v->{focused=camera;render();});}
        if(count!=16||single){TextView brand=label(camera.brand+" · RTSP",11,MUTED,false);brand.setSingleLine(true);fullWidth(box,brand);}
        return box;
    }
    private LinearLayout scroll(LinearLayout body){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        LinearLayout content=vertical();scroll.addView(content);body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));return content;
    }
    private void devices(LinearLayout body){
        LinearLayout content=scroll(body);fullWidth(content,label("Equipos registrados",21,TEXT,true));spacer(content,8);
        if(cameras.isEmpty())fullWidth(content,label("Aún no hay equipos. Usa + Cámara para registrar el primero.",14,MUTED,false));
        for(CameraStore.Camera c:cameras){
            LinearLayout card=vertical();card.setPadding(dp(12),dp(12),dp(12),dp(10));card.setBackground(shape(PANEL,12,BORDER));
            fullWidth(card,label(c.name,17,TEXT,true));fullWidth(card,label(c.brand+" · "+(c.location.isEmpty()?"Sin ubicación":c.location)+" · RTSP",13,MUTED,false));
            LinearLayout controls=horizontal();
            addRowButton(controls,"Ver",true,()->{tab="live";focused=c;render();});
            addRowButton(controls,"Editar",false,()->edit(c));
            addRowButton(controls,"Eliminar",false,()->remove(c));fullWidth(card,controls);fullWidth(content,card);spacer(content,8);
        }
    }
    private void settings(LinearLayout body){
        LinearLayout content=scroll(body);fullWidth(content,label("Actualizaciones",21,TEXT,true));spacer(content,6);
        String version="";try{version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception ignored){}
        fullWidth(content,label("Versión instalada "+version,14,MUTED,false));spacer(content,6);
        fullWidth(content,button("Buscar actualización",true,()->updates.check(true)));spacer(content,8);
        fullWidth(content,label("GMP CCTV comprueba automáticamente las versiones publicadas al abrir o volver a la aplicación.",13,MUTED,false));
        if ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            spacer(content,8);
            fullWidth(content,label("APK de prueba con firma temporal. Las actualizaciones sin desinstalar requieren la firma estable de GMP CCTV.",13,MUTED,false));
        }
        spacer(content,20);
        fullWidth(content,label("Integraciones de nube",21,TEXT,true));spacer(content,8);
        for(int i=0;i<4;i++){
            LinearLayout item=vertical();item.setPadding(dp(12),dp(9),dp(12),dp(9));item.setBackground(shape(PANEL,10,BORDER));
            item.addView(label(CameraStore.BRANDS[i],15,TEXT,true));item.addView(label("Pendiente · SDK autorizado y prueba remota",12,MUTED,false));fullWidth(content,item);spacer(content,6);
        }
        spacer(content,8);fullWidth(content,label("RTSP es una conexión directa. No sustituye al acceso remoto propietario y no debes exponer puertos de cámara a Internet.",13,MUTED,false));
    }
    private EditText field(Context context,String hint,String value,boolean secret){
        EditText e=new EditText(context);e.setHint(hint);e.setText(value);e.setSingleLine(true);
        e.setInputType(secret?InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD:InputType.TYPE_CLASS_TEXT);
        e.setTextColor(TEXT);e.setHintTextColor(MUTED);return e;
    }
    private void edit(CameraStore.Camera existing){
        if(!storageOk){toast("El registro cifrado no está disponible.");return;}
        LinearLayout form=vertical();form.setPadding(dp(20),dp(2),dp(20),dp(2));
        Spinner brand=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,CameraStore.BRANDS);brand.setAdapter(adapter);
        if(existing!=null){for(int i=0;i<CameraStore.BRANDS.length;i++)if(CameraStore.BRANDS[i].equals(existing.brand))brand.setSelection(i);}
        form.addView(label("Marca",13,MUTED,true));form.addView(brand);
        EditText name=field(this,"Nombre de la cámara",existing==null?"":existing.name,false);
        EditText location=field(this,"Ubicación (opcional)",existing==null?"":existing.location,false);
        EditText uri=field(this,"URL RTSP completa",existing==null?"":existing.uri,true);
        form.addView(name);form.addView(location);form.addView(uri);
        CheckBox reveal=new CheckBox(this);reveal.setText("Mostrar URL");reveal.setOnCheckedChangeListener((b,checked)->{uri.setInputType(checked?InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI:InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);uri.setSelection(uri.length());});form.addView(reveal);
        form.addView(label("Por ahora solo RTSP directo. La cuenta en la nube de la marca aún no se puede vincular.",12,MUTED,false));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(existing==null?"Agregar cámara":"Editar cámara").setView(form).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String n=name.getText().toString().trim(), u=uri.getText().toString().trim(), loc=location.getText().toString().trim();
            if(n.isEmpty()){name.setError("Es obligatorio");return;}
            try{URI parsed=new URI(u);if(!"rtsp".equalsIgnoreCase(parsed.getScheme())||parsed.getHost()==null||parsed.getFragment()!=null)throw new Exception();}
            catch(Exception e){uri.setError("Ingresa una URL RTSP válida");return;}
            CameraStore.Camera c=existing==null?new CameraStore.Camera(n,brand.getSelectedItem().toString(),loc,u):new CameraStore.Camera(existing.id,n,brand.getSelectedItem().toString(),loc,u);
            List<CameraStore.Camera> next=new ArrayList<>(cameras);
            if(existing==null)next.add(c);else next.set(next.indexOf(existing),c);
            try{store.save(next);cameras=next;focused=null;dialog.dismiss();tab="live";render();}catch(Exception e){toast("No se pudo guardar la cámara de forma segura.");}
        }));dialog.show();
    }
    private void remove(CameraStore.Camera c){
        new AlertDialog.Builder(this).setTitle("Eliminar "+c.name+"?").setMessage("El equipo se quitará de GMP CCTV, no de la cuenta original.").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{
            List<CameraStore.Camera> next=new ArrayList<>(cameras);next.remove(c);
            try{store.save(next);cameras=next;render();}catch(Exception e){toast("No se pudo eliminar el registro.");}
        }).show();
    }
}
