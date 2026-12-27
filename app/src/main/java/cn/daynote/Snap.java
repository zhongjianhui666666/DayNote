package cn.daynote;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.projection.*;
import android.os.*;
import java.lang.ref.WeakReference;

public class Snap extends Base {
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
