package cn.daynote;

import android.animation.ValueAnimator;
import android.app.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import java.time.*;
import java.util.Locale;

/** Common type scale, touch feedback, insets and fixed action rail. */
abstract class Shell extends Activity {
 boolean dark;
 int ink=0xff163532,green=0xff006E60,muted=0xff58716D,paper=0xffF3F6F5,
  mint=0xffDDF3EA,white=Color.WHITE,red=0xffAB4236,line=0xffE1EAE6,tint=0xffEEF4F1,
  amber=0xff9B550D,cream=0xffFFF0D8;
 protected void onCreate(Bundle state){
  dark=Look.isDark(this);
  if(dark){
   setTheme(this instanceof Snap?R.style.NightGlass:R.style.Night);
   ink=0xffE6F3F1;green=0xff80E0C2;muted=0xffA2BCB9;paper=0xff0D1B20;white=0xff172B32;
   mint=0xff20453F;red=0xffFFADA0;line=0xff2C444A;tint=0xff223A42;amber=0xffFFD085;cream=0xff453525;
  }
  super.onCreate(state);
 }
 static final int MATCH=-1,WRAP=-2;
 static final PathInterpolator EASE=new PathInterpolator(.2f,.82f,.25f,1f);
 static final String[] repeats={"不重复","每天","每周","每月","每年"},alerts={"不提醒","开始时","提前 10 分钟","提前 30 分钟","提前 1 小时","提前 1 天"};
 static final int[] mins={-1,0,10,30,60,1440};
 LinearLayout stage,rail;
 ScrollView scroller;
 int dp(int d){return Math.round(getResources().getDisplayMetrics().density*d);}
 int widthDp(){return getResources().getConfiguration().screenWidthDp;}
 static String weekday(LocalDate d){return "周"+"一二三四五六日".charAt(d.getDayOfWeek().getValue()-1);}
 static String date(LocalDate d){
  return (d.getYear()==LocalDate.now().getYear()?"":d.getYear()+"年")+d.getMonthValue()+"月"+d.getDayOfMonth()+"日  "+weekday(d);
 }
 static String eventTime(Event e){
  if(e.undated)return "待办 · 日期待定";
  if(e.all)return !e.slot.isEmpty()?e.slot:e.noClock?"时间待定":"全天";
  return e.start.toLocalTime()+" – "+(e.start.toLocalDate().equals(e.end.toLocalDate())?"":e.end.getMonthValue()+"/"+e.end.getDayOfMonth()+" ")+e.end.toLocalTime();
 }
 static String bare(String title){return title.replaceFirst("^(【(暂定|备选|待确认)】)+","");}
 static String tagOf(Event e){return e.backup||e.title.startsWith("【备选】")?"备选":e.title.startsWith("【暂定】")?"暂定":e.title.startsWith("【待确认】")?"待确认":"";}
 LinearLayout box(boolean horiz){
  LinearLayout l=new LinearLayout(this);l.setOrientation(horiz?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
  l.setGravity(horiz?Gravity.CENTER_VERTICAL:Gravity.TOP);l.setBaselineAligned(false);return l;
 }
 void pad(View v,int x,int y){p(v,x,y,x,y);}
 void p(View v,int l,int t,int r,int b){v.setPadding(dp(l),dp(t),dp(r),dp(b));}
 void gap(LinearLayout l,int h){l.addView(new Space(this),dp(h),dp(h));}
 void flex(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,WRAP,1));}
 void spacer(LinearLayout row){flex(row,new Space(this));}
 void rule(LinearLayout col){View v=new View(this);v.setBackgroundColor(line);col.addView(v,MATCH,Math.max(1,dp(1)/2));}
 GradientDrawable shape(int color,int radius){
  GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;
 }
 void bg(View v,int c,int r){v.setBackground(shape(c,r));}
 void raised(View v,int r,int elevation){
  bg(v,white,r);v.setElevation(dp(elevation));
  if(Build.VERSION.SDK_INT>=28){v.setOutlineSpotShadowColor(dark?0xff000000:0xff8AA39A);v.setOutlineAmbientShadowColor(dark?0xff000000:0xff8AA39A);}
 }
 LinearLayout card(LinearLayout parent,int x,int y){
  LinearLayout c=box(false);raised(c,22,2);pad(c,x,y);parent.addView(c);return c;
 }
 void touch(View v,int r,Runnable action){
  v.setForeground(new RippleDrawable(ColorStateList.valueOf(dark?0x388BDAC8:0x20116A60),null,shape(white,r)));
  v.setOnClickListener(a->action.run());
 }
 LinearLayout railAction(int glyph,String name,String description,boolean primary,Runnable action){
  LinearLayout row=box(true);row.setGravity(Gravity.CENTER);row.setMinimumHeight(dp(51));
  TextView label=strong(name,primary?16:14,primary?white:green);
  iconText(label,glyph,primary?white:green,primary?22:21);pad(label,1,7);row.addView(label,WRAP,WRAP);
  if(primary)bg(row,green,19);
  row.setContentDescription(description);
  touch(row,19,action);return row;
 }
 TextView label(String s,int size,int color){
  TextView t=new TextView(this);t.setIncludeFontPadding(false);t.setText(s);t.setTextSize(size);t.setTextColor(color);
  t.setGravity(Gravity.CENTER_VERTICAL);t.setLineSpacing(dp(2),1);t.setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);
  if(size>=19)t.setTypeface(Typeface.DEFAULT_BOLD);
  t.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);return t;
 }
 TextView strong(String s,int size,int color){TextView t=label(s,size,color);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;}
 void limit(TextView v,int n){v.setMaxLines(n);v.setEllipsize(TextUtils.TruncateAt.END);}
 TextView tag(String s,int fg,int fill){
  TextView t=strong(s,11,fg);bg(t,fill,8);pad(t,8,4);t.setGravity(Gravity.CENTER);return t;
 }
 TextView button(String s,int color,Runnable action){
  TextView t=strong(s,14,color==green||color==ink?white:green);
  t.setGravity(Gravity.CENTER);t.setMinHeight(dp(46));pad(t,12,8);bg(t,color,15);
  touch(t,15,action);return t;
 }
 TextView primary(String s,Runnable action){
  TextView t=button(s,green,action);t.setTextSize(16);t.setMinHeight(dp(54));bg(t,green,18);
  t.setTypeface(Typeface.create("sans-serif-medium",0));return t;
 }
 Drawable glyph(int res,int color,int size){
  Drawable d=getDrawable(res).mutate();d.setTint(color);d.setBounds(0,0,dp(size),dp(size));return d;
 }
 void iconText(TextView v,int id,int color,int size){
  v.setCompoundDrawables(glyph(id,color,size),null,null,null);v.setCompoundDrawablePadding(dp(6));
 }
 ImageView icon(int id,int color,int size,String desc){
  ImageView v=new ImageView(this);v.setImageDrawable(getDrawable(id));v.setColorFilter(color);
  v.setScaleType(ImageView.ScaleType.FIT_CENTER);v.setContentDescription(desc);
  v.setLayoutParams(new LinearLayout.LayoutParams(dp(size),dp(size)));return v;
 }
 ImageView tool(int res,String name,int fill,Runnable action){
  ImageView v=icon(res,fill==green?white:ink,44,name);pad(v,11,11);bg(v,fill,22);touch(v,22,action);return v;
 }
 EditText field(LinearLayout l,String hint,String value){
  EditText f=new EditText(this);f.setTextSize(15);f.setTextColor(ink);f.setHintTextColor(dark?muted:0xff6C817D);
  f.setSingleLine();f.setHint(hint);f.setContentDescription(hint);f.setText(value);f.setMinHeight(dp(50));
  bg(f,tint,14);pad(f,14,10);l.addView(f);return f;
 }
 void appear(View v,int delay,int offset){
  if(!ValueAnimator.areAnimatorsEnabled())return;
  v.setAlpha(0);v.setTranslationY(dp(offset));
  v.animate().translationY(0).alpha(1).setDuration(290).setStartDelay(delay).setInterpolator(EASE).start();
 }
 void pop(View v){
  if(!ValueAnimator.areAnimatorsEnabled())return;
  v.setScaleX(.88f);v.setScaleY(.88f);v.animate().setStartDelay(0).setDuration(220).scaleX(1f).scaleY(1f).setInterpolator(new OvershootInterpolator(1.2f)).start();
 }
 LinearLayout page(){return page(false);}
 LinearLayout page(boolean home){
  return page(home,home?Look.sky(this):paper);
 }
 LinearLayout page(boolean home,int topColor){
  stage=box(false);stage.setBackgroundColor(paper);
  ColorDrawable status=new ColorDrawable(topColor);
  if(Build.VERSION.SDK_INT>=35)stage.setOnApplyWindowInsetsListener((v,i)->{
    android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
    v.setPadding(a.left,a.top,a.right,a.bottom);
    status.setBounds(0,0,getResources().getDisplayMetrics().widthPixels,a.top);
    v.getOverlay().remove(status);v.getOverlay().add(status);v.invalidate();return i;
  });
  scroller=new ScrollView(this);scroller.setVerticalScrollBarEnabled(false);scroller.setFillViewport(true);
  scroller.setClipToPadding(false);scroller.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
  LinearLayout l=box(false);int margin=home?0:18;p(l,margin,home?0:10,margin,22);
  scroller.addView(l,MATCH,WRAP);
  stage.addView(scroller,new LinearLayout.LayoutParams(MATCH,0,1));
  rail=box(false);rail.setVisibility(View.GONE);stage.addView(rail);
  getWindow().setStatusBarColor(topColor);
  getWindow().setNavigationBarColor(paper);
  setContentView(stage);stage.requestApplyInsets();
  if(!home)appear(l,0,9);
  return l;
 }
 void dock(View content){
  rail.removeAllViews();rail.setVisibility(View.VISIBLE);p(rail,16,8,16,12);
  rail.addView(content,MATCH,WRAP);
 }
 LinearLayout header(LinearLayout parent,String title,Runnable close){
  LinearLayout h=box(true);parent.addView(h);
  h.addView(tool(R.drawable.i_back,"返回",white,close));gap(h,12);
  TextView t=label(title,21,ink);limit(t,1);flex(h,t);gap(parent,17);return h;
 }
 /** Compact bottom sheet with its own scroll area for the IME and enlarged fonts. */
 Dialog sheet(LinearLayout content){
  Dialog d=new Dialog(this,dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
  d.requestWindowFeature(Window.FEATURE_NO_TITLE);
  Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
  w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setDimAmount(.32f);
  w.setGravity(Gravity.BOTTOM);w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  FrameLayout root=new FrameLayout(this);
  ScrollView scroll=new ScrollView(this);
  scroll.setVerticalScrollBarEnabled(false);scroll.addView(content,MATCH,WRAP);
  GradientDrawable g=shape(white,0);float r=dp(28);g.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});
  scroll.setBackground(g);scroll.setClipToOutline(true);
  FrameLayout.LayoutParams params=new FrameLayout.LayoutParams(Math.min(dp(600),getResources().getDisplayMetrics().widthPixels),WRAP,Gravity.CENTER_HORIZONTAL|Gravity.BOTTOM);
  root.addView(scroll,params);
  View outside=new View(this);root.addView(outside,0,new FrameLayout.LayoutParams(MATCH,MATCH));outside.setOnClickListener(v->d.dismiss());
  scroll.setClickable(true);
  p(root,0,30,0,0);
  if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{
   android.graphics.Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
   v.setPadding(z.left,z.top+dp(12),z.right,z.bottom);return i;});
  d.setContentView(root);w.setLayout(MATCH,MATCH);
  d.setOnShowListener(x->{w.setLayout(MATCH,MATCH);appear(scroll,0,40);});return d;
 }
 LinearLayout sheetContent(){
  LinearLayout l=box(false);p(l,20,10,20,24);
  View handle=new View(this);bg(handle,dark?line:0xffD7E1DD,4);
  LinearLayout.LayoutParams h=new LinearLayout.LayoutParams(dp(38),dp(4));h.gravity=Gravity.CENTER_HORIZONTAL;
  l.addView(handle,h);gap(l,14);return l;
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
