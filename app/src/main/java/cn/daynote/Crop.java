package cn.daynote;

import android.app.Dialog;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.view.*;
import android.widget.*;
import java.util.function.Consumer;

/** Coordinates are kept in source bitmap pixels across view resizes. */
final class Crop extends View {
 final Shell a;
 final Bitmap original;
 final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 final RectF bounds=new RectF(),pick=new RectF(),down=new RectF();
 float scale=1,x0,y0;
 int horizontal,vertical;
 Crop(Shell activity,Bitmap image,Rect previous){
  super(activity);a=activity;original=image;
  if(previous!=null)pick.set(previous);else reset();
  setContentDescription("拖动四角调节识别区域，拖动中间移动选区");
 }
 void reset(){pick.set(0,0,original.getWidth(),original.getHeight());invalidate();}
 void onLayoutChange(int w,int h){
  float margin=a.dp(12);
  scale=Math.max(.001f,Math.min((w-2*margin)/original.getWidth(),(h-2*margin)/original.getHeight()));
  float x=(w-scale*original.getWidth())/2,y=(h-scale*original.getHeight())/2;
  bounds.set(x,y,w-x,h-y);
 }
 protected void onSizeChanged(int w,int h,int oldW,int oldH){onLayoutChange(w,h);}
 Rect selection(){
  return new Rect(Math.max(0,Math.round(pick.left)),Math.max(0,Math.round(pick.top)),
   Math.min(original.getWidth(),Math.round(pick.right)),Math.min(original.getHeight(),Math.round(pick.bottom)));
 }
 protected void onDraw(Canvas c){
  paint.setAlpha(255);paint.setStyle(Paint.Style.FILL);c.drawBitmap(original,null,bounds,paint);
  float l=bounds.left+pick.left*scale,t=bounds.top+pick.top*scale,r=bounds.left+pick.right*scale,b=bounds.top+pick.bottom*scale;
  paint.setColor(0xAA041419);c.drawRect(bounds.left,bounds.top,bounds.right,t,paint);c.drawRect(bounds.left,b,bounds.right,bounds.bottom,paint);
  c.drawRect(bounds.left,t,l,b,paint);c.drawRect(r,t,bounds.right,b,paint);
  paint.setColor(0xff70F5CC);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(a.dp(2));c.drawRect(l,t,r,b,paint);
  paint.setStyle(Paint.Style.FILL);
  for(float x:new float[]{l,r})for(float y:new float[]{t,b}){
   paint.setColor(0xff006E60);c.drawCircle(x,y,a.dp(8),paint);paint.setColor(Color.WHITE);c.drawCircle(x,y,a.dp(6),paint);
  }
 }
 static float clamp(float x,float min,float max){return Math.min(max,Math.max(min,x));}
 int handle(float x,float left,float right){
  return Math.min(Math.abs(x-left),Math.abs(x-right))*scale>a.dp(27)?0:x<(left+right)/2?-1:1;
 }
 public boolean onTouchEvent(MotionEvent e){
  float x=(e.getX()-bounds.left)/scale,y=(e.getY()-bounds.top)/scale;
  if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
   x0=x;y0=y;down.set(pick);
   horizontal=handle(x,pick.left,pick.right);vertical=handle(y,pick.top,pick.bottom);
   if(horizontal==0&&vertical==0&&!pick.contains(x,y))return false;
   getParent().requestDisallowInterceptTouchEvent(true);return true;
  }
  if(e.getActionMasked()==MotionEvent.ACTION_MOVE){
   float w=original.getWidth(),h=original.getHeight(),dx=x-x0,dy=y-y0,mx=Math.min(w,a.dp(44)/scale),my=Math.min(h,a.dp(44)/scale);
   if(horizontal==0&&vertical==0){
    pick.set(down);pick.offset(clamp(dx,-down.left,w-down.right),clamp(dy,-down.top,h-down.bottom));
   }else{
    if(horizontal<0)pick.left=clamp(down.left+dx,0,down.right-mx);
    if(horizontal>0)pick.right=clamp(down.right+dx,down.left+mx,w);
    if(vertical<0)pick.top=clamp(down.top+dy,0,down.bottom-my);
    if(vertical>0)pick.bottom=clamp(down.bottom+dy,down.top+my,h);
   }
   invalidate();
  }else if(e.getActionMasked()==MotionEvent.ACTION_CANCEL){pick.set(down);invalidate();}
  return true;
 }
 static Dialog open(Shell a,Bitmap image,Rect previous,Consumer<Rect> accept){
  Dialog d=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
  d.getWindow().setBackgroundDrawable(new ColorDrawable(0xff0C1D22));
  LinearLayout l=a.box(false);a.p(l,17,16,17,22);
  if(android.os.Build.VERSION.SDK_INT>=35)l.setOnApplyWindowInsetsListener((v,i)->{
   android.graphics.Insets sys=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   v.setPadding(sys.left+a.dp(17),sys.top+a.dp(14),sys.right+a.dp(17),sys.bottom+a.dp(18));return i;
  });
  LinearLayout h=a.box(true);l.addView(h);
  ImageView close=a.tool(R.drawable.i_cross,"取消",0xff27414A,d::dismiss);close.setColorFilter(Color.WHITE);h.addView(close);a.gap(h,12);
  a.flex(h,a.label("选取识别区域",20,Color.WHITE));Crop crop=new Crop(a,image,previous);
  TextView reset=a.button("重置",0,crop::reset);reset.setTextColor(0xff80E0C2);h.addView(reset);
  a.gap(l,8);l.addView(crop,new LinearLayout.LayoutParams(-1,0,1));
  a.gap(l,8);TextView tip=a.label("拖动四角调整范围，移动框内可平移",13,0xffBCDDD7);tip.setGravity(Gravity.CENTER);l.addView(tip);a.gap(l,16);
  TextView done=a.primary("使用选区",()->{Rect r=crop.selection();accept.accept(r);d.dismiss();});l.addView(done);
  d.setContentView(l);d.getWindow().setLayout(-1,-1);d.show();a.appear(crop,0,6);return d;
 }
}
