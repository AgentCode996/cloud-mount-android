package com.simpleai.cloudmount.android;
import java.net.URI;
import java.util.*;
public class ProviderAccountTest{
 static int count=0;static void check(boolean b){if(!b)throw new AssertionError("check "+count);count++;}static void rejects(Runnable r){boolean failed=false;try{r.run();}catch(IllegalArgumentException e){failed=true;}check(failed);}
 public static void main(String[] args){
  check(ProviderPreset.endpoint(ProviderPreset.OPENLIST,"https://example.test").toString().equals("https://example.test/dav/"));
  check(ProviderPreset.endpoint(ProviderPreset.OPENLIST,"https://example.test/reverse").toString().equals("https://example.test/reverse/dav/"));
  check(ProviderPreset.endpoint(ProviderPreset.OPENLIST,"https://example.test/dav/sub").toString().equals("https://example.test/dav/sub/"));
  rejects(()->ProviderPreset.endpoint(ProviderPreset.OPENLIST,"http://example.test"));rejects(()->ProviderPreset.endpoint(ProviderPreset.OPENLIST,"https://127.0.0.1:5244"));rejects(()->ProviderPreset.endpoint(ProviderPreset.OPENLIST,"https://localhost"));rejects(()->ProviderPreset.endpoint(ProviderPreset.OPENLIST,"https://user:pw@example.test"));rejects(()->ProviderPreset.endpoint(ProviderPreset.OPENLIST,"https://example.test/?token=secret"));
  check(ProviderPreset.endpoint(ProviderPreset.NUTSTORE,"http://malicious.invalid").toString().equals(ProviderPreset.NUTSTORE_URL));check(!ProviderPreset.find("onedrive").usable);check(!ProviderPreset.find("google").usable);check(!ProviderPreset.find("dropbox").usable);check(!ProviderPreset.find("guangya").usable);
  check(ProviderPreset.autoName(ProviderPreset.OPENLIST,Arrays.asList("OpenList 云盘","OpenList 云盘 2")).equals("OpenList 云盘 3"));check(ProviderPreset.autoName(ProviderPreset.NUTSTORE,Collections.emptyList()).equals("坚果云"));
  String a=DavPaths.epoch(),b=DavPaths.epoch(),newA=DavPaths.epoch();URI base=URI.create("https://one.example.test/dav/"),other=URI.create("https://two.example.test/dav/");String id=DavPaths.id(a,base.resolve("file.txt"));check(a.equals(ProviderPreset.epochFromId(id)));check(ProviderPreset.epochFromId("fake:"+id)==null);check(DavPaths.decode(b,other,id)==null);check(DavPaths.decode(a,other,id)==null);check(DavPaths.decode(a,base,id)!=null);
  List<String> accounts=new ArrayList<>();Set<String> writes=new HashSet<>();AccountPolicy.addOrReplace(accounts,writes,null,a,x->x);AccountPolicy.addOrReplace(accounts,writes,null,b,x->x);check(accounts.size()==2&&!AccountPolicy.writable(accounts,writes,a,x->x));writes.add(a);check(AccountPolicy.writable(accounts,writes,a,x->x)&&!AccountPolicy.writable(accounts,writes,b,x->x));AccountPolicy.addOrReplace(accounts,writes,a,newA,x->x);check(!accounts.contains(a)&&!writes.contains(a)&&!AccountPolicy.writable(accounts,writes,newA,x->x));check(AccountPolicy.find(accounts,b,x->x).equals(b));String active=AccountPolicy.remove(accounts,writes,b,b,x->x);check(active.equals(newA)&&accounts.size()==1);check(AccountPolicy.find(accounts,a,x->x)==null);
  System.out.println("PASS "+count+" provider HTTPS presets, automatic naming, document epoch routing and account write-grant isolation checks");
 }
}
