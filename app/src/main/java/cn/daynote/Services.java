package cn.daynote;

import android.app.*;
import android.graphics.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.List;

final class Services {
 static void card(Main a,LinearLayout page){
  Provider p=Vault.active(a);
  boolean ready=Vault.ready(a);
  LinearLayout card=a.card(page,17,17),row=a.box(true);card.addView(row);
  a.flex(row,a.label("图片识别",20,a.ink));
  row.addView(a.tag(ready?"使用中":"未配置",a.green,a.mint));
  a.gap(card,12);
  LinearLayout detail=a.box(true);a.bg(detail,a.tint,16);a.pad(detail,13,13);card.addView(detail);
  detail.addView(a.icon(R.drawable.i_magic,a.green,23,null));a.gap(detail,11);
  LinearLayout text=a.box(false);a.flex(detail,text);
  text.addView(a.strong(Vault.name(a),16,a.ink));a.gap(text,4);
  text.addView(a.label(Vault.model(a,p),13,a.muted));
  detail.addView(a.icon(R.drawable.i_right,a.green,18,null));
  a.touch(detail,16,()->new Services(a,p,a::settings).edit());
  a.gap(card,12);
  card.addView(a.label("密钥在本机加密保存。识别会将图片或选区和本地时间发给所选服务，费用由你的账户承担。",13,a.muted));
  a.gap(card,10);
  LinearLayout buttons=a.box(true);card.addView(buttons);
  a.flex(buttons,a.button(ready?"管理配置":"填写密钥",a.green,()->new Services(a,p,a::settings).edit()));
  a.gap(buttons,8);a.flex(buttons,a.button("切换服务",a.mint,()->choose(a,a::settings)));
  if(p==Provider.DEEP)card.addView(Welcome.helpLink(a));
 }
 static Dialog choose(Main a,Runnable done){
  LinearLayout list=a.sheetContent();Dialog chooser=a.sheet(list);
  list.addView(a.label("选择识别服务",22,a.ink));a.gap(list,7);
  list.addView(a.label("每项可单独保存配置。切换服务后，截屏自动发送会关闭。",14,a.muted));
  LinearLayout shortcuts=a.box(true);a.gap(list,10);list.addView(shortcuts);
  ScrollView scroll=(ScrollView)list.getParent();
  for(int group=0;group<3;group++){
   boolean heading=false;
   for(Provider p:Provider.all){
    boolean saved=Vault.saved(a,p);
    if(group!=(saved?0:p.custom?2:1))continue;
    if(!heading){
     a.gap(list,17);
     TextView title=a.strong(new String[]{"已保存","预设服务","自定义接口 · HTTPS"}[group],13,a.green);
     list.addView(title);a.gap(list,6);heading=true;
     if(group!=0){
      if(shortcuts.getChildCount()!=0)a.gap(shortcuts,8);
      a.flex(shortcuts,a.button(group==1?"预设服务":"自定义接口",a.mint,()->scroll.smoothScrollTo(0,title.getTop())));
     }
    }
    LinearLayout row=a.box(true);list.addView(row);a.pad(row,8,13);
    boolean active=Vault.active(a)==p;
    if(active)a.bg(row,a.mint,14);
    LinearLayout desc=a.box(false);a.flex(row,desc);
    desc.addView(a.strong(p.custom?p.wire.title:p.name,16,active?a.green:a.ink));
    if(saved){a.gap(desc,4);desc.addView(a.label(p.custom?Vault.root(a,p):Vault.model(a,p),12,a.muted));}
    if(active)row.addView(a.tag(saved?"当前":"默认",a.green,a.mint));
    row.addView(a.icon(R.drawable.i_right,a.green,17,null));
    a.touch(row,14,()->{chooser.dismiss();new Services(a,p,done).edit();});
   }
  }
  chooser.show();return chooser;
 }
 final Main a;
 final Provider p;
 final Runnable done;
 final boolean saved;
 final String base;
 Dialog dialog;
 EditText url,key,model;
 TextView status,fetch,test,save;
 int change;
 Services(Main a,Provider p,Runnable done){
  this.a=a;this.p=p;this.done=done;saved=Vault.saved(a,p);base=Vault.root(a,p);
 }
 void edit(){
  LinearLayout body=a.sheetContent();dialog=a.sheet(body);
  LinearLayout title=a.box(true);body.addView(title);
  a.flex(title,a.label(p.name,21,a.ink));
  title.addView(a.button("切换",0,()->{dialog.dismiss();choose(a,done);}));
  if(p.custom){
   body.addView(a.label("服务地址 · 包含版本路径",13,a.muted));a.gap(body,5);
   url=a.field(body,p.hint(),base);url.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
   a.gap(body,5);body.addView(a.label("仅使用可信地址。服务将收到密钥和图片。修改地址后需重新填密钥。",12,a.muted));
  }else{
   body.addView(a.label(p.wire.title+"  ·  "+java.net.URI.create(p.base).getHost(),13,a.muted));
  }
  a.gap(body,14);
  body.addView(a.strong("API Key"+(p.optional()?"（可选）":""),14,a.ink));a.gap(body,6);
  key=a.field(body,saved?"已保存，留空沿用原密钥":"粘贴此服务的密钥","");Welcome.protect(key);
  if(p==Provider.DEEP)body.addView(Welcome.helpLink(a));
  if(p.id.equals("qwen")||p.id.equals("dash")){
   a.gap(body,6);body.addView(a.label("工作空间专属地址请选「自定义接口」，填写百炼控制台给出的完整服务地址。",12,a.muted));
  }
  a.gap(body,10);
  LinearLayout row=a.box(true);body.addView(row);
  a.flex(row,a.strong(p.wire==Provider.Wire.AZURE?"部署名称":"视觉模型",14,a.ink));
  fetch=a.button("获取列表",0,()->run(true));row.addView(fetch);
  if(p.wire==Provider.Wire.DASH||p.wire==Provider.Wire.AZURE)fetch.setVisibility(View.GONE);
  model=a.field(body,p.id.equals("doubao")?"模型 ID 或接入点 ID":"输入支持看图的模型 ID",Vault.model(a,p));
  model.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  a.gap(body,8);
  body.addView(a.label("模型需支持图片输入。测试会发送一张虚构日程图和本地时间，可能产生少量费用。",13,a.muted));
  status=a.label("",14,a.green);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  body.addView(status);status.setVisibility(View.GONE);a.gap(body,14);
  LinearLayout actions=a.box(true);body.addView(actions);
  test=a.button("测试识图",a.mint,()->run(false));a.flex(actions,test);a.gap(actions,10);
  save=a.button("保存并使用",a.green,this::save);a.flex(actions,save);
  if(saved)body.addView(a.button("移除此配置",0,()->new AlertDialog.Builder(a)
    .setMessage("移除「"+p.name+"」的本机配置和密钥？"+(p==Vault.active(a)?"截屏自动发送将关闭。"+(p!=Provider.DEEP&&Vault.saved(a,Provider.DEEP)?"将切回已保存的 DeepSeek。":""):""))
    .setPositiveButton("移除",(d,w)->{Vault.remove(a,p);dialog.dismiss();done.run();})
    .setNegativeButton("取消",null).show()));
  TextWatcher clear=new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){}
   public void afterTextChanged(Editable e){change++;status.setVisibility(View.GONE);}
  };
  for(EditText f:new EditText[]{url,model,key})if(f!=null){f.addTextChangedListener(clear);f.setSaveEnabled(false);}
  dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  dialog.show();
 }
 String root(){return p.normalize(url==null?p.base:url.getText().toString());}
 String secret(String root)throws Exception{
  String k=key.getText().toString().trim();
  if(k.isEmpty()&&saved){
   if(!base.equals(root)&&p.optional())return "";
   return Vault.get(a,p,root);
  }
  return k;
 }
 void save(){
  try{
   String r=root(),m=p.modelId(model.getText().toString());
   boolean auto=Vault.prefs(a).getBoolean("auto",false);
   Vault.save(a,p,r,m,secret(r));
   dialog.dismiss();done.run();
   a.toast(auto&&!Vault.prefs(a).getBoolean("auto",false)?"配置已切换，截屏自动发送已关闭":"已使用 "+p.name);
  }catch(Exception e){message(error(e),true);}
 }
 void message(String msg,boolean bad){
  status.setText(msg);status.setTextColor(bad?a.red:a.green);
  a.p(status,0,10,0,0);status.setVisibility(View.VISIBLE);
 }
 String error(Exception e){
  return e.getClass()==IOException.class||e.getClass()==IllegalArgumentException.class?e.getMessage():"操作失败，请检查网络、密钥和接口地址";
 }
 void busy(boolean b){test.setEnabled(!b);fetch.setEnabled(!b);save.setEnabled(!b);}
 void run(boolean list){
  final Vision client;
  try{
   String r=root();
   client=new Vision(p,r,list?"":p.modelId(model.getText().toString()),secret(r));
  }catch(Exception e){message(error(e),true);return;}
  int before=change;
  busy(true);message(list?"正在获取模型列表…":"正在识别测试图…",false);
  new Thread(()->{
   try{
    List<String> models=list?client.models():null;
    if(!list)probe(client);
    a.runOnUiThread(()->{
     if(!live(before))return;
     if(list){
      if(models.isEmpty()){message("列表为空，请手动填写模型 ID",true);return;}
      message("列表可能包含纯文本模型，请测试识图。",false);pick(models);
     }else message("测试通过，已正确提取示例日程的日期和时间。",false);
    });
   }catch(Exception e){
    a.runOnUiThread(()->{if(live(before))message(error(e)+(list?"。也可手动填写模型 ID。":""),true);});
   }
  },"vision-test").start();
 }
 boolean live(int before){
  if(!dialog.isShowing()||a.isFinishing()||a.isDestroyed())return false;
  busy(false);return before==change;
 }
 void pick(List<String> models){
  LinearLayout body=a.box(false);a.pad(body,18,10);
  EditText search=a.field(body,"搜索模型 ID","");
  ListView list=new ListView(a);body.addView(list,Shell.MATCH,a.dp(290));
  ArrayAdapter<String> adapter=new ArrayAdapter<String>(a,android.R.layout.simple_list_item_1,models){
   public View getView(int pos,View v,ViewGroup parent){
    TextView item=a.label(getItem(pos),15,a.ink);a.pad(item,8,13);item.setMinHeight(a.dp(48));return item;
   }
  };
  list.setAdapter(adapter);
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){adapter.getFilter().filter(s);}
   public void afterTextChanged(Editable e){}
  });
  AlertDialog d=new AlertDialog.Builder(a).setTitle("选择模型").setView(body).setNegativeButton("取消",null).show();
  list.setOnItemClickListener((parent,v,i,id)->{model.setText(adapter.getItem(i));d.dismiss();});
 }
 static void probe(Vision client)throws Exception{
  Random random=new Random();
  java.time.LocalDateTime expected=java.time.LocalDate.now().plusDays(2+random.nextInt(60))
    .atTime(9+random.nextInt(10),15*random.nextInt(4));
  Bitmap image=Bitmap.createBitmap(800,340,Bitmap.Config.ARGB_8888);
  try{
   Canvas canvas=new Canvas(image);canvas.drawColor(Color.WHITE);
   Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);paint.setColor(Color.BLACK);
   paint.setTypeface(Typeface.DEFAULT_BOLD);paint.setTextAlign(Paint.Align.CENTER);
   paint.setTextSize(68);canvas.drawText("读书会",400,127,paint);
   paint.setTextSize(54);
   canvas.drawText(expected.format(java.time.format.DateTimeFormatter.ofPattern("yyyy年M月d日  HH:mm",Locale.CHINA)),400,240,paint);
   if(matches(AI.run(image,client,false),expected))return;
   throw new IOException("已连接，但示例日程的日期或时间不符。请重试或更换视觉模型。");
  }finally{image.recycle();}
 }
 static boolean matches(List<Event> items,java.time.LocalDateTime expected){
  for(Event event:items){
   if(!event.undated&&!event.all&&!event.noClock&&event.pendingDay==0&&expected.equals(event.start))return true;
  }
  return false;
 }
}
