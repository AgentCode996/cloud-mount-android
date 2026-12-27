package com.simpleai.cloudmount.android;
import android.content.Context;
import android.net.Uri;
import android.provider.DocumentsContract;
import java.io.*;
import java.net.URI;
import java.security.MessageDigest;
import java.util.*;
import org.json.JSONObject;

/** Private staged files; never delete an unsynced edit automatically. */
final class PendingWrites {
 static final Object LOCK=new Object();
 static final Set<String> COMMITTING=new HashSet<>();
 final Context c;final AccountStore store;final File dir;
 PendingWrites(Context c){this.c=c;store=new AccountStore(c);dir=new File(c.getFilesDir(),"pending-edits");}
 static class Edit {
  String key,id,etag,mode,state="editing",message="",originalHash="";
  long originalSize;
  File data,meta;
 }
 Edit create(String id,String etag,long size,String mode)throws IOException{
  synchronized(LOCK){if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("无法建立编辑暂存目录");
   Edit e=new Edit();e.key=UUID.randomUUID().toString();e.id=id;e.etag=etag;e.originalSize=size;e.mode=mode;
   e.data=new File(dir,e.key+".data");e.meta=new File(dir,e.key+".json");
   if(!e.data.createNewFile())throw new IOException("无法建立编辑暂存文件");
   save(e);return e;
  }
 }
 void save(Edit e)throws IOException{
  synchronized(LOCK){File tmp=new File(dir,e.key+".tmp");
   try{JSONObject j=new JSONObject();j.put("id",e.id);j.put("etag",e.etag);j.put("size",e.originalSize);j.put("mode",e.mode);j.put("state",e.state);j.put("message",e.message);j.put("hash",e.originalHash);
    try(FileOutputStream out=new FileOutputStream(tmp)){out.write(j.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));out.getFD().sync();}
    if(!tmp.renameTo(e.meta))throw new IOException("保存编辑状态失败");
   }catch(Exception err){tmp.delete();throw new IOException("保存编辑状态失败");}
  }
 }
 List<Edit> list(){
  synchronized(LOCK){List<Edit> result=new ArrayList<>();File[] files=dir.listFiles((d,n)->n.matches("[0-9a-f-]{36}\\.json"));if(files==null)return result;
   for(File m:files){try{
    byte[] b;try(InputStream in=new FileInputStream(m);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] x=new byte[8192];for(int n;(n=in.read(x))!=-1;){if(out.size()+n>65536)throw new IOException();out.write(x,0,n);}b=out.toByteArray();}
    JSONObject j=new JSONObject(new String(b,java.nio.charset.StandardCharsets.UTF_8));Edit e=new Edit();e.key=m.getName().substring(0,36);e.meta=m;e.data=new File(dir,e.key+".data");
    e.id=j.getString("id");e.etag=j.getString("etag");e.mode=j.getString("mode");e.state=j.getString("state");e.message=j.optString("message");e.originalHash=j.optString("hash");e.originalSize=j.getLong("size");if(e.data.isFile())result.add(e);
   }catch(Exception ignored){}}
   return result;
  }
 }
 void mark(Edit e,String state,String message){e.state=state;e.message=message;try{save(e);}catch(IOException ignored){}}
 static String hash(File f)throws IOException{
  try{MessageDigest d=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(f)){byte[] b=new byte[32768];for(int n;(n=in.read(b))!=-1;)d.update(b,0,n);}StringBuilder result=new StringBuilder();for(byte x:d.digest())result.append(String.format(Locale.ROOT,"%02x",x&255));return result.toString();}catch(Exception e){throw new IOException("无法核对暂存文件");}
 }
 // No cloud overwrite until the editor closes successfully and permission is still enabled.
 void commit(Edit e)throws IOException{
  synchronized(LOCK){if(!COMMITTING.add(e.key))throw new IOException("该文件正在上传");}
   try{
    AccountStore.Account a=store.byDocument(e.id);if(a==null||!store.writable(a))throw new IOException("读写授权已关闭，暂存文件保留。");
    URI base=DavPaths.endpoint(a.url),u=DavPaths.decode(a.epoch,base,e.id);if(u==null)throw new IOException("账号已变更，暂存文件保留。");
    if(!e.data.isFile())throw new IOException("暂存文件不存在");
    WebDavWrites.checkEditSize(e.data.length(),e.originalSize);
    if(!e.originalHash.isEmpty()&&hash(e.data).equals(e.originalHash)){removeCommitted(e);return;}
    WebDavWrites w=new WebDavWrites(DavClient.HTTP,base,a.user,a.pass);
    e.state="uploading";e.message="正在提交；中断时请核对云端文件。";save(e);w.put(u,e.data,e.etag);
    // Delete local only after confirmed server response.
    removeCommitted(e);c.getSharedPreferences("cloudmount_ui",Context.MODE_PRIVATE).edit().putString("last_write_result","最近编辑：云端确认提交 "+e.key.substring(0,8)).apply();CloudDocuments.changed(c);
    c.getContentResolver().notifyChange(DocumentsContract.buildDocumentUri(CloudDocuments.AUTHORITY,e.id),null);
   }catch(Exception err){
    String message=err instanceof IOException?err.getMessage():"未能确认云端写入";
    mark(e,"failed",message);c.getSharedPreferences("cloudmount_ui",Context.MODE_PRIVATE).edit().putString("last_write_result","最近编辑：提交未确认，暂存保留 "+e.key.substring(0,8)).apply();throw new IOException(message);
   }finally{synchronized(LOCK){COMMITTING.remove(e.key);}}
 }
 void removeCommitted(Edit e){
  // A crash after remote success but before removal is safe: stale ETag rejects replay.
  mark(e,"committed","云端已确认");
  e.data.delete();e.meta.delete();
 }
}
