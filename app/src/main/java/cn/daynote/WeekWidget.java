package cn.daynote;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;
import java.time.*;
import java.util.*;

public class WeekWidget extends AppWidgetProvider {
 static int[] rows={R.id.item0,R.id.item1,R.id.item2},times={R.id.at0,R.id.at1,R.id.at2},titles={R.id.what0,R.id.what1,R.id.what2};
 static PendingIntent link(Context c,int index,LocalDate date){
  Intent i=new Intent(c,Main.class).setAction("cn.daynote.widget."+index);
  if(index<0)i.putExtra(index==-1?"week":"new",true);else i.putExtra("date",date.toString());
  return PendingIntent.getActivity(c,500+index,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 }
 static RemoteViews layout(Context c,List<Agenda.Item> items,boolean compact){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.week_widget);
  boolean dark=Look.isDark(c);
  int text=dark?0xffE6F2EF:0xff183D37,accent=dark?0xff86DFCA:0xff086B5C;
  v.setInt(R.id.widget,"setBackgroundResource",dark?R.drawable.round_night:R.drawable.round_day);
  v.setTextColor(R.id.widgetTitle,accent);v.setTextColor(R.id.widgetAdd,accent);
  v.setTextViewText(R.id.widgetTitle,"未来七天"+(items.isEmpty()?"":"  ·  "+items.size()));
  v.setOnClickPendingIntent(R.id.widget,link(c,-1,null));v.setOnClickPendingIntent(R.id.widgetAdd,link(c,-2,null));
  LocalDate today=LocalDate.now();
  for(int i=0;i<3;i++){
   boolean entry=i<items.size();
   if((i>=2&&compact)||!entry&&i>0){v.setViewVisibility(rows[i],View.GONE);continue;}
   v.setViewVisibility(rows[i],View.VISIBLE);
   v.setTextColor(titles[i],text);v.setTextColor(times[i],accent);
   if(!entry){
    v.setTextViewText(times[i],"");v.setTextViewText(titles[i],"暂时没有安排");
    v.setOnClickPendingIntent(rows[i],link(c,-1,null));continue;
   }
   Agenda.Item x=items.get(i);LocalDate d=x.start.toLocalDate();Event e=x.event;
   String date=d.isBefore(today)?"跨天":d.equals(today)?"今天":d.equals(today.plusDays(1))?"明天":Shell.weekday(d);
   String hour=e.all?(e.slot.isEmpty()?e.noClock?"待定":"全天":e.slot):x.start.toLocalTime().toString();
   v.setTextViewText(times[i],date+" "+hour);v.setTextViewText(titles[i],Shell.bare(e.title));
   v.setOnClickPendingIntent(rows[i],link(c,i,d.isBefore(today)?today:d));
  }
  return v;
 }
 public void onUpdate(Context c,AppWidgetManager m,int[] ids){
  List<Agenda.Item> list=Agenda.upcoming(Event.read(c),LocalDateTime.now(),-1,true);
  for(int id:ids)m.updateAppWidget(id,layout(c,list,m.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,148)<140));
 }
 public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle options){onUpdate(c,m,new int[]{id});}
 static void refresh(Context c){
  try{
   AppWidgetManager m=AppWidgetManager.getInstance(c);
   int[] ids=m.getAppWidgetIds(new ComponentName(c,WeekWidget.class));
   if(ids.length!=0)new WeekWidget().onUpdate(c,m,ids);
  }catch(RuntimeException ignored){}
 }
 static boolean offer(Context c){
  try{
   AppWidgetManager m=AppWidgetManager.getInstance(c);
   return m.isRequestPinAppWidgetSupported()&&m.requestPinAppWidget(new ComponentName(c,WeekWidget.class),null,null);
  }catch(RuntimeException ex){return false;}
 }
}
