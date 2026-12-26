package local.fox.qremote;

import android.content.SharedPreferences;
import android.security.keystore.*;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Vault {
    private static final String ALIAS="FoxRemote.devices";
    private static synchronized SecretKey key() throws Exception{
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if(store.containsAlias(ALIAS))return (SecretKey)store.getKey(ALIAS,null);
        KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return g.generateKey();
    }
    static void put(SharedPreferences prefs,String id,String secret)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,key());c.updateAAD(id.getBytes(UTF_8));
        String value=Link.b64(c.getIV())+"."+Link.b64(c.doFinal(secret.getBytes(UTF_8)));
        prefs.edit().putString("auth:"+id,value).apply();
    }
    static String get(SharedPreferences prefs,String id)throws Exception{
        String[] parts=prefs.getString("auth:"+id,"").split("[.]");
        if(parts.length!=2)return "";
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(parts[0],0)));
        c.updateAAD(id.getBytes(UTF_8));
        return new String(c.doFinal(Base64.decode(parts[1],0)),UTF_8);
    }
}
