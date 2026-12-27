package com.simpleai.cloudmount.android;
import java.net.URI;
public class DavPathsTest {
 static int tests=0;
 static void assertTrue(boolean ok,String desc){tests++;if(!ok)throw new AssertionError(desc);}
 public static void main(String[] a){
  URI base=DavPaths.endpoint("https://dav.example/base");
  assertTrue(base.toString().equals("https://dav.example/base/"),"trailing slash");
  for(String bad:new String[]{"http://dav.example/","https://user:pass@dav.example/","https://dav.example/?token=x","https://dav.example/a/%2e%2e/","https://dav.example/a/%2f/"}){boolean rejected=false;try{DavPaths.endpoint(bad);}catch(IllegalArgumentException e){rejected=true;}assertTrue(rejected,bad);}
  URI uri=DavPaths.allowed(base,base,"file.txt");assertTrue(uri!=null&&DavPaths.child(base,uri),"child");
  for(String bad:new String[]{"https://else.example/base/file","https://dav.example:444/base/file","https://dav.example/base2/file","../secret","https://dav.example/base/%252e%252e/secret","//evil.example/base/file"})assertTrue(DavPaths.allowed(base,base,bad)==null,bad);
  String id=DavPaths.id("epoch-a",uri);assertTrue(DavPaths.decode("epoch-a",base,id).equals(uri),"id roundtrip");
  assertTrue(DavPaths.decode("epoch-b",base,id)==null,"old document grant invalid");
  assertTrue(!DavPaths.child(base,base),"root excluded");assertTrue(!DavPaths.child(base,URI.create("https://dav.example/base/sub/file")),"direct children only");
  System.out.println("PASS "+tests+" WebDAV URL, scope and document-ID checks");
 }
}
