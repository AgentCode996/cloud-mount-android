package com.simpleai.cloudmount.android;
import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONObject;
class AccountStore{
 static final String ALIAS="cloudmount-account-aes-v1";
 final SharedPreferences prefs;
 AccountStore(Context c){prefs=c.getSharedPreferences("cloudmount_account_v1",Context.MODE_PRIVATE);}
 static final class Account{
  final String name,url,user,pass,epoch;
  Account(String name,String url,String user,String pass,String epoch){this.name=name;this.url=url;this.user=user;this.pass=pass;this.epoch=epoch;}
 }
 private SecretKey key(boolean create)throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(ks.containsAlias(ALIAS))return (SecretKey)ks.getKey(ALIAS,null);
  if(!create)throw new IllegalStateException();
  KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
  gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());return gen.generateKey();
 }
 synchronized void save(Account a)throws Exception{
  JSONObject j=new JSONObject();j.put("name",a.name);j.put("url",a.url);j.put("user",a.user);j.put("pass",a.pass);j.put("epoch",a.epoch);
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key(true));
  byte[] data=c.doFinal(j.toString().getBytes(StandardCharsets.UTF_8));
  if(!prefs.edit().putString("iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP)).putString("blob",Base64.encodeToString(data,Base64.NO_WRAP)).remove("write_epoch").commit())throw new IllegalStateException();
 }
 synchronized Account load()throws Exception{
  String b=prefs.getString("blob",null),iv=prefs.getString("iv",null);if(b==null)return null;if(iv==null)throw new IllegalStateException();
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));
  JSONObject j=new JSONObject(new String(c.doFinal(Base64.decode(b,Base64.NO_WRAP)),StandardCharsets.UTF_8));
  return new Account(j.getString("name"),j.getString("url"),j.getString("user"),j.getString("pass"),j.getString("epoch"));
 }
 synchronized void remove()throws Exception{
  if(!prefs.edit().clear().commit())throw new IllegalStateException();
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);ks.deleteEntry(ALIAS);
 }
 synchronized boolean writable(Account a){return a!=null&&a.epoch.equals(prefs.getString("write_epoch",""));}
 synchronized void setWritable(Account a,boolean enable)throws Exception{
  Account current=load();if(current==null||!current.epoch.equals(a.epoch))throw new IllegalStateException();
  SharedPreferences.Editor e=prefs.edit();if(enable)e.putString("write_epoch",a.epoch);else e.remove("write_epoch");
  if(!e.commit())throw new IllegalStateException();
 }
}
