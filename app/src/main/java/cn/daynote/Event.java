package cn.daynote;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.json.*;
import android.content.*;

class Event {
 int pendingDay;
 boolean backup;
 boolean undated;
 int category;
 final Set<String> finished=new HashSet<>();
 String token(LocalDateTime occurrence){return repeat==0?"once":occurrence.toLocalDate().toString();}
 boolean complete(LocalDateTime occurrence){return finished.contains(token(occurrence));}
 void mark(LocalDateTime occurrence,boolean value){
  if(value)finished.add(token(occurrence));else finished.remove(token(occurrence));
 }
 LocalDateTime openAfter(LocalDateTime after){
  LocalDateTime next=next(after);
  while(next!=null&&complete(next))next=next(next);
  return next;
 }
 String id=UUID.randomUUID().toString(),title="",place="",note="";
 String original="",origin="",evidence="",slot="",reason="";
 boolean noClock;
 LocalDateTime start,end;
 int repeat=0;
 Rule notice=Rule.NONE;
 boolean all;
 Event(LocalDate d){start=d.atTime(9,0);end=start.plusHours(1);}
 Event(JSONObject j)throws Exception{
   undated=j.optBoolean("undated",false);
   category=j.optInt("category",0);
   if(category<0||category>=Agenda.names.length)category=0;
   JSONArray completed=j.optJSONArray("finished");
   if(completed!=null)for(int i=0;i<completed.length();i++)finished.add(completed.getString(i));
   original=j.optString("original","");origin=j.optString("origin","");
   evidence=j.optString("evidence","");slot=j.optString("slot","");reason=j.optString("reason","");
   noClock=j.optBoolean("noClock");
   id=j.optString("id",id);title=j.getString("title").trim();place=j.optString("place","");note=j.optString("note","");
   start=LocalDateTime.parse(j.getString("start")).withSecond(0).withNano(0);
   all=j.optBoolean("all");if(all)start=start.toLocalDate().atStartOfDay();
   try{end=LocalDateTime.parse(j.getString("end")).withSecond(0).withNano(0);}catch(Exception e){end=start;}
   if(!end.isAfter(start))end=start.plusHours(1);
   if(all)end=start.plusDays(1);
   repeat=j.optInt("repeat");notice=undated?Rule.NONE:Rule.read(j);
 }
 JSONObject json()throws Exception{
   return notice.write(new JSONObject().put("id",id).put("title",title).put("place",place).put("note",note)
    .put("category",category).put("finished",new JSONArray(finished))
    .put("original",original).put("origin",origin).put("evidence",evidence)
    .put("slot",slot).put("reason",reason).put("noClock",noClock)
    .put("undated",undated).put("start",start.toString()).put("end",end.toString()).put("all",all).put("repeat",repeat));
 }
 boolean begins(LocalDate d){
   LocalDate s=start.toLocalDate();
   if(d.isBefore(s))return false;
   switch(repeat){
    case 1:return true;
    case 2:return d.getDayOfWeek()==s.getDayOfWeek();
    case 3:return d.getDayOfMonth()==s.getDayOfMonth();
    case 4:return MonthDay.from(d).equals(MonthDay.from(s));
    default:return d.equals(s);
   }
 }
 LocalDateTime on(LocalDate d){
   if(undated)return null;
   LocalDate s=start.toLocalDate();
   if(repeat==0)return !d.isBefore(s)&&d.atStartOfDay().isBefore(end)?start:null;
   long span=ChronoUnit.DAYS.between(s,end.minusNanos(1).toLocalDate());
   for(int i=0;i<=Math.min(span,3000);i++)if(begins(d.minusDays(i)))return d.minusDays(i).atTime(start.toLocalTime());
   return null;
 }
 LocalDateTime next(LocalDateTime after){
   if(undated)return null;
   LocalDate d=after.toLocalDate();
   if(start.toLocalDate().isAfter(d))d=start.toLocalDate();
   if(repeat==0)return start.isAfter(after)?start:null;
   for(int i=0;i<3000;i++,d=d.plusDays(1))if(begins(d)&&d.atTime(start.toLocalTime()).isAfter(after))return d.atTime(start.toLocalTime());
   return null;
 }
 static SharedPreferences db(Context c){return c.getSharedPreferences("agenda",0);}
 static List<Event> read(Context c){
   List<Event> a=new ArrayList<>();
   for(Object v:db(c).getAll().values())try{a.add(new Event(new JSONObject((String)v)));}catch(Exception ignored){}
   a.sort(Comparator.comparing(e->e.start));return a;
 }
 static synchronized boolean save(Context c,Event e,boolean remove)throws Exception{
   SharedPreferences.Editor edit=db(c).edit();
   if(remove)edit.remove(e.id);else edit.putString(e.id,e.json().toString());
   if(!edit.commit())throw new Exception("写入失败");
   if(remove&&!e.original.isEmpty())Archive.release(c.getFilesDir(),e.original,read(c));
   WeekWidget.refresh(c);
   try{
    Reminder.synchronize(c,e,remove);Reminder.plan(c,e,remove);
    if(remove||!e.notice.enabled())c.getSystemService(android.app.NotificationManager.class).cancel(e.id,0);
    return true;
   }catch(RuntimeException ignored){return false;}
 }
 static synchronized boolean saveImported(Context c,List<Event> chosen,java.io.File draft,String kind)throws Exception{
   if(chosen.isEmpty()||draft==null||!draft.isFile()||draft.length()==0)throw new java.io.IOException("原图不可用");
   String key=Archive.id(draft);
   SharedPreferences.Editor editor=db(c).edit();
   for(Event e:chosen){
    e.original=key;e.origin=kind;
    editor.putString(e.id,e.json().toString());
   }
   java.io.File target=Archive.path(c.getFilesDir(),key);
   Archive.commit(draft,target);
   if(!editor.commit()){
    target.renameTo(draft);
    throw new java.io.IOException("日程写入失败");
   }
   boolean scheduled=true;
   WeekWidget.refresh(c);
   for(Event e:chosen)try{Reminder.plan(c,e,false);}catch(RuntimeException ignored){scheduled=false;}
   return scheduled;
 }
}
