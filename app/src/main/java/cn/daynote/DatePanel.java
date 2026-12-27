package cn.daynote;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.animation.ValueAnimator;
import java.time.*;

/** The date is the anchor of the review, independent of the source image. */
final class DatePanel extends LinearLayout {
 final Shell ui;
 final boolean large;
 final TextView day,meta,left;
 final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Path ridge=new Path();
 float rise=1;
 DatePanel(Shell a,boolean large){
  super(a);this.ui=a;this.large=large;
  setOrientation(VERTICAL);setGravity(Gravity.CENTER_VERTICAL);setWillNotDraw(false);
  GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
   large?new int[]{0xff064D48,0xff006859,0xff128378}:a.dark?new int[]{a.mint,a.tint}:new int[]{0xffDFF3EC,0xffECF7EF});
  bg.setCornerRadius(a.dp(large?19:14));setBackground(bg);setClipToOutline(true);
  a.pad(this,large?18:12,large?16:10);
  LinearLayout row=a.box(true);
  meta=a.strong("",large?16:14,large?0xffD8F4EA:a.green);
  day=a.label("",large?39:23,large?Color.WHITE:a.ink);
  day.setLetterSpacing(-.036f);
  left=a.strong("",large?16:14,large?0xff513711:a.green);
  a.bg(left,large?0xffFFD88A:a.white,24);a.pad(left,large?13:10,large?6:5);
  if(large){
   addView(row);a.flex(row,meta);row.addView(left,WRAP_CONTENT,WRAP_CONTENT);
   a.gap(this,8);addView(day,WRAP_CONTENT,WRAP_CONTENT);
   if(ValueAnimator.areAnimatorsEnabled()){
    ValueAnimator anim=ValueAnimator.ofFloat(0,1);anim.setDuration(680);anim.setInterpolator(Shell.EASE);
    anim.addUpdateListener(v->{rise=(float)v.getAnimatedValue();invalidate();});anim.start();
   }
  }else{
   addView(row);LinearLayout text=a.box(false);a.flex(row,text);
   text.addView(day);text.addView(meta);row.addView(left,WRAP_CONTENT,WRAP_CONTENT);
  }
 }
 static final int WRAP_CONTENT=LayoutParams.WRAP_CONTENT;
 void showDay(LocalDate date){
  day.setText(date.getMonthValue()+"月"+date.getDayOfMonth()+"日");
  meta.setText(date.getYear()+" 年   ·   星期"+"一二三四五六日".charAt(date.getDayOfWeek().getValue()-1));
  left.setText(Rule.distance(LocalDate.now(),date));
  setContentDescription(meta.getText()+"，"+day.getText()+"，"+left.getText()+"，修改日期");
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);if(!large)return;
  float unit=Math.min(getHeight()/117f,getWidth()/315f);
  c.save();c.translate(getWidth(),getHeight());c.scale(unit,unit);
  float center=-42+10*(1-rise);
  paint.setColor(0x17FFF0AF);c.drawCircle(-61,center,29,paint);
  paint.setColor(0xffFFCB70);c.drawCircle(-61,center,19,paint);
  paint.setColor(0x90FFE7AE);c.drawRoundRect(-59,center-4,-23,center-2,2,2,paint);
  paint.setColor(0xff50AB97);ridge.reset();ridge.moveTo(-146,0);ridge.cubicTo(-120,-14,-91,-50,-58,-33);
  ridge.cubicTo(-38,-24,-21,-59,0,-54);ridge.lineTo(0,0);ridge.close();c.drawPath(ridge,paint);
  paint.setColor(0xff24907F);ridge.reset();ridge.moveTo(-155,0);ridge.cubicTo(-116,-33,-76,-6,-43,-32);ridge.quadTo(-19,-47,0,-43);ridge.lineTo(0,0);ridge.close();c.drawPath(ridge,paint);
  paint.setColor(0xff0F6D63);ridge.reset();ridge.moveTo(-131,0);ridge.cubicTo(-88,-15,-38,-4,0,-35);ridge.lineTo(0,0);ridge.close();c.drawPath(ridge,paint);
  c.restore();
 }
}
