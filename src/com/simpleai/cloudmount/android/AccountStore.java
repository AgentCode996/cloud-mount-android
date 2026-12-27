package com.simpleai.cloudmount.android;
import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.*;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONObject;
import org.json.JSONArray;

/** All account records, active selection and per-account write grants encrypted together. */
class AccountStore{
 static final String ALIAS="cloudmount-account-aes-v1";
 static final Object LOCK=new Object();
 final SharedPreferences prefs;
 AccountStore(Context c){prefs=c.getSharedPreferences("cloudmount_account_v1",Context.MODE_PRIVATE);}
 static final class Account{
  final String name,url,user,pass,epoch,provider;
  Account(String name,String url,String user,String pass,String epoch){this(name,url,user,pass,epoch,ProviderPreset.WEBDAV);}
  Account(String name,String url,String user,String pass,String epoch,String provider){this.name=name;this.url=url;this.user=user;this.pass=pass;this.epoch=epoch;this.provider=provider;}
 }
 private static final class Catalog{final List<Account> accounts=new ArrayList<>();final Set<String> write=new HashSet<>();String active="";}
 private SecretKey key(boolean create)throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(ks.containsAlias(ALIAS))return (SecretKey)ks.getKey(ALIAS,null);
  if(!create)throw new IllegalStateException();
  KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
  gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());return gen.generateKey();
 }
 private Account decode(JSONObject j)throws Exception{String epoch=j.getString("epoch"),name=j.getString("name"),url=j.getString("url"),provider=j.optString("provider",ProviderPreset.WEBDAV);if(ProviderPreset.epochFromId(epoch+":x")==null||name.isEmpty()||name.length()>100)throw new IllegalStateException();DavPaths.endpoint(url);return new Account(name,url,j.getString("user"),j.getString("pass"),epoch,provider);}
 private JSONObject encode(Account a)throws Exception{JSONObject j=new JSONObject();j.put("name",a.name);j.put("url",a.url);j.put("user",a.user);j.put("pass",a.pass);j.put("epoch",a.epoch);j.put("provider",a.provider);return j;}
 private Catalog read()throws Exception{
  Catalog out=new Catalog();String b=prefs.getString("blob",null),iv=prefs.getString("iv",null);if(b==null)return out;if(iv==null||b.length()>2*1024*1024)throw new IllegalStateException();
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));
  JSONObject j=new JSONObject(new String(c.doFinal(Base64.decode(b,Base64.NO_WRAP)),StandardCharsets.UTF_8));
  if(!j.has("accounts")){Account old=decode(j);out.accounts.add(old);out.active=old.epoch;if(old.epoch.equals(prefs.getString("write_epoch","")))out.write.add(old.epoch);return out;}
  JSONArray arr=j.getJSONArray("accounts");if(arr.length()>100)throw new IllegalStateException();Set<String> seen=new HashSet<>();for(int i=0;i<arr.length();i++){Account a=decode(arr.getJSONObject(i));if(!seen.add(a.epoch))throw new IllegalStateException();out.accounts.add(a);}
  out.active=j.optString("active","");if(!seen.contains(out.active))out.active=out.accounts.isEmpty()?"":out.accounts.get(0).epoch;
  JSONArray wr=j.optJSONArray("writable");if(wr!=null)for(int i=0;i<wr.length();i++){String ep=wr.getString(i);if(seen.contains(ep))out.write.add(ep);}return out;
 }
 private void persist(Catalog a)throws Exception{
  JSONObject j=new JSONObject();JSONArray arr=new JSONArray();for(Account x:a.accounts)arr.put(encode(x));j.put("accounts",arr);j.put("active",a.active);j.put("writable",new JSONArray(a.write));j.put("schema",2);
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key(true));byte[] data=c.doFinal(j.toString().getBytes(StandardCharsets.UTF_8));
  if(!prefs.edit().putString("iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP)).putString("blob",Base64.encodeToString(data,Base64.NO_WRAP)).remove("write_epoch").commit())throw new IllegalStateException();
 }
 List<Account> list()throws Exception{synchronized(LOCK){return new ArrayList<>(read().accounts);}}
 Account load()throws Exception{synchronized(LOCK){Catalog c=read();return find(c,c.active);}}
 Account byEpoch(String epoch)throws Exception{synchronized(LOCK){return find(read(),epoch);}}
 Account byDocument(String id)throws Exception{String ep=ProviderPreset.epochFromId(id);return ep==null?null:byEpoch(ep);}
 private Account find(Catalog c,String epoch){return AccountPolicy.find(c.accounts,epoch,x->x.epoch);}
 void select(String epoch)throws Exception{synchronized(LOCK){Catalog c=read();if(find(c,epoch)==null)throw new IllegalStateException();c.active=epoch;persist(c);}}
 void save(Account a)throws Exception{replace(null,a);}
 void replace(String old,Account a)throws Exception{synchronized(LOCK){Catalog c=read();AccountPolicy.addOrReplace(c.accounts,c.write,old,a,x->x.epoch);c.active=a.epoch;persist(c);}}
 void remove(String epoch)throws Exception{synchronized(LOCK){Catalog c=read();c.active=AccountPolicy.remove(c.accounts,c.write,c.active,epoch,x->x.epoch);if(c.accounts.isEmpty()){if(!prefs.edit().clear().commit())throw new IllegalStateException();KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);ks.deleteEntry(ALIAS);}else persist(c);}}
 void remove()throws Exception{Account a=load();if(a!=null)remove(a.epoch);}
 boolean writable(Account a){synchronized(LOCK){try{Catalog c=read();return a!=null&&AccountPolicy.writable(c.accounts,c.write,a.epoch,x->x.epoch);}catch(Exception e){return false;}}}
 void setWritable(Account a,boolean enable)throws Exception{synchronized(LOCK){Catalog c=read();if(a==null||find(c,a.epoch)==null)throw new IllegalStateException();if(enable)c.write.add(a.epoch);else c.write.remove(a.epoch);persist(c);}}
}
