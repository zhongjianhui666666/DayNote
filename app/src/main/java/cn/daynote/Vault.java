package cn.daynote;
import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.security.KeyStore;
import java.nio.charset.StandardCharsets;

class Vault {
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("private",0);}
 static boolean ready(Context c){return prefs(c).contains("key");}
 static SecretKey secret()throws Exception{
   KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);
   if(s.containsAlias("daynote"))return (SecretKey)s.getKey("daynote",null);
   KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
   g.init(new KeyGenParameterSpec.Builder("daynote",3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());
   return g.generateKey();
 }
 static void set(Context c,String key)throws Exception{
   Cipher a=Cipher.getInstance("AES/GCM/NoPadding");a.init(Cipher.ENCRYPT_MODE,secret());
   prefs(c).edit().putString("iv",Base64.encodeToString(a.getIV(),2))
    .putString("key",Base64.encodeToString(a.doFinal(key.getBytes(StandardCharsets.UTF_8)),2)).apply();
 }
 static String get(Context c)throws Exception{
   Cipher a=Cipher.getInstance("AES/GCM/NoPadding");
   a.init(Cipher.DECRYPT_MODE,secret(),new GCMParameterSpec(128,Base64.decode(prefs(c).getString("iv",""),2)));
   return new String(a.doFinal(Base64.decode(prefs(c).getString("key",""),2)),StandardCharsets.UTF_8);
 }
}
