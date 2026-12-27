package com.simpleai.cloudmount.android;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import okhttp3.*;

final class WebDavWrites {
 static final long MAX_FILE=512L*1024*1024;
 final OkHttpClient http; final URI base; final String user,pass;
 WebDavWrites(OkHttpClient h,URI b,String u,String p){http=h;base=b;user=u;pass=p;}
 static final class Meta {final String etag;final long size; Meta(String e,long s){etag=e;size=s;}}
 static String strong(String etag)throws IOException{
  if(etag==null||!etag.matches("\"[^\\r\\n\"]+\""))throw new IOException("服务端未提供强 ETag，无法安全修改现有文件。");
  return etag;
 }
 static URI child(URI base,URI dir,String name,boolean folder)throws IOException{
  try{
   if(name==null||name.isEmpty()||name.length()>255||name.equals(".")||name.equals("..")||name.contains("/")||name.contains("\\")||name.contains("%")||name.indexOf('\0')>=0||name.chars().anyMatch(c->c<32||c==127))throw new IOException("文件名无效");
   String prefix=dir.toASCIIString();if(!prefix.endsWith("/"))prefix+="/";
   String path=new URI(null,null,name,null).toASCIIString();
   URI result=DavPaths.allowed(base,dir,prefix+path+(folder?"/":""));
   if(result==null||!DavPaths.child(URI.create(prefix),result))throw new IOException("目标超出授权目录");
   return result;
  }catch(IOException e){throw e;}catch(Exception e){throw new IOException("文件名无效");}
 }
 Request.Builder request(URI u)throws IOException{
  if(DavPaths.allowed(base,base,u.toASCIIString())==null)throw new IOException("目标超出授权目录");
  Request.Builder b=new Request.Builder().url(u.toASCIIString());
  if(!user.isEmpty()||!pass.isEmpty())b.header("Authorization",Credentials.basic(user,pass,StandardCharsets.UTF_8));return b;
 }
 static IOException fail(int code){return new IOException(code==409||code==412?"云端文件已变化、重名或存在冲突；未覆盖，请重新读取后处理。":"服务器未确认写入（HTTP "+code+"）；请检查权限及文件状态。");}
 Meta head(URI u)throws IOException{
  file(u);
  try(Response r=http.newCall(request(u).head().build()).execute()){
   if(r.code()!=200)throw fail(r.code());
   long size=-1;try{size=Long.parseLong(r.header("Content-Length","-1"));}catch(NumberFormatException ignored){}
   return new Meta(strong(r.header("ETag")),size);
  }
 }
 void file(URI uri)throws IOException{if(uri.getPath().endsWith("/")||uri.equals(base))throw new IOException("不支持对目录执行此文件操作");}
 void stage(URI u,String etag,File target)throws IOException{
  file(u);strong(etag);
  try(Response r=http.newCall(request(u).header("If-Match",etag).get().build()).execute()){
   if(r.code()!=200||r.body()==null||!etag.equals(r.header("ETag")))throw fail(r.code());
   try(InputStream in=r.body().byteStream();OutputStream out=new FileOutputStream(target)){copyBounded(in,out);}
  }
 }
 static void checkEditSize(long staged,long original)throws IOException{if(staged==0&&original!=0)throw new IOException("拒绝用空文件覆盖原文件，暂存内容保留。");}
 static long copyBounded(InputStream in,OutputStream out)throws IOException{
  byte[] b=new byte[32768];long count=0;for(int n;(n=in.read(b))!=-1;){count+=n;if(count>MAX_FILE)throw new IOException("文件超过 512 MiB 安全限制");out.write(b,0,n);}return count;
 }
 void put(URI u,File f,String etag)throws IOException{
  file(u);if(f.length()>MAX_FILE)throw new IOException("文件超过 512 MiB 安全限制");
  Request.Builder b=request(u);
  if(etag==null)b.header("If-None-Match","*");else b.header("If-Match",strong(etag));
  try(Response r=http.newCall(b.put(RequestBody.create(f,MediaType.get("application/octet-stream"))).build()).execute()){
   if(etag==null?r.code()!=201:(r.code()!=200&&r.code()!=204))throw fail(r.code());
  }
 }
 void empty(URI u)throws IOException{
  file(u);try(Response r=http.newCall(request(u).header("If-None-Match","*").put(RequestBody.create(new byte[0],MediaType.get("application/octet-stream"))).build()).execute()){
   if(r.code()!=201)throw fail(r.code());
  }
 }
 void mkdir(URI u)throws IOException{
  if(!u.getRawPath().endsWith("/")||u.equals(base))throw new IOException("目录路径无效");
  try(Response r=http.newCall(request(u).header("If-None-Match","*").method("MKCOL",null).build()).execute()){
   if(r.code()!=201)throw fail(r.code());
  }
 }
 void delete(URI u,String etag)throws IOException{
  file(u);try(Response r=http.newCall(request(u).header("If-Match",strong(etag)).delete().build()).execute()){
   if(r.code()!=200&&r.code()!=204)throw fail(r.code());
  }
 }
 void move(URI from,URI to,String etag)throws IOException{
  file(from);file(to);request(to); // Scope check before sending Destination.
  if(from.equals(to))throw new IOException("新文件名与原标题相同");
  try(Response r=http.newCall(request(from).header("If-Match",strong(etag)).header("Destination",to.toASCIIString()).header("Overwrite","F").method("MOVE",null).build()).execute()){
   if(r.code()!=201)throw fail(r.code());
  }
 }
}
