package cn.daynote;

import android.animation.*;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** A layered illustration for the calendar masthead. Geometry uses a 400 x 200 artboard. */
final class Scene extends View {
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Path path=new Path();
 final boolean small;
 final boolean dark;
 final int art;
 Bitmap photo;
 float phase=1f;
 Scene(Context c,boolean small){this(c,small,Look.art(c));}
 Scene(Context c,boolean small,int choice){
  super(c);this.small=small;art=choice;dark=Look.isDark(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  if(art==Look.CUSTOM&&!small)Look.load(c,b->{photo=b;invalidate();});
 }
 void rise(){
  if(!ValueAnimator.areAnimatorsEnabled())return;
  ValueAnimator a=ValueAnimator.ofFloat(0f,1f);a.setDuration(920);a.setInterpolator(Shell.EASE);
  a.addUpdateListener(v->{phase=(float)v.getAnimatedValue();invalidate();});a.start();
 }
 void fill(int color){p.setStyle(Paint.Style.FILL);p.setColor(color);p.setShader(null);}
 void grad(int a,int b,int top,int bottom){p.setStyle(Paint.Style.FILL);p.setAlpha(255);p.setShader(new LinearGradient(0,top,0,bottom,a,b,Shader.TileMode.CLAMP));}
 void bird(Canvas c,float x,float y,float k){
  c.save();c.translate(x,y);c.scale(k,k);fill(0xff255A58);path.reset();
  path.moveTo(-9,-2);path.quadTo(-3,-3,0,1);path.quadTo(3,-5,10,-5);path.quadTo(3,-3,0,4);path.quadTo(-3,0,-9,-2);c.drawPath(path,p);c.restore();
 }
 void pine(Canvas c,float x,float y,float s,int col){
  c.save();c.translate(x,y);c.scale(s,s);fill(col);path.reset();
  path.moveTo(0,-22);path.lineTo(-3,-13);path.lineTo(-1.6f,-13);path.lineTo(-4.4f,-7);path.lineTo(-2.7f,-7);path.lineTo(-5.3f,-2);path.lineTo(5.3f,-2);path.lineTo(2.7f,-7);path.lineTo(4.4f,-7);path.lineTo(1.6f,-13);path.lineTo(3,-13);path.close();c.drawPath(path,p);c.drawRect(-.75f,-3,.75f,0,p);c.restore();
 }
 protected void onDraw(Canvas c){
  super.onDraw(c);
  if(small){drawPaper(c);return;}
  float sy=getHeight()/200f,sx=getWidth()/400f;
  if(photo!=null){Look.paint(c,photo,getWidth(),getHeight(),dark);return;}
  c.scale(sx,sy);
  if(dark||art==1||art==2){landscape(c,Math.min(1f,sy/sx),Math.min(1f,sx/sy));return;}
  grad(0xffCFEbea,0xffFFFAE8,0,148);c.drawRect(0,0,400,200,p);
  fill(white(68));c.drawRoundRect(245,74,312,77,3,3,p);c.drawRoundRect(350,84,410,86,2,2,p);
  c.save();c.translate(302,100+10*(1-phase));c.scale(Math.min(1f,sy/sx),Math.min(1f,sx/sy));
  fill(white(62));c.drawCircle(0,0,40,p);grad(0xffFFB94F,0xffFFE3A1,-27,27);c.drawCircle(0,0,29,p);c.restore();
  bird(c,236-8*phase,85-3*phase,.87f);bird(c,250-5*phase,76-4*phase,.60f);bird(c,251-6*phase,92,.47f);
  fill(white(92));c.drawRoundRect(277,94,330,96,2,2,p);c.drawRoundRect(309,99,352,101,2,2,p);
  // Distant mountains fade into a narrow band of sunlit water.
  grad(0xff86C6BE,0xffD2E6D3,98,150);path.reset();path.moveTo(0,148);
  path.cubicTo(48,137,88,155,142,130);path.cubicTo(178,110,186,135,222,119);
  path.cubicTo(250,103,249,108,274,118);path.cubicTo(299,130,324,102,346,104);
  path.cubicTo(380,107,391,88,400,89);path.lineTo(400,180);path.lineTo(0,180);path.close();c.drawPath(path,p);
  grad(0xff6FB6AF,0xffAED9C3,113,150);path.reset();path.moveTo(0,127);
  path.cubicTo(42,123,76,143,136,137);path.cubicTo(194,135,203,108,244,126);
  path.cubicTo(285,144,325,127,361,122);path.lineTo(400,100);path.lineTo(400,174);path.lineTo(0,174);path.close();c.drawPath(path,p);
  grad(0xffF8E9BC,0xff94D3C7,133,173);c.drawRect(0,133,400,199,p);
  fill(white(180));
  for(int i=0;i<9;i++){float x=295+(float)Math.sin(i*3.6)*8,y=134+i*3;c.drawRoundRect(x-14+i,y,x+14-i,y+1.3f,2,2,p);}
  // A pair of wooded headlands.
  grad(0xff348C82,0xff77B7A2,94,148);path.reset();path.moveTo(400,92);path.cubicTo(370,99,374,118,341,124);
  path.cubicTo(330,126,326,132,313,134);path.lineTo(400,135);path.close();c.drawPath(path,p);
  fill(0xff56A89B);path.reset();path.moveTo(0,122);path.cubicTo(60,114,99,153,169,135);path.cubicTo(213,125,223,142,262,143);
  path.lineTo(0,146);path.close();c.drawPath(path,p);
  for(int i=0;i<10;i++)pine(c,348+i*6,126-i*2.2f,.36f+.36f*(i%4)/3,0xff418F82);
  float drift=4*(1-phase);
  c.save();c.translate(274+drift,144);fill(0xff306B67);path.reset();path.moveTo(-9,0);path.lineTo(9,0);path.lineTo(6,3);path.lineTo(-6,3);path.close();c.drawPath(path,p);
  fill(0xffFFFCED);path.reset();path.moveTo(0,-18);path.lineTo(0,-1);path.lineTo(-8,-1);path.close();c.drawPath(path,p);fill(0xffE99041);
  path.reset();path.moveTo(1,-12);path.lineTo(7,-1);path.lineTo(1,-1);path.close();c.drawPath(path,p);c.restore();
  grad(0xff258878,0xff125B59,126,194);path.reset();path.moveTo(0,139);path.cubicTo(50,124,116,147,161,151);
  path.cubicTo(223,158,257,179,323,146);path.cubicTo(355,132,371,140,400,108);path.lineTo(400,200);path.lineTo(0,200);path.close();c.drawPath(path,p);
  for(int i=0;i<16;i++)pine(c,330+i*5,151-i*1.9f,.5f+.65f*(i%5)/4,0xff237E71);
  for(int i=0;i<11;i++)pine(c,8+i*6,143+i*.3f,.3f+.6f*(i%4)/3,0xff268373);
  fill(0xff12625D);path.reset();path.moveTo(0,147);path.cubicTo(102,142,85,179,197,174);path.cubicTo(279,170,319,164,400,130);path.lineTo(400,200);path.lineTo(0,200);path.close();c.drawPath(path,p);
 }
 void shape(Canvas c,int color,float... points){
  fill(color);path.reset();path.moveTo(points[0],points[1]);
  for(int i=2;i<points.length;i+=2)path.lineTo(points[i],points[i+1]);path.close();c.drawPath(path,p);
 }
 void landscape(Canvas c,float sx,float sy){
  boolean forest=art==1,coast=art==2;
  int horizon=dark?(forest?0xff537C96:coast?0xff976786:0xff397981):forest?0xfffff2dc:0xffffb796;
  grad(Look.sky(art,dark),horizon,0,155);c.drawRect(0,0,400,200,p);
  if(dark){
   for(int i=0;i<40;i++){
    fill(white(65+i%7*21));float x=(i*179+113)%398,y=(i*i*7+12)%103;
    c.drawCircle(x,y,.55f+i%4*.17f,p);
    if(i%7==0){c.drawRect(x-.35f,y-2.6f,x+.35f,y+2.6f,p);c.drawRect(x-2.5f,y-.3f,x+2.5f,y+.3f,p);}
   }
  }
  float sunX=forest?248:coast?254:300;
  c.save();c.translate(sunX,(forest?84:93)+15*(1-phase));c.scale(sx,sy);
  fill(white(24));c.drawCircle(0,0,43,p);fill(white(40));c.drawCircle(0,0,32,p);
  grad(dark?0xffE3F7FF:0xfffffff3,dark?0xffBCE1E8:0xffffdc81,-22,22);
  c.drawCircle(0,0,forest?17:23,p);c.restore();
  fill(white(dark?45:123));c.drawRoundRect(169,94,244,96,3,3,p);c.drawRoundRect(210,98,262,99,3,3,p);
  c.drawRoundRect(294,66,359,68,2,2,p);
  if(!dark){bird(c,198+10*phase,73,.68f);bird(c,183+12*phase,80,.46f);}
  if(forest){
   shape(c,dark?0xff375372:0xff92B4CD,0,121,38,117,127,133,177,103,189,108,232,88,249,107,276,95,316,129,400,106,400,181,0,181);
   shape(c,dark?0xff8DAEC6:0xffF6FBFC,199,103,232,88,249,107,234,98,231,103,225,97);
   shape(c,dark?0xff2B435D:0xff6792A5,0,124,99,139,136,137,174,122,195,125,261,113,282,120,358,92,400,90,400,180,0,180);
   for(int i=0;i<38;i++)pine(c,182+i*6,135-i*.60f,.42f+(i*7%5)*.12f,dark?0xff213A53:0xff457982);
   grad(dark?0xff8BAAC2:0xffF2FBFF,dark?0xff344E64:0xff93BECD,119,187);
   c.drawOval(-45,120,560,246,p);
   for(int i=0;i<6;i++)pine(c,344+i*11,126-i*.7f,1.25f+(i*3%5)*.35f,dark?0xff162E44:0xff245563);
   c.save();c.translate(306,128);fill(0x33465789);c.drawOval(-29,-3,37,4,p);
   shape(c,0xff925339,-22,0,-22,-18,-9,-32,4,-18,4,0);
   fill(0xff613733);c.drawRect(4,-19,26,0,p);c.drawRect(12,-36,17,-23,p);
   shape(c,0xff382F36,-27,-15,-9,-35,16,-35,31,-15,1,-15,-9,-28,-21,-15);
   shape(c,0xffFCFDFF,-28,-16,-10,-36,16,-36,31,-17,4,-17,-9,-32,-25,-15);
   fill(0xffffc16a);c.drawRect(-16,-13,-6,0,p);c.drawRect(8,-12,13,-5,p);c.drawRect(17,-12,22,-5,p);
   for(int i=0;i<4;i++){fill(white(142-32*i));c.drawCircle(15+i*i*.8f+2*phase,-40-4*i,2+i*.75f,p);}
   c.restore();
   fill(dark?0xff516E8A:0xffBDDCE6);c.drawOval(-40,137,353,220,p);c.drawOval(183,143,435,224,p);
   for(int i=0;i<18;i++)pine(c,i*8,146+i*.7f,.46f+i%5*.18f,dark?0xff152E40:0xff3B757F);
   for(int i=0;i<9;i++)pine(c,341+i*8,152-i*1.9f,.8f+i%4*.41f,dark?0xff112835:0xff235262);
  }else{
   shape(c,dark?0xff355269:0xffCB8377,0,114,52,121,77,128,154,117,202,129,232,127,260,132,297,122,315,127,393,106,400,110,400,157,0,155);
   grad(dark?0xff468090:0xffF4B284,dark?0xff102D46:0xff52868C,127,170);c.drawRect(0,127,400,200,p);
   for(int i=0;i<12;i++){
    fill(white(160-i*9));float x=sunX+(float)Math.sin(i*2.3+phase)*7,y=129+i*2;
    c.drawRoundRect(x-15+i,y,x+15-i,y+1.1f,2,2,p);
   }
   int ridge=dark?0xff1A3747:0xff635667;
   shape(c,ridge,0,120,51,129,88,128,134,137,199,141,231,151,0,162);
   shape(c,ridge,400,106,372,112,332,118,294,136,400,136);
   if(coast){
    c.save();c.translate(340,122);
    if(dark)shape(c,0x44fff3BD,-2,-45,-116,-62,-116,-33,-2,-37);
    shape(c,0xfffff1db,-10,0,-6,-37,6,-37,10,0);
    shape(c,0xffCB4B39,-9,-9,-8,-18,8,-18,9,-9);
    fill(ridge);c.drawRect(-10,-38,10,-35,p);c.drawRect(-7,-48,7,-37,p);
    fill(0xffffc75a);c.drawRect(-5,-46,5,-39,p);shape(c,0xffC84936,-10,-48,0,-56,10,-48);c.restore();
   }else{
    for(int i=0;i<14;i++)pine(c,332+i*5,123-i*1.1f,.6f+.27f*(i%4),ridge);
    c.save();c.translate(260-9*phase,143);shape(c,0xff153140,-11,0,10,0,7,4,-7,4);shape(c,0xfffff4d8,-10,-1,0,-23,0,-1);shape(c,0xffe58759,2,-15,9,-1,2,-1);c.restore();
   }
   shape(c,dark?0xff102733:0xff383F54,0,131,86,141,163,148,225,166,299,154,347,138,400,119,400,200,0,200);
  }
 }
 int white(int a){return Color.argb(a,255,255,255);}
 void drawPaper(Canvas c){
  float k=Math.min(getWidth()/133f,getHeight()/96f);
  c.translate((getWidth()-133*k)/2,(getHeight()-96*k)/2);c.scale(k,k);
  fill(dark?0xff1E403F:0xffE0F1EA);c.drawCircle(68,48,35,p);fill(0xffFFC064);c.drawCircle(95,24,10,p);
  fill(0xff68A599);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.6f);p.setPathEffect(new DashPathEffect(new float[]{4,4},0));
  path.reset();path.moveTo(1,66);path.cubicTo(23,85,48,59,32,55);path.cubicTo(19,53,24,89,62,59);c.drawPath(path,p);p.setPathEffect(null);
  c.translate(0,4*(1-phase));fill(0xff2B9885);path.reset();path.moveTo(36,42);path.lineTo(100,21);path.lineTo(76,71);path.lineTo(60,54);path.close();c.drawPath(path,p);
  fill(0xffB4E5D3);path.reset();path.moveTo(60,54);path.lineTo(100,21);path.lineTo(54,51);path.lineTo(54,66);path.close();c.drawPath(path,p);
  fill(0xff146A63);path.reset();path.moveTo(60,54);path.lineTo(65,59);path.lineTo(54,66);path.close();c.drawPath(path,p);
 }
}
