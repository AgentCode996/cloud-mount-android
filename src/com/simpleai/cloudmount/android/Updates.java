package com.simpleai.cloudmount.android;
import java.io.*;
import java.net.URI;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import okhttp3.*;
import org.json.JSONObject;

class Updates {
 static final OkHttpClient HTTP=new OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).readTimeout(60,TimeUnit.SECONDS).callTimeout(10,TimeUnit.MINUTES).build();
 static URI secure(String raw)throws Exception{
  URI u=new URI(raw.trim());if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getFragment()!=null)throw new IOException("HTTPS required");return u;
 }
 static class Release {String version,notes,url,sha;long size;}
 static int[] parts(String s)throws Exception{
  String[] a=s.replaceFirst("^v","").split("\\.",-1);if(a.length!=3)throw new IOException("version");
  int[] v=new int[3];for(int i=0;i<3;i++){v[i]=Integer.parseInt(a[i]);if(v[i]<0||v[i]>999999||!Integer.toString(v[i]).equals(a[i]))throw new IOException("version");}return v;
 }
 static boolean newer(String a,String b)throws Exception{int[] x=parts(a),y=parts(b);for(int i=0;i<3;i++)if(x[i]!=y[i])return x[i]>y[i];return false;}
 static Release check(String source)throws Exception{
  try(Response r=HTTP.newCall(new Request.Builder().url(secure(source).toASCIIString()).build()).execute()){
   if(r.code()!=200||r.body()==null)throw new IOException();
   InputStream in=r.body().byteStream();ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;
   while((n=in.read(buf))!=-1){if(b.size()+n>65536)throw new IOException();b.write(buf,0,n);}
   JSONObject j=new JSONObject(b.toString("UTF-8"));Release m=new Release();m.version=j.getString("version");m.notes=j.optString("notes","");m.url=j.getString("url");m.sha=j.getString("sha256");m.size=j.getLong("size");
   parts(m.version);if(!secure(m.url).getPath().toLowerCase(Locale.ROOT).endsWith(".apk")||m.size<1||m.size>512L*1024*1024||!m.sha.matches("[a-fA-F0-9]{64}")||m.notes.length()>8192)throw new IOException();return m;
  }
 }
 static File download(Release r,File dir)throws Exception{
  File tmp=File.createTempFile("verified-update-",".apk",dir);boolean ok=false;
  try(Response res=HTTP.newCall(new Request.Builder().url(secure(r.url).toASCIIString()).build()).execute()){
   if(res.code()!=200||res.body()==null)throw new IOException();
   MessageDigest md=MessageDigest.getInstance("SHA-256");long count=0;
   try(InputStream in=res.body().byteStream();OutputStream out=new FileOutputStream(tmp)){byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1){count+=n;if(count>r.size)throw new IOException();md.update(b,0,n);out.write(b,0,n);}}
   StringBuilder hex=new StringBuilder();for(byte b:md.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));
   if(count!=r.size||!hex.toString().equalsIgnoreCase(r.sha))throw new IOException();ok=true;return tmp;
  }finally{if(!ok)tmp.delete();}
 }
}
