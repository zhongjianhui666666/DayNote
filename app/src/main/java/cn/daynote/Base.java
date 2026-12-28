package cn.daynote;

import android.app.*;
import android.os.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.content.*;
import android.net.Uri;
import android.animation.*;
import java.time.*;
import java.util.*;
import java.io.*;

public class Base extends Review {
 File cameraTarget;
 static final int CAMERA=6;
 void restoreCamera(Bundle state){
  if(state!=null&&state.containsKey("camera"))cameraTarget=Archive.staging(getCacheDir(),state.getString("camera"));
 }
 protected void onSaveInstanceState(Bundle b){
  super.onSaveInstanceState(b);
  if(cameraTarget!=null)b.putString("camera",Archive.id(cameraTarget));
 }
 void camera(){
  if(cameraTarget!=null)return;
  try{
   cameraTarget=Archive.create(getCacheDir());
   startActivityForResult(Photos.camera(this,cameraTarget),CAMERA);
  }catch(Exception ex){
   if(cameraTarget!=null){cameraTarget.delete();cameraTarget=null;}
   toast("未能打开系统相机，请从相册导入");if(this instanceof Photo)finish();
  }
 }
 protected void onActivityResult(int request,int result,Intent data){
  if(request==CAMERA&&cameraTarget!=null){
   File out=cameraTarget;cameraTarget=null;
   revokeUriPermission(CaptureProvider.uri(this,out),Photos.GRANT);
   if(result!=RESULT_OK){out.delete();if(this instanceof Photo)finish();return;}
   loadImage(Photos.CAMERA,out,null,null);
  }
 }
 int generation;
 ValueAnimator scanning;
 void done(LocalDate d){finish();}
 void closePreview(){discard();finish();}
 void discard(){
  generation++;
  if(scanning!=null){scanning.cancel();scanning=null;}
  if(draft!=null){draft.delete();draft=null;}
  saving=false;
 }
 protected void onDestroy(){discard();super.onDestroy();}
 boolean active(int n){return !isFinishing()&&!isDestroyed()&&n==generation;}
 void captureInstructions(LinearLayout card){
  CaptureHelp guide=CaptureHelp.forDevice(Build.BRAND,Build.MANUFACTURER);
  card.addView(strong(guide.brand+"  ·  设置参考",14,green));gap(card,12);
  card.addView(strong("搜索「"+guide.keyword+"」",19,ink));gap(card,8);
  card.addView(label(guide.path,15,ink));gap(card,8);
  card.addView(label(guide.detail,14,muted));gap(card,16);rule(card);gap(card,16);
  card.addView(strong("只调整需要截图的应用",16,ink));gap(card,7);
  card.addView(label("若支持单独设置，确认没有其他投屏或远程协助后，可临时关闭该应用的共享保护。期间其他共享也可能看到内容，用完请恢复。",14,muted));
 }
 boolean openSystemSettings(){
  try{startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));return true;}
  catch(ActivityNotFoundException|SecurityException e){toast("请手动打开手机设置");return false;}
 }
 void preview(Bitmap shot){
  if(shot==null){toast("截屏失败，请从相册导入");closePreview();return;}
  loadImage(Photos.SCREEN,null,null,shot);
 }
 void loadImage(String type,File camera,Uri album,Bitmap shot){
  discard();kind=type;
  int ticket=generation;
  LinearLayout wait=page();wait.setGravity(Gravity.CENTER);
  ProgressBar bar=new ProgressBar(this);wait.addView(bar,dp(38),dp(38));gap(wait,12);
  wait.addView(label("正在读取原图",14,muted),WRAP,WRAP);
  Photos.pool.execute(()->{
   File tmp=camera;
   try{
    if(tmp==null)tmp=Archive.create(getCacheDir());
    if(shot!=null)Photos.png(shot,tmp);
    else if(album!=null)try(InputStream in=getContentResolver().openInputStream(album)){Archive.copy(in,tmp);}
    if(tmp.length()==0)throw new IOException("相机未返回原图，请从相册选择");
    if(tmp.length()>128L*1024*1024)throw new IOException("原图超过 128 MB");
    Bitmap bitmap=shot==null?Photos.decode(tmp,3200):shot;
    File ready=tmp;
    runOnUiThread(()->{
     if(!active(ticket)){ready.delete();return;}
     draft=ready;displayPreview(bitmap);
    });
   }catch(Exception|OutOfMemoryError e){
    if(tmp!=null)tmp.delete();
    runOnUiThread(()->{if(active(ticket)){toast("无法读取原图，请选择其他图片或检查存储空间");closePreview();}});
   }
  });
 }
 Dialog cropDialog(Bitmap image,Rect region,java.util.function.Consumer<Rect> select){
  return Crop.open(this,image,region,select);
 }
 long previewRevision;
 List<Event> recognize(Bitmap image,boolean retry)throws Exception{
  return AI.run(image,Vault.client(this,previewRevision),retry);
 }
 void displayPreview(Bitmap shot){
  previewRevision=Vault.revision(this);
  String recipient=Vault.name(this);
  boolean recovered=this instanceof Snap&&((Snap)this).confirmCapture;
  boolean auto=this instanceof Snap&&!recovered&&Vault.prefs(this).getBoolean("auto",false);
  int ticket=generation;
  LinearLayout l=page();
  LinearLayout h=header(l,kind.equals(Photos.CAMERA)?"拍照记日程":kind.equals(Photos.ALBUM)?"从相册导入":"截图记日程",this::closePreview);
  h.addView(tool(R.drawable.i_expand,"查看原图",white,()->Viewer.open(this,draft,kind)));
  FrameLayout panel=new FrameLayout(this);raised(panel,22,2);panel.setClipToOutline(true);
  int height=(int)(getResources().getDisplayMetrics().heightPixels*.48f);
  l.addView(panel,MATCH,Math.max(dp(180),height));panel.setBackground(shape(dark?tint:0xffE5ECE9,22));
  ImageView img=new ImageView(this);img.setImageBitmap(shot);img.setScaleType(ImageView.ScaleType.FIT_CENTER);
  panel.addView(img,MATCH,MATCH);img.setOnClickListener(v->Viewer.open(this,draft,kind));
  View scan=new View(this);scan.setBackgroundColor(0xff43CC9E);panel.addView(scan,MATCH,dp(2));scan.setVisibility(8);
  gap(l,14);
  Rect[] region={null};Bitmap[] upload={shot};
  LinearLayout cropBar=box(true);
  TextView crop=button("选取区域",mint,()->{}),reset=button("恢复整图",white,()->{});
  if(!auto&&Vault.ready(this)){l.addView(cropBar);flex(cropBar,crop);cropBar.addView(reset);reset.setVisibility(8);gap(l,10);}
  LinearLayout info=box(true);l.addView(info);info.addView(icon(R.drawable.i_lock,green,17,null));gap(info,8);
  TextView privacy=label(!Vault.ready(this)?"未设置 API Key，可直接手动填写。":auto?"已自动发送至 "+recipient+"，退出无法撤回。":"识别时会发送整张图片到 "+recipient+"，使用你的 API 额度。",13,muted);
  if(recovered&&Vault.ready(this))privacy.setText("首次截屏是黑屏，已重新取图。请确认内容后再发送给 "+recipient+"。");
  flex(info,privacy);
  java.util.function.Consumer<Rect> select=r->{
   boolean full=r==null||r.equals(new Rect(0,0,shot.getWidth(),shot.getHeight()));
   try{
    Bitmap preview=full?shot:Bitmap.createBitmap(shot,r.left,r.top,r.width(),r.height());
    region[0]=full?null:r;upload[0]=preview;img.setImageBitmap(preview);appear(img,0,5);
    crop.setText(full?"选取区域":"调整选区");reset.setVisibility(full?8:0);
    privacy.setText(full?"识别时会发送整张图片到 "+recipient+"，使用你的 API 额度。":"仅发送选区到 "+recipient+"。完整原图随日程保存在本机。");
   }catch(IllegalArgumentException|OutOfMemoryError ex){toast("选区处理失败，请重新调整");}
  };
  crop.setOnClickListener(v->cropDialog(shot,region[0],select));reset.setOnClickListener(v->select.accept(null));
  gap(l,12);TextView status=label("",14,red);l.addView(status);
  TextView paste=button("从文字中提取日期",white,this::pasteDates);paste.setVisibility(8);l.addView(paste);
  LinearLayout buttons=box(true);TextView manual=button("手动填写",white,()->{
   Event e=new Event(LocalDate.now());e.title="";e.all=true;e.start=e.start.toLocalDate().atStartOfDay();e.end=e.start.plusDays(1);
   edit(e,false,()->review(Collections.singletonList(e)));
  });manual.setMinHeight(dp(54));buttons.addView(manual);gap(buttons,10);
  TextView send=primary("识别日程",()->{});flex(buttons,send);dock(buttons);
  if(!Vault.ready(this)){
   send.setText("设置密钥");send.setOnClickListener(v->{closePreview();startActivity(new Intent(this,Main.class).putExtra("setup",true));});return;
  }
  boolean[] retry={false};
  Runnable stop=()->{
   crop.setEnabled(true);reset.setEnabled(true);cropBar.setAlpha(1);
   if(scanning!=null)scanning.cancel();scan.setVisibility(8);send.setEnabled(true);manual.setEnabled(true);manual.setAlpha(1);
  };
  send.setOnClickListener(v->{
   crop.setEnabled(false);reset.setEnabled(false);cropBar.setAlpha(.45f);Bitmap submitted=upload[0];
   paste.setVisibility(8);send.setEnabled(false);manual.setEnabled(false);manual.setAlpha(.45f);
   send.setText("正在识别…");status.setText("");
   if(ValueAnimator.areAnimatorsEnabled()){
    scan.setVisibility(0);scanning=ValueAnimator.ofFloat(0,Math.max(0,panel.getHeight()-dp(2)));scanning.setDuration(1700);
    scanning.setRepeatMode(ValueAnimator.REVERSE);scanning.setRepeatCount(ValueAnimator.INFINITE);
    scanning.addUpdateListener(a->scan.setTranslationY((float)a.getAnimatedValue()));scanning.start();
   }
   new Thread(()->{
    try{
     List<Event> items=recognize(submitted,retry[0]);
     runOnUiThread(()->{if(active(ticket)&&l.isAttachedToWindow()){
      stop.run();
      if(items.isEmpty()){retry[0]=true;paste.setVisibility(0);status.setText("暂未发现安排。可以逐行重试，或手动填写。");send.setText("逐行重试");}
      else review(items);
     }});
    }catch(Exception|OutOfMemoryError ex){
     String msg=ex.getClass()==IOException.class?ex.getMessage():"识别失败，请检查网络和密钥后重试";
     runOnUiThread(()->{if(active(ticket)&&l.isAttachedToWindow()){
      stop.run();paste.setVisibility(0);status.setText(msg);send.setText("重试");
     }});
    }
   },"recognition").start();
  });
  if(auto)send.post(()->{if(active(ticket)&&l.isAttachedToWindow())send.performClick();});
 }
}
