package com.simpleai.cloudmount.android;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.provider.DocumentsProvider;
import java.io.*;
import java.net.URI;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import okhttp3.Response;

public class CloudDocuments extends DocumentsProvider{
 public static final String AUTHORITY="com.simpleai.cloudmount.android.documents";
 static final String[] ROOT_COLS={DocumentsContract.Root.COLUMN_ROOT_ID,DocumentsContract.Root.COLUMN_DOCUMENT_ID,DocumentsContract.Root.COLUMN_TITLE,DocumentsContract.Root.COLUMN_SUMMARY,DocumentsContract.Root.COLUMN_FLAGS,DocumentsContract.Root.COLUMN_MIME_TYPES,DocumentsContract.Root.COLUMN_ICON};
 static final String[] DOC_COLS={DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE,DocumentsContract.Document.COLUMN_SIZE,DocumentsContract.Document.COLUMN_FLAGS};
 static final ExecutorService READERS=Executors.newFixedThreadPool(3);
 AccountStore store;
 @Override public boolean onCreate(){store=new AccountStore(getContext());return true;}
 AccountStore.Account account(String id) throws FileNotFoundException{
  try{AccountStore.Account a=store.byDocument(id);if(a==null)throw new Exception();return a;}catch(Exception e){throw new FileNotFoundException("云盘未配置或已移除");}
 }
 static void changed(Context c){c.getContentResolver().notifyChange(DocumentsContract.buildRootsUri(AUTHORITY),null);}
 static URI decode(AccountStore.Account a,String id)throws FileNotFoundException{
  URI u=DavPaths.decode(a.epoch,DavPaths.endpoint(a.url),id);if(u==null)throw new FileNotFoundException("授权文档已失效");return u;
 }
 @Override public Cursor queryRoots(String[] projection){
  MatrixCursor c=new MatrixCursor(projection==null?ROOT_COLS:projection);
  try{
   for(AccountStore.Account a:store.list()){MatrixCursor.RowBuilder row=c.newRow();
   row.add(DocumentsContract.Root.COLUMN_ROOT_ID,a.epoch);row.add(DocumentsContract.Root.COLUMN_DOCUMENT_ID,DavPaths.id(a.epoch,DavPaths.endpoint(a.url)));
   row.add(DocumentsContract.Root.COLUMN_TITLE,"CloudMount · "+a.name);row.add(DocumentsContract.Root.COLUMN_SUMMARY,"HTTPS WebDAV · "+(store.writable(a)?"读写":"只读"));
   row.add(DocumentsContract.Root.COLUMN_FLAGS,DocumentsContract.Root.FLAG_SUPPORTS_IS_CHILD|(store.writable(a)?DocumentsContract.Root.FLAG_SUPPORTS_CREATE:0));row.add(DocumentsContract.Root.COLUMN_MIME_TYPES,"*/*");row.add(DocumentsContract.Root.COLUMN_ICON,com.simpleai.cloudmount.android.R.drawable.ic_cloud);}
  }catch(Exception ignored){}
  return c;
 }
 void add(MatrixCursor c,AccountStore.Account a,DavClient.Entry e){
  MatrixCursor.RowBuilder row=c.newRow();row.add(DocumentsContract.Document.COLUMN_DOCUMENT_ID,DavPaths.id(a.epoch,e.uri));row.add(DocumentsContract.Document.COLUMN_DISPLAY_NAME,e.name);row.add(DocumentsContract.Document.COLUMN_MIME_TYPE,DavClient.mime(e));row.add(DocumentsContract.Document.COLUMN_SIZE,e.dir?null:e.size);row.add(DocumentsContract.Document.COLUMN_FLAGS,store.writable(a)?(e.dir?DocumentsContract.Document.FLAG_DIR_SUPPORTS_CREATE:DocumentsContract.Document.FLAG_SUPPORTS_WRITE|DocumentsContract.Document.FLAG_SUPPORTS_DELETE|DocumentsContract.Document.FLAG_SUPPORTS_RENAME):0);
 }
 @Override public Cursor queryDocument(String id,String[] projection)throws FileNotFoundException{
  AccountStore.Account a=account(id);URI u=decode(a,id);DavClient.Entry e=new DavClient.Entry();e.uri=u;e.dir=u.getRawPath().endsWith("/");
  String s=u.getPath();if(s.endsWith("/"))s=s.substring(0,s.length()-1);e.name=u.equals(DavPaths.endpoint(a.url))?a.name:s.substring(s.lastIndexOf('/')+1);
  MatrixCursor c=new MatrixCursor(projection==null?DOC_COLS:projection);add(c,a,e);return c;
 }
 @Override public Cursor queryChildDocuments(String id,String[] projection,String sort)throws FileNotFoundException{
  AccountStore.Account a=account(id);URI u=decode(a,id);MatrixCursor c=new MatrixCursor(projection==null?DOC_COLS:projection);
  try{for(DavClient.Entry e:new DavClient(a).list(u))add(c,a,e);return c;}catch(IOException e){throw new FileNotFoundException(e.getMessage());}
 }
 @Override public boolean isChildDocument(String parent,String child){
  try{AccountStore.Account a=account(parent);URI p=decode(a,parent),c=decode(a,child);String base=p.getRawPath();if(!base.endsWith("/"))base+="/";return c.getRawPath().startsWith(base)&&!c.getRawPath().equals(base);}catch(Exception e){return false;}
 }
 @Override public ParcelFileDescriptor openDocument(String id,String mode,CancellationSignal signal)throws FileNotFoundException{
  AccountStore.Account a=account(id);URI u=decode(a,id);if(!"r".equals(mode))return openWrite(a,u,id,mode,signal);if(u.getRawPath().endsWith("/"))throw new FileNotFoundException("目录不能下载");
  try{
   ParcelFileDescriptor[] pair=ParcelFileDescriptor.createReliablePipe();
   if(signal!=null)signal.setOnCancelListener(()->{try{pair[1].closeWithError("下载已取消");}catch(IOException ignored){}});
   READERS.execute(()->{
    try(Response response=new DavClient(a).open(u);InputStream in=response.body().byteStream()){
 OutputStream out=new FileOutputStream(pair[1].getFileDescriptor());
     byte[] b=new byte[32768];for(int n;(n=in.read(b))!=-1;){if(signal!=null&&signal.isCanceled())throw new IOException("已取消");out.write(b,0,n);}out.flush();pair[1].close();
    }catch(Exception e){try{pair[1].closeWithError("云盘文件读取失败");}catch(IOException ignored){}}
   });
   return pair[0];
  }catch(IOException e){throw new FileNotFoundException("无法建立下载流");}
 }

