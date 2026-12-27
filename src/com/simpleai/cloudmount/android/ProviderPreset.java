package com.simpleai.cloudmount.android;
import java.net.URI;
import java.util.*;

/** Provider selection does not imply that a provider-specific OAuth app is approved. */
final class ProviderPreset {
 static final String OPENLIST="openlist",NUTSTORE="nutstore",WEBDAV="webdav";
 static final String NUTSTORE_URL="https://dav.jianguoyun.com/dav/";
 static final class Item { final String key,title,detail,help;final boolean usable;
  Item(String k,String t,String d,String h,boolean u){key=k;title=t;detail=d;help=h;usable=u;}
 }
 static final Item[] ALL={
  new Item(OPENLIST,"OpenList 聚合云盘","已授权 HTTPS 网关 · 国内网盘推荐","https://doc.oplist.org/guide/advanced/webdav",true),
  new Item(NUTSTORE,"坚果云","官方应用密码 · 自动地址","https://help.jianguoyun.com/?p=2622",true),
  new Item(WEBDAV,"通用 WebDAV","已获得授权的 HTTPS 服务","https://doc.oplist.org/guide/advanced/webdav",true),
  new Item("onedrive","Microsoft OneDrive","直接授权尚待本应用注册","https://learn.microsoft.com/en-us/entra/identity-platform/quickstart-mobile-app-android-sign-in",false),
  new Item("google","Google Drive","需 Android OAuth 客户端和 Drive 权限审核","https://developers.google.com/workspace/guides/create-credentials",false),
  new Item("dropbox","Dropbox","需独立应用 App Key 与 OAuth 回调","https://developers.dropbox.com/oauth-guide",false),
  new Item("guangya","光鸭云盘","官方合作申请待开通，未直连","https://www.guangyapan.com/",false),
  new Item("domestic","夸克 / 百度 / 迅雷 / UC","未直接接入；仅合规已授权 OpenList 网关","https://doc.oplist.org/ecosystem/official_mobile",false)
 };
 static Item find(String key){for(Item x:ALL)if(x.key.equals(key))return x;return ALL[2];}
 static URI endpoint(String provider,String raw){
  if(NUTSTORE.equals(provider))return DavPaths.endpoint(NUTSTORE_URL);
  URI u=DavPaths.endpoint(raw);
  if(!OPENLIST.equals(provider))return u;
  String host=u.getHost().toLowerCase(Locale.ROOT);
  if(host.equals("localhost")||host.equals("::1")||host.equals("[::1]")||host.startsWith("127.")||host.equals("0.0.0.0"))throw new IllegalArgumentException("手机不能连接电脑的 127.0.0.1；请使用已获授权、证书可信的 HTTPS OpenList 网关地址。");
  String path=u.getRawPath();boolean dav=false;
  for(String s:path.split("/"))if(s.equals("dav")){dav=true;break;}
  if(dav)return u;return DavPaths.endpoint(u.toASCIIString()+"dav/");
 }
 static String autoName(String provider,Collection<String> existing){String title=OPENLIST.equals(provider)?"OpenList 云盘":NUTSTORE.equals(provider)?"坚果云":"WebDAV 云盘";Set<String> used=new HashSet<>(existing);if(!used.contains(title))return title;for(int i=2;i<=1000;i++){String n=title+" "+i;if(!used.contains(n))return n;}throw new IllegalArgumentException("账号数超出限制");}
 static String epochFromId(String id){if(id==null||id.length()>8192)return null;int i=id.indexOf(':');if(i!=36)return null;String epoch=id.substring(0,i);try{return UUID.fromString(epoch).toString().equals(epoch)?epoch:null;}catch(Exception e){return null;}}
}
