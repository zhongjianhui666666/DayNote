package cn.daynote;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.view.*;
import android.widget.*;
import static cn.daynote.Shell.*;

/** Screenshots are bundled local regions of the public controls, without any account records. */
final class KeyHelp {
 static final String URL="https://platform.deepseek.com/api_keys";
 static Dialog open(Main a){
  Dialog d=new Dialog(a,a.dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
  Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(a.paper));
  w.setStatusBarColor(a.paper);w.setNavigationBarColor(a.paper);
  LinearLayout root=a.box(false);root.setBackgroundColor(a.paper);
  if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{
   Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   v.setPadding(z.left,z.top,z.right,z.bottom);return i;
  });
  LinearLayout bar=a.box(true);a.p(bar,16,9,19,9);root.addView(bar);
  bar.addView(a.tool(R.drawable.i_back,"返回",a.white,d::dismiss));a.gap(bar,12);
  a.flex(bar,a.label("获取 API Key",21,a.ink));
  ImageView mark=new ImageView(a);mark.setImageResource(R.drawable.deepseek_mark);bar.addView(mark,a.dp(35),a.dp(27));
  ScrollView scroll=new ScrollView(a);scroll.setVerticalScrollBarEnabled(false);
  root.addView(scroll,new LinearLayout.LayoutParams(MATCH,0,1));
  int edge=Math.max(17,(a.widthDp()-526)/2);
  LinearLayout content=a.box(false);a.p(content,edge,8,edge,12);scroll.addView(content,MATCH,WRAP);
  TextView intro=a.label("API Key 是调用 DeepSeek 的个人密钥。识别图片会消耗你的 API 额度，手动记录无需密钥。",14,a.muted);
  a.pad(intro,3,2);intro.setLineSpacing(a.dp(3),1);content.addView(intro);a.gap(content,16);
  LinearLayout first=step(a,content,1,"打开密钥管理页","点下方按钮，登录 DeepSeek 开放平台。若没有直接进入 API keys，请从左上角菜单选择它。");
  shot(a,first,R.drawable.guide_portal,"开放平台左上角的菜单",0);
  shot(a,first,R.drawable.guide_menu,"选择 API keys",1);
  LinearLayout second=step(a,content,2,"找到创建按钮","在 API keys 页面点「创建 API key」。");
  shot(a,second,R.drawable.guide_create,"创建 API key 按钮",2);
  LinearLayout third=step(a,content,3,"给密钥取个名字","名称可以填「拾日」，选择所属项目，再点右下角的「创建」。");
  shot(a,third,R.drawable.guide_form,"密钥名称、所属项目和创建按钮",3);
  LinearLayout last=step(a,content,4,"复制并回到拾日","完整密钥仅在创建时显示。立即复制，回到拾日，粘贴到密钥框并保存。不要把密钥发给别人。");
  a.gap(last,10);LinearLayout key=a.box(true);a.bg(key,a.tint,13);a.pad(key,12,13);last.addView(key);
  key.addView(a.icon(R.drawable.i_lock,a.green,18,null));a.gap(key,9);a.flex(key,a.strong("sk-•••• •••• ••••",15,a.ink));key.addView(a.tag("示例",a.green,a.mint));
  a.gap(last,9);last.addView(a.button("返回拾日填写",a.mint,d::dismiss));
  LinearLayout foot=a.box(false);a.p(foot,edge,8,edge,12);root.addView(foot);
  TextView site=a.primary("打开 DeepSeek 开放平台",()->{
   try{a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(URL)).addCategory(Intent.CATEGORY_BROWSABLE));}
   catch(Exception err){a.toast("请在浏览器打开 "+URL);}
  });foot.addView(site);
  TextView domain=a.label("platform.deepseek.com",12,a.muted);domain.setGravity(Gravity.CENTER);a.p(domain,0,6,0,0);foot.addView(domain);
  d.setContentView(root);w.setLayout(MATCH,MATCH);
  d.setOnDismissListener(x->{if(a.keyHelp==d)a.keyHelp=null;});d.show();a.appear(content,0,12);return d;
 }
 static LinearLayout step(Main a,LinearLayout host,int n,String title,String desc){
  LinearLayout box=a.card(host,15,16);LinearLayout row=a.box(true);box.addView(row);
  TextView num=a.strong(""+n,14,a.white);num.setGravity(Gravity.CENTER);a.bg(num,a.green,16);
  row.addView(num,a.dp(28),a.dp(28));a.gap(row,9);a.flex(row,a.label(title,17,a.ink));
  a.gap(box,9);TextView caption=a.label(desc,14,a.muted);caption.setLineSpacing(a.dp(2),1);box.addView(caption);
  a.gap(host,13);return box;
 }
 static void shot(Main a,LinearLayout parent,int res,String alt,int part){
  a.gap(parent,10);
  Bitmap image=BitmapFactory.decodeResource(a.getResources(),res);
  ImageView v=new ImageView(a){
   final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
   protected void onDraw(Canvas c){
    super.onDraw(c);
    int[][] spots={{16,20,111,96},{38,12,312,98},{434,23,735,141},{671,575,881,696}};
    float s=getWidth()/(float)image.getWidth();
    int[] rect=spots[part];ink.setColor(0xffEA8732);ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(a.dp(2));
    c.drawRoundRect(rect[0]*s,rect[1]*s,rect[2]*s,rect[3]*s,(rect[3]-rect[1])*s*.45f,(rect[3]-rect[1])*s*.45f,ink);
   }
  };
  v.setAdjustViewBounds(true);v.setImageBitmap(image);v.setContentDescription(alt+"，点按放大");
  v.setScaleType(ImageView.ScaleType.FIT_CENTER);
  a.bg(v,Color.WHITE,13);v.setClipToOutline(true);parent.addView(v,MATCH,WRAP);
  a.touch(v,13,()->Viewer.show(a,null,alt,image));
 }
}
