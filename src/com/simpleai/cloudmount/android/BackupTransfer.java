package com.simpleai.cloudmount.android;
import java.io.*;
import java.net.URI;
import java.security.MessageDigest;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import okhttp3.*;
import okio.BufferedSink;

/** Explicit, append-only backup; no cloud DELETE or overwrite. */
final class BackupTransfer {
 static final class Stop extends IOException{Stop(){super("已取消，目标可能有未确认的新文件；重试先核对内容。");}}
 static final class Limit {
  final AtomicBoolean cancelled; final int kib,tps; long next;
  Limit(AtomicBoolean c,int k,int t){cancelled=c;kib=k;tps=t;}
  void check()throws IOException{if(cancelled.get())throw new Stop();}
  void waitMs(long n)throws IOException{long end=System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(n);while(System.nanoTime()<end){check();try{Thread.sleep(Math.min(100,Math.max(1,TimeUnit.NANOSECONDS.toMillis(end-System.nanoTime()))));}catch(InterruptedException e){Thread.currentThread().interrupt();throw new Stop();}}}
  synchronized void request()throws IOException{check();long now=System.nanoTime();if(next>now)waitMs(TimeUnit.NANOSECONDS.toMillis(next-now)+1);next=System.nanoTime()+1000000000L/tps;}
  void bytes(long started,long n)throws IOException{long want=n*1000L/(kib*1024L),elapsed=TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-started);if(want>elapsed)waitMs(want-elapsed);check();}
 }
 static OkHttpClient limited(OkHttpClient base,Limit limit){return base.newBuilder().callTimeout(30,TimeUnit.MINUTES).addInterceptor(chain->{Request r=chain.request();for(int i=0;;i++){limit.request();Response res=chain.proceed(r);if((res.code()!=429&&res.code()!=503)||i>=2||!(r.method().equals("GET")||r.method().equals("HEAD")||r.method().equals("PROPFIND")))return res;
  long wait=1000L*(1L<<i)+java.util.concurrent.ThreadLocalRandom.current().nextInt(250);
  String retry=res.header("Retry-After");if(retry!=null){try{long sec=Long.parseLong(retry);if(sec<0||sec>300)return res;wait=Math.max(wait,sec*1000L);}catch(Exception invalid){try{long ms=java.time.ZonedDateTime.parse(retry,java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()-System.currentTimeMillis();if(ms>300000)return res;wait=Math.max(wait,ms);}catch(Exception ignored){return res;}}}
  res.close();limit.waitMs(wait);
 }}).build();}
 final Limit limit;final File cache; final OkHttpClient http;
 BackupTransfer(OkHttpClient base,File cache,AtomicBoolean cancel,int kib,int tps){this.cache=cache;limit=new Limit(cancel,kib,tps);http=limited(base,limit);}
 String hash(InputStream in,OutputStream out)throws IOException{try{MessageDigest md=MessageDigest.getInstance("SHA-256");byte[] b=new byte[32768];long n=0,start=System.nanoTime();for(int len;(len=in.read(b))!=-1;){limit.check();n+=len;if(n>WebDavWrites.MAX_FILE)throw new IOException("单文件超过512MiB");md.update(b,0,len);if(out!=null)out.write(b,0,len);limit.bytes(start,n);}StringBuilder s=new StringBuilder();for(byte v:md.digest())s.append(String.format(java.util.Locale.ROOT,"%02x",v&255));return s.toString();}catch(java.security.NoSuchAlgorithmException e){throw new IOException("SHA256 unavailable");}}
 String remoteHash(WebDavWrites dav,URI path)throws IOException{try(Response r=http.newCall(dav.request(path).get().build()).execute()){if(r.code()==404)return null;if(r.code()!=200||r.body()==null)throw WebDavWrites.fail(r.code());try(InputStream in=r.body().byteStream()){return hash(in,null);}}}
 void put(WebDavWrites dav,URI target,File stage)throws IOException{limit.check();RequestBody body=new RequestBody(){public MediaType contentType(){return MediaType.get("application/octet-stream");}public long contentLength(){return stage.length();}public void writeTo(BufferedSink sink)throws IOException{byte[] b=new byte[32768];long n=0,start=System.nanoTime();try(InputStream in=new FileInputStream(stage)){for(int l;(l=in.read(b))!=-1;){limit.check();sink.write(b,0,l);n+=l;limit.bytes(start,n);}}}};try(Response r=http.newCall(dav.request(target).header("If-None-Match","*").put(body).build()).execute()){if(r.code()!=201)throw WebDavWrites.fail(r.code());}}
 String transfer(InputStream source,WebDavWrites dst,URI folder,String name,boolean backup,java.util.function.BooleanSupplier allowed)throws IOException{
  File tmp=File.createTempFile("cm-backup-",".tmp",cache);try{String sha;try(InputStream in=source;OutputStream out=new FileOutputStream(tmp)){sha=hash(in,out);}
   URI target=WebDavWrites.child(dst.base,folder,name,false);String was=remoteHash(dst,target);
   if(sha.equals(was))return "相同跳过";if(was!=null){if(!backup)throw new IOException("同名文件内容不同，不覆盖");target=WebDavWrites.child(dst.base,folder,"CM-version-"+sha+"-"+name.substring(Math.max(0,name.length()-120)),false);was=remoteHash(dst,target);if(sha.equals(was))return "相同版本跳过";if(was!=null)throw new IOException("版本目标冲突，未覆盖");}
   limit.check();if(!allowed.getAsBoolean())throw new IOException("写入授权已关闭");put(dst,target,tmp);
   if(!sha.equals(remoteHash(dst,target)))throw new IOException("上传后SHA256未确认，不删除或覆盖目标");return "新增并校验";
  }finally{tmp.delete();}
 }
}
