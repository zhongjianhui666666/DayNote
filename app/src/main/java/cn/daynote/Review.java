package cn.daynote;

import android.app.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.*;
import java.io.*;

abstract class Review extends Editor {
 abstract void closePreview();
 boolean saving;
 void pasteDates(){
  LinearLayout l=box(false);pad(l,18,12);
  l.addView(label("输入或粘贴文字，只写几号，不用写月份。内容仅在本机处理。",14,muted));gap(l,10);
  EditText title=field(l,"活动名称（选填）",""),source=field(l,"例如：暂定 8 号下午，9 号备选","");
  source.setSingleLine(false);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("从文字中提取日期").setView(l).setNegativeButton("取消",null).setPositiveButton("提取日期",null).show();
  dialog.getButton(-1).setOnClickListener(v->{
   List<Event> items=AI.fromText(title.getText().toString(),source.getText().toString());
   if(items.isEmpty()){source.setError("请把同一个月的日期分开写，例如「8 号、9 号」，不要写月份或日期范围。");return;}
   dialog.dismiss();review(items);
  });
 }
 void changeMonth(List<Event> items,Runnable update){
   Event first=items.stream().filter(e->e.pendingDay>0).findFirst().orElse(null);
   if(first==null)return;
   LinearLayout wrap=box(false);pad(wrap,20,10);
   wrap.addView(label("只修改以下日程的年份和月份，几号、几点保持不变。",15,muted));
   StringBuilder detail=new StringBuilder();
   for(Event e:items)if(e.pendingDay>0)detail.append(e.pendingDay).append(" 号  ").append(e.title).append("  ").append("\n");
   TextView summary=label(detail.toString().trim(),15,ink);summary.setMaxLines(5);wrap.addView(summary);
   LinearLayout pickers=box(true);wrap.addView(pickers);
   NumberPicker year=new NumberPicker(this),month=new NumberPicker(this);
   year.setMinValue(1900);year.setMaxValue(2100);year.setValue(first.start.getYear());
   month.setMinValue(1);month.setMaxValue(12);month.setValue(first.start.getMonthValue());
   year.setFormatter(n->n+" 年");month.setFormatter(n->n+" 月");
   flex(pickers,year);flex(pickers,month);
   AlertDialog d=new AlertDialog.Builder(this).setTitle("确认活动月份").setView(wrap).setNegativeButton("返回",null).setNeutralButton("稍后再选",(dialog,w)->{
    for(Event e:items)if(e.pendingDay>0){
     e.note=e.pendingDay+" 号  "+(e.all?"":e.start.toLocalTime()+"  ")+e.note;e.pendingDay=0;e.undated=true;
     e.start=LocalDate.now().atTime(e.start.toLocalTime());e.end=e.start.plusHours(1);
    }
    update.run();
   }).setPositiveButton("使用所选月份",null).show();
   d.getButton(-1).setOnClickListener(v->{
    year.clearFocus();month.clearFocus();
    if(!AI.chooseMonth(items,YearMonth.of(year.getValue(),month.getValue()))){toast("有些日期在这个月不存在，请换一个月");return;}
    d.dismiss();update.run();
   });
 }

