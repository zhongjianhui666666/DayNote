package cn.daynote;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Build;
import java.time.*;
import java.util.*;

public class Reminder extends BroadcastReceiver {
 static boolean precise(Context c){
  return Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
 }
 private static Intent intent(Context c,Event e,String kind){
  return new Intent(c,Reminder.class).setData(Uri.parse("daynote://"+kind+"/"+e.id));
 }
 private static void schedule(Context c,Intent i,LocalDateTime at){
  AlarmManager a=c.getSystemService(AlarmManager.class);
  PendingIntent prior=PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_NO_CREATE);
  if(prior!=null){a.cancel(prior);prior.cancel();}
  if(at==null)return;
  PendingIntent p=PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  long stamp=at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
  if(precise(c))try{a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,stamp,p);return;}catch(SecurityException ignored){}
  a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,stamp,p);
 }
 static void dismiss(Context c,Event e,LocalDateTime t){
  try{
  NotificationManager m=c.getSystemService(NotificationManager.class);
  for(android.service.notification.StatusBarNotification active:m.getActiveNotifications()){
   if(e.id.equals(active.getTag())&&(e.repeat==0||t.toString().equals(active.getNotification().extras.getString("occurrence"))))m.cancel(e.id,0);
  }
  }catch(RuntimeException ignored){}
 }
 static void plan(Context c,Event e,boolean remove){
  Intent i=intent(c,e,"alarm");
  LocalDateTime start=remove?null:e.notice.nextStart(e,LocalDateTime.now());
  if(start!=null)i.putExtra("start",start.toString()).putExtra("when",e.notice.at(start).toString());
  schedule(c,i,start==null?null:e.notice.at(start));
 }
 static boolean valid(Event e,LocalDateTime t){
  return e.notice.enabled()&&!e.undated&&e.begins(t.toLocalDate())&&t.toLocalTime().equals(e.start.toLocalTime())&&!e.complete(t);
 }
 static SharedPreferences later(Context c){return c.getSharedPreferences("later",0);}
 static void clearLater(Context c,Event e){
  SharedPreferences sp=later(c);
  if(!sp.contains(e.id))return;
  sp.edit().remove(e.id).apply();
  schedule(c,intent(c,e,"later"),null);
 }
 static void synchronize(Context c,Event e,boolean remove){
  String s=later(c).getString(e.id,null);
  if(s==null)return;
  try{
   String[] parts=s.split("[|]");LocalDateTime t=LocalDateTime.parse(parts[0]),due=LocalDateTime.parse(parts[1]);
   if(!remove&&valid(e,t)&&e.notice.at(t).toString().equals(parts[2])&&due.isAfter(LocalDateTime.now())){
    schedule(c,intent(c,e,"later").putExtra("start",t.toString()).putExtra("when",parts[2]),due);return;
   }
  }catch(RuntimeException ignored){}
  clearLater(c,e);
 }
 static void renew(Context c){
  for(Event e:Event.read(c))try{if(e.notice.enabled())plan(c,e,false);synchronize(c,e,false);}catch(RuntimeException ignored){}
  WeekWidget.refresh(c);
 }
 static void channel(NotificationManager m){
  m.createNotificationChannel(new NotificationChannel("events","日程提醒",NotificationManager.IMPORTANCE_HIGH));
 }
 static void diagnostic(Context c){
  NotificationManager m=c.getSystemService(NotificationManager.class);channel(m);
  m.notify("diagnostic",11,new Notification.Builder(c,"events").setSmallIcon(R.drawable.scan)
   .setContentTitle("拾日 · 测试提醒").setContentText("通知已送达，未创建日程。").setTimeoutAfter(30000).build());
 }
 private static Notification.Action snooze(Context c,Event e,LocalDateTime t,int minutes){
  Intent action=intent(c,e,"delay"+minutes).putExtra("start",t.toString()).putExtra("when",e.notice.at(t).toString());
  return new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(c,R.drawable.i_clock),minutes+" 分钟后",
   PendingIntent.getBroadcast(c,0,action,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT)).build();
 }
 public void onReceive(Context c,Intent i){
  if(i.getData()==null){renew(c);return;}
  try{
   Event e=new Event(new org.json.JSONObject(Event.db(c).getString(i.getData().getLastPathSegment(),"")));
   LocalDateTime t=LocalDateTime.parse(i.getStringExtra("start"));
   if(!valid(e,t))return;
   if(i.hasExtra("when")&&!e.notice.at(t).toString().equals(i.getStringExtra("when")))return;
   NotificationManager m=c.getSystemService(NotificationManager.class);
   String kind=i.getData().getHost();
   if("delay10".equals(kind)||"delay30".equals(kind)){
    LocalDateTime due=LocalDateTime.now().plusMinutes("delay10".equals(kind)?10:30);
    later(c).edit().putString(e.id,t+"|"+due+"|"+e.notice.at(t)).apply();synchronize(c,e,false);m.cancel(e.id,0);return;
   }
   if("later".equals(kind))later(c).edit().remove(e.id).apply();
   else plan(c,e,false);
   channel(m);
   Intent open=new Intent(c,Main.class).putExtra("date",t.toLocalDate().toString());
   String day=t.getMonthValue()+"月"+t.getDayOfMonth()+"日";
   String hour=e.all?(e.slot.isEmpty()?(e.noClock?"时间待定":"全天"):e.slot):t.toLocalTime().toString();
   android.os.Bundle info=new android.os.Bundle();info.putString("occurrence",t.toString());
   m.notify(e.id,0,new Notification.Builder(c,"events").addExtras(info).setSmallIcon(R.drawable.scan).setContentTitle(e.title)
    .setContentText(day+"  "+hour+(e.place.isEmpty()?"":" · "+e.place)).setAutoCancel(true)
    .addAction(snooze(c,e,t,10)).addAction(snooze(c,e,t,30))
    .setContentIntent(PendingIntent.getActivity(c,e.id.hashCode(),open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT)).build());
  }catch(Exception ignored){}
 }
}
