package com.simpleai.cloudmount.android;

import java.io.*;
import java.net.URI;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Provider-neutral bounded traversal; never mutates source or deletes target. */
final class LocalTreeBackup {
 static final class Node {final String id,name;final boolean dir;Node(String i,String n,boolean d){id=i;name=n;dir=d;}}
 interface Source {boolean allowed();List<Node> children(String parent)throws IOException;InputStream open(String id)throws IOException;}
 interface Destination {boolean allowed(); URI folder(URI parent,String name)throws IOException; void file(URI parent,String name,InputStream in,BooleanSupplier allowed)throws IOException;}
 final Source source; final Destination target; final BackupTransfer.Limit limit;final Set<String> visited=new HashSet<>();final int[] count;
 LocalTreeBackup(Source s,Destination t,BackupTransfer.Limit l,int[] c){source=s;target=t;limit=l;count=c;}
 void check()throws IOException{limit.check();if(!source.allowed()||!target.allowed())throw new IOException("目录或目标授权已撤销");}
 void walk(String id,URI dest,int depth)throws IOException{
  check();if(depth>32||count[0]>=10000||!visited.add(id))throw new IOException("目录深度、项目数量或循环超限");
  Set<String> names=new HashSet<>();
  for(Node n:source.children(id)){
   check();if(count[0]>=10000||n.id==null||n.name==null||n.name.isEmpty()||n.name.equals(".")||n.name.equals("..")||n.name.contains("/")||n.name.contains("\\")||!names.add(n.name))throw new IOException("目录项目无效或重复");
   if(n.dir){if(depth>=32||visited.contains(n.id))throw new IOException("目录循环或深度超限");URI child=target.folder(dest,n.name);count[0]++;walk(n.id,child,depth+1);}
   else{try(InputStream in=source.open(n.id)){if(in==null)throw new IOException("无法读取本地文件");target.file(dest,n.name,in,()->source.allowed()&&target.allowed());count[0]++;}}
  }
 }
}
