package mx.gmp.cctv;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class CameraStore {
    static final String[] BRANDS = {"DMSS / Dahua", "Tapo", "ArchLive / Uniarch", "Yoosee", "Otra marca"};
    static final class Camera {
        final String id, name, brand, location, uri;
        Camera(String id, String name, String brand, String location, String uri) {
            this.id=id; this.name=name; this.brand=brand; this.location=location; this.uri=uri;
        }
        Camera(String name, String brand, String location, String uri) {
            this(UUID.randomUUID().toString(),name,brand,location,uri);
        }
    }
    private static final String KEY = "gmp-camera-v1";
    private final Context context;
    CameraStore(Context context) { this.context = context.getApplicationContext(); }
    private SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore"); ks.load(null);
        if (!ks.containsAlias(KEY)) {
            KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
            generator.init(new KeyGenParameterSpec.Builder(KEY,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
            generator.generateKey();
        }
        return (SecretKey) ks.getKey(KEY,null);
    }
    List<Camera> load() throws Exception {
        String data=context.getSharedPreferences("cameras",0).getString("encrypted",null);
        List<Camera> result=new ArrayList<>();
        if (data==null) return result;
        String[] parts=data.split(":",2);
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(parts[0],Base64.NO_WRAP)));
        JSONArray array=new JSONArray(new String(cipher.doFinal(Base64.decode(parts[1],Base64.NO_WRAP)),StandardCharsets.UTF_8));
        for(int i=0;i<array.length();i++) {
            JSONObject o=array.getJSONObject(i);
            result.add(new Camera(o.getString("id"),o.getString("name"),o.getString("brand"),o.getString("location"),o.getString("uri")));
        }
        return result;
    }
    void save(List<Camera> cameras) throws Exception {
        JSONArray array=new JSONArray();
        for(Camera c:cameras) {
            JSONObject o=new JSONObject();
            o.put("id",c.id);o.put("name",c.name);o.put("brand",c.brand);o.put("location",c.location);o.put("uri",c.uri);array.put(o);
        }
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key());
        String encrypted=Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)+":"+Base64.encodeToString(cipher.doFinal(array.toString().getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP);
        if (!context.getSharedPreferences("cameras",0).edit().putString("encrypted",encrypted).commit()) throw new IllegalStateException("No se pudo guardar");
    }
}
