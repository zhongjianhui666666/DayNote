package cn.daynote;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.function.Consumer;

abstract class AlertScreen extends Shell {
 private Runnable deferred;
 private static final int REQUEST_NOTICES=83;

 // Permission requests only follow the user's Save action, never AI extraction.
 void withNotifications(boolean enabled,Runnable commit){
  if(!enabled){commit.run();return;}
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0){
   if(deferred==null){
    deferred=commit;
    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},REQUEST_NOTICES);
   }
   return;
  }
  NotificationManager manager=getSystemService(NotificationManager.class);
  NotificationChannel channel=manager.getNotificationChannel("events");
  if(!manager.areNotificationsEnabled()||(channel!=null&&channel.getImportance()==0)){
   notificationSettings();return;
  }
  commit.run();
 }
 public void onRequestPermissionsResult(int request,String[] names,int[] grants){
  super.onRequestPermissionsResult(request,names,grants);
  if(request!=REQUEST_NOTICES||deferred==null)return;
  Runnable commit=deferred;deferred=null;
  if(isFinishing()||isDestroyed())return;
  if(grants.length==0||grants[0]!=0){notificationSettings();return;}
  withNotifications(true,commit);
 }
 void notificationSettings(){
  new AlertDialog.Builder(this).setTitle("日程提醒需要通知权限")
   .setMessage("开启通知后请再次保存，或选择「不提醒」继续。")
   .setNegativeButton("返回",null).setPositiveButton("通知设置",(d,w)->{
    try{startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
     .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));}
    catch(Exception err){toast("请在系统设置中允许拾日发送通知");}
   }).show();
 }
 void showPicker(AlertDialog picker){picker.show();}
 void customTime(LocalDateTime start,Rule selected,Consumer<Rule> apply){
  LocalDateTime now=LocalDateTime.now();
  LocalDateTime init=selected.enabled()?selected.at(start):start.toLocalDate().atTime(8,0);
  if(!init.isAfter(now))init=now.plusMinutes(10);
  LocalDateTime time=init;
  DatePickerDialog date=new DatePickerDialog(this,(v,y,m,d)->{
   LocalDate chosen=LocalDate.of(y,m+1,d);
   TimePickerDialog clock=new TimePickerDialog(this,(view,h,min)->{
    LocalDateTime at=chosen.atTime(h,min);
    if(!at.isAfter(LocalDateTime.now())){toast("提醒时间已过，请选择未来的时间");return;}
    apply.accept(Rule.custom(start.toLocalDate(),at));
   },time.getHour(),time.getMinute(),true);
   clock.setTitle("提醒时间");showPicker(clock);
  },time.getYear(),time.getMonthValue()-1,time.getDayOfMonth());
  date.setTitle("提醒日期");showPicker(date);
 }
 void chooseNotice(LocalDateTime start,boolean all,int repeat,Rule initial,Consumer<Rule> accept){
  LinearLayout l=sheetContent();Dialog d=sheet(l);
  LinearLayout h=box(true);l.addView(h);flex(h,label("提醒时间",21,ink));
  h.addView(tool(R.drawable.i_cross,"关闭",tint,d::dismiss));gap(l,8);
  l.addView(label(date(start.toLocalDate())+(all?"":"  "+start.toLocalTime()),15,muted));gap(l,16);
  Consumer<Rule> chosen=r->{
   if(r.enabled()&&repeat==0&&!r.at(start).isAfter(LocalDateTime.now())){toast("该提醒时间已过，请重新选择");return;}
   accept.accept(r);d.dismiss();
  };
  Choices c=new Choices(l,false,chosen);
  c.render(initial,start,all,repeat);
  if(repeat!=0){gap(l,9);l.addView(label("重复日程将按相同的日期间隔和时刻提醒。",13,muted));}
  gap(l,12);rule(l);gap(l,5);
  TextView more=button("按开始时间提前提醒",white,()->{
   new AlertDialog.Builder(this).setTitle("相对开始时间").setItems(alerts,(dialog,index)->chosen.accept(Rule.ahead(mins[index]))).show();
  });
  iconText(more,R.drawable.i_clock,green,17);l.addView(more);
  d.show();
 }
 // A reusable in-place 2 x 2 selector for single results and the edit sheet.
 final class Choices {
  final LinearLayout panel;
  final LinearLayout[] cells=new LinearLayout[4];
  final TextView[] names=new TextView[4],sub=new TextView[4];
  final TextView selectedTime;
  final Consumer<Rule> apply;
  final Rule[] fixed={Rule.NONE,Rule.NIGHT,Rule.EARLY};
  Rule selected=Rule.NONE;
  LocalDateTime eventStart;
  Choices(LinearLayout parent,boolean inline,Consumer<Rule> listener){
   panel=inline?card(parent,14,15):box(false);
   if(!inline)parent.addView(panel);
   this.apply=listener;
   LinearLayout line=box(true);panel.addView(line);
   if(inline){
    line.addView(icon(R.drawable.i_bell,green,20,null));gap(line,7);
    line.addView(label("提醒",17,ink));gap(line,7);
   }
   selectedTime=strong("",13,green);selectedTime.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);flex(line,selectedTime);
   String[] titles={"不提醒","前一天晚上","当天早上","自定义时间"};
   LinearLayout row=null;
   for(int i=0;i<4;i++){
    int index=i;
    if(i%2==0){gap(panel,9);row=box(true);panel.addView(row);}
    else gap(row,9);
    LinearLayout cell=box(false);cells[i]=cell;cell.setGravity(Gravity.CENTER);
    cell.setMinimumHeight(dp(inline?65:72));pad(cell,5,8);
    row.addView(cell,new LinearLayout.LayoutParams(0,WRAP,1));
    names[i]=strong(titles[i],15,ink);names[i].setGravity(Gravity.CENTER);cell.addView(names[i],WRAP,WRAP);
    sub[i]=label("",13,muted);sub[i].setGravity(Gravity.CENTER);p(sub[i],0,2,0,0);cell.addView(sub[i]);
    touch(cell,14,()->{
     if(index==3){customTime(eventStart,selected,apply);return;}
     apply.accept(fixed[index]);pop(cell);
    });
    names[i].setOnClickListener(v->cell.performClick());
   }
  }
  void render(Rule r,LocalDateTime start,boolean all,int repeat){
   selected=r;eventStart=start;
   LocalDateTime due=r.at(start);
   String text="";int color=green;
   if(r.enabled()){
    if(!due.isAfter(LocalDateTime.now())&&repeat==0){text="时间已过，请重选";color=red;}
    else if(!all&&due.isAfter(start)){text=Rule.shortTime(due)+" · 开始后";color=amber;}
    else if(repeat!=0)text=r.caption(start)+" · 每次";
    else text=(due.getYear()!=LocalDate.now().getYear()?due.getYear()+"年":"")+Rule.shortTime(due);
   }
   selectedTime.setText(text);selectedTime.setTextColor(color);
   for(int i=0;i<4;i++){
    boolean on=r.kind==i||(r.kind==Rule.LEAD&&i==3);
    LinearLayout cell=cells[i];GradientDrawable fill=shape(on?mint:paper,14);
    if(on)fill.setStroke(Math.max(dp(1),2),green);
    cell.setBackground(fill);cell.setSelected(on);
    names[i].setTextColor(on?green:ink);
    names[i].setCompoundDrawables(null,null,null,null);
    if(i==3)names[i].setText(r.kind==Rule.LEAD?"相对开始时间":"自定义时间");
    if(on&&i==0)iconText(names[i],R.drawable.i_check,green,17);
    String aux=i==1?"20:00":i==2?"08:00":i==3&&on?r.caption(start):"";
    sub[i].setText(aux);sub[i].setTextColor(on?green:muted);sub[i].setVisibility(aux.isEmpty()?GONE:VISIBLE);
    cell.setContentDescription(names[i].getText()+" "+aux+(on?"，已选中":""));
   }
  }
 }
 private static final int GONE=View.GONE,VISIBLE=View.VISIBLE;
}
