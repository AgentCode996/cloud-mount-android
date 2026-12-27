package com.simpleai.cloudmount.android;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;

public final class DavPaths {
 public static URI endpoint(String raw) {
  try {
   URI u=new URI(raw.trim());
   if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getRawQuery()!=null||u.getFragment()!=null) throw new IllegalArgumentException("请输入正式 HTTPS WebDAV 地址，不含账号密码或参数");
   String s=u.toASCIIString(); if(!s.endsWith("/"))s+="/";
   URI result=new URI(s); if(!safePath(result.getRawPath()))throw new IllegalArgumentException("地址路径无效");
   return result;
  } catch (URISyntaxException e) {throw new IllegalArgumentException("HTTPS 地址格式无效");}
 }
 static boolean safePath(String p){
  if(p==null||!p.startsWith("/")||p.contains("\\")||p.indexOf('\0')>=0) return false;
  for(String segment:p.split("/",-1)){
   String s=segment.toLowerCase(Locale.ROOT);
   if(s.equals(".")||s.equals("..")||s.contains("%2e")||s.contains("%2f")||s.contains("%5c")||s.contains("%00")||s.contains("%25"))return false;
  } return true;
 }
 static int port(URI u){return u.getPort()==-1?443:u.getPort();}
 static URI allowed(URI base, URI parent,String href){
  try{
   URI u=parent.resolve(new URI(href));
   if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||!u.getHost().equalsIgnoreCase(base.getHost())||port(u)!=port(base)||u.getUserInfo()!=null||u.getFragment()!=null||u.getRawQuery()!=null||!safePath(u.getRawPath())||!u.getRawPath().startsWith(base.getRawPath()))return null;
   return u;
  }catch(Exception e){return null;}
 }
 static String id(String epoch,URI url){return epoch+":"+Base64.getUrlEncoder().withoutPadding().encodeToString(url.toASCIIString().getBytes(StandardCharsets.UTF_8));}
 static URI decode(String epoch,URI base,String id){
  if(id==null||!id.startsWith(epoch+":")||id.length()>8192)return null;
  try{String s=new String(Base64.getUrlDecoder().decode(id.substring(epoch.length()+1)),StandardCharsets.UTF_8);return allowed(base,base,s);}catch(Exception e){return null;}
 }
 static boolean child(URI parent,URI child){
  String p=parent.getRawPath(),c=child.getRawPath();if(!p.endsWith("/"))p+="/";if(!c.startsWith(p)||c.equals(p))return false;
  String rem=c.substring(p.length());if(rem.endsWith("/"))rem=rem.substring(0,rem.length()-1);return !rem.isEmpty()&&!rem.contains("/");
 }
 static String epoch(){return UUID.randomUUID().toString();}
}
