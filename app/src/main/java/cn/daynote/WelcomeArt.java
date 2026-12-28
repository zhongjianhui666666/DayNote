package cn.daynote;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** Original illustrated onboarding. All coordinates are design units, no video or network. */
final class WelcomeArt extends Scene {
 final int page;
 final Drawable day,whale,button;
 final Path mask=new Path();
 final RectF area=new RectF();
 final Typeface face=Typeface.create("sans-serif-medium",Typeface.NORMAL);
 static final int[] CLOUDS={34,318,86,247,8};
 static final int[] EDGES={-1,1};
 ValueAnimator motion;
 float t=.38f;
 float entered=1;
 boolean visible;
 static int sky(boolean dark,int page){
  if(dark)return 0xff0d1b20;
  return page==2?0xffffe2cc:page==1?0xffd5e8fc:0xffcfede9;
 }
 WelcomeArt(Main a,int step){
  super(a,false,0);page=step;
  if(ValueAnimator.areAnimatorsEnabled()){t=0;entered=0;}
  day=page==0?badge(a,R.drawable.logo,320,320):null;
  whale=page==0?badge(a,Vault.active(a)==Provider.DEEP?R.drawable.deepseek_mark:R.drawable.i_magic,272,200):null;
  button=a.getDrawable(step==1?R.drawable.scan:R.drawable.camera_tile);
  setContentDescription(new String[]{"拾日连接 "+Vault.name(a),"动画演示下拉控制中心，点击截图记日程","动画演示下拉控制中心，点击拍照记日程","日出湖面，帆船启航"}[page]);
  setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
 }
 // Preserve fine edges when Android's vector rasterizer encounters a rotating matrix.
 static Drawable badge(Main a,int resource,int width,int height){
  Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
  Drawable d=a.getDrawable(resource);d.setBounds(0,0,width,height);d.draw(new Canvas(bitmap));
  BitmapDrawable b=new BitmapDrawable(a.getResources(),bitmap);b.setFilterBitmap(true);return b;
 }
 void animateIfVisible(){
  if(!visible||!isAttachedToWindow()||!hasWindowFocus()||!ValueAnimator.areAnimatorsEnabled()){
   if(motion!=null){motion.cancel();motion=null;}
   if(!ValueAnimator.areAnimatorsEnabled()){t=.38f;entered=1;invalidate();}
   return;
  }
  if(motion!=null)return;
  int duration=page==1||page==2?5500:9200;
  long resume=Math.round(t*duration);
  motion=ValueAnimator.ofFloat(0,1);motion.setDuration(duration);
  motion.setInterpolator(new LinearInterpolator());motion.setRepeatCount(ValueAnimator.INFINITE);
  motion.addUpdateListener(anim->{
   t=(float)anim.getAnimatedValue();
   entered=Math.max(entered,ease(anim.getCurrentPlayTime(),0,490));
   invalidate();
  });motion.start();motion.setCurrentPlayTime(resume);
 }
 public void onVisibilityAggregated(boolean yes){super.onVisibilityAggregated(yes);visible=yes;animateIfVisible();}
 public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);animateIfVisible();}
 protected void onDetachedFromWindow(){visible=false;animateIfVisible();super.onDetachedFromWindow();}
 static float ease(float x,float start,float end){
  float p=Math.max(0,Math.min(1,(x-start)/(end-start)));return p*p*(3-2*p);
 }
 static float sin(float turns){return (float)Math.sin(turns*6.2831853);}
 void box(Canvas c,float l,float top,float r,float b,float radius,int col){
  fill(col);c.drawRoundRect(l,top,r,b,radius,radius,p);
 }
 void disk(Canvas c,float x,float y,float r,int col){fill(col);c.drawCircle(x,y,r,p);}
 void pen(float size,int color){fill(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(size);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
 void clip(Canvas c,float x,float y,float r,float b,float round){
  area.set(x,y,r,b);mask.reset();mask.addRoundRect(area,round,round,Path.Direction.CW);c.clipPath(mask);
 }
 void sprite(Canvas c,Drawable d,int x,int y,int w,int h){
  d.setBounds(x,y,x+w,y+h);d.draw(c);
 }
 void word(Canvas c,String str,float x,float y,float size,int color){
  fill(color);p.setTypeface(face);p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);c.drawText(str,x,y,p);
 }
 void glint(Canvas c,float x,float y,float r,int color){
  float s=r*(.8f+.2f*sin(t*3+x*.19f));
  fill(color);path.reset();path.moveTo(x,y-s*1.26f);path.quadTo(x,y,x+s,y);path.quadTo(x,y,x,y+s*1.26f);
  path.quadTo(x,y,x-s,y);path.quadTo(x,y,x,y-s*1.26f);c.drawPath(path,p);
 }
 protected void onDraw(Canvas c){
  if(getHeight()==0||getWidth()==0)return;
  float h=getHeight(),w=getWidth();
  c.save();c.scale(w/400f,h/360f);panorama(c);c.restore();
  float unit=Math.min(w/400,h/355);
  c.save();c.translate(w/2,h*(page==0?.439f:page==3?.535f:.56f)+(1-entered)*unit*19);c.scale(unit,unit);
  if(page==0)pair(c);else if(page==3)sail(c);else device(c,page==2);
  c.restore();
 }
 void panorama(Canvas c){
  boolean peach=page==2;
  grad(sky(dark,page),dark?(peach?0xffAA7878:0xff458689):peach?0xfffff3d8:0xfffff8dd,0,235);c.drawRect(0,0,400,360,p);
  if(dark){
   for(int i=0;i<46;i++)disk(c,(i*113+7)%399,(i*i*7+15)%217,.45f+(i%3)*.23f,white(130+(int)(54*sin(t+i*.4f))));
  }
  float x=page==0?200:page==1?303:page==2?87:209;
  float y=page==0?233:page==3?163:157;
  float radius=page==3?65:page==0?23:39;
  y+=sin(t)*3;
  float ratio=(getHeight()/360f)/(getWidth()/400f);
  c.save();c.translate(x,y);c.scale(Math.min(ratio,1),Math.min(1/ratio,1));c.translate(-x,-y);
  disk(c,x,y,radius+24,white(dark?13:52));disk(c,x,y,radius+11,white(dark?22:107));
  grad(dark?0xffD2F5FA:0xffffaf43,dark?0xff8fc7d2:0xffffe697,(int)(y-radius),(int)(y+radius));c.drawCircle(x,y,radius,p);
  c.restore();
  for(int i=0;i<5;i++){
   float cx=CLOUDS[i]+sin(t+.15f*i)*9;
   float cy=112+i*27;
   box(c,cx-44,cy,cx+26,cy+3,3,white(dark?40:152));box(c,cx+9,cy+6,cx+53,cy+8,3,white(dark?33:114));
  }
  if(!dark){
   float dx=sin(t)*7;bird(c,68+dx,169,.79f);bird(c,48+dx,156,.52f);
   bird(c,335-dx,115,.56f);bird(c,353-dx,102,.73f);
  }
  int distant=dark?0xff426879:peach?0xffdda08a:0xff9ccfc3;
  fill(distant);path.reset();path.moveTo(0,201);path.cubicTo(52,177,68,239,106,219);path.cubicTo(169,184,186,252,252,226);
  path.cubicTo(343,187,357,240,400,181);path.lineTo(400,281);path.lineTo(0,281);c.drawPath(path,p);
  grad(dark?0xff295269:peach?0xffb8837b:0xff70b5ab,dark?0xff689198:0xffbbdfcc,196,264);
  path.reset();path.moveTo(0,229);path.cubicTo(41,213,60,241,119,229);path.cubicTo(157,218,184,254,247,238);
  path.cubicTo(292,226,353,252,400,211);path.lineTo(400,289);path.lineTo(0,289);c.drawPath(path,p);
  grad(dark?0xff77ABAB:peach?0xffffdca8:0xffffe5a6,dark?0xff173f55:0xff53B5AB,244,316);
  c.drawRect(0,244,400,360,p);
  for(int i=0;i<18;i++){
   float r=4+(i*13%18),dx=x+sin(i*.33f+t)*9+(i*37%21)-10;
   box(c,dx-r,246+i*3.4f,dx+r,247.6f+i*3.4f,2,white(177-i*7));
  }
  int far=dark?0xff1F4755:peach?0xff8D706C:0xff419b90;
  fill(far);path.reset();path.moveTo(0,212);path.cubicTo(33,209,62,255,119,249);path.quadTo(148,247,177,258);path.lineTo(0,258);c.drawPath(path,p);
  path.reset();path.moveTo(400,191);path.cubicTo(358,206,359,241,301,245);path.quadTo(282,247,266,254);path.lineTo(400,254);c.drawPath(path,p);
  for(int i=0;i<16;i++){pine(c,4+i*5,216+2.21f*i,.46f+i%3*.2f,far);pine(c,386-i*4,201+i*2.99f,.52f+(i*13%5)*.14f,far);}
  int front=dark?0xff123244:peach?0xff475d63:0xff176e69;
  grad(dark?0xff23505d:peach?0xff826b62:0xff2c9183,front,228,304);path.reset();
  path.moveTo(0,226);path.cubicTo(66,235,129,291,210,305);path.cubicTo(255,311,331,255,400,237);path.lineTo(400,360);path.lineTo(0,360);c.drawPath(path,p);
  for(int i=0;i<17;i++){
   pine(c,i*5,243+i*2,.61f+(i*7%6)*.24f,front);pine(c,400-i*5,253+i*2.3f,.57f+(i*5%4)*.48f,front);
  }
  fill(front);c.drawOval(-210,245,215,486,p);c.drawOval(173,270,510,463,p);
  fill(dark?0xff0c2735:0xff125956);c.drawOval(-148,284,336,479,p);c.drawOval(106,306,570,478,p);
  for(int i=0;i<15;i++){
   float xx=i*7;float yy=285+i*1.24f;pine(c,xx,yy,.7f+(i*3%7)*.21f,dark?0xff0c2735:0xff125956);
  }
 }
 void pair(Canvas c){
  int pale=dark?0x7763B7B4:0xb3FFFFFF;
  c.save();c.rotate(-12);pen(1.2f,pale);c.drawOval(-158,-59,158,59,p);
  float u=t;
  disk(c,158*sin(u+.25f),59*sin(u),4,0xffffb652);disk(c,158*sin(u+.75f),-59*sin(u),3,0xff47b2a9);c.restore();
  glint(c,21,-60,11,0xffffb33c);glint(c,-128,42,9,0xfffdb446);glint(c,118,-46,8,Color.WHITE);
  glint(c,41,55,7,dark?0xff8ce6cc:0xff26938a);
  for(int i=0;i<2;i++){
   int side=i==0?-1:1;c.save();c.translate(side*(75+24*(1-entered)),side*sin(t)*4);c.rotate(side*(8+1.7f*sin(t)+7*(1-entered)));
   for(int j=6;j>0;j--)box(c,-46-j,5-45-j*.5f,46+j,54+j,24+j,0x08144649);
   box(c,-46,-42,46,51,24,0xffb9d6d4);box(c,-46,-46,46,46,24,0xfffcffff);
   if(i==0){c.save();clip(c,-42,-42,42,42,21);sprite(c,day,-42,-42,84,84);c.restore();}
   else sprite(c,whale,-34,-25,68,50);
   c.restore();
  }
  pen(3.2f,dark?0xffd6f7ed:0xff267570);c.drawLine(-7,-7,7,7,p);c.drawLine(-7,7,7,-7,p);
 }
 void sail(Canvas c){
  glint(c,-76,-66,12,Color.WHITE);glint(c,76,-15,8,0xffFFBB46);glint(c,58,-87,9,Color.WHITE);
  c.translate(5+sin(t)*5,79+sin(t*2)*1.9f);c.rotate(1.65f*sin(t*2));
  box(c,-48,11,48,13,1,0x721C6871);box(c,-35,17,21,19,1,0x88FFFFFF);
  shape(c,0xff134b53,-46,-4,48,-4,32,9,-32,9);
  box(c,-46,-5,48,-1,1,0xfff6a442);
  pen(2,0xff27545a);c.drawLine(0,0,0,-118,p);
  shape(c,0xffee714d,0,-118,28,-111+sin(t*3)*2,0,-103);
  fill(0xffF8FEFA);path.reset();path.moveTo(-4,-106);path.quadTo(-18,-54,-45,-13);path.quadTo(-27,-17,-4,-10);path.close();c.drawPath(path,p);
  fill(0xffffab43);path.reset();path.moveTo(4,-88);path.quadTo(32,-57,40,-10);path.quadTo(21,-15,4,-10);path.close();c.drawPath(path,p);
  shape(c,0xfffa813e,5,-25,34,-35,36,-28,5,-18);
  glint(c,-64,0,7,Color.WHITE);glint(c,69,12,6,Color.WHITE);
 }
 void device(Canvas c,boolean photo){
  int active=photo?0xffc9733e:0xff08796d;
  float slide=ease(t,.035f,.16f)-ease(t,.49f,.58f),tap=ease(t,.29f,.39f);
  float show=ease(t,.66f,.76f)-ease(t,.93f,1f);
  c.translate(0,1.8f*sin(t));glint(c,107,-62,10,Color.WHITE);glint(c,-108,-27,8,0xffffb652);
  box(c,-84,-128,84,178,30,0x1b0c3941);
  box(c,-81,-131,81,176,29,0xff16383e);
  box(c,-83,-76,-79,-40,2,0xff446268);box(c,79,-52,83,-18,2,0xff446268);
  c.save();clip(c,-75,-125,75,170,23);
  grad(photo?0xffffecd0:0xffd8ebe6,0xffBFE1D9,-124,52);c.drawRect(-75,-125,75,165,p);
  // A fictional invitation, never a capture of the user's screen.
  if(photo){
   disk(c,32,-28,29,0xfffaac4f);
   fill(0xff63ada7);c.drawOval(-128,4,34,127,p);fill(0xff1a726f);c.drawOval(-8,-2,134,134,p);
   word(c,"山野音乐会",0,-72,17,0xff174d43);word(c,"周六   16:00",0,-52,11,0xff174d43);
   pen(2,Color.WHITE);
   for(int i:EDGES)for(int j:EDGES){
    int x=62*i,y=-25+68*j;c.drawLine(x,y,x-9*i,y,p);c.drawLine(x,y,x,y-9*j,p);
   }
   disk(c,0,82,17,Color.WHITE);pen(2,Color.WHITE);c.drawCircle(0,82,21,p);
  }else{
   word(c,"小组讨论",0,-81,13,0xff18443f);
   box(c,-63,-60,43,-25,11,Color.WHITE);word(c,"明天下午见！",-10,-39,11,0xff18443f);
   box(c,-45,-15,63,20,11,0xffa4dec6);word(c,"好，三点见。",9,6,11,0xff18443f);
   box(c,-66,68,66,96,12,Color.WHITE);
  }
  if(slide>0){
   c.save();c.translate(0,-296*(1-slide));
   grad(0xff243e48,0xff56807f,-125,120);c.drawRect(-75,-125,75,171,p);
   box(c,-61,-91,61,-63,14,0x30ffffff);disk(c,-47,-77,7,0xffF8CA68);box(c,-31,-79,35,-75,2,0x88ffffff);
   for(int i=0;i<6;i++){
    float x=i%3*46-46,y=i/3*48-29;
    if(i==1){
     disk(c,x,y,19,photo?0xffffae57:0xff69e7c5);sprite(c,button,-13,-42,26,26);
    }else{
     disk(c,x,y,18,0x32ffffff);pen(1.8f,0xc8f5fffb);
     if(i==0){c.drawArc(x-9,y-4,x+9,y+12,217,106,false,p);c.drawArc(x-6,y,x+6,y+10,221,98,false,p);disk(c,x,y+5,1.5f,Color.WHITE);}
     if(i==2){c.drawCircle(x,y,7,p);c.drawLine(x,y,x,y-4,p);c.drawLine(x,y,x+3,y+2,p);}
     if(i==3){c.drawRoundRect(x-6,y-5,x+6,y+6,2,2,p);c.drawLine(x-3,y-7,x-3,y-4,p);c.drawLine(x+3,y-7,x+3,y-4,p);}
     if(i==4){c.drawCircle(x,y,6,p);c.drawLine(x-8,y,x+8,y,p);}
     if(i==5){c.drawLine(x-5,y,x+5,y,p);c.drawLine(x,y-5,x,y+5,p);}
    }
   }
   box(c,-62,55,62,91,10,0x21FFFFFF);
   disk(c,-45,73,9,0x94ffffff);
   box(c,-28,67,38,71,2,0x8bffffff);box(c,-28,76,15,79,2,0x6bffffff);
   box(c,-16,104,16,107,2,0x95ffffff);
   c.restore();
  }
  box(c,-19,-118,19,-109,5,0xff132e33);
  if(t>.52f&&t<.71f){
   float y=-100+ease(t,.52f,.71f)*174;
   box(c,-75,y-1,75,y+1,1,0xff28d9bb);
  }
  c.restore();
  if(t<.16f){
   float y=-104+slide*100;
   float r=ease(t,0,.035f)-ease(t,.12f,.16f);
   disk(c,37,y,13*r,0x66FFFFFF);disk(c,37,y,7*r,0xffFFFFFF);
  }
  float label=ease(t,.15f,.225f)-ease(t,.46f,.54f);
  if(label>0){
   c.save();c.translate(1,-30);c.scale(label,label);c.translate(35,3);
   box(c,-63,-26,107,31,18,0x3315383d);box(c,-63,-30,107,25,18,Color.WHITE);
   disk(c,-35,-3,20,active);int size=photo?12:16;sprite(c,button,-35-size,-3-size,2*size,2*size);
   word(c,photo?"拍照记日程":"截图记日程",45,4,17,0xff153C36);
   if(t>.29f&&t<.39f){
    disk(c,-35,-3,13,0x50FFFFFF);pen(2.6f,white((int)(215*(1-tap))));c.drawCircle(-35,-3,16+30*tap,p);
   }
   c.restore();
  }
  if(show>0){
   c.save();c.translate(0,20+34*(1-show));c.scale(show,show);
   box(c,-109,-38,109,45,21,0x2210363A);box(c,-109,-42,109,40,21,Color.WHITE);
   box(c,-93,-25,-46,24,13,0xffd9f3e9);word(c,photo?"周六":"明天",-70,5,15,0xff096b5f);
   word(c,photo?"山野音乐会":"小组讨论",6,-6,15,0xff133835);word(c,photo?"16:00":"15:00",6,15,14,0xff077870);
   disk(c,78,0,13,0xff007364);pen(2.3f,Color.WHITE);c.drawLine(71,0,76,5,p);c.drawLine(76,5,85,-5,p);
   c.restore();
  }
 }
}
