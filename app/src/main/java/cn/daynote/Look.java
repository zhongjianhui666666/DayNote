package cn.daynote;
import android.app.AlertDialog;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.net.Uri;
import java.io.*;
import java.util.function.Consumer;

/** Local appearance preferences are independent of the recognition account and event archive. */
final class Look {
 static final int CUSTOM=3, PICK=14;
 static final String[] modes={"跟随系统","浅色","深色"},scenes={"湖畔轻舟","松林小屋","海岸灯塔","我的图片"};
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("appearance",0);}
 static boolean isDark(Context c){
  int mode=prefs(c).getInt("mode",0);
  return mode==2||mode==0&&(c.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
 }
 static int art(Context c){return prefs(c).getInt("art",0);}
 static int sky(Context c){return sky(art(c),isDark(c));}
 static int sky(int art,boolean night){
  if(art==CUSTOM)return night?0xff0D1B20:0xffF3F6F5;
  if(night)return art==1?0xff111F38:art==2?0xff20213D:0xff112837;
  return art==1?0xffD4E7FA:art==2?0xffFFE1CB:0xffCFEBEA;
 }
 static File file(Context c){return new File(c.getFilesDir(),"wallpaper.jpg");}
 private static volatile Bitmap cached;
 static void load(Context c,Consumer<Bitmap> show){
  Bitmap b=cached;
  if(b!=null){show.accept(b);return;}
  File f=file(c);
  Photos.pool.execute(()->{
   try{
    Bitmap image=Photos.decode(f,2200);
    new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{
     if(!f.isFile())return;
     if(cached==null)cached=image;
     show.accept(cached);
    });
   }catch(Exception ignored){}
  });
 }
 static synchronized void save(Context c,InputStream input)throws IOException{
  File tmp=Archive.create(c.getCacheDir()),next=new File(c.getFilesDir(),"wallpaper.new");
  try{
   Archive.copy(input,tmp);
   Bitmap image=Photos.decode(tmp,2200);
   try(FileOutputStream out=new FileOutputStream(next)){
    if(!image.compress(Bitmap.CompressFormat.JPEG,92,out))throw new IOException();
    out.getFD().sync();
   }
   if(!next.renameTo(file(c)))throw new IOException();
   cached=image;
   prefs(c).edit().putInt("art",CUSTOM).apply();
  }finally{tmp.delete();next.delete();}
 }
 static void choose(Main a){
  try{a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),PICK);}
  catch(Exception ex){a.toast("无法打开图片选择器");}
 }
 static void selected(Main a,Uri uri){
  Photos.pool.execute(()->{
   try(InputStream in=a.getContentResolver().openInputStream(uri)){
    save(a,in);
    a.runOnUiThread(()->{if(!a.isDestroyed()&&!a.isFinishing()){if(a.mode.equals("appearance"))open(a);else if(a.mode.equals("home"))a.home();a.toast("已应用背景图片");}});
   }catch(Exception|OutOfMemoryError ex){a.runOnUiThread(()->a.toast("读取失败，请换一张图片试试"));}
  });
 }
 static void paint(Canvas c,Bitmap b,int w,int h,boolean dark){
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  float scale=Math.max(w/(float)b.getWidth(),h/(float)b.getHeight());
  float x=(w-b.getWidth()*scale)/2,y=(h-b.getHeight()*scale)/2;
  c.drawBitmap(b,null,new RectF(x,y,w-x,h-y),p);
  int solid=dark?0xff0D1B20:0xffF3F6F5;
  p.setShader(new LinearGradient(0,0,w*.8f,0,solid,solid&0x00FFFFFF,Shader.TileMode.CLAMP));
  c.drawRect(0,0,w,h,p);
 }
 static void wallpaper(Main a){
  LinearLayout stage=a.stage;
  load(a,b->{
   if(stage!=a.stage||a.isDestroyed()||art(a)!=CUSTOM)return;
   stage.setBackground(new Drawable(){
    public void draw(Canvas c){
     int w=getBounds().width(),h=getBounds().height();
     float scale=Math.max(w/(float)b.getWidth(),h/(float)b.getHeight());
     float x=(w-b.getWidth()*scale)/2,y=(h-b.getHeight()*scale)/2;
     Paint p=new Paint(Paint.FILTER_BITMAP_FLAG);
     c.drawBitmap(b,null,new RectF(x,y,w-x,h-y),p);
     int clear=a.paper&0xffffff;
     p.setShader(new LinearGradient(0,0,0,h,new int[]{a.paper,clear|0x38000000,clear|0x71000000,clear|0xDC000000,clear|0xB5000000},new float[]{0,.10f,.26f,.52f,1},Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);
     p.setShader(new LinearGradient(0,0,w*.72f,0,new int[]{clear|0xFC000000,clear|0xE8000000,clear},new float[]{0,.46f,1},Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);
    }
    public void setAlpha(int v){}
    public void setColorFilter(ColorFilter f){}
    public int getOpacity(){return PixelFormat.OPAQUE;}
   });
  });
 }
 static void open(Main a){
  a.mode="appearance";LinearLayout l=a.page();a.header(l,"外观与背景",a::settings);
  LinearLayout row=a.box(true);l.addView(row);a.bg(row,a.white,18);a.pad(row,5,5);
  int mode=prefs(a).getInt("mode",0);
  for(int i=0;i<3;i++){
   final int value=i;
   TextView t=a.button(modes[i],mode==i?a.green:0,()->{
    if(mode==value)return;
    prefs(a).edit().putInt("mode",value).apply();WeekWidget.refresh(a);a.recreate();
   });
   a.pad(t,3,7);a.flex(row,t);
  }
  a.gap(l,22);l.addView(a.label("首页背景",18,a.ink));a.gap(l,10);
  boolean photo=file(a).exists();
  for(int i=0;i<4;i+=2){
   LinearLayout pair=a.box(true);l.addView(pair);
   for(int j=0;j<2;j++){
    final int id=i+j;
    if(j==1)a.gap(pair,12);
    LinearLayout tile=a.box(false);a.flex(pair,tile);
    GradientDrawable edge=a.shape(a.white,18);if(id==art(a))edge.setStroke(a.dp(2),a.green);tile.setBackground(edge);a.pad(tile,4,4);
    if(id==CUSTOM&&!photo){
     TextView add=a.strong("选择照片",14,a.green);a.bg(add,a.mint,14);a.iconText(add,R.drawable.i_plus,a.green,18);add.setGravity(Gravity.CENTER);tile.addView(add,-1,a.dp(82));
    }else{
     Scene thumb=new Scene(a,false,id);a.bg(thumb,a.tint,14);thumb.setClipToOutline(true);tile.addView(thumb,-1,a.dp(82));thumb.rise();
    }
    LinearLayout name=a.box(true);a.pad(name,9,10);tile.addView(name);
    a.flex(name,a.strong(scenes[id],13,a.ink));
    if(id==art(a))name.addView(a.icon(R.drawable.i_check,a.green,18,"当前背景"));
    a.touch(tile,18,()->{
     if(id==CUSTOM&&!photo){choose(a);return;}
     if(art(a)==id)return;
     prefs(a).edit().putInt("art",id).apply();open(a);
    });
   }
   a.gap(l,12);
  }
  if(photo){
   LinearLayout r=a.box(true);l.addView(r);
   a.flex(r,a.button("更换图片",a.white,()->choose(a)));a.gap(r,10);
   a.flex(r,a.button("移除图片",a.white,()->new AlertDialog.Builder(a).setMessage("仅移除拾日里的背景副本，相册照片会保留。").setNegativeButton("取消",null).setPositiveButton("移除",(d,v)->{
    if(!file(a).delete()&&file(a).exists()){a.toast("移除失败");return;}
    if(art(a)==CUSTOM)prefs(a).edit().putInt("art",0).apply();cached=null;open(a);
   }).show()));a.gap(l,14);
  }
  l.addView(a.label("插画随明暗模式变化。自选图片仅保存在本机，不参与日程识别。",13,a.muted));
  a.dock(a.primary("查看首页",a::home));
 }
}
