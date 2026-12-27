package com.simpleai.cloudmount.android;
import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.file.Files;
import java.security.*;
import javax.net.ssl.*;
import java.util.*;
import okhttp3.OkHttpClient;

public class WebDavWritesTest {
 static int tests=0,rev=1,limitedOnce=0;static Map<String,byte[]> files=new HashMap<>();static Map<String,String> tags=new HashMap<>();static Set<String> folders=new HashSet<>();
 static void check(boolean x,String name){tests++;if(!x)throw new AssertionError(name);}
 interface IO{void run()throws Exception;}
 static void rejects(IO action,String name)throws Exception{boolean rejected=false;try{action.run();}catch(IOException e){rejected=true;}check(rejected,name);}
 static void response(HttpExchange e,int code)throws IOException{e.sendResponseHeaders(code,-1);e.close();}
 static void handle(HttpExchange e)throws IOException{
  String p=e.getRequestURI().getPath(),m=e.getRequestMethod();String tag=tags.get(p);byte[] body=files.get(p);
  if(p.endsWith("/rate.txt")&&m.equals("GET")&&limitedOnce++==0){e.getResponseHeaders().set("Retry-After","1");response(e,429);return;}
  String ifMatch=e.getRequestHeaders().getFirst("If-Match"),none=e.getRequestHeaders().getFirst("If-None-Match");
  if(ifMatch!=null&&!ifMatch.equals(tag)){response(e,412);return;}
  if("*".equals(none)&&(files.containsKey(p)||folders.contains(p))){response(e,412);return;}
  switch(m){
   case "HEAD":
    if(body==null){response(e,404);return;}e.getResponseHeaders().set("ETag",tag);e.getResponseHeaders().set("Content-Length",String.valueOf(body.length));response(e,200);return;
   case "GET":
    if(body==null){response(e,404);return;}e.getResponseHeaders().set("ETag",tag);e.sendResponseHeaders(200,body.length);e.getResponseBody().write(body);e.close();return;
   case "PUT":
    if(ifMatch==null&&!"*".equals(none)){response(e,428);return;}
    byte[] in=e.getRequestBody().readAllBytes();files.put(p,in);tags.put(p,"\"v"+(++rev)+"\"");response(e,body==null?201:204);return;
   case "MKCOL":
    if(!"*".equals(none)){response(e,428);return;}folders.add(p);response(e,201);return;
   case "MOVE":
    if(ifMatch==null||!"F".equals(e.getRequestHeaders().getFirst("Overwrite"))){response(e,428);return;}
    String d=URI.create(e.getRequestHeaders().getFirst("Destination")).getPath();if(files.containsKey(d)){response(e,412);return;}
    files.remove(p);tags.remove(p);files.put(d,body);tags.put(d,"\"v"+(++rev)+"\"");response(e,201);return;
   case "DELETE":
    if(ifMatch==null){response(e,428);return;}files.remove(p);tags.remove(p);response(e,204);return;
   default:response(e,405);
  }
 }
 public static void main(String[] args)throws Exception{
  // Ephemeral loopback TLS mock only; trust injected test certificate and default hostname verification.
  char[] pass="temporary-test-only".toCharArray();KeyStore ks=KeyStore.getInstance("PKCS12");try(InputStream in=Files.newInputStream(new File(args[0]).toPath())){ks.load(in,pass);}
  KeyManagerFactory km=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());km.init(ks,pass);
  TrustManagerFactory tm=TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());tm.init(ks);
  SSLContext ssl=SSLContext.getInstance("TLS");ssl.init(km.getKeyManagers(),tm.getTrustManagers(),null);
  HttpsServer server=HttpsServer.create(new InetSocketAddress("127.0.0.1",0),0);server.setHttpsConfigurator(new HttpsConfigurator(ssl));server.createContext("/dav/",WebDavWritesTest::handle);server.start();
  try{
   URI base=DavPaths.endpoint("https://127.0.0.1:"+server.getAddress().getPort()+"/dav/");
   OkHttpClient http=new OkHttpClient.Builder().sslSocketFactory(ssl.getSocketFactory(),(X509TrustManager)tm.getTrustManagers()[0]).followRedirects(false).retryOnConnectionFailure(false).build();
   WebDavWrites w=new WebDavWrites(http,base,"test","synthetic");URI a=WebDavWrites.child(base,base,"a.txt",false),b=WebDavWrites.child(base,base,"b.txt",false),d=WebDavWrites.child(base,base,"folder",true);
   File f=File.createTempFile("mock-",".txt"),stage=File.createTempFile("stage-",".txt");Files.writeString(f.toPath(),"original");
   w.put(a,f,null);check(Arrays.equals(files.get("/dav/a.txt"),Files.readAllBytes(f.toPath())),"new upload");
   rejects(()->w.put(a,f,null),"duplicate upload rejected");check(new String(files.get("/dav/a.txt")).equals("original"),"duplicate preserves original");
   WebDavWrites.Meta old=w.head(a);w.stage(a,old.etag,stage);check(Files.readString(stage.toPath()).equals("original"),"staged read");
   Files.writeString(f.toPath(),"edited");w.put(a,f,old.etag);check(new String(files.get("/dav/a.txt")).equals("edited"),"conditional edit");
   rejects(()->w.put(a,stage,old.etag),"stale edit refused");check(new String(files.get("/dav/a.txt")).equals("edited"),"stale edit preserves server");
   rejects(()->w.delete(a,old.etag),"stale delete refused");
   w.empty(b);check(files.get("/dav/b.txt").length==0,"new empty file");
   rejects(()->w.move(a,b,w.head(a).etag),"collision rename refused");
   w.delete(b,w.head(b).etag);w.move(a,b,w.head(a).etag);check(!files.containsKey("/dav/a.txt")&&new String(files.get("/dav/b.txt")).equals("edited"),"conditional rename");
   w.mkdir(d);check(folders.contains("/dav/folder/"),"folder created");
   rejects(()->w.mkdir(d),"duplicate folder refused");rejects(()->w.delete(d,"\"dummy\""),"recursive directory deletion denied");
   rejects(()->WebDavWrites.child(base,base,"../escape",false),"traversal rejected");
   rejects(()->w.put(URI.create("https://example.invalid/out"),f,null),"cross-host denied without network");
   rejects(()->WebDavWrites.strong("W/\"weak\""),"weak ETag refused");
   rejects(()->WebDavWrites.strong(null),"missing ETag refused");
   rejects(()->WebDavWrites.checkEditSize(0,123),"empty overwrite guard");
   WebDavWrites.checkEditSize(0,0);check(true,"new empty file permitted");
   w.delete(b,w.head(b).etag);check(!files.containsKey("/dav/b.txt"),"conditional delete");
   java.util.concurrent.atomic.AtomicBoolean cancel=new java.util.concurrent.atomic.AtomicBoolean();
   BackupTransfer bt=new BackupTransfer(http,f.getParentFile(),cancel,8192,3);
   WebDavWrites dw=new WebDavWrites(bt.http,base,"fixture","synthetic");
   check(bt.transfer(new ByteArrayInputStream("AAAA".getBytes()),dw,base,"backup.txt",true,()->true).contains("新增"),"new backup verified");
   check(bt.transfer(new ByteArrayInputStream("AAAA".getBytes()),dw,base,"backup.txt",true,()->true).contains("跳过"),"identical bytes skipped");
   check(bt.transfer(new ByteArrayInputStream("BBBB".getBytes()),dw,base,"backup.txt",true,()->true).contains("新增"),"same size different bytes versioned");
   check(new String(files.get("/dav/backup.txt")).equals("AAAA"),"existing target unchanged");
   rejects(()->bt.transfer(new ByteArrayInputStream("CCCC".getBytes()),dw,base,"backup.txt",false,()->true),"manual copy conflict refused");
   rejects(()->bt.transfer(new ByteArrayInputStream("denied".getBytes()),dw,base,"denied.txt",true,()->false),"revoked write grant");
   check(!files.containsKey("/dav/denied.txt"),"write denied no side effect");
   long start=System.nanoTime();check(bt.remoteHash(dw,WebDavWrites.child(base,base,"rate.txt",false))==null&&System.nanoTime()-start>=1000000000L,"429 Retry-After actually held");
   cancel.set(true);rejects(()->bt.remoteHash(dw,WebDavWrites.child(base,base,"backup.txt",false)),"cancelled reads stop");
   f.delete();stage.delete();System.out.println("PASS "+tests+" loopback TLS WebDAV read/write and conflict checks");
  }finally{server.stop(0);}
 }
}
