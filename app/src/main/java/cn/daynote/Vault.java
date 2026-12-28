package cn.daynote;

import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.security.KeyStore;
import static java.nio.charset.StandardCharsets.UTF_8;

class Vault {
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("private",0);}
 static Provider active(Context c){return Provider.find(prefs(c).getString("provider","deep"));}
 static boolean ready(Context c){return saved(c,active(c));}
 static boolean saved(Context c,Provider p){return prefs(c).contains(p.prefix()+"key");}
 static String root(Context c,Provider p){return prefs(c).getString(p.prefix()+"root",p.base);}
 static String model(Context c,Provider p){return prefs(c).getString(p.prefix()+"model",p.model);}
 static String name(Context c){
  Provider p=active(c);return p.display(root(c,p));
 }
 static synchronized SecretKey secret()throws Exception{
   KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);
   if(s.containsAlias("daynote"))return (SecretKey)s.getKey("daynote",null);
   KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
   g.init(new KeyGenParameterSpec.Builder("daynote",3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());
   return g.generateKey();
 }
 // The original DeepSeek slot uses the original encrypted fields and a fixed origin.
 static void bind(Cipher cipher,Provider p,String base){
  if(p!=Provider.DEEP)cipher.updateAAD((p.id+"\n"+base).getBytes(UTF_8));
 }
 static void set(Context c,String key)throws Exception{
  save(c,Provider.DEEP,Provider.DEEP.base,Provider.DEEP.model,key);
 }
 static synchronized void save(Context c,Provider p,String base,String model,String key)throws Exception{
  String root=p.normalize(base),m=p.modelId(model),prefix=p.prefix();
  new Vision(p,root,m,key);
  Cipher a=Cipher.getInstance("AES/GCM/NoPadding");a.init(Cipher.ENCRYPT_MODE,secret());bind(a,p,root);
  SharedPreferences.Editor e=prefs(c).edit();
  if(active(c)!=p||!root.equals(root(c,p))||!m.equals(model(c,p)))e.putBoolean("auto",false);
  e.putString(prefix+"iv",Base64.encodeToString(a.getIV(),2))
   .putString(prefix+"key",Base64.encodeToString(a.doFinal(key.getBytes(UTF_8)),2))
   .putString(prefix+"model",m).putString(prefix+"root",root).putString("provider",p.id)
   .putLong("revision",revision(c)+1).apply();
 }
 static synchronized void remove(Context c,Provider p){
  String prefix=p.prefix();
  SharedPreferences.Editor e=prefs(c).edit();
  for(String s:new String[]{"key","iv","model","root"})e.remove(prefix+s);
  if(active(c)==p)e.remove("provider").putBoolean("auto",false);
  e.putLong("revision",revision(c)+1).apply();
 }
 static long revision(Context c){return prefs(c).getLong("revision",0);}
 static String get(Context c)throws Exception{return get(c,active(c),root(c,active(c)));}
 static synchronized String get(Context c,Provider p,String base)throws Exception{
  if(!saved(c,p)||!root(c,p).equals(p.normalize(base)))throw new IllegalArgumentException("地址已变更，请重新填写该地址的密钥");
  String slot=p.prefix();
  Cipher a=Cipher.getInstance("AES/GCM/NoPadding");
  a.init(Cipher.DECRYPT_MODE,secret(),new GCMParameterSpec(128,Base64.decode(prefs(c).getString(slot+"iv",""),2)));
  bind(a,p,base);
  return new String(a.doFinal(Base64.decode(prefs(c).getString(slot+"key",""),2)),UTF_8);
 }
 static synchronized Vision client(Context c,long revision)throws Exception{
  if(revision!=revision(c))throw new java.io.IOException("识别服务已变更，请重新选择图片");
  Provider p=active(c);return new Vision(p,root(c,p),model(c,p),get(c));
 }
}