 WebDavWrites writer(AccountStore.Account a)throws FileNotFoundException{
  if(!store.writable(a))throw new FileNotFoundException("云盘只读，请在 CloudMount 明确开启读写。");
  return new WebDavWrites(DavClient.HTTP,DavPaths.endpoint(a.url),a.user,a.pass);
 }
 void docChanged(String id){changed(getContext());getContext().getContentResolver().notifyChange(DocumentsContract.buildDocumentUri(AUTHORITY,id),null);}
 @Override public String createDocument(String parent,String mime,String name)throws FileNotFoundException{
  AccountStore.Account a=account(parent);URI dir=decode(a,parent);WebDavWrites w=writer(a);
  if(!dir.getRawPath().endsWith("/"))throw new FileNotFoundException("目标不是目录");
  boolean folder=DocumentsContract.Document.MIME_TYPE_DIR.equals(mime);
  try{URI target=WebDavWrites.child(w.base,dir,name,folder);if(folder)w.mkdir(target);else w.empty(target);docChanged(parent);return DavPaths.id(a.epoch,target);}catch(IOException e){throw new FileNotFoundException(e.getMessage());}
 }
 @Override public String renameDocument(String id,String name)throws FileNotFoundException{
  AccountStore.Account a=account(id);URI u=decode(a,id);WebDavWrites w=writer(a);
  try{
   URI parent=u.resolve(".");URI target=WebDavWrites.child(w.base,parent,name,false);
   WebDavWrites.Meta m=w.head(u); if(!store.writable(a))throw new IOException("读写授权已关闭");
   w.move(u,target,m.etag);docChanged(id);docChanged(DavPaths.id(a.epoch,parent));return DavPaths.id(a.epoch,target);
  }catch(IOException e){throw new FileNotFoundException(e.getMessage());}
 }
 @Override public void deleteDocument(String id)throws FileNotFoundException{
  AccountStore.Account a=account(id);URI u=decode(a,id);WebDavWrites w=writer(a);
  try{WebDavWrites.Meta m=w.head(u);if(!store.writable(a))throw new IOException("读写授权已关闭");w.delete(u,m.etag);docChanged(id);docChanged(DavPaths.id(a.epoch,u.resolve(".")));}catch(IOException e){throw new FileNotFoundException(e.getMessage());}
 }
 ParcelFileDescriptor openWrite(AccountStore.Account a,URI u,String id,String mode,CancellationSignal signal)throws FileNotFoundException{
  if(!java.util.Arrays.asList("w","wt","wa","rw","rwt").contains(mode))throw new FileNotFoundException("不支持此打开模式");
  WebDavWrites w=writer(a);PendingWrites pending=new PendingWrites(getContext());PendingWrites.Edit edit=null;
  try{
   if(signal!=null)signal.throwIfCanceled();
   WebDavWrites.Meta meta=w.head(u);if(meta.size>WebDavWrites.MAX_FILE)throw new IOException("文件超过 512 MiB 安全编辑限制");
   edit=pending.create(id,meta.etag,meta.size,mode);
   if("rw".equals(mode)||"wa".equals(mode)){w.stage(u,meta.etag,edit.data);edit.originalHash=PendingWrites.hash(edit.data);pending.save(edit);}
   if(signal!=null)signal.throwIfCanceled();
   final PendingWrites.Edit local=edit;
   int flags=ParcelFileDescriptor.parseMode(mode);
   return ParcelFileDescriptor.open(local.data,flags,new Handler(Looper.getMainLooper()),error->{
    if(error!=null||(signal!=null&&signal.isCanceled())){pending.mark(local,"failed","编辑已中断，暂存文件保留。");return;}
    pending.mark(local,"ready","编辑已关闭，等待上传。");
    READERS.execute(()->{try{pending.commit(local);}catch(IOException ignored){}});
   });
  }catch(Exception e){if(edit!=null)pending.mark(edit,"failed","未完成打开，暂存文件保留。");throw new FileNotFoundException(e instanceof IOException?e.getMessage():"无法安全打开编辑文件");}
 }
}
