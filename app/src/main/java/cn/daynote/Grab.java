package cn.daynote;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.lang.ref.WeakReference;

public class Grab extends Service {
 static WeakReference<Snap> owner=new WeakReference<>(null);
 Handler h=new Handler(Looper.getMainLooper());
 MediaProjection projection;
 VirtualDisplay display;
 ImageReader reader;
 boolean done;
 final FrameCheck check=new FrameCheck();
 long sampleAfter;
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent in,int flags,int id){
  try{
   NotificationManager n=getSystemService(NotificationManager.class);
   n.createNotificationChannel(new NotificationChannel("grab","单次截图",2));
   startForeground(8,new Notification.Builder(this,"grab").setSmallIcon(R.drawable.scan).setContentTitle("拾日正在截取一张图片").build());
   Intent data=in.getParcelableExtra("grant");
   projection=getSystemService(MediaProjectionManager.class).getMediaProjection(Activity.RESULT_OK,data);
   projection.registerCallback(new MediaProjection.Callback(){public void onStop(){finish(null);}},h);
   h.postDelayed(()->finish(null),8000);
   h.postDelayed(this::capture,650);
  }catch(Exception ex){finish(null);}
  return START_NOT_STICKY;
 }
 void capture(){
  try{
   DisplayMetrics m=new DisplayMetrics();
   getSystemService(WindowManager.class).getDefaultDisplay().getRealMetrics(m);
   int w=m.widthPixels,b=m.heightPixels;
   reader=ImageReader.newInstance(w,b,PixelFormat.RGBA_8888,2);
   reader.setOnImageAvailableListener(r->{
    if(done)return;
    Bitmap shot=null;
    try(Image x=r.acquireLatestImage()){
     if(x==null)return;
     long now=SystemClock.uptimeMillis();
     if(now<sampleAfter)return;
     Image.Plane p=x.getPlanes()[0];
     boolean first=!check.waiting();
     FrameCheck.Result result=check.inspect(now,FrameCheck.black(p.getBuffer(),w,b,p.getRowStride(),p.getPixelStride()));
     if(result==FrameCheck.Result.WAIT){
      // A static protected window may never produce another callback.
      if(first)h.postDelayed(()->finish(null),FrameCheck.WAIT_MS);
      sampleAfter=now+110;
      return;
     }
     if(result==FrameCheck.Result.BLOCK)return;
     Bitmap raw=Bitmap.createBitmap(p.getRowStride()/p.getPixelStride(),b,Bitmap.Config.ARGB_8888);
     raw.copyPixelsFromBuffer(p.getBuffer());
     shot=Bitmap.createBitmap(raw,0,0,w,b);
     if(raw!=shot)raw.recycle();
    }catch(Exception|OutOfMemoryError ignored){}
    finish(shot);
   },h);
   display=projection.createVirtualDisplay("One frame",w,b,m.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,h);
  }catch(Exception ex){finish(null);}
 }
 void finish(Bitmap shot){
  if(done)return;
  done=true;h.removeCallbacksAndMessages(null);
  if(display!=null)display.release();
  if(reader!=null)reader.close();
  if(projection!=null)projection.stop();
  stopForeground(true);stopSelf();
  Snap s=owner.get();
  if(s!=null&&!s.isFinishing()&&!s.isDestroyed()){
   if(shot==null&&check.waiting())s.blocked();
   else{
    s.confirmCapture=check.waiting();
    s.preview(shot);
   }
  }
 }
 public void onDestroy(){finish(null);super.onDestroy();}
}
