package cn.daynote;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Build;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import static cn.daynote.Shell.*;

/** Single-activity tour. Only the page number is restored, never an unsubmitted secret. */
final class Welcome implements SharedPreferences.OnSharedPreferenceChangeListener {
 final Main a;
 final boolean replay;
 int step;
 TextView action;
 boolean tileShown;
 Welcome(Main activity,boolean again){a=activity;replay=again;}
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("welcome",0);}
 static void tile(Context c,boolean photo,boolean added){
  String id=photo?"camera":"screen";
  if(prefs(c).getBoolean(id,false)!=added)prefs(c).edit().putBoolean(id,added).apply();
 }
 static boolean installed(Context c,boolean photo){return prefs(c).getBoolean(photo?"camera":"screen",false);}
 static boolean first(Context c){
  if(prefs(c).getBoolean("done",false))return false;
  if(prefs(c).contains("step"))return true;
  if(!Vault.ready(c)&&Event.db(c).getAll().isEmpty()&&Look.prefs(c).getAll().isEmpty())return true;
  prefs(c).edit().putBoolean("done",true).apply();
  return false;
 }
 static void protect(EditText key){
  key.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
  key.setSaveEnabled(false);key.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
  key.setImeOptions(EditorInfo.IME_ACTION_DONE|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_FLAG_NO_EXTRACT_UI);
 }
 static TextView helpLink(Main a){
  TextView t=a.button("如何获取 API Key？",0,a::showKeyHelp);
  t.setTextSize(14);t.setCompoundDrawables(null,null,a.glyph(R.drawable.i_right,a.green,16),null);
  a.pad(t,2,6);t.setMinHeight(a.dp(45));return t;
 }
 void back(){
  if(step>0)show(step-1);else finish();
 }
 void finish(){
  if(a.welcome!=this)return;
  hideKeyboard();prefs(a).edit().putBoolean("done",true).remove("step").apply();
  a.welcome=null;
  if(replay)a.settings();else a.home();
 }
 void hideKeyboard(){
  if(a.stage!=null)a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(a.stage.getWindowToken(),0);
 }
 public void onSharedPreferenceChanged(SharedPreferences sp,String key){
  if(!"camera".equals(key)&&!"screen".equals(key))return;
  int current=step;
  a.stage.post(()->{
   if(a.welcome!=this||a.isDestroyed()||current!=step)return;
   if(step==3||(step==1||step==2)&&tileShown!=installed(a,step==2))show(step);
  });
 }
 void show(int index){
  if(a.welcome!=this)return;
  if(index>=4){finish();return;}
  hideKeyboard();
  step=index;a.mode="welcome";
  if(!replay)prefs(a).edit().putInt("step",step).apply();
  LinearLayout root=a.page(true,WelcomeArt.sky(a.dark,index));a.pad(root,0,0);
  root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   public void onViewAttachedToWindow(View v){prefs(a).registerOnSharedPreferenceChangeListener(Welcome.this);}
   public void onViewDetachedFromWindow(View v){prefs(a).unregisterOnSharedPreferenceChangeListener(Welcome.this);}
  });
  int visible=a.getResources().getConfiguration().screenHeightDp;
  int height=Math.max(222,Math.min(index==0?365:416,Math.round(visible*(index==0?.41f:.48f))));
  FrameLayout top=new FrameLayout(a);root.addView(top,MATCH,a.dp(height));top.setBackgroundColor(WelcomeArt.sky(a.dark,index));
  WelcomeArt art=new WelcomeArt(a,index);top.addView(art,MATCH,MATCH);a.appear(art,0,0);
  FrameLayout nav=new FrameLayout(a);top.addView(nav,new FrameLayout.LayoutParams(MATCH,a.dp(62)));
  if(index!=0||replay){
   ImageView prev=a.tool(R.drawable.i_back,"返回",0,this::back);
   FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(a.dp(48),a.dp(48),Gravity.START|Gravity.CENTER_VERTICAL);
   pos.leftMargin=a.dp(9);nav.addView(prev,pos);
  }
  LinearLayout steps=a.box(true);steps.setContentDescription("第 "+(step+1)+" 步，共 4 步");
  for(int n=0;n<4;n++){
   if(n>0)a.gap(steps,5);
   View bar=new View(a);a.bg(bar,n==index?a.green:n<index?(a.dark?0x977ADCC1:0x99006E60):(a.dark?0x40D2EAE2:0x3015594F),4);
   steps.addView(bar,a.dp(n==index?26:7),a.dp(6));
  }
  nav.addView(steps,new FrameLayout.LayoutParams(WRAP,WRAP,Gravity.CENTER));
  if(index<3){
   TextView skip=a.button("跳过",0,()->show(index+1));skip.setTextColor(a.ink);
   skip.setContentDescription("跳过这一步");
   FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(WRAP,WRAP,Gravity.END|Gravity.CENTER_VERTICAL);
   pos.rightMargin=a.dp(10);nav.addView(skip,pos);
  }
  LinearLayout body=a.box(false);body.setGravity(Gravity.CENTER_HORIZONTAL);
  LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(MATCH,WRAP);layout.topMargin=-a.dp(26);root.addView(body,layout);
  GradientDrawable g=a.shape(a.paper,0);float r=a.dp(29);g.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});body.setBackground(g);
  int side=Math.max(a.widthDp()<355?18:24,(a.widthDp()-480)/2);a.p(body,side,24,side,14);
  String[] headings={"把图片变成日程","截图记日程","拍照记日程","欢迎使用拾日"};
  TextView title=a.label(headings[index],a.widthDp()<360?24:27,a.ink);title.setGravity(Gravity.CENTER);if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
  body.addView(title);a.gap(body,11);
  if(index==0)connect(body);
  else if(index==3)summary(body);
  else shortcut(body,index==2);
  a.appear(body,40,11);a.appear(a.rail,90,8);
 }
 TextView line(LinearLayout body,String text){
  TextView v=a.label(text,15,a.muted);v.setGravity(Gravity.CENTER);v.setLineSpacing(a.dp(4),1);
  body.addView(v);return v;
 }
 void primary(String label,Runnable click){
  action=a.primary(label,click);a.dock(action);
  int side=Math.max(20,(a.widthDp()-480)/2);a.p(a.rail,side,8,side,18);
 }
 void connect(LinearLayout body){
  boolean saved=Vault.ready(a);
  String service=Vault.name(a);
  line(body,"用 "+service+" 提取图片中的时间和地点，\n核对后，保存到拾日。");
  a.gap(body,19);
  LinearLayout card=a.box(false);body.addView(card,MATCH,WRAP);
  a.raised(card,19,1);a.p(card,15,13,15,4);
  LinearLayout row=a.box(true);card.addView(row);
  TextView label=a.strong(service+" API Key",15,a.ink);a.iconText(label,R.drawable.i_lock,a.green,17);a.flex(row,label);
  if(saved)row.addView(a.tag("已保存",a.green,a.mint));
  EditText field=null;
  if(!saved){
   a.gap(card,10);field=a.field(card,"在这里粘贴你的密钥","");protect(field);
  }
  if(Vault.active(a)==Provider.DEEP)card.addView(helpLink(a));
  card.addView(a.button("选择其他识别服务",a.mint,()->Services.choose(a,()->show(0))));
  a.gap(card,9);
  a.gap(body,12);
  TextView hint=line(body,"密钥加密保存在本机。识别会将图片或选区发给 "+service+"，按你的账户计费。");hint.setTextSize(12);
  if(saved){primary("继续",()->show(1));return;}
  EditText input=field;
  primary("保存并继续",()->{
   String k=input.getText().toString().trim();
   if(!k.matches("[!-~]{10,}")){input.setError(k.isEmpty()?"可点右上角跳过，稍后在设置里填写":"请粘贴完整的 API Key");input.requestFocus();return;}
   try{Vault.set(a,k);}catch(Exception ex){a.toast("密钥未保存，请稍后重试");return;}
   input.getText().clear();show(1);
  });
  input.setOnEditorActionListener((v,id,e)->{if(id!=EditorInfo.IME_ACTION_DONE)return false;action.performClick();return true;});
 }
 void shortcut(LinearLayout body,boolean photo){
  String name=photo?"拍照记日程":"截图记日程";
  line(body,photo?"下拉控制中心，点「拍照记日程」。\n拍下海报或课表，确认后再识别。":"下拉控制中心，点「截图记日程」。\n按提示授权，截取刚才的页面。");
  a.gap(body,20);
  LinearLayout row=a.box(true);a.raised(row,20,1);a.pad(row,14,14);body.addView(row,MATCH,WRAP);
  ImageView icon=a.icon(photo?R.drawable.camera_tile:R.drawable.scan,a.white,47,null);a.bg(icon,a.green,24);
  a.pad(icon,photo?11:7,photo?11:7);row.addView(icon);a.gap(row,12);
  LinearLayout info=a.box(false);a.flex(row,info);info.addView(a.strong(name,16,a.ink));
  a.gap(info,3);TextView note=a.label("控制中心快捷按钮",12,a.muted);info.addView(note);
  TextView status=a.tag("已添加",a.green,a.mint);row.addView(status);
  a.gap(body,13);
  TextView more=a.button("如何手动添加？",0,()->{});body.addView(more,WRAP,WRAP);
  TextView help=line(body,"下拉展开控制中心，点「编辑」或铅笔图标，找到「"+name+"」，点 ＋ 或拖到上方，最后保存。");
  help.setTextSize(14);help.setGravity(Gravity.START);a.pad(help,14,12);a.bg(help,a.mint,14);help.setTextColor(a.ink);
  boolean manual=Build.VERSION.SDK_INT<33;
  help.setVisibility(manual?0:8);more.setVisibility(manual?8:0);
  Runnable expand=()->{
   more.setText("收起说明");help.setVisibility(0);a.appear(help,0,-5);
   ScrollView scroller=a.scroller;help.post(()->scroller.smoothScrollTo(0,body.getBottom()));
  };
  more.setOnClickListener(v->{
   if(help.getVisibility()==0){more.setText("如何手动添加？");help.setVisibility(8);}
   else expand.run();
  });
  int page=step;
  Runnable next=()->show(page+1);
  Runnable ready=()->{
   tileShown=true;
   status.setVisibility(0);note.setText("可在控制中心使用");more.setVisibility(8);help.setVisibility(8);
   primary("下一步",next);
  };
  status.setVisibility(8);
  tileShown=installed(a,photo);
  if(tileShown){ready.run();return;}
  if(manual){primary("下一步",next);return;}
  primary("添加到控制中心",()->{
   TextView request=action;request.setEnabled(false);request.setText("等待系统确认…");
   request.postDelayed(()->{if(request.isAttachedToWindow()&&!request.isEnabled()){request.setEnabled(true);request.setText("重新请求添加");}},12000);
   a.requestTile(photo,ok->{
    if(a.welcome!=this||step!=page||request!=action||!request.isAttachedToWindow())return;
    if(ok){ready.run();a.pop(status);}
    else{
     request.setEnabled(true);request.setText("重新请求添加");note.setText("可手动添加，或跳过这一步");
     expand.run();
    }
   });
  });
 }
 void summary(LinearLayout body){
  boolean has=Vault.ready(a);
  line(body,has?"拍张照，或留下一张截图。\n下一件值得记住的事，就从这里开始。":"先从一条日程开始吧。\n随时可以在设置里开启图片识别。");
  a.gap(body,22);
  LinearLayout recap=a.box(false);a.raised(recap,21,1);a.pad(recap,16,4);body.addView(recap,MATCH,WRAP);
  String[] names={Vault.name(a),"截图记日程","拍照记日程"};
  int[] icons={R.drawable.i_lock,R.drawable.scan,R.drawable.camera_tile};
  for(int i=0;i<3;i++){
   if(i!=0)a.rule(recap);
   boolean check=i==0?has:installed(a,i==2);
   LinearLayout item=a.box(true);recap.addView(item);item.setMinimumHeight(a.dp(48));
   item.addView(a.icon(icons[i],check?a.green:a.muted,20,null));a.gap(item,10);a.flex(item,a.strong(names[i],14,a.ink));
   TextView state=a.label(check?(i==0?"已保存":"已添加"):"稍后设置",13,check?a.green:a.muted);
   if(check)a.iconText(state,R.drawable.i_check,a.green,16);
   item.addView(state);int page=i;a.touch(item,12,()->show(page));
  }
  primary(replay?"返回设置":"开始使用",this::finish);
 }
}
