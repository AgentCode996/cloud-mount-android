package com.simpleai.cloudmount.android;
import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.view.ContextThemeWrapper;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.graphics.Insets;
import android.provider.DocumentsContract;
import android.text.InputType;
import android.view.View;
import android.view.Gravity;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import java.io.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
 static final String VERSION="1.2.3";
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 AccountStore store; SharedPreferences settings;
 LinearLayout column;TextView status;int bg,fg,sub,accent,card,soft,stroke,primary,primaryInk,danger;Uri chosen;String chosenMime,chosenName;
 boolean dark;
 boolean isDarkMode(){String m=getSharedPreferences("cloudmount_ui",MODE_PRIVATE).getString("theme","系统");return m.equals("深色")||(m.equals("系统")&&(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES);}
 @Override public void onCreate(Bundle state){
  dark=isDarkMode();setTheme(dark?R.style.CloudMount_Dark:R.style.CloudMount_Light);
  super.onCreate(state);store=new AccountStore(this);settings=getSharedPreferences("cloudmount_ui",MODE_PRIVATE);
  if(state!=null){chosen=state.getParcelable("chosen");chosenMime=state.getString("chosenMime");chosenName=state.getString("chosenName");}
  render();
 }
 @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putParcelable("chosen",chosen);out.putString("chosenMime",chosenMime);out.putString("chosenName",chosenName);}
 Context themed(){return new ContextThemeWrapper(this,dark?R.style.CloudMount_Dark:R.style.CloudMount_Light);}
 void systemBars(){
  if(Build.VERSION.SDK_INT>=30){
   getWindow().setDecorFitsSystemWindows(false);
   WindowInsetsController c=getWindow().getInsetsController();
   if(c!=null){int mask=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;c.setSystemBarsAppearance(dark?0:mask,mask);}
  }else{
   getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR));
  }
  getWindow().setStatusBarColor(Color.TRANSPARENT);getWindow().setNavigationBarColor(Color.TRANSPARENT);
  if(Build.VERSION.SDK_INT>=29){getWindow().setStatusBarContrastEnforced(false);getWindow().setNavigationBarContrastEnforced(false);}
 }
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+.5);}

 GradientDrawable surface(int fill,int radius,int border){
  GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));if(border!=0)d.setStroke(dp(1),border);return d;
 }
 Drawable ripple(int fill,int radius,int border){
  return new RippleDrawable(ColorStateList.valueOf(dark?0x22FFFFFF:0x1F244FA3),surface(fill,radius,border),surface(Color.WHITE,radius,0));
 }
 LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void space(LinearLayout l,int height){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(height)));}
 TextView txt(String s,int size,boolean bold,int color){
  TextView t=new TextView(themed());t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));t.setIncludeFontPadding(false);t.setLineSpacing(dp(3),1f);return t;
 }
 void addText(LinearLayout l,String s,int size,boolean bold,int color){l.addView(txt(s,size,bold,color));}
 Drawable icon(int res,int tint,int size){Drawable d=getDrawable(res).mutate();d.setTint(tint);d.setBounds(0,0,dp(size),dp(size));return d;}
 void clickable(View v,String label,Runnable action){
  v.setClickable(true);v.setFocusable(true);v.setContentDescription(label);v.setOnClickListener(w->action.run());
  v.setAccessibilityDelegate(new View.AccessibilityDelegate(){@Override public void onInitializeAccessibilityNodeInfo(View host,AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(host,info);info.setClassName("android.widget.Button");}});
 }
 TextView action(String title,int res,boolean filled,Runnable run){
  TextView t=txt(title,15,true,filled?primaryInk:accent);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(52));t.setPadding(dp(12),dp(12),dp(12),dp(12));
  t.setBackground(ripple(filled?primary:soft,14,filled?0:stroke));if(res!=0){t.setCompoundDrawables(icon(res,filled?primaryInk:accent,21),null,null,null);t.setCompoundDrawablePadding(dp(7));}
  clickable(t,title,run);return t;
 }
 void pair(LinearLayout parent,TextView left,TextView right){
  LinearLayout row=horizontal();LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1f);lp.rightMargin=dp(6);row.addView(left,lp);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,-2,1f);rp.leftMargin=dp(6);row.addView(right,rp);parent.addView(row);
 }
 LinearLayout card(LinearLayout parent){LinearLayout l=vertical();l.setPadding(dp(16),dp(16),dp(16),dp(16));l.setBackground(surface(card,20,stroke));parent.addView(l,new LinearLayout.LayoutParams(-1,-2));return l;}
 void section(String title,String description){addText(column,title,18,true,fg);if(description!=null){space(column,5);addText(column,description,13,false,sub);}space(column,10);}
 void divider(LinearLayout p){View d=new View(this);d.setBackgroundColor(stroke);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));lp.leftMargin=dp(50);p.addView(d,lp);}
 void item(LinearLayout p,int res,String title,String detail,String trailing,boolean critical,Runnable run){
  LinearLayout row=horizontal();row.setMinimumHeight(dp(68));row.setPadding(dp(2),dp(8),dp(1),dp(8));row.setBackground(ripple(card,12,0));
  ImageView i=new ImageView(themed());i.setImageDrawable(icon(res,critical?danger:accent,22));i.setColorFilter(critical?danger:accent);i.setScaleType(ImageView.ScaleType.CENTER_INSIDE);i.setPadding(dp(10),dp(10),dp(10),dp(10));i.setBackground(surface(soft,12,0));row.addView(i,new LinearLayout.LayoutParams(dp(42),dp(42)));
  LinearLayout words=vertical();LinearLayout.LayoutParams wp=new LinearLayout.LayoutParams(0,-2,1);wp.leftMargin=dp(12);row.addView(words,wp);addText(words,title,15,true,critical?danger:fg);if(detail!=null&&!detail.isEmpty()){space(words,4);addText(words,detail,12,false,sub);}
  if(trailing!=null){TextView pill=txt(trailing,12,true,accent);pill.setPadding(dp(8),dp(6),dp(8),dp(6));pill.setBackground(surface(soft,10,0));LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-2,-2);pp.leftMargin=dp(7);row.addView(pill,pp);}
  ImageView arrow=new ImageView(themed());arrow.setImageDrawable(icon(R.drawable.ui_chevron,sub,18));row.addView(arrow,new LinearLayout.LayoutParams(dp(18),dp(20)));
  clickable(row,title+(detail==null?"":"，"+detail)+(trailing==null?"":"，"+trailing),run);p.addView(row);
 }
 AlertDialog.Builder dialog(){return new AlertDialog.Builder(this,dark?R.style.CloudMount_Dialog_Dark:R.style.CloudMount_Dialog_Light);}
 void msg(String t,String body){dialog().setTitle(t).setMessage(body).setPositiveButton("确定",null).show();}
 void setStatus(String s){if(status!=null)status.setText(s);if(!s.startsWith("正在"))Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 AccountStore.Account current(){try{return store.load();}catch(Exception e){return null;}}
 void render(){
  String mode=settings.getString("theme","系统");dark=isDarkMode();setTheme(dark?R.style.CloudMount_Dark:R.style.CloudMount_Light);
  bg=Color.parseColor(dark?"#12171E":"#EFF3F9");fg=Color.parseColor(dark?"#E9EFF6":"#162947");sub=Color.parseColor(dark?"#AEBCCA":"#546783");card=Color.parseColor(dark?"#1C2530":"#FFFFFF");soft=Color.parseColor(dark?"#263446":"#E8F0FD");stroke=Color.parseColor(dark?"#384658":"#D8E1EF");accent=Color.parseColor(dark?"#91B9F0":"#2459B2");primary=Color.parseColor(dark?"#315D96":"#2459B2");primaryInk=Color.WHITE;danger=Color.parseColor(dark?"#FFB4AB":"#B3383C");
  ScrollView scroll=new ScrollView(themed());scroll.setBackgroundColor(bg);scroll.setFillViewport(true);scroll.setClipToPadding(true);column=vertical();column.setPadding(dp(18),dp(14),dp(18),dp(26));scroll.addView(column);setContentView(scroll);
  scroll.setOnApplyWindowInsetsListener((v,i)->{
   int left,top,right,bottom;
   if(Build.VERSION.SDK_INT>=30){Insets bars=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());left=bars.left;top=bars.top;right=bars.right;bottom=bars.bottom;}
   else{left=i.getSystemWindowInsetLeft();top=i.getSystemWindowInsetTop();right=i.getSystemWindowInsetRight();bottom=i.getSystemWindowInsetBottom();}
   scroll.setPadding(left,top,right,bottom);return i;
  });systemBars();scroll.requestApplyInsets();
  LinearLayout header=horizontal();ImageView logo=new ImageView(themed());logo.setImageResource(R.drawable.ic_cloud);header.addView(logo,new LinearLayout.LayoutParams(dp(48),dp(48)));
  LinearLayout brand=vertical();LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-2,1);bp.leftMargin=dp(11);header.addView(brand,bp);addText(brand,"云盘挂载",25,true,fg);space(brand,3);addText(brand,"CloudMount · v"+VERSION,12,false,sub);
  TextView badge=txt("WebDAV",11,true,accent);badge.setPadding(dp(9),dp(6),dp(9),dp(6));badge.setBackground(surface(soft,10,0));header.addView(badge);column.addView(header);space(column,20);

  AccountStore.Account a=current();boolean write=store.writable(a);LinearLayout connection=card(column);
  LinearLayout head=horizontal();TextView h=txt("云盘连接",14,true,sub);head.addView(h,new LinearLayout.LayoutParams(0,-2,1));
  TextView state=txt(a==null?"未配置":"已配置",12,true,accent);state.setPadding(dp(9),dp(5),dp(9),dp(5));state.setBackground(surface(soft,10,0));head.addView(state);connection.addView(head);space(connection,10);
  addText(connection,a==null?"尚未配置云盘":a.name,22,true,fg);space(connection,7);
  status=txt(a==null?"添加服务商正式提供的 HTTPS WebDAV 地址。":"账号已保存，点击测试连接核实服务状态。",13,false,sub);connection.addView(status);space(connection,15);
  pair(connection,action(a==null?"配置云盘":"修改配置",R.drawable.ui_settings,true,this::configure),action("测试连接",R.drawable.ui_refresh,false,this::test));
  space(column,22);

  section("文件操作",null);
  TextView main=action("浏览云盘文件",R.drawable.ui_folder,true,this::pick);main.setTextSize(17);main.setMinHeight(dp(60));column.addView(main,new LinearLayout.LayoutParams(-1,-2));space(column,10);
  pair(column,action("上传文件",R.drawable.ui_upload,false,this::chooseUpload),action("下载所选",R.drawable.ui_download,false,this::download));space(column,24);

  section("文件管理","读写权限与云端操作");
  LinearLayout manage=card(column);manage.setPadding(dp(12),dp(5),dp(12),dp(5));
  item(manage,R.drawable.ui_shield,"读写权限",write?"已允许当前账号写入":"默认只读，保护云端文件",write?"已开启":"只读",false,this::toggleWrite);divider(manage);
  item(manage,R.drawable.ui_plusfolder,"新建文件夹","创建于云盘根目录",null,false,this::mkdir);divider(manage);
  item(manage,R.drawable.ui_clock,"待提交 / 失败编辑","查看并恢复本机暂存内容",null,false,this::pending);
  String last=settings.getString("last_write_result","");if(!last.isEmpty()){space(manage,6);addText(manage,last,12,false,sub);space(manage,8);}
  space(column,24);

  section("设置与帮助",null);
  LinearLayout prefs=card(column);prefs.setPadding(dp(12),dp(5),dp(12),dp(5));
  item(prefs,R.drawable.ui_sun,"界面主题","跟随系统或手动切换",mode,false,this::theme);divider(prefs);
  item(prefs,R.drawable.ui_refresh,"检查更新","版本与可信更新源","v"+VERSION,false,this::update);divider(prefs);
  item(prefs,R.drawable.ui_help,"使用手册与关于","功能说明与版本信息",null,false,this::help);divider(prefs);
  item(prefs,R.drawable.ui_help,"软件许可与声明","项目非商业许可及第三方版权",null,false,this::thirdPartyNotices);divider(prefs);
  item(prefs,R.drawable.ui_link,"国内网盘接入","查看目前支持范围",null,false,()->msg("国内网盘","此版本仅支持明确获授权的 HTTPS WebDAV。UC、迅雷、夸克、百度与光鸭未实现直接登录或挂载。不要使用来路不明的 Cookie、验证码、私有接口或他人的应用密钥。"));divider(prefs);
  item(prefs,R.drawable.ui_trash,"移除本机账号","只清除本机凭据，不删除云端文件",null,true,this::remove);
  space(column,17);TextView note=txt("CloudMount 通过 Android 系统文件选择器接入授权云盘，非系统级磁盘挂载。",12,false,sub);note.setGravity(Gravity.CENTER);column.addView(note);
 }
 ScrollView form(LinearLayout fields){ScrollView scroll=new ScrollView(themed());scroll.setFillViewport(false);scroll.setClipToPadding(false);scroll.addView(fields);return scroll;}
 EditText field(LinearLayout p,String hint,String value,boolean password){
  EditText e=new EditText(themed());e.setHint(hint);e.setText(value);e.setSingleLine(true);e.setTextColor(fg);e.setHintTextColor(sub);e.setTextSize(15);e.setMinHeight(dp(54));e.setPadding(dp(13),dp(8),dp(13),dp(8));e.setBackground(surface(soft,12,stroke));e.setHighlightColor(dark?0x99547CAF:0xAA9DBBED);
  if(Build.VERSION.SDK_INT>=29&&e.getTextCursorDrawable()!=null){Drawable cursor=e.getTextCursorDrawable().mutate();cursor.setTint(accent);e.setTextCursorDrawable(cursor);}
  e.setOnFocusChangeListener((v,focused)->e.setBackground(surface(soft,12,focused?accent:stroke)));
  if(password)e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);p.addView(e,lp);return e;
 }
 void configure(){
  LinearLayout f=new LinearLayout(this);f.setOrientation(1);f.setPadding(dp(20),0,dp(20),0);
  AccountStore.Account old=current();EditText n=field(f,"显示名称",old==null?"":old.name,false),u=field(f,"https://服务商地址/webdav/",old==null?"":old.url,false),user=field(f,"用户名（可空）",old==null?"":old.user,false),pass=field(f,"密码（重填）","",true);
  AlertDialog d=dialog().setTitle("授权 HTTPS WebDAV").setView(form(f)).setMessage("请使用服务商正式提供的地址。保存会替换本机账号；凭据在本机 Android Keystore 加密，不发送给 CloudMount 服务器。").setNegativeButton("取消",null).setPositiveButton("保存",null).create();
  d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{
   try{
    String name=n.getText().toString().trim();if(name.isEmpty()||name.length()>100)throw new IllegalArgumentException("请输入有效名称");
    String url=DavPaths.endpoint(u.getText().toString()).toASCIIString();
    store.save(new AccountStore.Account(name,url,user.getText().toString(),pass.getText().toString(),DavPaths.epoch()));pass.setText("");chosen=null;CloudDocuments.changed(this);d.dismiss();render();
   }catch(IllegalArgumentException e){msg("地址无效",e.getMessage());}catch(Exception e){msg("保存失败","无法完成本机加密存储。未确认保存。");}
  }));d.show();
 }
 void test(){
  AccountStore.Account a=current();if(a==null){msg("尚未配置","先添加 WebDAV 配置。");return;}setStatus("正在测试连接…");
  worker.execute(()->{String result;try{DavClient d=new DavClient(a);result="连接成功，读取 "+d.list(d.base).size()+" 个项目。";}catch(Exception e){result="连接未成功，请检查 HTTPS 地址、账号授权、网络。";}String r=result;runOnUiThread(()->setStatus(r));});
 }
 void pick(){
  AccountStore.Account a=current();if(a==null){msg("尚未配置","先添加 WebDAV 配置。");return;}
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
  i.putExtra(DocumentsContract.EXTRA_INITIAL_URI,DocumentsContract.buildDocumentUri(CloudDocuments.AUTHORITY,DavPaths.id(a.epoch,DavPaths.endpoint(a.url))));
  try{startActivityForResult(i,21);}catch(ActivityNotFoundException e){msg("文件选择器不可用","系统未提供文件选择器。");}
 }
 void remove(){
  if(!store.prefs.contains("blob")){msg("未配置","没有已保存的云盘。");return;}
  dialog().setTitle("移除本机账号？").setMessage("清除凭据和文档授权标识，不删除云端任何文件。").setNegativeButton("取消",null).setPositiveButton("移除",(d,w)->{
   try{store.remove();chosen=null;CloudDocuments.changed(this);render();}catch(Exception e){msg("未完成","本机账号清除未确认。");}
  }).show();
 }
 void theme(){String[] a={"系统","浅色","深色"};String old=settings.getString("theme","系统");int initial=old.equals("浅色")?1:old.equals("深色")?2:0;int[] choice={initial};dialog().setTitle("选择主题").setSingleChoiceItems(a,initial,(d,w)->choice[0]=w).setNegativeButton("取消",null).setPositiveButton("应用",(d,w)->{settings.edit().putString("theme",a[choice[0]]).apply();render();}).show();}
 void update(){
  LinearLayout f=new LinearLayout(this);f.setOrientation(1);f.setPadding(dp(20),0,dp(20),0);
  EditText url=field(f,"可信 HTTPS JSON 清单",settings.getString("update_url",""),false);
  AlertDialog d=dialog().setTitle("检查更新 · v"+VERSION).setMessage(settings.getString("update_url","").isEmpty()?"更新源未配置。请填写可信发行者的 HTTPS 清单地址。":"更新源已配置。不会自动下载安装。").setView(form(f)).setNegativeButton("取消",null).setPositiveButton("保存并检查",null).create();
  d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{
   String s=url.getText().toString().trim();try{if(!s.isEmpty())Updates.secure(s);}catch(Exception e){msg("地址无效","请使用无凭据的 HTTPS 地址。");return;}
   settings.edit().putString("update_url",s).apply();d.dismiss();if(s.isEmpty()){setStatus("更新源未配置。");return;}setStatus("正在检查新版…");
   worker.execute(()->{try{Updates.Release r=Updates.check(s);boolean newer=Updates.newer(r.version,VERSION);runOnUiThread(()->{
    if(!newer){setStatus("未发现新版。");return;}
    dialog().setTitle("发现新版 "+r.version).setMessage(r.notes+"\n\n下载地址："+r.url+"\n大小："+r.size+" 字节\nSHA-256 仅核对清单声明内容，不能证明发行者身份。确认下载并校验 APK？").setNegativeButton("取消",null).setPositiveButton("下载",(x,y)->fetchUpdate(r)).show();
   });}catch(Exception e){runOnUiThread(()->setStatus("更新检查失败，请核对可信更新源。"));}});
  }));d.show();
 }
 File verifiedAPK;
 void fetchUpdate(Updates.Release r){
  setStatus("下载并验证新版 APK…");worker.execute(()->{try{File f=Updates.download(r,getCacheDir());runOnUiThread(()->{
   verifiedAPK=f;setStatus("APK 完整性校验通过。请选择保存位置。");
   Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/vnd.android.package-archive").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"CloudMount-Android-"+r.version+".apk");
   startActivityForResult(i,23);
  });}catch(Exception e){runOnUiThread(()->setStatus("下载失败或 SHA-256 不匹配，未保留无效安装包。"));}});
 }
 void help(){msg("关于 CloudMount v"+VERSION,"Android 8.0+；添加已授权 HTTPS WebDAV，点击测试连接，再从系统文件选择器打开 CloudMount 来源。可选择文件交给其他应用，或下载到系统选定的位置。默认只读；开启读写后支持条件上传、编辑、重命名和删除文件，以及创建文件夹。编辑暂存本机，关闭后尝试提交；失败保留在待提交/失败编辑，可导出。强 ETag 不可用则拒绝覆盖。不支持递归删除目录。凭据由 Android Keystore 加密，移除账号不删除云文件。\n\nv1.2.3：公共源码首版，非商业许可证；v1.2.2：补充第三方版权和许可声明。v1.2.1：统一深色主题、系统栏和输入框。v1.2.0：重做手机界面、分组操作、新图标与浅色／深色主题。v1.1.0：新增明确授权的读写操作、冲突保护及失败恢复。大文件预览取决于对方应用是否支持流式读取；本程序不提供系统级挂载。");}
 void download(){if(chosen==null){msg("没有选中文件","请先从系统文件选择器选择一个文件。");return;}Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType(chosenMime==null?"application/octet-stream":chosenMime).addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,chosenName==null?"CloudMount-download":chosenName);startActivityForResult(i,22);}
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;
  if(request==21){
   Uri u=data.getData();if(!CloudDocuments.AUTHORITY.equals(u.getAuthority())){msg("请选择 CloudMount 文件","请从 CloudMount 文档来源选择文件。");return;}
   chosen=u;chosenMime=getContentResolver().getType(u);chosenName="CloudMount-download";
   try(android.database.Cursor c=getContentResolver().query(u,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())chosenName=c.getString(0);}catch(Exception ignored){}
   dialog().setTitle(chosenName).setItems(new String[]{"交给其他应用打开","下载到指定位置","编辑云端文件","重命名文件","删除文件"},(d,w)->{if(w==1)download();else if(w==2)editChosen();else if(w==3)renameChosen();else if(w==4)deleteChosen();else{try{startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(chosen,chosenMime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}catch(Exception e){msg("无法打开","没有支持此文件类型的应用，可先下载。");}}}).show();
  }else if(request==24){
   Uri local=data.getData();String name="upload-file";
   try(android.database.Cursor c=getContentResolver().query(local,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())name=c.getString(0);}catch(Exception ignored){}
   confirmUpload(local,name);
  }else if(request==25&&exportEdit!=null){
   PendingWrites.Edit e=exportEdit;Uri to=data.getData();worker.execute(()->{String r;try(InputStream in=new FileInputStream(e.data);OutputStream out=getContentResolver().openOutputStream(to,"w")){if(out==null)throw new IOException();WebDavWrites.copyBounded(in,out);r="暂存内容已导出，云端未改变。";}catch(Exception err){r="导出失败，暂存仍保留。";}String finalR=r;runOnUiThread(()->setStatus(finalR));});
  }else if(request==23&&verifiedAPK!=null){
   File f=verifiedAPK;Uri to=data.getData();setStatus("正在保存已验证 APK…");
   worker.execute(()->{String r;try(InputStream in=new FileInputStream(f);OutputStream out=getContentResolver().openOutputStream(to,"w")){if(out==null)throw new IOException();byte[] buf=new byte[32768];for(int n;(n=in.read(buf))!=-1;)out.write(buf,0,n);r="APK 已保存；请由 Android 系统验证签名后手动安装。";}catch(Exception e){r="保存未完成，目标位置可能有不完整文件。";}String finalR=r;runOnUiThread(()->setStatus(finalR));});
  }else if(request==22&&chosen!=null){
   Uri from=chosen,to=data.getData();setStatus("正在下载到你选择的位置…");
   worker.execute(()->{String r;try(InputStream in=getContentResolver().openInputStream(from);OutputStream out=getContentResolver().openOutputStream(to,"w")){if(in==null||out==null)throw new IOException();byte[] buf=new byte[32768];for(int n;(n=in.read(buf))!=-1;)out.write(buf,0,n);r="下载完成。";}catch(Exception e){r="下载未完成，目标位置可能保留不完整文件。";}String finalR=r;runOnUiThread(()->setStatus(finalR));});
  }
 }

 AccountStore.Account requireWrite(){
  AccountStore.Account a=current();if(a==null||!store.writable(a)){msg("只读模式","请明确开启读写模式后再操作。");return null;}return a;
 }
 void toggleWrite(){
  AccountStore.Account a=current();if(a==null){msg("先配置","请先添加授权 WebDAV。");return;}
  boolean enable=!store.writable(a);
  dialog().setTitle(enable?"开启云盘读写？":"恢复只读？")
    .setMessage(enable?"启用后，CloudMount 和被 Android 系统授予写权限的其他应用可新建、上传、编辑、重命名和删除云端文件。删除可能无法恢复。CloudMount 内删除会再次确认；系统文件选择器/其他应用由调用方负责确认。只对当前账号授权。":"停止新云端写入；未提交编辑将保留本机，可导出。")
    .setNegativeButton("取消",null).setPositiveButton(enable?"明确开启":"关闭读写",(d,w)->{try{store.setWritable(a,enable);CloudDocuments.changed(this);render();}catch(Exception err){msg("未完成","未能更新读写授权。");}}).show();
 }
 void chooseUpload(){if(requireWrite()==null)return;startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),24);}
 void confirmUpload(Uri local,String name){
  AccountStore.Account a=requireWrite();if(a==null)return;
  LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(20),0,dp(20),0);EditText n=field(l,"上传文件名",name,false);
  dialog().setTitle("上传到云盘根目录").setMessage("仅新增文件，重名时拒绝覆盖。").setView(form(l)).setNegativeButton("取消",null).setPositiveButton("上传",(d,w)->{
   String targetName=n.getText().toString();setStatus("正在暂存并上传文件…");
   worker.execute(()->{
    File tmp=null;String r;
    try{

     WebDavWrites client=new WebDavWrites(DavClient.HTTP,DavPaths.endpoint(a.url),a.user,a.pass);
     java.net.URI target=WebDavWrites.child(client.base,client.base,targetName,false);
     tmp=File.createTempFile("upload-",".tmp",getCacheDir());try(InputStream in=getContentResolver().openInputStream(local);OutputStream out=new FileOutputStream(tmp)){if(in==null)throw new IOException("无法读取本机文件");WebDavWrites.copyBounded(in,out);}
     if(!store.writable(a))throw new IOException("读写授权已经关闭");client.put(target,tmp,null);CloudDocuments.changed(this);r="上传成功。";
    }catch(Exception err){r="上传未确认："+(err instanceof IOException?err.getMessage():"请检查云盘连接");}finally{if(tmp!=null)tmp.delete();}
    String finalR=r;runOnUiThread(()->setStatus(finalR));
   });
  }).show();
 }
 void mkdir(){
  AccountStore.Account a=requireWrite();if(a==null)return;LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(20),0,dp(20),0);EditText n=field(l,"新文件夹名称","",false);
  dialog().setTitle("新建云端文件夹").setView(form(l)).setNegativeButton("取消",null).setPositiveButton("创建",(d,w)->{String name=n.getText().toString();worker.execute(()->{String r;try{WebDavWrites client=new WebDavWrites(DavClient.HTTP,DavPaths.endpoint(a.url),a.user,a.pass);if(!store.writable(a))throw new IOException("读写授权已关闭");client.mkdir(WebDavWrites.child(client.base,client.base,name,true));CloudDocuments.changed(this);r="文件夹已创建。";}catch(Exception e){r="未创建："+e.getMessage();}String v=r;runOnUiThread(()->setStatus(v));});}).show();
 }
 void editChosen(){
  if(requireWrite()==null||chosen==null)return;
  dialog().setTitle("编辑云端文件").setMessage("编辑应用关闭文件后尝试条件提交；失败会保留本机暂存，可在待提交/失败编辑中查看。请避免同时编辑同一文件。").setNegativeButton("取消",null).setPositiveButton("打开编辑器",(d,w)->{
   try{startActivity(new Intent(Intent.ACTION_EDIT).setDataAndType(chosen,chosenMime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION));}catch(Exception e){msg("不能打开","此文件类型没有支持 SAF 编辑的应用。");}
  }).show();
 }
 void deleteChosen(){
  if(requireWrite()==null||chosen==null)return;Uri uri=chosen;String name=chosenName;
  dialog().setTitle("永久删除云端文件？").setMessage(name+"\n可能无法恢复。将使用云端版本条件，冲突时拒绝删除。").setNegativeButton("取消",null).setPositiveButton("确认删除",(d,w)->worker.execute(()->{String r;try{if(!DocumentsContract.deleteDocument(getContentResolver(),uri))throw new IOException("服务器未确认");r="云端文件已删除。";}catch(Exception e){r="删除未确认，请检查云盘。";}String v=r;runOnUiThread(()->{setStatus(v);chosen=null;});})).show();
 }
 void renameChosen(){
  if(requireWrite()==null||chosen==null)return;Uri uri=chosen;LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(20),0,dp(20),0);EditText n=field(l,"新文件名",chosenName,false);
  dialog().setTitle("重命名云端文件").setView(form(l)).setMessage("不会覆盖已经存在的文件。").setNegativeButton("取消",null).setPositiveButton("重命名",(d,w)->{String name=n.getText().toString();worker.execute(()->{String r;try{Uri x=DocumentsContract.renameDocument(getContentResolver(),uri,name);if(x==null)throw new IOException();r="云端文件已重命名。";}catch(Exception e){r="重命名未确认，可能存在冲突。";}String v=r;runOnUiThread(()->{setStatus(v);chosen=null;});});}).show();
 }
 PendingWrites.Edit exportEdit;
 void pending(){
  PendingWrites manager=new PendingWrites(this);java.util.List<PendingWrites.Edit> edits=manager.list();if(edits.isEmpty()){msg("待提交编辑","没有本机暂存编辑。\n"+settings.getString("last_write_result",""));return;}
  String[] labels=new String[edits.size()];for(int i=0;i<edits.size();i++){PendingWrites.Edit e=edits.get(i);labels[i]=e.key.substring(0,8)+" · "+e.state+" · "+e.data.length()+" B "+e.message;}
  dialog().setTitle("暂存编辑（未确认提交请保留）").setItems(labels,(d,k)->{
   PendingWrites.Edit e=edits.get(k);dialog().setTitle("编辑暂存").setMessage("状态："+e.state+"\n"+e.message+"\n导出只复制本机文件，不改云端。如云端版本已变化，请人工合并。").setItems(new String[]{"导出暂存副本","重试失败提交（仅原版本）"},(x,w)->{
    if(w==0){exportEdit=e;startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"CloudMount-recovered-"+e.key.substring(0,8)),25);}
    else{if(!"failed".equals(e.state)||requireWrite()==null){msg("暂不能重试","仅失败状态且已授权读写的文件可重试；其他状态建议导出。");return;}worker.execute(()->{String r;try{manager.commit(e);r="云端已确认提交。";}catch(Exception err){r="仍未提交，暂存保留："+err.getMessage();}String v=r;runOnUiThread(()->setStatus(v));});}
   }).show();
  }).show();
 }

 void thirdPartyNotices(){
  String[] labels={"项目许可 PolyForm Noncommercial 1.0.0","项目版权 NOTICE","组件版权与 NOTICE","Apache License 2.0","Mozilla Public License 2.0（上游参考）"};
  String[] files={"PROJECT-LICENSE.txt","PROJECT-NOTICE.txt","THIRD_PARTY_NOTICES.txt","LICENSE-APACHE-2.0.txt","LICENSE-MPL-2.0.txt"};
  dialog().setTitle("软件许可与声明").setItems(labels,(d,w)->{
   try(InputStream in=getAssets().open(files[w]);ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] b=new byte[8192];for(int n;(n=in.read(b))!=-1;)out.write(b,0,n);msg(labels[w],out.toString("UTF-8"));
   }catch(IOException e){msg("未能读取","请参阅发行包对应的第三方许可证及版权声明。");}
  }).setNegativeButton("关闭",null).show();
 }
}
