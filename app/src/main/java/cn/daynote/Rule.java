package cn.daynote;

import java.time.*;
import java.time.temporal.ChronoUnit;
import org.json.*;

/** Wall-clock rules are local calendar offsets, not minutes before midnight. */
final class Rule {
 static final int OFF=0,EVENING=1,MORNING=2,CUSTOM=3,LEAD=4;
 static final Rule NONE=new Rule(OFF,0,null,-1);
 static final Rule NIGHT=new Rule(EVENING,-1,LocalTime.of(20,0),-1);
 static final Rule EARLY=new Rule(MORNING,0,LocalTime.of(8,0),-1);
 final int kind,days,minutes;
 final LocalTime clock;
 private Rule(int kind,int days,LocalTime clock,int minutes){
  this.kind=kind;this.days=days;this.clock=clock;this.minutes=minutes;
 }
 static Rule ahead(int minutes){return minutes<0?NONE:new Rule(LEAD,0,null,minutes);}
 static Rule custom(LocalDate day,LocalDateTime when){
  return new Rule(CUSTOM,Math.toIntExact(ChronoUnit.DAYS.between(day,when.toLocalDate())),when.toLocalTime().withSecond(0).withNano(0),-1);
 }
 static Rule read(JSONObject j){
  switch(j.optInt("notice",OFF)){
   case EVENING:return NIGHT;
   case MORNING:return EARLY;
   case CUSTOM:
    try{return new Rule(CUSTOM,j.optInt("noticeDays",0),LocalTime.parse(j.optString("noticeAt","")),-1);}
    catch(DateTimeException ex){return NONE;}
   default:return ahead(j.optInt("lead",-1));
  }
 }
 JSONObject write(JSONObject j)throws JSONException{
  j.put("notice",kind).put("lead",minutes);
  if(kind==CUSTOM)j.put("noticeDays",days).put("noticeAt",clock.toString());
  return j;
 }
 boolean enabled(){return kind!=OFF;}
 LocalDateTime at(LocalDateTime start){
  if(kind==OFF)return null;
  if(kind==LEAD)return start.minusMinutes(minutes);
  return start.toLocalDate().plusDays(days).atTime(clock);
 }
 LocalDateTime nextStart(Event e,LocalDateTime now){
  if(kind==OFF||e.undated)return null;
  if(kind==LEAD)return e.openAfter(now.plusMinutes(minutes));
  LocalDate min=now.toLocalDate().minusDays(days);
  if(!clock.isAfter(now.toLocalTime()))min=min.plusDays(1);
  return e.openAfter(min.atStartOfDay().minusNanos(1));
 }
 String caption(LocalDateTime start){
  switch(kind){
   case EVENING:return "前一天 20:00";
   case MORNING:return "当天 08:00";
   case CUSTOM:return shortTime(at(start));
   case LEAD:return minutes==0?"开始时":minutes%1440==0?"提前 "+minutes/1440+" 天":minutes%60==0?"提前 "+minutes/60+" 小时":"提前 "+minutes+" 分钟";
   default:return "不提醒";
  }
 }
 static String shortTime(LocalDateTime date){
  return date.getMonthValue()+"月"+date.getDayOfMonth()+"日 "+date.toLocalTime();
 }
 static String distance(LocalDate from,LocalDate to){
  long n=ChronoUnit.DAYS.between(from,to);
  if(n==0)return "今天";
  return n>0?n+" 天后":(-n)+" 天前";
 }
}
