package com.simpleai.cloudmount.android;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.xmlpull.v1.XmlPullParser;
import android.util.Xml;
import android.webkit.MimeTypeMap;
import okhttp3.*;

class DavClient {
 static final OkHttpClient HTTP=new OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).connectTimeout(15,TimeUnit.SECONDS).readTimeout(40,TimeUnit.SECONDS).callTimeout(60,TimeUnit.SECONDS).build();
 final URI base; final AccountStore.Account account; final OkHttpClient connection;
 DavClient(AccountStore.Account a){this(a,HTTP);} DavClient(AccountStore.Account a,OkHttpClient h){account=a;base=DavPaths.endpoint(a.url);connection=h;}
 static class Entry{
  URI uri; String name="",mime="";boolean dir; Long size=null;
 }
 private Request.Builder req(URI u) throws IOException{
  if(DavPaths.allowed(base,base,u.toASCIIString())==null)throw new IOException("地址超出授权目录");
  Request.Builder b=new Request.Builder().url(u.toASCIIString());
  if(!account.user.isEmpty()||!account.pass.isEmpty())b.header("Authorization",Credentials.basic(account.user,account.pass,StandardCharsets.UTF_8));
  return b;
 }
 List<Entry> list(URI dir)throws IOException{
  URI parent=dir; if(!parent.toASCIIString().endsWith("/"))parent=URI.create(parent.toASCIIString()+"/");
  String q="<?xml version=\"1.0\"?><d:propfind xmlns:d=\"DAV:\"><d:prop><d:displayname/><d:resourcetype/><d:getcontentlength/><d:getcontenttype/></d:prop></d:propfind>";
  Request r=req(parent).header("Depth","1").method("PROPFIND",RequestBody.create(q,MediaType.get("application/xml; charset=utf-8"))).build();
  try(Response response=connection.newCall(r).execute()){
   if(response.code()!=207||response.body()==null)throw new IOException("读取 WebDAV 目录失败（HTTP "+response.code()+"）");
   InputStream raw=response.body().byteStream();ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;
   while((n=raw.read(b))!=-1){if(out.size()+n>4*1024*1024)throw new IOException("目录过大，请分目录浏览");out.write(b,0,n);}
   return parse(parent,out.toByteArray());
  }
 }
 List<Entry> parse(URI parent,byte[] bytes)throws IOException{
  List<Entry> entries=new ArrayList<>();Set<String> seen=new HashSet<>();
  try{
   XmlPullParser p=Xml.newPullParser();p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,true);p.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL,false);p.setInput(new ByteArrayInputStream(bytes),"UTF-8");
   Entry e=null;String href=null;
   for(int t=p.getEventType();t!=XmlPullParser.END_DOCUMENT;t=p.next()){
    String name=p.getName();boolean dav="DAV:".equals(p.getNamespace());
    if(t==XmlPullParser.DOCDECL)throw new IOException("禁止外部 XML 实体");
    if(t==XmlPullParser.START_TAG&&dav){
     if("response".equals(name)){e=new Entry();href=null;}
     else if(e!=null){
      if("href".equals(name)&&href==null)href=p.nextText();
      else if("displayname".equals(name))e.name=p.nextText();
      else if("collection".equals(name))e.dir=true;
      else if("getcontentlength".equals(name)){String v=p.nextText();try{long l=Long.parseLong(v);if(l>=0)e.size=l;}catch(NumberFormatException ignored){}}
      else if("getcontenttype".equals(name))e.mime=p.nextText();
     }
    } else if(t==XmlPullParser.END_TAG&&dav&&"response".equals(name)&&e!=null){
      if(href!=null){e.uri=DavPaths.allowed(base,parent,href);if(e.uri!=null&&e.dir&&!e.uri.toASCIIString().endsWith("/"))e.uri=URI.create(e.uri.toASCIIString()+"/");if(e.uri!=null&&DavPaths.child(parent,e.uri)&&seen.add(e.uri.toASCIIString())){
       if(e.name.isEmpty()){String x=e.uri.getPath();if(x.endsWith("/"))x=x.substring(0,x.length()-1);e.name=x.substring(x.lastIndexOf('/')+1);}
       e.name=e.name.replace('/','_').replace('\\','_');if(entries.size()>=10000)throw new IOException("目录项过多");entries.add(e);
      }}e=null;
    }
   }return entries;
  }catch(Exception err){throw new IOException("WebDAV 返回的目录格式无法解析");}
 }
 Response open(URI u)throws IOException{
  if(u.toASCIIString().endsWith("/"))throw new IOException("无法打开目录");
  Response r=connection.newCall(req(u).get().build()).execute();
  if(r.code()!=200||r.body()==null){int c=r.code();r.close();throw new IOException("下载失败（HTTP "+c+"）");}
  return r;
 }
 static String mime(Entry e){
   if(e.dir)return "vnd.android.document/directory";
   String x=e.mime==null?"":e.mime.split(";")[0].trim();if(x.matches("[A-Za-z0-9!#$&^_.+-]+/[A-Za-z0-9!#$&^_.+-]+"))return x;
   int i=e.name.lastIndexOf('.');String m=i<0?null:MimeTypeMap.getSingleton().getMimeTypeFromExtension(e.name.substring(i+1).toLowerCase(Locale.ROOT));return m==null?"application/octet-stream":m;
 }
}
