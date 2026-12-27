package cn.daynote;
import java.time.*;
import java.util.regex.*;

/** Local single-appointment shorthand. Does not submit or persist anything. */
final class QuickText {
 static final String N="(?:[0-9]{1,2}|[零〇一二三四五六七八九十两]{1,3})";
 static final Pattern DATE=Pattern.compile("大后天|后天|今天|明天|(?:下下|下|本|这)?(?:个)?(?:周|礼拜|星期)[一二三四五六日天]|(?<!\\d)(?:(\\d{4})[年./-])?(?:("+N+")[月./-])?("+N+")[日号]|(?<!\\d)(?:(\\d{4})[-./])?(\\d{1,2})[-./](\\d{1,2})(?!\\d)");
 static final String PART="(?:凌晨|早上|上午|中午|下午|傍晚|晚上)";
 static final Pattern TIME=Pattern.compile("("+PART+")?\\s*(?<!\\d)("+N+")(?:(?:点|时)(?:钟|(半|一刻|三刻|"+N+")分?)?|[:：]([0-5]\\d)(?!\\d))");
 static final Pattern LEAD=Pattern.compile("提前(半|"+N+")(分钟|小时|天)(?:提醒我?)?|前一天晚上提醒我?|当天早上提醒我?");
 static int num(String s){
  if(s.matches("\\d+"))return Integer.parseInt(s);
  s=s.replace('两','二').replace('〇','零');
  if(s.contains("十")){
   int i=s.indexOf('十');if(i>1||s.length()-i>2||i!=s.lastIndexOf('十'))throw new IllegalArgumentException();
   return (i==0?1:num(s.substring(0,i)))*10+(i==s.length()-1?0:num(s.substring(i+1)));
  }
  int value=0;
  for(int i=0;i<s.length();i++){
   int digit="零一二三四五六七八九".indexOf(s.charAt(i));
   if(digit<0)throw new IllegalArgumentException();
   value=value*10+digit;
  }
  return value;
 }
 static LocalDate resolve(Matcher m,LocalDate today){
  String word=m.group();
  LocalDate relative=AI.relative(word,today);
  if(relative!=null)return relative;
  if(word.contains("周")||word.contains("星期")||word.contains("礼拜")){
   int day=Math.min(6,"一二三四五六日天".indexOf(word.charAt(word.length()-1)));
   return today.plusDays(Math.floorMod(day-today.getDayOfWeek().getValue()+1,7));
  }
  String yr=m.group(3)==null?m.group(4):m.group(1);
  String month=m.group(3)==null?m.group(5):m.group(2);
  int date=num(m.group(3)==null?m.group(6):m.group(3));
  if(date<1||date>31)throw new IllegalArgumentException();
  if(yr!=null){
   if(month==null)throw new IllegalArgumentException();
   return LocalDate.of(num(yr),num(month),date);
  }
  YearMonth cur=YearMonth.from(today);
  if(month!=null)cur=cur.withMonth(num(month));
  for(int i=0;i<10;i++,cur=month==null?cur.plusMonths(1):cur.plusYears(1)){
   if(cur.isValidDay(date)&&!cur.atDay(date).isBefore(today))return cur.atDay(date);
  }
  throw new IllegalArgumentException();
 }
 static Event parse(String raw,LocalDate today,LocalDate selected){
  String s=raw.trim().replace("明晚","明天晚上").replace("今晚","今天晚上").replace("明早","明天早上");
  if(s.length()>256||s.matches(".*(?:每周|每天|每月|每年|下个月|下月|本月|上周|上个星期|昨天|后年|明年).*"))return null;
  try{
   Rule notice=Rule.NONE;
   Matcher lead=LEAD.matcher(s);
   if(lead.find()){
    if(lead.group().startsWith("前一天"))notice=Rule.NIGHT;
    else if(lead.group().startsWith("当天"))notice=Rule.EARLY;
    else{
     if(lead.group(1).equals("半")&&!lead.group(2).equals("小时"))return null;
     int minutes=lead.group(1).equals("半")?30:num(lead.group(1))*(lead.group(2).equals("小时")?60:lead.group(2).equals("天")?1440:1);
     notice=Rule.ahead(minutes);
    }
    s=lead.replaceFirst("");if(LEAD.matcher(s).find())return null;
   }
   Matcher d=DATE.matcher(s);
   LocalDate date=selected;
   boolean dated=d.find();
   if(dated){
    date=resolve(d,today);s=d.replaceFirst("");
    if(DATE.matcher(s).find())return null;
   }
   Matcher clock=TIME.matcher(s);
   Event e=new Event(date);
   if(clock.find()){
    int h=num(clock.group(2));String part=clock.group(1),mm=clock.group(3);
    int min=clock.group(4)!=null?num(clock.group(4)):mm==null?0:mm.equals("半")?30:mm.equals("一刻")?15:mm.equals("三刻")?45:num(mm);
    if(part!=null){
     if(h<12&&(part.equals("下午")||part.equals("晚上")||part.equals("傍晚")||part.equals("中午")&&h<6))h+=12;
     if(h==12&&(part.equals("凌晨")||part.equals("晚上")))h=0;
    }
    e.start=date.atTime(h,min);e.end=e.start.plusHours(1);s=clock.replaceFirst("");
    if(TIME.matcher(s).find())return null;
   }else{
    if(!dated||notice.kind==Rule.LEAD)return null;
    Matcher part=Pattern.compile(PART+"|全天").matcher(s);
    if(part.find()){e.slot=part.group();s=part.replaceFirst("");}
    e.noClock=!e.slot.equals("全天");e.all=true;e.start=date.atStartOfDay();e.end=e.start.plusDays(1);
   }
   e.title=s.replaceFirst("^[，。 、,]+","").replaceFirst("[，。 、,]+$","").trim();
   if(e.title.isEmpty()||e.title.contains("提醒")||e.title.contains("提前")||e.title.matches(".*[0-9][:：][0-9].*"))return null;
   e.category=Agenda.guess(e.title);e.notice=notice;return e;
  }catch(IllegalArgumentException|DateTimeException invalid){return null;}
 }
}
