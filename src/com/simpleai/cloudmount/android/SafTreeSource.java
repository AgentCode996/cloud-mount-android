package com.simpleai.cloudmount.android;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import java.io.*;
import java.util.*;

/** Only the persisted, explicitly selected SAF tree; no file system path conversion. */
final class SafTreeSource implements LocalTreeBackup.Source {
 final ContentResolver resolver;final Uri tree;final String root;
 SafTreeSource(ContentResolver resolver,Uri tree)throws IOException{this.resolver=resolver;this.tree=tree;try{if(!"content".equals(tree.getScheme())||!DocumentsContract.isTreeUri(tree)||CloudDocuments.AUTHORITY.equals(tree.getAuthority()))throw new IOException("请选择其他系统文件提供者中的目录");root=DocumentsContract.getTreeDocumentId(tree);}catch(RuntimeException e){throw new IOException("目录地址无效");}}
 public boolean allowed(){try{for(UriPermission p:resolver.getPersistedUriPermissions())if(p.isReadPermission()&&tree.equals(p.getUri()))return true;}catch(RuntimeException ignored){}return false;}
 void verify()throws IOException{if(!allowed())throw new IOException("目录读取权限已失效，请重新选择");}
 public List<LocalTreeBackup.Node> children(String parent)throws IOException{verify();List<LocalTreeBackup.Node> list=new ArrayList<>();Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,parent);String[] cols={DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE,DocumentsContract.Document.COLUMN_FLAGS};try(Cursor c=resolver.query(children,cols,null,null,null)){if(c==null)throw new IOException("目录无法读取");while(c.moveToNext()){verify();if(list.size()>=10000)throw new IOException("目录项目过多");String id=c.getString(0),name=c.getString(1),mime=c.getString(2);if(id==null||name==null||mime==null||(c.getInt(3)&DocumentsContract.Document.FLAG_VIRTUAL_DOCUMENT)!=0)throw new IOException("存在不支持的虚拟文档或无效项目");list.add(new LocalTreeBackup.Node(id,name,DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)));}}catch(RuntimeException e){throw new IOException("系统目录权限或提供者读取失败");}return list;}
 public InputStream open(String id)throws IOException{verify();try{InputStream in=resolver.openInputStream(DocumentsContract.buildDocumentUriUsingTree(tree,id));if(in==null)throw new IOException("文件无法读取");return in;}catch(RuntimeException e){throw new IOException("系统文件权限或读取失败");}}
}
