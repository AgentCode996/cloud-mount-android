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
 static final String VERSION="2.1.1";
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 AccountStore store; SharedPreferences settings;
 LinearLayout column;TextView status;int bg,fg,sub,accent,card,soft,stroke,primary,primaryInk,danger;Uri chosen;String chosenMime,chosenName;
 boolean dark; Uri pendingUpload;String pendingUploadName,pendingUploadEpoch;
 boolean isDarkMode(){String m=getSharedPreferences("cloudmount_ui",MODE_PRIVATE).getString("theme","系统");return m.equals("深色")||(m.equals("系统")&&(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES);}
 @Override public void onCreate(Bundle state){
  dark=isDarkMode();setTheme(dark?R.style.CloudMount_Dark:R.style.CloudMount_Light);
  super.onCreate(state);store=new AccountStore(this);settings=getSharedPreferences("cloudmount_ui",MODE_PRIVATE);
  if(!BACKUP_ACTIVE.get()&&settings.getString("backup_state","").equals("运行中"))settings.edit().putString("backup_state","失败或中断").putString("backup_record","上次运行中断，请核对后手动重试。").commit();
  if(state!=null){chosen=state.getParcelable("chosen");chosenMime=state.getString("chosenMime");chosenName=state.getString("chosenName");pendingUpload=state.getParcelable("pendingUpload");pendingUploadName=state.getString("pendingUploadName");pendingUploadEpoch=state.getString("pendingUploadEpoch");}
  render();
  backupHandler.postDelayed(backupTick,5000);
 }
 @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putParcelable("chosen",chosen);out.putString("chosenMime",chosenMime);out.putString("chosenName",chosenName);out.putParcelable("pendingUpload",pendingUpload);out.putString("pendingUploadName",pendingUploadName);out.putString("pendingUploadEpoch",pendingUploadEpoch);}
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
  TextView badge=txt("SAF",11,true,accent);badge.setPadding(dp(9),dp(6),dp(9),dp(6));badge.setBackground(surface(soft,10,0));header.addView(badge);column.addView(header);space(column,20);

  AccountStore.Account a=current();boolean write=store.writable(a);int accountCount=0;try{accountCount=store.list().size();}catch(Exception ignored){}LinearLayout connection=card(column);
  LinearLayout head=horizontal();TextView h=txt("云盘账户 · "+accountCount+" 个",14,true,sub);head.addView(h,new LinearLayout.LayoutParams(0,-2,1));
  TextView state=txt(a==null?"未配置":"已配置",12,true,accent);state.setPadding(dp(9),dp(5),dp(9),dp(5));state.setBackground(surface(soft,10,0));head.addView(state);connection.addView(head);space(connection,10);
  addText(connection,a==null?"尚未配置云盘":a.name,22,true,fg);space(connection,7);
  status=txt(a==null?"第一步：选择云盘服务，按官方授权方式接入，不用输入账户名称。":"当前账户已保存。点击测试连接核实服务状态。",13,false,sub);connection.addView(status);space(connection,15);
  pair(connection,action("新增云盘",R.drawable.ui_link,true,this::configure),action("切换 / 管理",R.drawable.ui_settings,false,this::showAccounts));space(connection,9);connection.addView(action("测试当前连接",R.drawable.ui_refresh,false,this::test));
  space(column,22);

  section("文件操作",null);
  TextView main=action("浏览云盘文件",R.drawable.ui_folder,true,this::pick);main.setTextSize(17);main.setMinHeight(dp(60));column.addView(main,new LinearLayout.LayoutParams(-1,-2));space(column,10);
  pair(column,action("上传文件",R.drawable.ui_upload,false,this::chooseUpload),action("下载所选",R.drawable.ui_download,false,this::download));space(column,24);

  section("文件管理","读写权限与云端操作");
  LinearLayout manage=card(column);manage.setPadding(dp(12),dp(5),dp(12),dp(5));
  item(manage,R.drawable.ui_shield,"读写权限",write?"已允许当前账号写入":"默认只读，保护云端文件",write?"已开启":"只读",false,this::toggleWrite);divider(manage);
  item(manage,R.drawable.ui_plusfolder,"新建文件夹","选择要创建的云盘目录",null,false,this::mkdir);divider(manage);
  item(manage,R.drawable.ui_clock,"跨云复制 / 增量备份","选择源和目标，查看计划及取消",null,false,this::backupMenu);divider(manage);
  item(manage,R.drawable.ui_clock,"待提交 / 失败编辑","查看并恢复本机暂存内容",null,false,this::pending);
  String last=settings.getString("last_write_result","");if(!last.isEmpty()){space(manage,6);addText(manage,last,12,false,sub);space(manage,8);}
  space(column,24);

  section("设置与帮助",null);
  LinearLayout prefs=card(column);prefs.setPadding(dp(12),dp(5),dp(12),dp(5));
  item(prefs,R.drawable.ui_sun,"界面主题","跟随系统或手动切换",mode,false,this::theme);divider(prefs);
  item(prefs,R.drawable.ui_refresh,"检查更新","版本与可信更新源","v"+VERSION,false,this::update);divider(prefs);
  item(prefs,R.drawable.ui_help,"使用手册与关于","功能说明与版本信息",null,false,this::help);divider(prefs);
  item(prefs,R.drawable.ui_help,"软件许可与声明","项目非商业许可及第三方版权",null,false,this::thirdPartyNotices);divider(prefs);
  item(prefs,R.drawable.ui_link,"国内网盘与 OpenList","官方独立服务及已授权 HTTPS 网关",null,false,this::openListGuide);divider(prefs);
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
  LinearLayout list=vertical();list.setPadding(dp(14),0,dp(14),0);AlertDialog d=dialog().setTitle("选择云盘服务").setMessage("选择服务后按官方方式授权。名称自动生成；不使用 Cookie 或他人的应用密钥。").setView(form(list)).setNegativeButton("取消",null).create();
  for(ProviderPreset.Item x:ProviderPreset.ALL){item(list,x.usable?R.drawable.ui_folder:R.drawable.ui_link,x.title,x.detail,x.usable?"可连接":"待开通",false,()->{d.dismiss();if(x.usable)configurePreset(x.key,null);else providerUnavailable(x);});divider(list);}d.show();
 }
 void openOfficial(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException e){msg("浏览器不可用","请在系统浏览器打开官方文档。");}}
 void providerUnavailable(ProviderPreset.Item p){dialog().setTitle(p.title+" · 暂未直连").setMessage(p.detail+"。Android 需本应用的正规 OAuth 应用资格及已实现的数据接口；桌面授权不能直接复用。现在可使用你已授权的 HTTPS OpenList 网关。不会发起无效登录或读取 Cookie。").setNegativeButton("返回",null).setNeutralButton("官方说明",(d,w)->openOfficial(p.help)).setPositiveButton("连接 OpenList",(d,w)->configurePreset(ProviderPreset.OPENLIST,null)).show();}
 void openListGuide(){dialog().setTitle("OpenList 聚合 · 安卓").setMessage("可在你控制的设备上按官方说明部署独立 OpenList，或使用官方 OpenList Mobile。请在管理页合法添加自己的网盘并授予 WebDAV 读取权限，再填写已获授权、证书可信的 HTTPS 网关地址。手机不能访问 Windows 的 127.0.0.1；不要将本机管理服务直接暴露公网。CloudMount 不嵌入或自动安装 OpenList，Android 不提供本地盘符。") .setNegativeButton("关闭",null).setNeutralButton("官方移动端",(d,w)->openOfficial("https://doc.oplist.org/ecosystem/official_mobile")).setPositiveButton("连接网关",(d,w)->configurePreset(ProviderPreset.OPENLIST,null)).show();}
 void showAccounts(){try{java.util.List<AccountStore.Account> accounts=store.list();if(accounts.isEmpty()){configure();return;}String[] labels=new String[accounts.size()];AccountStore.Account current=current();for(int i=0;i<accounts.size();i++){AccountStore.Account a=accounts.get(i);labels[i]=(current!=null&&a.epoch.equals(current.epoch)?"当前 · ":"")+a.name+" · "+(store.writable(a)?"读写":"只读");}dialog().setTitle("本机云账户").setItems(labels,(d,w)->{AccountStore.Account a=accounts.get(w);dialog().setTitle(a.name).setItems(new String[]{"切换至该账户","修改此账户连接","移除该账户"},(x,k)->{if(k==0){try{store.select(a.epoch);chosen=null;CloudDocuments.changed(this);render();}catch(Exception e){msg("未完成","账户切换未确认。");}}else if(k==1)configurePreset(a.provider,a);else removeAccount(a);}).show();}).setNegativeButton("关闭",null).setPositiveButton("新增",(d,w)->configure()).show();}catch(Exception e){msg("无法读取账户","本机加密账户读取失败，未改动已有数据。");}}
 void configurePreset(String provider,AccountStore.Account old){
  ProviderPreset.Item service=ProviderPreset.find(provider);if(!service.usable){providerUnavailable(service);return;}
  LinearLayout f=vertical();f.setPadding(dp(20),0,dp(20),0);String initial=old!=null?old.url:ProviderPreset.NUTSTORE.equals(provider)?ProviderPreset.NUTSTORE_URL:"";EditText u=field(f,"https://你的已授权网关地址",initial,false);if(ProviderPreset.NUTSTORE.equals(provider)){u.setEnabled(false);}
  EditText user=field(f,ProviderPreset.NUTSTORE.equals(provider)?"坚果云账户":ProviderPreset.OPENLIST.equals(provider)?"OpenList 专用用户":"授权用户名（可空）",old==null?"":old.user,false),pass=field(f,ProviderPreset.NUTSTORE.equals(provider)?"官方第三方应用密码":"授权密码（重填）","",true);
  String help=ProviderPreset.OPENLIST.equals(provider)?"自动补全 /dav/；填写服务商已授权的 HTTPS 网关和 WebDAV 专用用户，不是各云盘登录密码。":ProviderPreset.NUTSTORE.equals(provider)?"地址自动填入；在坚果云安全选项生成应用密码，不要使用普通登录密码。":"仅连接服务商正式提供且证书可信的 HTTPS WebDAV。";
  AlertDialog d=dialog().setTitle(service.title).setView(form(f)).setMessage(help+"\n账户名称自动生成。连接检测成功才保存；凭据只在本机 Android Keystore 加密。"+(old==null?"":"修改连接会撤销旧文档标识和旧写授权，未提交编辑仍可导出。")).setNegativeButton("取消",null).setNeutralButton("官方帮助",null).setPositiveButton("连接并保存",null).create();
  d.setOnShowListener(v->{d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(w->openOfficial(service.help));d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{
   final String url;try{url=ProviderPreset.endpoint(provider,u.getText().toString()).toASCIIString();}catch(IllegalArgumentException e){msg("地址无效",e.getMessage());return;}
   final String username=user.getText().toString(),password=pass.getText().toString();if((ProviderPreset.OPENLIST.equals(provider)||ProviderPreset.NUTSTORE.equals(provider))&&(username.isEmpty()||password.isEmpty())){msg("授权信息不完整","请输入已授权的用户名和应用/网关密码。");return;}
   d.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);d.setTitle("正在核对连接…");java.util.concurrent.atomic.AtomicBoolean cancelled=new java.util.concurrent.atomic.AtomicBoolean(false);d.setOnDismissListener(x->cancelled.set(true));
   worker.execute(()->{try{java.util.List<String> names=new java.util.ArrayList<>();for(AccountStore.Account a:store.list())names.add(a.name);String name=old==null?ProviderPreset.autoName(provider,names):old.name;AccountStore.Account a=new AccountStore.Account(name,url,username,password,DavPaths.epoch(),provider);DavClient client=new DavClient(a);int count=client.list(client.base).size();runOnUiThread(()->{if(cancelled.get()||!d.isShowing())return;try{if(old==null)store.save(a);else store.replace(old.epoch,a);pass.setText("");chosen=null;CloudDocuments.changed(this);d.dismiss();render();setStatus("连接成功 · 读取 "+count+" 个项目。默认只读。点击浏览云盘文件即可使用。");}catch(Exception e){d.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);d.setTitle(service.title);msg("保存失败","本机加密存储未确认，已有账户未删除。");}});}catch(Exception ex){runOnUiThread(()->{if(cancelled.get()||!d.isShowing())return;d.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);d.setTitle(service.title);msg("连接未确认","请检查 HTTPS 证书、地址、网关授权和网络。未保存此次账号。");});}});
  });});d.show();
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
 void remove(){AccountStore.Account a=current();if(a==null){msg("未配置","没有已保存的云盘。");return;}removeAccount(a);}
 void removeAccount(AccountStore.Account a){dialog().setTitle("移除本机账号？").setMessage(a.name+"\n只清除该账号凭据和文档授权标识，不删除云端任何文件；其他账号及未提交编辑保留。").setNegativeButton("取消",null).setPositiveButton("移除",(d,w)->{try{store.remove(a.epoch);chosen=null;CloudDocuments.changed(this);render();}catch(Exception e){msg("未完成","本机账号清除未确认。");}}).show();}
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
 void help(){msg("关于 CloudMount v"+VERSION,"Android 8.0+；点击新增云盘选择 OpenList / 坚果云 / 通用 HTTPS WebDAV，名称自动生成，多账号各自显示为 SAF 文件来源。官方专用 OAuth 仍待本应用开通。可选择文件交给其他应用，或下载到系统选定的位置。默认只读；开启读写后支持条件上传、编辑、重命名和删除文件，以及创建文件夹。编辑暂存本机，关闭后尝试提交；失败保留在待提交/失败编辑，可导出。强 ETag 不可用则拒绝覆盖。不支持递归删除目录。凭据由 Android Keystore 加密，移除账号不删除云文件。\n\nv2.0.0：多账号、自动命名、OpenList HTTPS 预设、独立写授权、系统目录选择；v1.2.3：公共源码首版，非商业许可证；v1.2.2：补充第三方版权和许可声明。v1.2.1：统一深色主题、系统栏和输入框。v1.2.0：重做手机界面、分组操作、新图标与浅色／深色主题。v1.1.0：新增明确授权的读写操作、冲突保护及失败恢复。大文件预览取决于对方应用是否支持流式读取；本程序不提供系统级挂载。");}
 void download(){if(chosen==null){msg("没有选中文件","请先从系统文件选择器选择一个文件。");return;}Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType(chosenMime==null?"application/octet-stream":chosenMime).addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,chosenName==null?"CloudMount-download":chosenName);startActivityForResult(i,22);}
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;
  if(request==43){try{Uri tree=data.getData();new SafTreeSource(getContentResolver(),tree);if((data.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION)==0)throw new IOException("目录不提供可持久授权");backupLocal=true;backupLocalUri=tree;backupSource=tree.toString();backupFolder=true;pickBackupTarget();}catch(Exception e){msg("目录无效","请选择提供持久读取授权的系统本地目录。");}return;}else if(request==41){try{backupLocal=false;backupLocalUri=null;String id=DocumentsContract.getTreeDocumentId(data.getData());if(!CloudDocuments.AUTHORITY.equals(data.getData().getAuthority())||store.byDocument(id)==null)throw new Exception();backupSource=id;backupFolder=true;pickBackupTarget();}catch(Exception e){msg("选择无效","请选 CloudMount 已授权目录");}return;}else if(request==42){try{String id=DocumentsContract.getTreeDocumentId(data.getData());if(!CloudDocuments.AUTHORITY.equals(data.getData().getAuthority())||store.byDocument(id)==null)throw new Exception();backupTarget=id;confirmBackup();}catch(Exception e){msg("选择无效","请选 CloudMount 已授权目标目录");}return;}else if(request==21){
   Uri u=data.getData();if(!CloudDocuments.AUTHORITY.equals(u.getAuthority())){msg("请选择 CloudMount 文件","请从 CloudMount 文档来源选择文件。");return;}
   try{AccountStore.Account a=store.byDocument(DocumentsContract.getDocumentId(u));if(a==null)throw new Exception();store.select(a.epoch);}catch(Exception ex){msg("文档授权失效","请选择仍已配置的 CloudMount 文件。");return;}chosen=u;chosenMime=getContentResolver().getType(u);chosenName="CloudMount-download";
   try(android.database.Cursor c=getContentResolver().query(u,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())chosenName=c.getString(0);}catch(Exception ignored){}
   render();dialog().setTitle(chosenName).setItems(new String[]{"交给其他应用打开","下载到指定位置","编辑云端文件","重命名文件","删除文件"},(d,w)->{if(w==1)download();else if(w==2)editChosen();else if(w==3)renameChosen();else if(w==4)deleteChosen();else{try{startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(chosen,chosenMime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}catch(Exception e){msg("无法打开","没有支持此文件类型的应用，可先下载。");}}}).show();
  }else if(request==24){
   Uri local=data.getData();String name="upload-file";
   try(android.database.Cursor c=getContentResolver().query(local,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())name=c.getString(0);}catch(Exception ignored){}
   AccountStore.Account a=requireWrite();if(a==null)return;pendingUpload=local;pendingUploadName=name;pendingUploadEpoch=a.epoch;chooseCloudFolder(a,26);
  }else if(request==26&&pendingUpload!=null){try{AccountStore.Account a=store.byEpoch(pendingUploadEpoch);String id=DocumentsContract.getTreeDocumentId(data.getData());if(a==null||!CloudDocuments.AUTHORITY.equals(data.getData().getAuthority())||!store.writable(a)||DavPaths.decode(a.epoch,DavPaths.endpoint(a.url),id)==null)throw new Exception();confirmUpload(pendingUpload,pendingUploadName,a,id);}catch(Exception e){msg("目录无效","请选择同一已授权 CloudMount 云盘目录。");}finally{pendingUpload=null;pendingUploadName=null;pendingUploadEpoch=null;}
  }else if(request==28){try{AccountStore.Account a=current();String id=DocumentsContract.getTreeDocumentId(data.getData());if(a==null||!CloudDocuments.AUTHORITY.equals(data.getData().getAuthority())||!store.writable(a)||DavPaths.decode(a.epoch,DavPaths.endpoint(a.url),id)==null)throw new Exception();mkdirAt(a,id);}catch(Exception e){msg("目录无效","请选择当前已授权 CloudMount 云盘目录。");}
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
 void chooseCloudFolder(AccountStore.Account a,int request){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).putExtra(DocumentsContract.EXTRA_INITIAL_URI,DocumentsContract.buildDocumentUri(CloudDocuments.AUTHORITY,DavPaths.id(a.epoch,DavPaths.endpoint(a.url))));try{startActivityForResult(i,request);}catch(Exception e){msg("目录选择不可用","请使用系统文件选择器支持云端目录选择的设备。");}}
 void confirmUpload(Uri local,String name,AccountStore.Account a,String parentId){
  if(!store.writable(a))return;
  LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(20),0,dp(20),0);EditText n=field(l,"上传文件名",name,false);
  dialog().setTitle("上传到所选云盘目录").setMessage("仅新增文件，重名时拒绝覆盖。").setView(form(l)).setNegativeButton("取消",null).setPositiveButton("上传",(d,w)->{
   String targetName=n.getText().toString();setStatus("正在暂存并上传文件…");
   worker.execute(()->{
    File tmp=null;String r;
    try{

     WebDavWrites client=new WebDavWrites(DavClient.HTTP,DavPaths.endpoint(a.url),a.user,a.pass);
     java.net.URI target=WebDavWrites.child(client.base,DavPaths.decode(a.epoch,client.base,parentId),targetName,false);
     tmp=File.createTempFile("upload-",".tmp",getCacheDir());try(InputStream in=getContentResolver().openInputStream(local);OutputStream out=new FileOutputStream(tmp)){if(in==null)throw new IOException("无法读取本机文件");WebDavWrites.copyBounded(in,out);}
     if(!store.writable(a))throw new IOException("读写授权已经关闭");client.put(target,tmp,null);CloudDocuments.changed(this);r="上传成功。";
    }catch(Exception err){r="上传未确认："+(err instanceof IOException?err.getMessage():"请检查云盘连接");}finally{if(tmp!=null)tmp.delete();}
    String finalR=r;runOnUiThread(()->setStatus(finalR));
   });
  }).show();
 }
 void mkdir(){AccountStore.Account a=requireWrite();if(a!=null)chooseCloudFolder(a,28);}
 void mkdirAt(AccountStore.Account a,String parentId){
  if(!store.writable(a))return;LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(20),0,dp(20),0);EditText n=field(l,"新文件夹名称","",false);
  dialog().setTitle("新建云端文件夹").setView(form(l)).setNegativeButton("取消",null).setPositiveButton("创建",(d,w)->{String name=n.getText().toString();worker.execute(()->{String r;try{WebDavWrites client=new WebDavWrites(DavClient.HTTP,DavPaths.endpoint(a.url),a.user,a.pass);if(!store.writable(a))throw new IOException("读写授权已关闭");client.mkdir(WebDavWrites.child(client.base,DavPaths.decode(a.epoch,client.base,parentId),name,true));CloudDocuments.changed(this);r="文件夹已创建。";}catch(Exception e){r="未创建："+e.getMessage();}String v=r;runOnUiThread(()->setStatus(v));});}).show();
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

 final android.os.Handler backupHandler=new android.os.Handler(android.os.Looper.getMainLooper());
 static final java.util.concurrent.atomic.AtomicBoolean BACKUP_ACTIVE=new java.util.concurrent.atomic.AtomicBoolean();
 static final java.util.concurrent.atomic.AtomicBoolean backupCancel=new java.util.concurrent.atomic.AtomicBoolean();
 boolean backupRunning=false,backupFolder=false,backupVisible=false,backupLocal=false;String backupSource,backupTarget;Uri backupLocalUri;
 final Runnable backupTick=new Runnable(){public void run(){if(backupVisible&&!backupRunning&&settings!=null&&settings.getBoolean("backup_enabled",false)&&System.currentTimeMillis()>=settings.getLong("backup_next",Long.MAX_VALUE)&&!settings.getString("backup_state","").equals("运行中")&&!settings.getString("backup_state","").equals("失败或中断"))runSavedBackup();backupHandler.postDelayed(this,30000);}};
 @Override protected void onResume(){super.onResume();backupVisible=true;}
 @Override protected void onPause(){backupVisible=false;super.onPause();}
 @Override protected void onDestroy(){backupVisible=false;backupHandler.removeCallbacks(backupTick);super.onDestroy();}
 void backupMenu(){
  if(BACKUP_ACTIVE.get()){dialog().setTitle("备份执行中").setMessage(settings.getString("backup_record","正在执行")).setPositiveButton("取消任务",(d,w)->backupCancel.set(true)).setNegativeButton("继续",null).show();return;}
  dialog().setTitle("跨云复制 / 增量备份").setItems(new String[]{"复制当前选中文件","选择云目录增量备份","手动重试上次计划","暂停定时计划","限流设置","查看计划与最近记录","选择手机本地目录备份","移除保存计划及目录授权"},(d,w)->{if(w==0){if(chosen==null){msg("请选择文件","先浏览云盘文件");return;}backupLocal=false;backupLocalUri=null;backupSource=DocumentsContract.getDocumentId(chosen);backupFolder=false;pickBackupTarget();}else if(w==1){AccountStore.Account a=current();if(a==null){msg("未配置","请先添加云盘");return;}chooseCloudFolder(a,41);}else if(w==2){if(settings.getString("backup_source","").isEmpty()){msg("无计划","先选择源和目标");return;}dialog().setTitle("确认重新执行").setMessage("相同内容跳过，不覆盖或删除，检查部分目标后重试。").setPositiveButton("执行",(x,k)->runSavedBackup()).setNegativeButton("取消",null).show();}else if(w==3){settings.edit().putBoolean("backup_enabled",false).commit();setStatus("定时计划已暂停。");}else if(w==4)limitsBackup();else if(w==5)msg("计划与最近记录",(settings.getBoolean("backup_enabled",false)?"已启用（仅应用前台）":"关闭")+"\n"+settings.getString("backup_record","暂无任务记录"));else if(w==6){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).putExtra(Intent.EXTRA_LOCAL_ONLY,true).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION),43);}else dialog().setTitle("移除备份计划？").setMessage("只取消保存计划及其本地目录读取授权；不会删除任何文件。 ").setNegativeButton("取消",null).setPositiveButton("移除",(x,y)->forgetBackup()).show();}).setNegativeButton("关闭",null).show();
 }
 void limitsBackup(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);EditText speed=field(l,"上传/下载 KiB/s（128–8192）",""+settings.getInt("backup_kib",1024),false),tps=field(l,"请求/秒（1–3）",""+settings.getInt("backup_tps",1),false);dialog().setTitle("单任务顺序传输限流").setView(form(l)).setPositiveButton("保存",(d,w)->{try{int a=Integer.parseInt(speed.getText().toString()),b=Integer.parseInt(tps.getText().toString());if(a<128||a>8192||b<1||b>3)throw new Exception();settings.edit().putInt("backup_kib",a).putInt("backup_tps",b).commit();}catch(Exception e){msg("无效","请输入范围内数字");}}).setNegativeButton("取消",null).show();}
 void pickBackupTarget(){try{java.util.List<AccountStore.Account> as=store.list();String[] n=new String[as.size()];for(int i=0;i<n.length;i++)n[i]=as.get(i).name;dialog().setTitle("选择目标已授权云盘").setItems(n,(d,w)->{if(!store.writable(as.get(w))){msg("目标只读","先在该账号开启写入授权");return;}chooseCloudFolder(as.get(w),42);}).show();}catch(Exception e){msg("无法读取账户","请检查本机授权");}}
 void releaseBackupUri(String uri){try{getContentResolver().releasePersistableUriPermission(Uri.parse(uri),Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}}
 void forgetBackup(){if(BACKUP_ACTIVE.get()){msg("任务运行中","先取消或等待当前任务完成。");return;}String old=settings.getBoolean("backup_local",false)?settings.getString("backup_source",""):"";if(settings.edit().remove("backup_source").remove("backup_target").remove("backup_local").putBoolean("backup_enabled",false).putString("backup_record","已移除计划").putString("backup_state","").commit()){if(!old.isEmpty())releaseBackupUri(old);setStatus("计划已移除，文件不变。");}}
 void confirmBackup(){try{
  final boolean local=backupLocal,folder=backupFolder;final String src=backupSource,dst=backupTarget;final Uri localUri=backupLocalUri;
  AccountStore.Account a=local?null:store.byDocument(src),b=store.byDocument(dst);java.net.URI t=DavPaths.decode(b.epoch,DavPaths.endpoint(b.url),dst),s=local?null:DavPaths.decode(a.epoch,DavPaths.endpoint(a.url),src);
  if(t==null||!store.writable(b)||!t.getPath().endsWith("/")||(!local&&(s==null||(folder&&s.getHost().equalsIgnoreCase(t.getHost())&&DavPaths.port(s)==DavPaths.port(t)&&(s.getRawPath().startsWith(t.getRawPath())||t.getRawPath().startsWith(s.getRawPath()))))))throw new Exception();
  String label=local?"手机目录（"+DocumentsContract.getTreeDocumentId(localUri)+"）":a.name+" / "+s.getPath();String[] choices=folder?new String[]{"仅立即执行","每6小时（应用前台）","每24小时（应用前台）"}:new String[]{"仅立即复制"};
  dialog().setTitle("执行频率（默认仅立即）").setItems(choices,(d,k)->{dialog().setTitle("确认备份目标："+b.name).setMessage("源："+label+"\n目标："+t.getPath()+"\n仅新增；相同跳过，不同内容保留哈希版本。不会删除源/目标。单文件512MiB；应用关闭或后台不保证执行。确认后保存目录读取授权，可从备份菜单移除。").setNegativeButton("取消",null).setPositiveButton("确认执行",(x,y)->{
   if(BACKUP_ACTIVE.get()){msg("任务运行中","先取消或等待当前任务完成，再保存计划。");return;}String old=settings.getBoolean("backup_local",false)?settings.getString("backup_source",""):"";try{if(local){getContentResolver().takePersistableUriPermission(localUri,Intent.FLAG_GRANT_READ_URI_PERMISSION);if(!new SafTreeSource(getContentResolver(),localUri).allowed())throw new IOException();}}catch(Exception e){msg("读取授权未保存","请重新选择系统目录。");return;}
   long interval=k==1?21600000L:k==2?86400000L:0;if(!settings.edit().putString("backup_source",src).putString("backup_target",dst).putBoolean("backup_folder",folder).putBoolean("backup_local",local).putBoolean("backup_enabled",interval>0).putLong("backup_interval",interval).putLong("backup_next",System.currentTimeMillis()+interval).commit()){if(local&&!src.equals(old))releaseBackupUri(src);msg("未保存","计划记录未确认");return;}if(!old.isEmpty()&&(!local||!old.equals(src)))releaseBackupUri(old);runSavedBackup();}).show();}).setNegativeButton("取消",null).show();
 }catch(Exception e){msg("源/目标无效","必须选择已授权源及云盘目录，目标启用写入。");}}
 void runSavedBackup(){if(!BACKUP_ACTIVE.compareAndSet(false,true))return;String src=settings.getString("backup_source",""),dst=settings.getString("backup_target","");boolean folder=settings.getBoolean("backup_folder",false),local=settings.getBoolean("backup_local",false);if(!settings.edit().putString("backup_state","运行中").putString("backup_record","运行中；如被系统终止需手动核对重试").putLong("backup_next",System.currentTimeMillis()+settings.getLong("backup_interval",86400000L)).commit()){BACKUP_ACTIVE.set(false);msg("未运行","无法保存任务记录");return;}
 backupRunning=true;backupCancel.set(false);setStatus("正在执行备份，可在备份入口取消");
 worker.execute(()->{String result="失败或中断：请检查授权、网络、冲突及已生成文件后重试。";boolean ok=false;int[] count={0};try{
 AccountStore.Account a=local?null:store.byDocument(src),b=store.byDocument(dst);if((!local&&a==null)||b==null||!store.writable(b))throw new IOException("授权失效");java.net.URI su=local?null:DavPaths.decode(a.epoch,DavPaths.endpoint(a.url),src),tu=DavPaths.decode(b.epoch,DavPaths.endpoint(b.url),dst);if((!local&&su==null)||tu==null)throw new IOException("路径失效");
 BackupTransfer job=new BackupTransfer(DavClient.HTTP,getCacheDir(),backupCancel,settings.getInt("backup_kib",1024),settings.getInt("backup_tps",1));DavClient from=local?null:new DavClient(a,job.http),to=new DavClient(b,job.http);WebDavWrites wr=new WebDavWrites(job.http,to.base,b.user,b.pass);
 if(local){SafTreeSource source=new SafTreeSource(getContentResolver(),Uri.parse(src));LocalTreeBackup.Destination target=new LocalTreeBackup.Destination(){public boolean allowed(){return store.writable(b);}public java.net.URI folder(java.net.URI parent,String name)throws IOException{java.net.URI child=WebDavWrites.child(wr.base,parent,name,true);boolean exists=false;for(DavClient.Entry e:to.list(parent))if(e.uri.getPath().replaceAll("/$","").equals(child.getPath().replaceAll("/$",""))){if(!e.dir)throw new IOException("目录冲突");exists=true;}if(!exists){if(!source.allowed()||!allowed())throw new IOException("权限撤销");wr.mkdir(child);}return child;}public void file(java.net.URI parent,String name,InputStream in,java.util.function.BooleanSupplier permit)throws IOException{job.transfer(in,wr,parent,name,true,permit);}};new LocalTreeBackup(source,target,job.limit,count).walk(source.root,tu,0);}else if(folder)backupWalk(job,from,to,wr,su,tu,b,count,0);else{String name=su.getPath().substring(su.getPath().lastIndexOf('/')+1);try(okhttp3.Response r=from.open(su)){job.transfer(r.body().byteStream(),wr,tu,name,false,()->store.writable(b));count[0]++;}}
 result="完成："+count[0]+" 项已核对（含相同跳过），未删除或覆盖。";ok=true;CloudDocuments.changed(this);
 }catch(Exception e){result="失败或中断："+count[0]+" 项此前已核对；请检查网络/权限及目标后手动重试。";}final String r=result;final boolean success=ok;settings.edit().putString("backup_state",success?"完成":"失败或中断").putString("backup_record",r).commit();BACKUP_ACTIVE.set(false);runOnUiThread(()->{backupRunning=false;setStatus(r);});});}
 void backupWalk(BackupTransfer job,DavClient from,DavClient to,WebDavWrites wr,java.net.URI s,java.net.URI t,AccountStore.Account b,int[] count,int depth)throws Exception{
 if(depth>32||count[0]>10000)throw new IOException("目录过大");job.limit.check();if(!store.writable(b))throw new IOException("授权关闭");
 java.util.Map<String,DavClient.Entry> existing=new java.util.HashMap<>();for(DavClient.Entry x:to.list(t))existing.put(x.uri.getPath().replaceAll("/$",""),x);
 for(DavClient.Entry x:from.list(s)){job.limit.check();if(count[0]>=10000)throw new IOException("项目过多");String p=x.uri.getPath().replaceAll("/$",""),name=p.substring(p.lastIndexOf('/')+1);if(x.dir){java.net.URI sub=WebDavWrites.child(wr.base,t,name,true);DavClient.Entry ex=existing.get(sub.getPath().replaceAll("/$",""));if(ex==null){if(!store.writable(b))throw new IOException("授权关闭");wr.mkdir(sub);}else if(!ex.dir)throw new IOException("目录冲突");count[0]++;backupWalk(job,from,to,wr,x.uri,sub,b,count,depth+1);}else{try(okhttp3.Response r=from.open(x.uri)){job.transfer(r.body().byteStream(),wr,t,name,true,()->store.writable(b));count[0]++;}}}
 }
 PendingWrites.Edit exportEdit;
 void pending(){
  PendingWrites manager=new PendingWrites(this);java.util.List<PendingWrites.Edit> edits=manager.list();if(edits.isEmpty()){msg("待提交编辑","没有本机暂存编辑。\n"+settings.getString("last_write_result",""));return;}
  String[] labels=new String[edits.size()];for(int i=0;i<edits.size();i++){PendingWrites.Edit e=edits.get(i);labels[i]=e.key.substring(0,8)+" · "+e.state+" · "+e.data.length()+" B "+e.message;}
  dialog().setTitle("暂存编辑（未确认提交请保留）").setItems(labels,(d,k)->{
   PendingWrites.Edit e=edits.get(k);dialog().setTitle("编辑暂存").setMessage("状态："+e.state+"\n"+e.message+"\n导出只复制本机文件，不改云端。如云端版本已变化，请人工合并。").setItems(new String[]{"导出暂存副本","重试失败提交（仅原版本）"},(x,w)->{
    if(w==0){exportEdit=e;startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"CloudMount-recovered-"+e.key.substring(0,8)),25);}
    else{if(!"failed".equals(e.state)){msg("暂不能重试","仅失败状态且原账号已授权读写的文件可重试；其他状态建议导出。");return;}worker.execute(()->{String r;try{manager.commit(e);r="云端已确认提交。";}catch(Exception err){r="仍未提交，暂存保留："+err.getMessage();}String v=r;runOnUiThread(()->setStatus(v));});}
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
