package cn.daynote;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.function.Consumer;

public class OnboardingProbe extends Main {
 final Handler main=new Handler(Looper.getMainLooper());
 int captured;
 int clock=0;
 boolean grant;
 // Optional silent demo. PixelCopy only targets the preview app's own windows.
 void providers(){
  check(welcome!=null,"first launch");
  after(950,()->{dump("welcome");welcome.finish();settings();});
  Services config=new Services(this,Provider.find("qwen"),this::settings);
  after(900,()->{
   try{
    Vault.set(this,"legacy-placeholder");
    Vault.prefs(this).edit().remove("root").remove("model").remove("provider").putBoolean("auto",true).commit();
    check(Vault.get(this).equals("legacy-placeholder")&&Vault.active(this)==Provider.DEEP,"legacy");
    config.edit();
   }catch(Exception e){throw new AssertionError(e);}
  });
  after(980,()->{dump(config.dialog.getWindow(),"config");});
  after(350,()->{config.key.setText("qwen-placeholder");config.save.performClick();});
  after(950,()->{
   try{
    check(Vault.active(this)==config.p&&Vault.get(this).equals("qwen-placeholder"),"switch");
    check(!Vault.prefs(this).getBoolean("auto",false),"auto");
    check(Vault.get(this,Provider.DEEP,Provider.DEEP.base).equals("legacy-placeholder"),"preserve");
    dump("settings");
   }catch(Exception e){throw new AssertionError(e);}
  });
  final Dialog[] chooser=new Dialog[1];
  after(450,()->chooser[0]=Services.choose(this,this::settings));
  after(900,()->dump(chooser[0].getWindow(),"providers"));
  after(450,()->{
   chooser[0].dismiss();
   try{
    Provider custom=Provider.find("custom_CHAT");
    Vault.save(this,custom,"https://example.org/v1","abc","fake-key-test");
    check(Vault.get(this).equals("fake-key-test"),"custom");
    try{Vault.get(this,custom,"https://other.example/v1");throw new AssertionError("wrong host");}
    catch(IllegalArgumentException expected){}
    Vault.remove(this,custom);
    check(!Vault.saved(this,custom)&&Vault.get(this).equals("legacy-placeholder"),"remove");
    check(captured==4,"screens");
    try(FileWriter out=new FileWriter(new File(getExternalFilesDir(null),"providers.txt"))){out.write("PASS");}
    finishAndRemoveTask();
   }catch(Exception e){throw new AssertionError(e);}
  });
 }
 void demo(){
  grant=true;
  File folder=new File(getExternalFilesDir(null),"preview");folder.mkdirs();
  HandlerThread io=new HandlerThread("preview");io.start();
  Handler writer=new Handler(io.getLooper());
  long start=SystemClock.uptimeMillis()+125;
  for(int n=0;n<630;n++){
   int seq=n;
   main.postAtTime(()->{
    Window source=keyHelp!=null&&keyHelp.isShowing()?keyHelp.getWindow():getWindow();
    if(isDestroyed()||!source.getDecorView().isAttachedToWindow())return;
    Bitmap frame=Bitmap.createBitmap(540,1200,Bitmap.Config.ARGB_8888);
    PixelCopy.request(source,frame,result->{
     if(result==PixelCopy.SUCCESS)try(FileOutputStream out=new FileOutputStream(new File(folder,String.format(java.util.Locale.US,"%04d.jpg",seq)))){
      frame.compress(Bitmap.CompressFormat.JPEG,94,out);
     }catch(IOException ex){throw new RuntimeException(ex);}
     frame.recycle();
    },writer);
   },start+n*40);
  }
  after(2600,()->tap("如何获取 API Key？"));
  after(2050,()->find(keyHelp.getWindow().getDecorView(),ScrollView.class,null).fullScroll(View.FOCUS_DOWN));
  after(2010,()->{keyHelp.dismiss();find(stage,EditText.class,null).setText("demo-placeholder-only");});
  after(580,()->tap("保存并继续"));
  after(5950,()->tap("添加到控制中心"));
  after(1590,()->tap("下一步"));
  after(6050,()->tap("添加到控制中心"));
  after(1420,()->tap("下一步"));
  after(3650,()->{io.quitSafely();finishAndRemoveTask();});
 }
 void requestTile(boolean photo,Consumer<Boolean> cb){
  if(grant)Welcome.tile(this,photo,true);
  cb.accept(grant);
 }
 void check(boolean yes,String label){if(!yes)throw new AssertionError(label);}
 <T extends View>T find(View root,Class<T> type,String text){
  if(type.isInstance(root)&&(text==null||root instanceof TextView&&text.contentEquals(((TextView)root).getText())))return type.cast(root);
  if(root instanceof ViewGroup){
   ViewGroup g=(ViewGroup)root;
   for(int i=0;i<g.getChildCount();i++){T v=find(g.getChildAt(i),type,text);if(v!=null)return v;}
  }
  return null;
 }
 void tap(String text){
  TextView t=find(stage,TextView.class,text);check(t!=null&&t.isShown(),"missing "+text);t.performClick();
 }
 void dump(String key){dump(getWindow(),key);}
 void dump(Window window,String key){
  View v=window.getDecorView();
  Bitmap out=Bitmap.createBitmap(540,Math.round(v.getHeight()*540f/v.getWidth()),Bitmap.Config.ARGB_8888);
  PixelCopy.request(window,out,code->{
   check(code==PixelCopy.SUCCESS,"render failed "+key);
   try(FileOutputStream os=new FileOutputStream(new File(getExternalFilesDir(null),key+".png"))){
    out.compress(Bitmap.CompressFormat.PNG,100,os);out.recycle();captured++;
   }catch(Exception e){throw new RuntimeException(e);}
  },main);
 }
 void after(int ms,Runnable step){clock+=ms;main.postDelayed(step,clock);}
 public void onCreate(Bundle state){
  if(!getPackageName().endsWith(".layoutcheck"))throw new IllegalStateException();
  if(state==null){
   Event.db(this).edit().clear().commit();Vault.prefs(this).edit().clear().commit();
   Welcome.prefs(this).edit().clear().commit();Look.prefs(this).edit().clear().commit();
  }
  super.onCreate(state);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  if(getIntent().getBooleanExtra("providers",false)){providers();return;}
  if(getIntent().getBooleanExtra("demo",false)){demo();return;}
  if(state!=null){
   check(dark&&welcome!=null&&welcome.step==0&&welcome.replay,"restore");
   after(800,()->{dump("dark");tap("如何获取 API Key？");});
   after(610,()->{dump(keyHelp.getWindow(),"darkGuide");keyHelp.dismiss();tap("继续");});
   after(2330,()->{dump("darkTile");tap("跳过");tap("跳过");});
   after(800,()->{dump("darkFinish");tap("返回设置");check(mode.equals("settings"),"settings return");});
   after(410,()->{
    check(captured==4,"night capture");
    try(FileWriter w=new FileWriter(new File(getExternalFilesDir(null),"tour-pass.txt"))){w.write("PASS "+System.currentTimeMillis());}catch(Exception ex){throw new RuntimeException(ex);}
    finishAndRemoveTask();
   });return;
  }
  check(welcome!=null&&welcome.step==0,"first launch");
  after(800,()->{dump("connect");tap("如何获取 API Key？");});
  after(680,()->{
   dump(keyHelp.getWindow(),"guide");
   ScrollView scroll=find(keyHelp.getWindow().getDecorView(),ScrollView.class,null);
   scroll.fullScroll(View.FOCUS_DOWN);
  });
  after(730,()->{dump(keyHelp.getWindow(),"guideEnd");keyHelp.dismiss();});
  after(310,()->{
   tap("保存并继续");check(!Vault.ready(this)&&welcome.step==0,"validation");
   tap("跳过");check(!Vault.ready(this)&&welcome.step==1,"skip");
   check(Welcome.prefs(this).getInt("step",-1)==1&&Welcome.first(this),"resume");
  });
  after(2310,()->{dump("screen");});
  after(550,()->{dump("tap");tap("添加到控制中心");check(welcome.step==1,"denied");});
  after(3980,()->{dump("result");tap("跳过");});
  after(2350,()->{dump("photo");grant=true;tap("添加到控制中心");});
  after(530,()->{check(Welcome.installed(this,true),"added");tap("下一步");});
  after(710,()->{dump("finish");onBackPressed();check(welcome.step==2,"back");tap("下一步");tap("开始使用");});
  after(640,()->{
   check(welcome==null&&mode.equals("home")&&!Welcome.first(this),"completed");
   check(!Welcome.prefs(this).contains("step"),"no stale step");
   route(new Intent(Intent.ACTION_MAIN));check(welcome==null,"no auto replay");
   settings();startWelcome(true,0);
   EditText input=find(stage,EditText.class,null);check(!input.isSaveEnabled(),"sensitive state");
   input.setText("offline-placeholder-only");tap("保存并继续");
   check(Vault.ready(this)&&welcome.step==1,"key save");
   try{check(Vault.get(this).equals("offline-placeholder-only"),"encrypted key");}catch(Exception e){throw new RuntimeException(e);}
   onBackPressed();check(welcome.step==0&&find(stage,EditText.class,null)==null,"key masked");
   check(captured==8,"day capture "+captured);
   Look.prefs(this).edit().putInt("mode",2).commit();recreate();
  });
 }
}
