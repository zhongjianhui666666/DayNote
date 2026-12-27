package cn.daynote;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.projection.*;
import android.os.*;
import android.widget.*;
import java.lang.ref.WeakReference;

public class Snap extends Base {
 boolean confirmCapture;
 void blocked(){
  LinearLayout l=page();
  header(l,"截图记日程",this::finish);
  TextView safe=strong("未上传 · 未使用 API 额度",13,green);
  iconText(safe,R.drawable.i_lock,green,17);l.addView(safe);gap(l,12);
  l.addView(strong("截图里只有黑屏",25,ink));gap(l,8);
  l.addView(label("没有获取到页面内容。若仅某个应用黑屏，可能开启了屏幕共享保护。",15,muted));gap(l,20);
  LinearLayout card=card(l,18,18);
  captureInstructions(card);
  gap(l,16);
  l.addView(label("回到原页面，再点下拉菜单的「截图记日程」。若页面本身禁止录制，请保留保护。",14,muted));
  l.addView(button("返回原页面",0,this::finish));
  dock(primary("打开系统设置",()->{
   if(openSystemSettings())finish();
  }));
  appear(card,40,8);
 }
 public void onCreate(Bundle state){
  super.onCreate(state);
  if(state!=null){finish();return;}
  Grab.owner=new WeakReference<>(this);
  try{
   MediaProjectionManager m=getSystemService(MediaProjectionManager.class);
   startActivityForResult(Build.VERSION.SDK_INT>=34?m.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay()):m.createScreenCaptureIntent(),5);
  }catch(Exception e){preview(null);}
 }
 protected void onActivityResult(int code,int result,Intent data){
  if(result!=RESULT_OK||data==null){finish();return;}
  try{startForegroundService(new Intent(this,Grab.class).putExtra("grant",data));}catch(Exception ex){preview(null);}
 }
 protected void onDestroy(){
  if(Grab.owner.get()==this){Grab.owner.clear();stopService(new Intent(this,Grab.class));}
  super.onDestroy();
 }
}
