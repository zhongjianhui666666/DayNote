package cn.daynote;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.text.*;
import java.time.*;
import java.util.*;
import java.io.*;

public class Main extends Base {
 LocalDate day=LocalDate.now();
 LocalDate lastToday=day;
 boolean month=true;
 int filter=-1;
 String mode="home";
 List<Event> events=new ArrayList<>();
 static final int GALLERY=4;
 boolean refreshed;
 LinearLayout agenda,calendar;
 TextView dateTitle;
 Scene sky;
 Welcome welcome;
 Dialog keyHelp;
 public void onCreate(Bundle b){
  super.onCreate(b);Archive.sweep(getCacheDir());WeekWidget.refresh(this);
  if(b!=null){
   day=LocalDate.ofEpochDay(b.getLong("day",day.toEpochDay()));month=b.getBoolean("month",true);
   restoreCamera(b);
   if(b.containsKey("welcome")){
    startWelcome(b.getBoolean("replay"),b.getInt("welcome"));
    if(b.getBoolean("help"))showKeyHelp();return;
   }
   if(b.getBoolean("help")){settings();showKeyHelp();return;}
   if(b.getBoolean("appearance")){Look.open(this);return;}
   if(b.getBoolean("week")){filter=b.getInt("filter",-1);week();return;}
   home();return;
  }
  route(getIntent());
 }
 protected void onSaveInstanceState(Bundle b){
  super.onSaveInstanceState(b);b.putLong("day",day.toEpochDay());b.putBoolean("month",month);
  b.putBoolean("appearance",mode.equals("appearance"));b.putBoolean("week",mode.equals("week"));b.putInt("filter",filter);
  if(welcome!=null){
   b.putInt("welcome",welcome.step);b.putBoolean("replay",welcome.replay);
  }
  b.putBoolean("help",keyHelp!=null&&keyHelp.isShowing());

 }
 protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);route(i);}
 void route(Intent i){
  boolean shortcut=i.getBooleanExtra("week",false)||i.getBooleanExtra("new",false)||i.hasExtra("date")||i.getBooleanExtra("setup",false);
  if(!shortcut){
   if(welcome!=null)return;
   if(Welcome.first(this)){startWelcome(false,Welcome.prefs(this).getInt("step",0));return;}
  }
  if(keyHelp!=null)keyHelp.dismiss();
  welcome=null;
  if(mode.equals("preview"))discard();
  if(i.getBooleanExtra("week",false)){filter=-1;week();return;}
  if(i.getBooleanExtra("new",false)){day=LocalDate.now();home();create();return;}
  try{day=LocalDate.parse(i.getStringExtra("date"));}catch(Exception ignored){}
  if(i.getBooleanExtra("setup",false)&&!Vault.ready(this))settings();else home();
 }
 protected void onResume(){
  super.onResume();
  LocalDate now=LocalDate.now();
  if(!lastToday.equals(now)&&day.equals(lastToday)&&mode.equals("home"))day=now;
  lastToday=now;
  if(refreshed&&mode.equals("home")&&calendar!=null){events=Event.read(this);drawDays(0);}
  if(refreshed&&mode.equals("week"))week();
  refreshed=true;
 }
 void startWelcome(boolean replay,int step){
  welcome=new Welcome(this,replay);welcome.show(step);
 }
 void showKeyHelp(){if(keyHelp==null||!keyHelp.isShowing())keyHelp=KeyHelp.open(this);}
 public void onBackPressed(){if(welcome!=null)welcome.back();else if(mode.equals("home"))super.onBackPressed();else if(mode.equals("appearance"))settings();else closePreview();}
 protected void onDestroy(){if(keyHelp!=null)keyHelp.dismiss();super.onDestroy();}
 void closePreview(){discard();home();}
 void done(LocalDate d){
  discard();
  if(mode.equals("week")){week();return;}
  if(d==null){inbox();return;}
  day=d;home();
 }
 void album(){
  try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),GALLERY);}
  catch(Exception ex){toast("未找到图片选择器");}
 }
 protected void onActivityResult(int request,int result,Intent data){
  if(request==Look.PICK){
   if(result==RESULT_OK&&data!=null&&data.getData()!=null)Look.selected(this,data.getData());
  }else if(request==CAMERA){
   if(cameraTarget!=null&&result==RESULT_OK)mode="preview";
   super.onActivityResult(request,result,data);
  }else if(request==GALLERY&&result==RESULT_OK&&data!=null&&data.getData()!=null){
   mode="preview";loadImage(Photos.ALBUM,null,data.getData(),null);
  }
 }
 void create(){
  Event e=new Event(day);
  if(day.equals(LocalDate.now())){
   LocalDateTime now=LocalDateTime.now().withSecond(0).withNano(0);
   e.start=now.getHour()==23?now.plusMinutes(Math.min(10,59-now.getMinute())):now.withMinute(0).plusHours(1);e.end=e.start.plusHours(1);
  }
  edit(e,false,null);
 }
 void home(){
  mode="home";events=Event.read(this);
  LinearLayout l=page(true);
  FrameLayout mast=new FrameLayout(this);
  boolean custom=Look.art(this)==Look.CUSTOM&&Look.file(this).isFile();
  sky=new Scene(this,false,custom?0:Look.art(this));mast.addView(sky,MATCH,MATCH);
  if(custom){sky.setVisibility(View.INVISIBLE);Look.wallpaper(this);}
  int h=Math.max(174,Math.min(214,Math.round(153+getResources().getConfiguration().fontScale*23)));
  l.addView(mast,MATCH,dp(h));
  LinearLayout top=box(false);p(top,19,8,17,0);mast.addView(top,MATCH,WRAP);
  LinearLayout bar=box(true);top.addView(bar);
  ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.logo);bg(mark,green,9);mark.setClipToOutline(true);bar.addView(mark,dp(29),dp(29));gap(bar,8);
  flex(bar,label("拾日",19,ink));
  int frost=dark?0xD5213944:0xD9FFFFFF;
  TextView next=button("七天",frost,()->{filter=-1;week();});next.setContentDescription("未来七天");next.setTextSize(14);
  iconText(next,R.drawable.i_cal,green,18);next.setMinHeight(dp(42));bg(next,frost,22);bar.addView(next);gap(bar,8);
  bar.addView(tool(R.drawable.i_search,"搜索",frost,this::search));gap(bar,8);
  bar.addView(tool(R.drawable.i_settings,"设置",frost,this::settings));
  gap(top,8);
  LinearLayout titleRow=box(true);top.addView(titleRow);
  dateTitle=label("",31,ink);dateTitle.setLetterSpacing(-.035f);dateTitle.setGravity(Gravity.CENTER_VERTICAL);
  dateTitle.setCompoundDrawables(null,null,glyph(R.drawable.i_down,ink,15),null);dateTitle.setCompoundDrawablePadding(dp(3));
  titleRow.addView(dateTitle,WRAP,WRAP);touch(dateTitle,14,this::jump);
  gap(titleRow,10);TextView today=button("今天",frost,()->{day=LocalDate.now();drawDays(0);});
  pad(today,12,6);today.setMinHeight(dp(34));today.setTextSize(13);titleRow.addView(today);
  LinearLayout content=box(false);p(content,15,0,15,0);
  LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(MATCH,WRAP);params.topMargin=-dp(34);l.addView(content,params);
  calendar=card(content,9,8);agenda=box(false);content.addView(agenda);
  LinearLayout actions=box(true);raised(actions,26,5);pad(actions,7,7);
  flex(actions,railAction(R.drawable.i_cam,"拍照","拍照记日程",false,this::camera));
  flex(actions,railAction(R.drawable.i_album,"相册","从相册导入",false,this::album));
  LinearLayout add=railAction(R.drawable.i_plus,"新建","新建日程",true,this::create);
  actions.addView(add,new LinearLayout.LayoutParams(0,WRAP,1.15f));dock(actions);
  drawDays(0);sky.rise();appear(calendar,0,10);appear(actions,50,8);
 }
 void jump(){
  new DatePickerDialog(this,(v,y,m,d)->{day=LocalDate.of(y,m+1,d);drawDays(0);},day.getYear(),day.getMonthValue()-1,day.getDayOfMonth()).show();
 }
 void step(int n){day=month?day.plusMonths(n):day.plusWeeks(n);drawDays(n);}
 float swipeX,swipeY;boolean started;
 public boolean dispatchTouchEvent(MotionEvent e){
  if(mode.equals("home")&&calendar!=null&&calendar.isShown()){
   if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
    Rect r=new Rect();calendar.getGlobalVisibleRect(r);swipeX=e.getRawX();swipeY=e.getRawY();started=r.contains((int)swipeX,(int)swipeY);
   }else if(started&&e.getActionMasked()==MotionEvent.ACTION_UP){
    started=false;float dx=e.getRawX()-swipeX,dy=e.getRawY()-swipeY;
    if(Math.abs(dx)>dp(55)&&Math.abs(dx)>2*Math.abs(dy)){
     MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();
     step(dx<0?1:-1);return true;
    }
   }
  }
  return super.dispatchTouchEvent(e);
 }
 void drawDays(int direction){
  calendar.removeAllViews();agenda.removeAllViews();
  dateTitle.setText((day.getYear()==LocalDate.now().getYear()?"":day.getYear()+"年")+day.getMonthValue()+"月");
  dateTitle.setTextSize(day.getYear()==LocalDate.now().getYear()?31:widthDp()<380?18:21);
  dateTitle.setContentDescription(day.getYear()+"年"+day.getMonthValue()+"月，跳转日期");
  LinearLayout names=box(true);calendar.addView(names);pad(names,0,6);
  for(char c:"一二三四五六日".toCharArray()){
   TextView n=label(""+c,12,c=='六'||c=='日'?green:muted);n.setGravity(Gravity.CENTER);flex(names,n);
  }
  LinearLayout grid=box(false);calendar.addView(grid);
  LocalDate first=month?day.withDayOfMonth(1):day;first=first.minusDays(first.getDayOfWeek().getValue()-1);
  LocalDate today=LocalDate.now();
  for(int w=0;w<(month?6:1);w++){
   if(w>0&&first.plusWeeks(w).getMonth()!=day.getMonth())break;
   LinearLayout week=box(true);grid.addView(week);
   for(int j=0;j<7;j++){
    LocalDate d=first.plusDays(w*7+j);boolean active=d.equals(day),now=d.equals(today);
    LinearLayout cell=box(false);cell.setGravity(Gravity.CENTER);pad(cell,1,2);flex(week,cell);
    FrameLayout chip=new FrameLayout(this);int size=Math.max(34,Math.min(41,(widthDp()-48)/7-3));
    cell.addView(chip,dp(size),dp(size));
    if(active||now)bg(chip,active?green:mint,15);
    TextView num=strong(""+d.getDayOfMonth(),15,active?white:d.getMonth()!=day.getMonth()&&month?dark?0xff718A92:0xffA7B8B4:now?green:ink);
    num.setGravity(Gravity.CENTER);chip.addView(num,MATCH,MATCH);
    long n=events.stream().filter(e->e.on(d)!=null).count();
    if(n>0){
     View dot=new View(this);bg(dot,active?(dark?white:0xffFFD381):0xffE79B42,5);
     FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(dp(n>1?9:4),dp(4),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);pos.bottomMargin=dp(4);
     chip.addView(dot,pos);
    }
    cell.setContentDescription(date(d)+(now?" 今天":"")+"，"+n+" 条安排");cell.setSelected(active);
    touch(cell,15,()->{if(!day.equals(d)){day=d;drawDays(0);}});
    cell.setOnLongClickListener(v->{day=d;drawDays(0);create();return true;});
    if(active&&direction==0)pop(chip);
   }
  }
  if(direction!=0){grid.setTranslationX(dp(direction*26));grid.setAlpha(.35f);grid.animate().alpha(1).translationX(0).setDuration(230).setInterpolator(EASE).start();}
  LinearLayout foot=box(true);calendar.addView(foot);
  foot.addView(tool(R.drawable.i_back,month?"上个月":"上一周",0,()->step(-1)));
  spacer(foot);TextView toggle=button(month?"收起月历":"展开月历",0,()->{
   month=!month;
   android.transition.ChangeBounds tr=new android.transition.ChangeBounds();
   tr.setDuration(250);tr.setInterpolator(EASE);
   android.transition.TransitionManager.beginDelayedTransition((ViewGroup)calendar.getParent(),tr);
   drawDays(0);
  });toggle.setTextColor(muted);toggle.setTextSize(12);toggle.setMinHeight(dp(40));
  toggle.setCompoundDrawables(null,null,glyph(month?R.drawable.i_up:R.drawable.i_down,muted,16),null);toggle.setCompoundDrawablePadding(dp(4));
  foot.addView(toggle);spacer(foot);foot.addView(tool(R.drawable.i_right,month?"下个月":"下一周",0,()->step(1)));
  gap(agenda,14);LinearLayout row=box(true);agenda.addView(row);pad(row,3,0);
  TextView headline=label(day.equals(today)?"今天":day.getMonthValue()+"月"+day.getDayOfMonth()+"日",21,ink);row.addView(headline);gap(row,8);
  flex(row,label(weekday(day),14,muted));
  long waiting=events.stream().filter(e->e.undated&&!e.complete(e.start)).count();TextView todos=button("待办"+(waiting>0?" "+waiting:""),white,this::inbox);
  iconText(todos,R.drawable.i_inbox,green,17);todos.setMinHeight(dp(38));todos.setTextSize(13);row.addView(todos);
  List<Event> hits=new ArrayList<>();for(Event e:events)if(e.on(day)!=null)hits.add(e);
  hits.sort(Comparator.comparing(e->e.on(day)));
  if(hits.isEmpty())empty(agenda,"这一天还没有安排");
  for(Event e:hits)entry(agenda,e,false);
  if(!Vault.ready(this)){gap(agenda,14);agenda.addView(button("设置 DeepSeek 与快捷按钮",mint,this::settings));}
  appear(agenda,0,7);
 }
 void empty(LinearLayout parent,String title){
  Scene art=new Scene(this,true);parent.addView(art,MATCH,dp(88));art.rise();
  TextView message=label(title,14,muted);message.setGravity(Gravity.CENTER);parent.addView(message);
 }
 void inbox(){
  mode="inbox";events=Event.read(this);LinearLayout l=page();header(l,"待办",this::home);
  List<Event> pending=new ArrayList<>();for(Event e:events)if(e.undated)pending.add(e);
  pending.sort(Comparator.comparing(e->e.complete(e.start)));
  if(pending.isEmpty()){gap(l,68);empty(l,"暂时没有待办");}
  else{l.addView(label("点开待办，关闭「存为待办」即可安排日期",13,muted));for(Event e:pending)entry(l,e,true);}
  dock(primary("新建待办",()->{Event e=new Event(LocalDate.now());e.undated=true;edit(e,false,null);}));
 }
 void week(){
  mode="week";events=Event.read(this);
  LinearLayout l=page();LocalDateTime now=LocalDateTime.now();LocalDate today=now.toLocalDate();
  List<Agenda.Item> list=Agenda.upcoming(events,now,filter,false);
  LinearLayout h=header(l,"未来七天",this::home);
  h.addView(tag(list.size()+" 条",green,mint));
  HorizontalScrollView scroll=new HorizontalScrollView(this);scroll.setHorizontalScrollBarEnabled(false);
  LinearLayout choices=box(true);scroll.addView(choices);l.addView(scroll);
  for(int i=-1;i<Agenda.names.length;i++){
   final int id=i;
   TextView t=button(i<0?"全部":Agenda.names[i],filter==i?green:white,()->{if(filter!=id){filter=id;week();}});
   t.setMinHeight(dp(41));t.setTextSize(13);pad(t,14,6);bg(t,filter==i?green:white,21);choices.addView(t);gap(choices,8);
   if(filter==i)scroll.post(()->scroll.scrollTo(Math.max(0,t.getLeft()-scroll.getWidth()/3),0));
  }
  if(list.isEmpty()){gap(l,70);empty(l,filter<0?"未来七天没有安排":"这七天没有此类安排");}
  LocalDate last=null;
  for(Agenda.Item it:list){
   LocalDate d=it.start.toLocalDate();if(d.isBefore(today))d=today;
   if(!d.equals(last)){
    gap(l,20);last=d;
    LinearLayout header=box(true);l.addView(header);pad(header,3,0);
    header.addView(label(d.equals(today)?"今天":d.equals(today.plusDays(1))?"明天":weekday(d),19,ink));
    gap(header,10);flex(header,label(d.getMonthValue()+"月"+d.getDayOfMonth()+"日",14,muted));
    LocalDate date=d;
    header.addView(icon(R.drawable.i_right,muted,18,"查看当天"));touch(header,10,()->{day=date;home();});
   }
   entry(l,it.event,false,it.start);
  }
  dock(primary("新建日程",()->{day=today;create();}));
 }
 void entry(LinearLayout l,Event e,boolean search){
  LocalDateTime t=search?e.start:e.on(day);
  if(search&&e.repeat!=0){
   LocalDateTime next=e.on(LocalDate.now());
   if(next==null)next=e.next(LocalDateTime.now());
   if(next!=null)t=next;
  }
  entry(l,e,search,t);
 }
 void entry(LinearLayout l,Event e,boolean search,LocalDateTime t){
  gap(l,10);LinearLayout row=box(true);raised(row,20,2);pad(row,15,16);l.addView(row);
  LocalDateTime end=t.plus(Duration.between(e.start,e.end));boolean finished=e.complete(t);
  if(!search){
   LinearLayout hours=box(false);hours.setGravity(Gravity.CENTER);
   String when=e.all?(e.slot.isEmpty()?e.noClock?"待定":"全天":e.slot):t.toLocalTime().toString();
   TextView first=strong(when,15,green);limit(first,2);hours.addView(first,WRAP,WRAP);
   if(!e.all){gap(hours,2);hours.addView(label((end.toLocalDate().equals(t.toLocalDate())?"":"+1 ")+end.toLocalTime(),12,muted),WRAP,WRAP);}
   row.addView(hours,dp(62),WRAP);gap(row,12);
  }
  View accent=new View(this);bg(accent,finished?line:Agenda.colors[e.category],4);row.addView(accent,dp(3),dp(36));gap(row,12);
  LinearLayout desc=box(false);flex(row,desc);
  TextView title=label(bare(e.title),17,ink);title.setTypeface(Typeface.DEFAULT_BOLD);limit(title,2);desc.addView(title);
  List<String> sub=new ArrayList<>();
  if(finished){title.setTextColor(muted);title.setPaintFlags(title.getPaintFlags()|Paint.STRIKE_THRU_TEXT_FLAG);sub.add("已完成");}
  if(e.category!=0)sub.add(Agenda.names[e.category]);
  if(search)sub.add(e.undated?"待办":date(t.toLocalDate())+"  "+eventTime(e));
  if(!tagOf(e).isEmpty())sub.add(tagOf(e));
  if(!e.place.isEmpty()&&!e.title.contains(e.place))sub.add(e.place);
  if(e.repeat!=0)sub.add(repeats[e.repeat]);if(e.notice.enabled()&&!finished)sub.add(e.notice.caption(t)+" 提醒");
  if(!sub.isEmpty()){gap(desc,5);TextView n=label(String.join(" · ",sub),12,muted);limit(n,2);desc.addView(n);}
  if(!e.original.isEmpty()){
   gap(row,6);File file=Archive.path(getFilesDir(),e.original);
   ImageView thumb=new ImageView(this);thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);thumb.setContentDescription("查看"+e.origin+"原图");bg(thumb,line,11);thumb.setClipToOutline(true);
   row.addView(thumb,dp(44),dp(48));Photos.thumb(file,thumb);touch(thumb,11,()->Viewer.open(this,file,e.origin));
  }else row.addView(icon(finished?R.drawable.i_check:R.drawable.i_right,finished?green:muted,18,null));
  touch(row,20,()->edit(e,true,null,t));
  row.setOnLongClickListener(v->{finishSheet(e,t,null);return true;});
 }
 void search(){
  mode="search";LinearLayout l=page();header(l,"搜索日程",this::home);
  EditText q=field(l,"标题、地点、备注或原文","");iconText(q,R.drawable.i_search,muted,19);bg(q,white,16);
  LinearLayout list=box(false);l.addView(list);
  q.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){}
   public void afterTextChanged(Editable s){
    list.removeAllViews();for(Event e:events)if((e.title+" "+e.place+" "+e.note+" "+e.evidence).toLowerCase().contains(s.toString().toLowerCase()))entry(list,e,true);
    if(list.getChildCount()==0)empty(list,"没有匹配的安排");
   }
  });q.setText("");
 }
 void requestTile(boolean photo){
  requestTile(photo,added->toast(added?(photo?"拍照记日程":"截图记日程")+"已添加":"请在控制中心手动添加"));
 }
 void requestTile(boolean photo,java.util.function.Consumer<Boolean> result){
  if(Build.VERSION.SDK_INT<33){result.accept(false);return;}
  try{
   String name=photo?"拍照记日程":"截图记日程";
   ComponentName tile=new ComponentName(this,photo?PhotoTile.class:Tile.class);
   Icon icon=Icon.createWithResource(this,photo?R.drawable.camera_tile:R.drawable.scan);
   getSystemService(StatusBarManager.class).requestAddTileService(tile,name,icon,getMainExecutor(),
    code->{
     boolean ok=code==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED||code==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED;
     if(ok)Welcome.tile(this,photo,true);
     if(!isDestroyed()&&!isFinishing())result.accept(ok);
    });
  }catch(Exception ex){result.accept(false);}
 }
 void settings(){
  mode="settings";LinearLayout l=page();header(l,"设置",this::home);
  LinearLayout general=card(l,17,6);
  LinearLayout style=setting(general,R.drawable.i_magic,"外观与背景");
  style.addView(label(Look.modes[Look.prefs(this).getInt("mode",0)],13,muted));gap(style,6);
  style.addView(icon(R.drawable.i_right,muted,18,null));touch(style,14,()->Look.open(this));rule(general);
  LinearLayout widget=setting(general,R.drawable.i_cal,"桌面小组件");
  widget.addView(label("未来七天",13,muted));gap(widget,6);widget.addView(icon(R.drawable.i_plus,green,18,null));
  touch(widget,14,()->{if(!WeekWidget.offer(this))toast("请长按桌面，在小组件中选择「拾日 · 未来七天」");});rule(general);
  LinearLayout tour=setting(general,R.drawable.i_magic,"新手引导");
  tour.addView(label("重新查看",13,muted));gap(tour,6);tour.addView(icon(R.drawable.i_right,muted,18,null));touch(tour,14,()->startWelcome(true,0));gap(l,16);
  LinearLayout api=card(l,17,17);LinearLayout name=box(true);api.addView(name);
  flex(name,label("DeepSeek",20,ink));name.addView(tag(Vault.ready(this)?"已保存":"未配置",green,mint));
  gap(api,10);api.addView(label("密钥加密保存在本机。识别会发送整图或所选区域及本地时间，费用由你的 API 账户承担。",13,muted));
  gap(api,12);EditText key=field(api,Vault.ready(this)?"输入新密钥可替换":"粘贴 API Key","");
  Welcome.protect(key);gap(api,10);
  LinearLayout a=box(true);api.addView(a);
  if(Vault.ready(this)){a.addView(button("移除",tint,()->new AlertDialog.Builder(this).setMessage("移除本机密钥并关闭自动发送？").setNegativeButton("取消",null).setPositiveButton("移除",(d,w)->{Vault.prefs(this).edit().clear().apply();settings();}).show()));gap(a,10);}
  flex(a,button("保存密钥",green,()->{
   String k=key.getText().toString().trim();
   if(!k.matches("[!-~]{10,}")){key.setError("请检查密钥");return;}
   try{Vault.set(this,k);toast("密钥已保存在本机");settings();}catch(Exception ex){toast("无法使用系统密钥库");}
  }));
  gap(api,4);api.addView(Welcome.helpLink(this));
  gap(l,16);LinearLayout tile=card(l,17,17);tile.addView(label("下拉快捷按钮",19,ink));gap(tile,10);
  tile.addView(label("也可以在控制中心的「编辑与排序」中添加。",13,muted));
  for(boolean photo:new boolean[]{true,false}){
   gap(tile,10);
   LinearLayout row=box(true);pad(row,12,4);bg(row,mint,14);tile.addView(row);
   row.addView(icon(photo?R.drawable.i_cam:R.drawable.scan,green,21,null));gap(row,10);
   flex(row,strong(photo?"拍照记日程":"截图记日程",15,ink));
   TextView add=button("添加",0,()->requestTile(photo));row.addView(add);touch(row,14,()->requestTile(photo));
  }
  if(Vault.ready(this)){
   gap(tile,10);Switch auto=toggle(tile,R.drawable.i_magic,"截屏后自动发送",Vault.prefs(this).getBoolean("auto",false));
   auto.setOnClickListener(v->{
    if(!auto.isChecked()){Vault.prefs(this).edit().putBoolean("auto",false).apply();return;}
    auto.setChecked(false);
    new AlertDialog.Builder(this).setTitle("跳过发送前的确认？")
     .setMessage("使用截图磁贴并授权后，整张截屏会立即发给 DeepSeek，可能包含隐私信息，并消耗 API 额度。拍照始终由你确认发送。")
     .setNegativeButton("取消",null).setPositiveButton("开启",(d,w)->{auto.setChecked(true);Vault.prefs(this).edit().putBoolean("auto",true).apply();}).show();
   });
  }
  gap(tile,6);
  tile.addView(button("截图黑屏或模糊？",0,()->{
   LinearLayout help=sheetContent();Dialog dialog=sheet(help);
   captureInstructions(help);gap(help,18);
   help.addView(primary("打开系统设置",()->{if(openSystemSettings())dialog.dismiss();}));
   dialog.show();
  }));
  gap(l,16);LinearLayout local=card(l,17,17);local.addView(label("原图与提醒",19,ink));gap(local,10);
  local.addView(label("拍照、截屏和相册原图随日程保存在应用内。删除最后一条关联日程时，原图也会移除。卸载会清空本地数据。",13,muted));
  gap(local,9);local.addView(label("前一天晚上为 20:00，当天早上为 08:00。系统省电或未授权精确闹钟可能延迟提醒。",13,muted));
  if(Build.VERSION.SDK_INT>=31&&!Reminder.precise(this)){
   gap(local,10);local.addView(button("设置精确闹钟权限",mint,()->{
    try{startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,android.net.Uri.parse("package:"+getPackageName())));}
    catch(Exception e){toast("可在系统设置的「闹钟和提醒」中开启");}
   }));
  }
  gap(local,10);local.addView(button("发送测试通知",mint,()->withNotifications(true,()->Reminder.diagnostic(this))));
  gap(l,20);TextView version=label("拾日    0.9",12,muted);version.setGravity(Gravity.CENTER);l.addView(version);
 }
}
