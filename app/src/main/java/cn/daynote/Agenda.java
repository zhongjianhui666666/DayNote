package cn.daynote;

import java.time.*;
import java.util.*;

final class Agenda {
 static final String[] names={"未分类","学习","工作","生活","出行","运动"};
 static final int[] colors={0xff50B69E,0xff5889ED,0xff9C78DE,0xffDA8053,0xff25A5AE,0xff93B643};
 static int guess(String s){
  if(s.matches(".*(航班|车票|高铁|登机|机场|火车|动车|酒店|出发|出差|旅行|返程).*"))return 4;
  if(s.matches(".*(瑜伽|跑步|游泳|训练|健身|打球|骑行).*"))return 5;
  if(s.matches(".*(作业|论文|考试|上课|课程|讲座|图书馆|复习|答辩|考察|学习|听课|班会|自习|交卷).*"))return 1;
  if(s.matches(".*(会议|开会|周会|项目|汇报|面试|工作|客户|评审|例会|排班).*"))return 2;
  if(s.matches(".*(生日|聚餐|取件|快递|买菜|还书|缴费|逛|看展|理发|家人|吃饭|约饭|家务).*"))return 3;
  return 0;
 }
 static class Item {
  final Event event;
  final LocalDateTime start,end;
  Item(Event e,LocalDateTime occurrence){event=e;start=occurrence;end=start.plus(Duration.between(e.start,e.end));}
  boolean done(){return event.complete(start);}
 }
 static List<Item> upcoming(List<Event> events,LocalDateTime now,int category,boolean activeOnly){
  List<Item> out=new ArrayList<>();
  LocalDate first=now.toLocalDate();
  for(int i=0;i<7;i++){
   LocalDate d=first.plusDays(i);
   for(Event e:events){
    if(e.undated||category>=0&&e.category!=category)continue;
    LocalDateTime t=e.on(d);if(t==null||i>0&&t.toLocalDate().isBefore(d))continue;
    Item item=new Item(e,t);
    if(!activeOnly||!item.done()&&item.end.isAfter(now))out.add(item);
   }
  }
  out.sort(Comparator.comparing(x->x.start));return out;
 }
 static String clean(String name){return name.replaceFirst("^(【(暂定|备选|待确认)】)+","").replaceAll("\\s+","");}
 static boolean same(Event a,Event b){
  if(a.id.equals(b.id)||a.undated!=b.undated||!clean(a.title).equals(clean(b.title)))return false;
  return a.undated||a.start.equals(b.start)||b.start.equals(a.on(b.start.toLocalDate()));
 }
 static String conflict(Event candidate,List<Event> events){
  if(candidate.undated||candidate.all)return "";
  for(Event e:events){
   if(e.undated||e.all||candidate.id.equals(e.id)||same(e,candidate))continue;
   Duration duration=Duration.between(e.start,e.end);
   LocalDateTime at=e.openAfter(candidate.start.minus(duration));
   if(at==null||!at.isBefore(candidate.end))continue;
   LocalDateTime finish=at.plus(duration);
   if(finish.isAfter(candidate.start))return at.toLocalTime()+"–"+finish.toLocalTime()+"  "+e.title;
  }
  return "";
 }
}
