package cn.daynote;

import android.app.Dialog;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.os.*;
import java.io.File;

/** In-app private viewer, with bounded two-finger zoom, pan and double-tap. */
final class Viewer extends View {
 final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 final ScaleGestureDetector scale;
 final GestureDetector taps;
 Bitmap bitmap;
 float zoom=1,x,y,prevX,prevY;
 static void open(Shell a,File f,String name){
  if(f==null||!f.isFile()){a.toast("原图已不可用");return;}
  show(a,f,name+"原图",null);
 }
 static void show(Shell a,File f,String title,Bitmap preview){
  Dialog dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
  LinearLayout root=a.box(false);root.setBackgroundColor(0xff0E191A);
  if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{
   Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   v.setPadding(z.left,z.top,z.right,z.bottom);return i;});
  LinearLayout top=a.box(true);a.pad(top,16,10);root.addView(top);
  a.flex(top,a.label(title,18,Color.WHITE));
  ImageView cross=a.tool(R.drawable.i_cross,"关闭",0x33FFFFFF,dialog::dismiss);cross.setColorFilter(Color.WHITE);top.addView(cross);
  Viewer v=new Viewer(a);root.addView(v,new LinearLayout.LayoutParams(-1,0,1));
  TextView hint=a.label("正在打开…",13,0xffCCE2DC);hint.setGravity(Gravity.CENTER);a.pad(hint,15,16);root.addView(hint);
  dialog.setContentView(root);dialog.show();a.appear(v,0,12);
  if(preview!=null){v.bitmap=preview;hint.setText("双击或双指缩放");v.invalidate();return;}
  Photos.pool.execute(()->{
   try{
    Bitmap b=Photos.decode(f,4608);
    a.runOnUiThread(()->{if(dialog.isShowing()){v.bitmap=b;v.invalidate();hint.setText("双击或双指缩放");}});
   }catch(Exception|OutOfMemoryError ex){a.runOnUiThread(()->hint.setText("图片暂时无法打开"));}
  });
 }
 Viewer(Shell a){
  super(a);setContentDescription("日程原图，可双指缩放");
  scale=new ScaleGestureDetector(a,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
   public boolean onScale(ScaleGestureDetector d){resize(zoom*d.getScaleFactor(),d.getFocusX(),d.getFocusY());return true;}
  });
  scale.setQuickScaleEnabled(false);
  taps=new GestureDetector(a,new GestureDetector.SimpleOnGestureListener(){
   public boolean onDown(MotionEvent e){return true;}
   public boolean onDoubleTap(MotionEvent e){resize(zoom>1.1f?1:2.7f,e.getX(),e.getY());return true;}
  });
 }
 void resize(float next,float focusX,float focusY){
  next=Math.max(1,Math.min(10,next));
  x=(x+getWidth()/2f-focusX)*next/zoom+focusX-getWidth()/2f;
  y=(y+getHeight()/2f-focusY)*next/zoom+focusY-getHeight()/2f;
  zoom=next;invalidate();
 }
 public boolean onTouchEvent(MotionEvent e){
  taps.onTouchEvent(e);scale.onTouchEvent(e);
  if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&!scale.isInProgress()&&e.getPointerCount()==1){
   x+=e.getX()-prevX;y+=e.getY()-prevY;invalidate();
  }
  int i=e.getActionMasked()==MotionEvent.ACTION_POINTER_UP&&e.getActionIndex()==0?1:0;
  prevX=e.getX(i);prevY=e.getY(i);return true;
 }
 protected void onDraw(Canvas c){
  if(bitmap==null)return;
  int w=getWidth(),h=getHeight();float factor=zoom*Math.min(w/(float)bitmap.getWidth(),h/(float)bitmap.getHeight());
  float sw=factor*bitmap.getWidth(),sh=factor*bitmap.getHeight();
  float dx=Math.max(0,(sw-w)/2),dy=Math.max(0,(sh-h)/2);
  x=Math.max(-dx,Math.min(dx,x));y=Math.max(-dy,Math.min(dy,y));
  c.drawBitmap(bitmap,null,new RectF((w-sw)/2+x,(h-sh)/2+y,(w+sw)/2+x,(h+sh)/2+y),paint);
 }
}
