package cn.daynote;
import android.app.*;
import android.os.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.*;
import java.io.*;

public class Probe extends Main {
 Dialog activeDialog;
 Crop selection;
 volatile Bitmap sent;
 Rect expected;
 byte[] imageBytes;
 Dialog cropDialog(Bitmap image,Rect region,java.util.function.Consumer<Rect> accept){
  activeDialog=super.cropDialog(image,region,accept);
  selection=(Crop)((LinearLayout)match(activeDialog.getWindow().getDecorView(),"使用选区").getParent()).getChildAt(2);
  return activeDialog;
 }
 List<Event> recognize(Bitmap image,boolean retry){
  sent=image;
  Event e=new Event(LocalDate.now().plusDays(2));e.title="去孔子庙";e.all=true;e.noClock=true;
  e.start=e.start.toLocalDate().atStartOfDay();e.end=e.start.plusDays(1);e.evidence="下周二我得去孔子庙";
  return Arrays.asList(e);
 }
 View matchField(View v){
  if(v instanceof EditText)return v;
  if(v instanceof ViewGroup){
   ViewGroup g=(ViewGroup)v;
   for(int i=0;i<g.getChildCount();i++){View found=matchField(g.getChildAt(i));if(found!=null)return found;}
  }
  return null;
 }
 void move(int action,float x,float y){
  long t=SystemClock.uptimeMillis();
  MotionEvent e=MotionEvent.obtain(t,t,action,x,y,0);selection.onTouchEvent(e);e.recycle();
 }
 void cropTest(){
  try{
   mode="preview";kind=Photos.SCREEN;Bitmap image=sample();draft=Archive.create(getCacheDir());Photos.png(image,draft);
   imageBytes=java.nio.file.Files.readAllBytes(draft.toPath());
   displayPreview(image);
   match(stage,"选取区域").performClick();
  }catch(Exception x){throw new RuntimeException(x);}
 }
 void verifyImage(){
  confirm(sent!=null&&sent.getWidth()==expected.width()&&sent.getHeight()==expected.height()&&sent.getHeight()<1250,"crop size");
  confirm(sent.getPixel(2,2)==selection.original.getPixel(expected.left+2,expected.top+2),"crop pixels");
  try{
   confirm(Arrays.equals(imageBytes,java.nio.file.Files.readAllBytes(draft.toPath())),"preview changed original");
   match(stage,"保存 1 条日程").performClick();
   boolean found=false;
   for(Event e:Event.read(this))if(e.origin.equals(Photos.SCREEN)&&!e.original.isEmpty()){
    found=true;File saved=Archive.path(getFilesDir(),e.original);
    confirm(Arrays.equals(imageBytes,java.nio.file.Files.readAllBytes(saved.toPath())),"persisted original differs");
    Event.save(this,e,true);confirm(!saved.exists(),"last reference cleanup");
   }
   confirm(found,"no archived image");
  }catch(Exception x){throw new RuntimeException(x);}
 }
 Handler main=new Handler(Looper.getMainLooper());
 Dialog sheet(LinearLayout content){activeDialog=super.sheet(content);return activeDialog;}
 void dump(String key){dump(getWindow(),key);}
 void dump(Window window,String key){
  View v=window.getDecorView();
  Bitmap out=Bitmap.createBitmap(540,Math.round(v.getHeight()*540f/v.getWidth()),Bitmap.Config.ARGB_8888);
  PixelCopy.request(window,out,code->{
   confirm(code==PixelCopy.SUCCESS,"render failed "+key);
   try(FileOutputStream os=new FileOutputStream(new File(getExternalFilesDir(null),"ui-"+key+".png"))){
    out.compress(Bitmap.CompressFormat.PNG,100,os);out.recycle();
   }catch(Exception e){throw new RuntimeException(e);}
  },main);
 }
 TextView match(View v,String prefix){
  if(v instanceof TextView&&((TextView)v).getText().toString().startsWith(prefix))return (TextView)v;
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){TextView t=match(g.getChildAt(i),prefix);if(t!=null)return t;}}
  return null;
 }
 void confirm(boolean test,String hint){if(!test)throw new AssertionError(hint);}
 Bitmap sample(){
  Bitmap b=Bitmap.createBitmap(900,1250,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(0xffF6F0DB);
  Paint p=new Paint(3);p.setColor(0xffF6AE47);c.drawCircle(660,320,170,p);
  p.setColor(0xff163F3C);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(80);c.drawText("城市漫游",70,165,p);
  p.setTextSize(39);c.drawText("12 月 29 日   /   周二",70,250,p);
  p.setColor(0xff6CA89D);c.drawCircle(840,988,590,p);p.setColor(0xff165558);c.drawCircle(70,1150,650,p);c.drawRect(0,1020,900,1250,p);
  p.setTextSize(65);p.setColor(Color.WHITE);c.drawText("下周二我得去孔子庙",60,1040,p);p.setTextSize(33);c.drawText("拾日    /    日程识别示例",60,1130,p);return b;
 }

 boolean alarm(Event e,String type){
  android.content.Intent intent=new android.content.Intent(this,Reminder.class).setData(android.net.Uri.parse("daynote://"+type+"/"+e.id));
  return PendingIntent.getBroadcast(this,0,intent,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_NO_CREATE)!=null;
 }
 Event find(String id){
  for(Event e:Event.read(this))if(e.id.equals(id))return e;
  throw new AssertionError("missing event");
 }
 Event add(int offset,int hour,int minute,String text)throws Exception{
  LocalDate date=LocalDate.now().plusDays(offset);
  Event e=new Event(date);e.title=text;e.category=Agenda.guess(text);e.start=date.atTime(hour,minute);e.end=e.start.plusHours(1);
  confirm(Event.save(this,e,false),"event save");return e;
 }
 void art(int id){Look.prefs(this).edit().putInt("art",id).apply();}
 void run(Runnable... steps){
  for(int i=0;i<steps.length;i++)main.postDelayed(steps[i],800+i*740);
 }
 void widgets(){
  LinearLayout l=page();header(l,"未来七天 · 组件预览",this::home);
  List<Agenda.Item> items=Agenda.upcoming(events,LocalDateTime.now(),-1,true);
  l.addView(WeekWidget.layout(this,items,false).apply(this,l),MATCH,dp(166));gap(l,20);
  l.addView(WeekWidget.layout(this,items,true).apply(this,l),MATCH,dp(126));gap(l,20);
  l.addView(WeekWidget.layout(this,new ArrayList<>(),true).apply(this,l),MATCH,dp(126));
 }
 public void onCreate(Bundle b){
  if(!getPackageName().endsWith(".layoutcheck"))throw new IllegalStateException("isolated build only");
  if(b==null)Look.prefs(this).edit().putInt("mode",1).putInt("art",1).commit();
  super.onCreate(b);
  try{
   if(b!=null){
    confirm(dark,"dark recreation");
    art(2);home();
    run(()->{dump("night");Look.open(this);},
     ()->{dump("looks");week();},
     ()->{dump("nightweek");widgets();},
     ()->{dump("widgets");Event e=new Event(LocalDate.now().plusDays(3));e.all=true;e.noClock=true;e.title="去孔子庙";e.evidence="下周二我得去孔子庙";e.start=e.start.toLocalDate().atStartOfDay();e.end=e.start.plusDays(1);review(Arrays.asList(e));},
     ()->{dump("nightreview");edit(events.get(0),true,null);},
     ()->{dump(activeDialog.getWindow(),"nightedit");activeDialog.dismiss();settings();},
     ()->{dump("nightsettings");art(0);home();},
     ()->{dump("moon");create();},
     ()->{View v=activeDialog.getWindow().getDecorView();EditText title=(EditText)matchField(v);
      title.setText("下周三下午三点去图书馆，提前半小时提醒我");match(v,"解析").performClick();
      confirm(title.getText().toString().equals("去图书馆")&&match(v,"提前 30 分钟")!=null&&match(v,"学习")!=null,"quick editor");},
     ()->{dump(activeDialog.getWindow(),"quick");activeDialog.dismiss();cropTest();},
     ()->{RectF box=selection.bounds;move(0,box.left,box.top);move(2,box.left+dp(8),box.top+box.height()*.65f);move(1,box.left+dp(8),box.top+box.height()*.65f);expected=selection.selection();},
     ()->{dump(activeDialog.getWindow(),"area");match(activeDialog.getWindow().getDecorView(),"使用选区").performClick();},
     ()->{dump("portion");match(stage,"识别日程").performClick();},
     ()->{dump("cropreview");verifyImage();},
     ()->{try{new File(getExternalFilesDir(null),"verifiedCrop.txt").createNewFile();}catch(Exception x){throw new RuntimeException(x);}
      finishAndRemoveTask();});
    return;
   }
   for(Event e:Event.read(this))Event.save(this,e,true);
   Look.file(this).delete();
   LocalDate when=LocalDate.now();
   Vault.set(this,"offline-placeholder-no-internet");
   Event first=add(0,9,30,"图书馆还书");first.mark(first.start,true);Event.save(this,first,false);
   Event task=add(0,13,30,"整理考察资料");task.undated=true;Event.save(this,task,false);
   File file=Archive.create(getCacheDir());Bitmap test=sample();
   android.content.Intent intent=Photos.camera(this,file);
   android.net.Uri uri=intent.getClipData().getItemAt(0).getUri();
   try(OutputStream stream=getContentResolver().openOutputStream(uri)){
    test.compress(Bitmap.CompressFormat.JPEG,96,stream);
   }
   confirm(file.length()>0,"capture");confirm(Photos.decode(file,512).getWidth()>0,"camera decode");
   Event visit=new Event(when);visit.title="城市漫游";visit.start=when.atTime(15,0);visit.end=visit.start.plusHours(2);visit.place="城市美术馆";visit.category=3;
   Event f=new Event(when.plusDays(1));f.title="整理照片";
   Event.saveImported(this,Arrays.asList(visit,f),file,Photos.CAMERA);
   File origin=Archive.path(getFilesDir(),visit.original);
   confirm(origin.isFile()&&f.original.equals(visit.original),"shared");Event.save(this,f,true);confirm(origin.isFile(),"retained");
   Event next=add(1,10,30,"小组项目评审");next.place="设计工作室";Event.save(this,next,false);
   Event alarm=add(2,14,0,"去孔子庙");alarm.notice=Rule.NIGHT;Event.save(this,alarm,false);
   confirm(alarm(alarm,"alarm"),"alarm initially");
   Reminder.later(this).edit().putString(alarm.id,alarm.start+"|"+alarm.start.plusHours(1)+"|"+alarm.notice.at(alarm.start)).apply();
   Reminder.synchronize(this,alarm,false);confirm(alarm(alarm,"later"),"later scheduled");
   Event yoga=add(3,18,30,"晚间瑜伽");yoga.repeat=2;yoga.notice=Rule.EARLY;
   yoga.mark(yoga.start,true);confirm(Event.save(this,yoga,false)&&alarm(yoga,"alarm"),"next week");
   add(4,16,0,"买菜");add(6,19,30,"新年聚餐");
   home();
   run(()->{dump("forest");week();},
    ()->{dump("seven");finishSheet(alarm,alarm.start,null);},
    ()->{dump(activeDialog.getWindow(),"finish");match(activeDialog.getWindow().getDecorView(),"提前完成").performClick();},
    ()->{confirm(find(alarm.id).complete(alarm.start)&&!alarm(alarm,"alarm")&&!alarm(alarm,"later"),"cancelled");
     Event undo=find(alarm.id);undo.mark(alarm.start,false);
     try{Event.save(this,undo,false);}catch(Exception x){throw new RuntimeException(x);}
     confirm(!find(alarm.id).complete(alarm.start)&&alarm(alarm,"alarm")&&!alarm(alarm,"later"),"restored");
     try(InputStream input=new FileInputStream(origin)){Look.save(this,input);}catch(Exception x){throw new RuntimeException(x);}
     confirm(Look.file(this).exists()&&origin.exists(),"separate image");home();},
    ()->{dump("custom07");art(2);home();},
    ()->{dump("coast");Look.open(this);},
    ()->{dump("looksday");match(stage,"深色").performClick();});
  }catch(Exception x){throw new RuntimeException(x);}
 }
}