 void review(List<Event> items){
  AI.inferDays(items,LocalDate.now());
  LinearLayout l=page(),header=header(l,"确认日程",this::closePreview);
  List<Event> old=Event.read(this);
  List<Runnable> updates=new ArrayList<>();
  List<CheckBox> checks=new ArrayList<>();
  TextView all=button("全选",0,()->{});boolean single=items.size()==1;
  if(!single)header.addView(all);
  LinearLayout caption=box(true);l.addView(caption);
  TextView count=strong("识别结果  "+items.size(),14,muted);flex(caption,count);
  boolean[] adjusted={false};
  TextView month=button("调整月份",mint,()->{});(single?header:caption).addView(month);
  if(single)caption.setVisibility(View.GONE);
  Runnable showMonth=()->month.setVisibility(items.stream().anyMatch(e->e.pendingDay>0)?0:8);
  showMonth.run();
  month.setOnClickListener(v->changeMonth(items,()->{
   adjusted[0]=true;showMonth.run();for(Runnable r:updates)r.run();
  }));
  TextView save=primary("保存",()->{});dock(save);
  Runnable counter=()->{
   int selected=0,waiting=0;
   for(int i=0;i<checks.size();i++)if(checks.get(i).isChecked()){selected++;if(items.get(i).undated)waiting++;}
   all.setText(selected==items.size()?"取消全选":"全选");
   save.setText(selected==0?"请选择要保存的安排":selected==waiting?"保存 "+selected+" 条待办":waiting==0?"保存 "+selected+" 条日程":"保存 "+selected+" 条安排");
   save.setEnabled(selected>0);save.setAlpha(selected>0?1f:.48f);
  };
  all.setOnClickListener(v->{boolean on=checks.stream().anyMatch(c->!c.isChecked());for(CheckBox chk:checks)chk.setChecked(on);});
  for(Event e:items){
   if(!single)gap(l,12);
   LinearLayout card=card(l,0,0);
   LinearLayout wrap=box(false);p(wrap,10,10,10,0);card.addView(wrap);
   DatePanel panel=new DatePanel(this,single);wrap.addView(panel);
   LinearLayout head=box(true);p(head,18,single?16:10,9,single?15:10);card.addView(head);
   LinearLayout main=box(false);flex(head,main);
   TextView title=label("",single?24:20,ink);main.addView(title);
   TextView time=strong("",single?18:16,green);p(time,0,6,0,0);main.addView(time);
   iconText(time,R.drawable.i_clock,green,single?20:17);
   TextView place=label("",15,muted);iconText(place,R.drawable.i_pin,muted,17);limit(place,2);p(place,0,5,0,0);main.addView(place);
   TextView badge=tag("",amber,cream);main.addView(badge,WRAP,WRAP);
   ((LinearLayout.LayoutParams)badge.getLayoutParams()).topMargin=dp(7);
   CheckBox check=new CheckBox(this);check.setButtonDrawable((Drawable)null);check.setGravity(Gravity.CENTER);
   check.setMinWidth(0);check.setMinHeight(0);pad(check,0,0);
   FrameLayout target=new FrameLayout(this);head.addView(target,dp(48),dp(52));
   target.addView(check,new FrameLayout.LayoutParams(dp(26),dp(26),Gravity.CENTER));
   checks.add(check);touch(target,20,check::toggle);
   Runnable select=()->{
    boolean on=check.isChecked();
    GradientDrawable g=shape(on?green:white,30);
    if(!on)g.setStroke(dp(2),0xffB5C8C2);
    check.setBackground(g);check.setForeground(on?glyph(R.drawable.i_check,white,18):null);
    GradientDrawable border=shape(white,22);
    if(!single&&on)border.setStroke(dp(1),0xff8ECBBB);
    card.setBackground(border);panel.setAlpha(on?1f:.68f);counter.run();
   };
   check.setOnCheckedChangeListener((v,on)->{select.run();pop(v);});
   rule(card);
   LinearLayout actions=box(true);p(actions,10,2,10,2);card.addView(actions);
   LinearLayout detail=box(false);p(detail,16,4,16,16);card.addView(detail);detail.setVisibility(8);
   TextView reveal=button("查看依据",0,()->{});reveal.setTextColor(muted);reveal.setTextSize(14);pad(reveal,6,6);
   iconText(reveal,R.drawable.i_down,muted,16);actions.addView(reveal);
   spacer(actions);
   TextView editButton=button("编辑",0,()->{});iconText(editButton,R.drawable.i_edit,green,16);actions.addView(editButton);
   reveal.setOnClickListener(v->{
    boolean show=detail.getVisibility()!=0;
    detail.setVisibility(show?0:8);reveal.setText(show?"收起":"查看依据");
    iconText(reveal,show?R.drawable.i_up:R.drawable.i_down,muted,16);
    if(show)appear(detail,0,-5);
   });
   LinearLayout alerts=box(false);
   if(single){l.addView(alerts);gap(alerts,14);}else{card.addView(alerts);rule(alerts);}
   int index=checks.size()-1;
   java.util.function.Consumer<Rule> apply=r->{
    e.notice=r;
    if(r.enabled())check.setChecked(true);
    updates.get(index).run();
   };
   Choices quick=single?new Choices(alerts,true,apply):null;
   TextView bell=button("",0,()->chooseNotice(e.start,e.all,e.repeat,e.notice,apply));
   if(!single){
    bell.setGravity(Gravity.CENTER_VERTICAL);
    bell.setCompoundDrawables(glyph(R.drawable.i_bell,green,18),null,glyph(R.drawable.i_right,green,16),null);
    bell.setCompoundDrawablePadding(dp(9));pad(bell,18,8);bell.setMinHeight(dp(50));alerts.addView(bell);
   }
   Runnable render=()->{
    boolean dup=old.stream().anyMatch(a->Agenda.same(a,e))||items.subList(0,index).stream().anyMatch(a->Agenda.same(a,e));
    if(title.length()==0)check.setChecked(!dup&&!e.backup&&!e.undated);
    else if(dup&&!e.notice.enabled())check.setChecked(false);
    select.run();check.setContentDescription("选择"+e.title);
    LocalDate date=e.start.toLocalDate();String tag=tagOf(e);
    wrap.setVisibility(e.undated?View.GONE:View.VISIBLE);
    panel.showDay(date);
    title.setText(bare(e.title));time.setText(e.undated?"待办 · 未定日期":eventTime(e));
    place.setText(e.place);place.setVisibility(e.place.isEmpty()||e.title.contains(e.place)?8:0);
    List<String> tags=new ArrayList<>();
    if(!tag.isEmpty())tags.add(tag);
    if(dup)tags.add("日程已存在");
    String conflict=Agenda.conflict(e,old);
    if(conflict.isEmpty())conflict=Agenda.conflict(e,items);
    if(!conflict.isEmpty())tags.add("时间重叠 · "+conflict);
    if(e.pendingDay>0&&!adjusted[0])tags.add("推算日期");
    badge.setText(String.join(" · ",tags));badge.setVisibility(tags.isEmpty()?8:0);
    detail.removeAllViews();
    if(!e.evidence.isEmpty())explain(detail,"原文",e.evidence);
    if(!e.note.isEmpty())explain(detail,"备注",e.note);
    if(!e.reason.isEmpty())explain(detail,"识别说明",e.reason);
    if(!e.undated&&e.pendingDay>0&&!adjusted[0])explain(detail,"日期","从今天起最近的 "+e.pendingDay+" 号");
    if(e.undated)explain(detail,"待办","编辑并补充日期后即可设置提醒。");
    reveal.setVisibility(detail.getChildCount()==0?8:0);
    alerts.setVisibility(e.undated?8:0);
    if(e.undated)e.notice=Rule.NONE;
    if(single)quick.render(e.notice,e.start,e.all,e.repeat);
    else bell.setText(e.notice.enabled()?e.notice.caption(e.start)+" 提醒":"不提醒");
   };
   updates.add(render);render.run();
   Runnable editAction=()->{
    LocalDate original=e.start.toLocalDate();boolean wasPending=e.undated;
    edit(e,false,()->{
     if(e.undated||!original.equals(e.start.toLocalDate()))e.pendingDay=0;
     if(wasPending&&!e.undated&&!e.backup)check.setChecked(true);
     showMonth.run();updates.forEach(Runnable::run);
    });
   };
   touch(panel,18,()->{
    LocalDate oldDay=e.start.toLocalDate();
    new DatePickerDialog(this,(v,y,m,d)->{
     Duration span=Duration.between(e.start,e.end);
     e.start=LocalDate.of(y,m+1,d).atTime(e.start.toLocalTime());e.end=e.start.plus(span);
     e.pendingDay=0;showMonth.run();updates.forEach(Runnable::run);
    },oldDay.getYear(),oldDay.getMonthValue()-1,oldDay.getDayOfMonth()).show();
   });
   touch(main,12,editAction);editButton.setOnClickListener(v->editAction.run());
   if(checks.size()<=6)appear(card,checks.size()*35,14);
   if(single)appear(alerts,80,11);
  }
  if(draft!=null){
   gap(l,14);source(l,draft,kind,false);
  }
  counter.run();
  save.setOnClickListener(v->{
   if(saving)return;
   List<Event> chosen=new ArrayList<>();for(int i=0;i<checks.size();i++)if(checks.get(i).isChecked())chosen.add(items.get(i));
   if(chosen.isEmpty())return;
   for(Event e:chosen)if(e.notice.enabled()&&e.notice.nextStart(e,LocalDateTime.now())==null){
    toast("「"+bare(e.title)+"」的提醒时间已过，请重新设置");return;
   }
   withNotifications(chosen.stream().anyMatch(e->e.notice.enabled()),()->{
    if(saving||!save.isAttachedToWindow())return;
    saving=true;save.setEnabled(false);save.setText("保存中…");
    try{
     boolean ok=Event.saveImported(this,chosen,draft,kind);
     draft=null;
     LocalDate date=chosen.stream().filter(e->!e.undated).map(e->e.start.toLocalDate()).findFirst().orElse(null);
     v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
     toast(ok?"已保存 "+chosen.size()+" 条安排和原图":"日程已保存，系统未能安排提醒");done(date);
    }catch(Exception ex){toast("保存失败，请检查存储空间");saving=false;counter.run();}
   });
  });
 }
 void explain(LinearLayout parent,String title,String body){
  gap(parent,8);parent.addView(strong(title,12,green));gap(parent,4);
  TextView text=label(body,14,muted);text.setTextIsSelectable(true);parent.addView(text);
 }
}
