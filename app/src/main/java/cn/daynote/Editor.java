package cn.daynote;
import android.app.*;
import android.os.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.io.*;
import java.util.*;

abstract class Editor extends AlertScreen {
 abstract void done(LocalDate date);
 File draft;
 String kind="";
 void source(LinearLayout parent,File file,String name,boolean saved){
  LinearLayout row=box(true);bg(row,saved?tint:white,18);pad(row,12,10);parent.addView(row);
  ImageView thumb=new ImageView(this);thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
  bg(thumb,line,10);thumb.setClipToOutline(true);row.addView(thumb,dp(46),dp(50));
  Photos.thumb(file,thumb);gap(row,12);
  LinearLayout text=box(false);flex(row,text);text.addView(strong(name+"原图",15,ink));gap(text,3);
  text.addView(label(saved?"已保存在本机":"保存时附上原图",12,muted));
  row.addView(icon(R.drawable.i_expand,green,20,"查看原图"));gap(row,4);
  touch(row,18,()->Viewer.open(this,file,name));
 }
 void pick(LocalDateTime[] t,int index,boolean all,Runnable update){
  LocalDateTime a=t[index];
  new DatePickerDialog(this,(view,y,m,d)->{
   LocalDate date=LocalDate.of(y,m+1,d);
   if(all){t[index]=date.atStartOfDay();update.run();return;}
   new TimePickerDialog(this,(v,h,min)->{
    Duration span=Duration.between(t[0],t[1]);t[index]=date.atTime(h,min);
    if(index==0)t[1]=t[0].plus(span);update.run();
   },a.getHour(),a.getMinute(),true).show();
  },a.getYear(),a.getMonthValue()-1,a.getDayOfMonth()).show();
 }
 LinearLayout setting(LinearLayout parent,int icon,String name){
  LinearLayout row=box(true);row.setMinimumHeight(dp(49));parent.addView(row);
  row.addView(icon(icon,muted,19,null));gap(row,10);flex(row,label(name,15,ink));return row;
 }
 Switch toggle(LinearLayout parent,int glyph,String name,boolean on){
  LinearLayout row=setting(parent,glyph,name);Switch s=new Switch(this);s.setContentDescription(name);s.setChecked(on);row.addView(s);touch(row,12,s::toggle);return s;
 }
 TextView option(LinearLayout parent,int glyph,String name,String[] values,int at,int[] index){
  LinearLayout row=setting(parent,glyph,name);index[0]=at;
  TextView t=label(values[at],14,green);row.addView(t);gap(row,8);row.addView(icon(R.drawable.i_right,muted,17,null));
  touch(row,12,()->new AlertDialog.Builder(this).setTitle(name).setSingleChoiceItems(values,index[0],(d,w)->{
   index[0]=w;t.setText(values[w]);d.dismiss();
  }).show());return t;
 }
 String finishLabel(Event e,LocalDateTime t){
  return e.complete(t)?"撤销完成":e.repeat!=0?"完成本次":!e.undated&&t.isAfter(LocalDateTime.now())?"提前完成":"标记完成";
 }
 void finishSheet(Event e,LocalDateTime t,Dialog editor){
  boolean completed=e.complete(t);
  LinearLayout body=sheetContent();Dialog sheet=sheet(body);
  body.addView(label(bare(e.title),21,ink));gap(body,8);
  if(!e.undated){body.addView(strong(date(t.toLocalDate())+"  "+(e.all?eventTime(e):t.toLocalTime()),15,green));gap(body,10);}
  boolean future=e.notice.enabled()&&e.notice.at(t).isAfter(LocalDateTime.now());
  String hint=completed?(future?"将恢复 "+Rule.shortTime(e.notice.at(t))+" 的提醒。":"将恢复为未完成，已过时的提醒不会补发。")
   :e.notice.enabled()?"完成后会取消本次提醒，包括稍后提醒。":"完成后仍可查看和撤销。";
  if(e.repeat!=0)hint+="其他日期不受影响。";
  if(editor!=null)hint+="本次操作不会保存编辑中的修改。";
  body.addView(label(hint,14,muted));gap(body,20);
  body.addView(primary(finishLabel(e,t),()->withNotifications(completed&&future,()->{
   if(!sheet.isShowing())return;
   try{
    Event latest=new Event(new org.json.JSONObject(Event.db(this).getString(e.id,"")));
    if(!latest.undated&&!t.equals(latest.on(t.toLocalDate())))throw new IllegalStateException();
    latest.mark(t,!completed);
    boolean ok=Event.save(this,latest,false);
    if(!completed)Reminder.dismiss(this,latest,t);
    sheet.dismiss();if(editor!=null)editor.dismiss();
    toast(!ok?"状态已保存，请检查提醒设置":completed?future?"已撤销，提醒已恢复":"已撤销完成":e.notice.enabled()?"已完成，本次提醒已取消":"已完成");
    done(latest.undated?null:t.toLocalDate());
   }catch(Exception err){toast("更新失败，请刷新后重试");}
  })));
  gap(body,4);body.addView(button("取消",0,sheet::dismiss));sheet.show();
 }
 void edit(Event e,boolean existing,Runnable callback){edit(e,existing,callback,e.start);}
 void edit(Event e,boolean existing,Runnable callback,LocalDateTime occurrence){
  LinearLayout l=sheetContent();Dialog dialog=sheet(l);
  LinearLayout head=box(true);l.addView(head);flex(head,label(existing?"编辑安排":callback!=null?"调整安排":e.undated?"新建待办":"新建日程",21,ink));
  head.addView(tool(R.drawable.i_cross,"关闭",tint,dialog::dismiss));gap(l,14);
  if(existing&&e.repeat!=0){l.addView(label("修改会应用到整个重复系列",13,amber));gap(l,8);}
  boolean quick=!existing&&callback==null&&!e.undated;
  LinearLayout input=box(true);l.addView(input);
  EditText title=field(input,quick?"标题或一句话":"标题",e.title);title.setTextSize(18);
  title.setLayoutParams(new LinearLayout.LayoutParams(0,WRAP,1));
  if(existing){
   gap(l,8);LinearLayout status=box(true);bg(status,mint,14);p(status,13,0,4,0);l.addView(status);
   String scope=e.repeat!=0?occurrence.getMonthValue()+"月"+occurrence.getDayOfMonth()+"日  ":"";
   TextView line=strong(scope+(e.complete(occurrence)?"已完成":e.notice.enabled()?"已设提醒":"未完成"),13,green);
   iconText(line,e.complete(occurrence)?R.drawable.i_check:R.drawable.i_clock,green,17);flex(status,line);
   Runnable action=()->finishSheet(e,occurrence,dialog);
   status.addView(button(finishLabel(e,occurrence),0,action));touch(status,14,action);
  }
  if(existing&&!e.original.isEmpty()){
   gap(l,10);source(l,Archive.path(getFilesDir(),e.original),e.origin,true);
  }
  gap(l,8);
  Switch pending=toggle(l,R.drawable.i_inbox,"存为待办",e.undated);
  LinearLayout sched=box(false);l.addView(sched);rule(sched);
  Switch all=toggle(sched,R.drawable.i_clock,e.noClock?"暂不设具体时间":"全天",e.all);
  LocalDateTime[] t=e.undated?new LocalDateTime[]{LocalDate.now().atTime(9,0),LocalDate.now().atTime(10,0)}:new LocalDateTime[]{e.start,e.end};
  TextView a=button("",mint,()->{}),b=button("",tint,()->{});sched.addView(a);sched.addView(b);
  ((LinearLayout.LayoutParams)b.getLayoutParams()).topMargin=dp(6);
  Rule[] alarm={e.notice};
  TextView alarmTitle=label("",14,green);
  TextView warning=label("",13,amber);bg(warning,cream,12);pad(warning,10,8);sched.addView(warning);
  List<Event> prior=Event.read(this);
  Runnable refresh=()->{
   Event check=new Event(t[0].toLocalDate());check.id=e.id;check.start=t[0];check.end=t[1];check.all=all.isChecked();
   String collision=Agenda.conflict(check,prior);
   warning.setText("时间重叠  ·  "+collision);warning.setVisibility(collision.isEmpty()?8:0);
   alarmTitle.setText(alarm[0].caption(t[0]));
   a.setText((all.isChecked()?"":"开始  ")+date(t[0].toLocalDate())+(all.isChecked()?"":"  "+t[0].toLocalTime()));
   b.setVisibility(all.isChecked()?View.GONE:View.VISIBLE);
   b.setText("结束  "+date(t[1].toLocalDate())+"  "+t[1].toLocalTime());
  };
  refresh.run();all.setOnCheckedChangeListener((v,on)->{
   if(!on&&e.all){
    int h=e.slot.contains("下午")?14:e.slot.contains("晚")?19:9;
    t[0]=t[0].toLocalDate().atTime(h,0);t[1]=t[0].plusHours(1);
   }
   refresh.run();
  });
  a.setOnClickListener(v->pick(t,0,all.isChecked(),refresh));b.setOnClickListener(v->pick(t,1,false,refresh));
  int[] rep={0};
  gap(sched,4);option(sched,R.drawable.i_cycle,"重复",repeats,e.repeat,rep);rule(sched);
  LinearLayout alarmRow=setting(sched,R.drawable.i_bell,"提醒");
  alarmRow.addView(alarmTitle);gap(alarmRow,7);alarmRow.addView(icon(R.drawable.i_right,muted,17,null));
  touch(alarmRow,12,()->chooseNotice(all.isChecked()?t[0].toLocalDate().atStartOfDay():t[0],all.isChecked(),rep[0],alarm[0],r->{
   alarm[0]=r;refresh.run();
  }));
  sched.setVisibility(e.undated?8:0);pending.setOnCheckedChangeListener((v,on)->{sched.setVisibility(on?8:0);if(!on)appear(sched,0,-5);});
  int[] category={e.category};rule(l);TextView categoryLabel=option(l,R.drawable.i_note,"分类",Agenda.names,e.category,category);
  if(quick){
   gap(input,8);
   TextView parse=button("解析",mint,()->{
    String raw=title.getText().toString();
    Event parsed=QuickText.parse(raw,LocalDate.now(),t[0].toLocalDate());
    if(parsed==null){
     title.setError("试试「下周三下午三点去图书馆，提前半小时提醒我」");title.requestFocus();return;
    }
    pending.setChecked(false);e.slot=parsed.slot;e.noClock=parsed.noClock;
    all.setChecked(parsed.all);t[0]=parsed.start;t[1]=parsed.end;
    if(parsed.notice.enabled())alarm[0]=parsed.notice;
    if(category[0]==0){category[0]=parsed.category;categoryLabel.setText(Agenda.names[category[0]]);}
    title.setText(parsed.title);title.setSelection(title.length());title.setError(null);
    refresh.run();pop(a);toast("已在本机填入，请核对后保存");
   });
   iconText(parse,R.drawable.i_magic,green,17);parse.setMinHeight(dp(50));input.addView(parse);
  }
  gap(l,8);EditText place=field(l,"地点",e.place);gap(l,8);EditText note=field(l,"备注",e.note);
  note.setSingleLine(false);note.setMaxLines(5);
  if(!e.evidence.isEmpty()||!e.reason.isEmpty()){
   gap(l,10);TextView extra=label(e.evidence+(e.reason.isEmpty()?"":"\n"+e.reason),13,muted);extra.setVisibility(8);
   TextView show=button("查看识别依据",white,()->{});l.addView(show);l.addView(extra);
   show.setOnClickListener(v->{boolean isOpen=extra.getVisibility()==0;extra.setVisibility(isOpen?8:0);show.setText(isOpen?"查看识别依据":"收起识别依据");if(!isOpen)appear(extra,0,-5);});
  }
  gap(l,14);LinearLayout actions=box(true);l.addView(actions);
  if(existing){
   ImageView del=tool(R.drawable.i_trash,"删除",dark?0xff432D30:0xffFFF0EC,()->new AlertDialog.Builder(this)
    .setMessage((e.repeat==0?"确定删除这条安排？":"确定删除整个重复系列？")+(e.original.isEmpty()?"":"\n没有其他日程引用的原图也会删除。"))
    .setNegativeButton("取消",null).setPositiveButton("删除",(d,w)->{
     try{Event.save(this,e,true);dialog.dismiss();done(e.undated?null:occurrence.toLocalDate());}catch(Exception err){toast("删除失败");}
    }).show());del.setColorFilter(red);actions.addView(del);gap(actions,12);
  }
  flex(actions,primary(callback==null?"保存":"完成修改",()->{
   if(title.getText().toString().trim().isEmpty()){title.setError("请填写标题");return;}
   if(!pending.isChecked()&&!all.isChecked()&&!t[1].isAfter(t[0])){toast("结束时间需晚于开始");return;}
   Rule selected=pending.isChecked()?Rule.NONE:alarm[0];
   LocalDateTime proposed=all.isChecked()?t[0].toLocalDate().atStartOfDay():t[0];
   boolean inactive=e.repeat==0&&rep[0]==0&&e.complete(occurrence);
   if(!inactive&&selected.enabled()&&rep[0]==0&&!selected.at(proposed).isAfter(LocalDateTime.now())&&
     (!existing||selected!=e.notice||!proposed.equals(e.start))){
    toast("提醒时间已过，请重新设置或选择不提醒");return;
   }
   withNotifications(callback==null&&!inactive&&selected.enabled(),()->{
   if(!dialog.isShowing())return;
   e.title=title.getText().toString().trim();e.place=place.getText().toString();e.note=note.getText().toString();
   e.all=all.isChecked();e.start=e.all?t[0].toLocalDate().atStartOfDay():t[0];e.end=e.all?e.start.plusDays(1):t[1];
   if(!e.all){e.noClock=false;e.slot="";}
   e.notice=selected;e.category=category[0];
   if((e.repeat==0)!=(rep[0]==0||pending.isChecked()))e.finished.clear();
   e.repeat=rep[0];
   e.undated=pending.isChecked();if(e.undated){e.repeat=0;e.start=LocalDate.now().atTime(9,0);e.end=e.start.plusHours(1);}
   if(callback!=null){callback.run();dialog.dismiss();return;}
   try{if(!Event.save(this,e,false))toast("已保存，系统未能安排提醒");dialog.dismiss();done(e.undated?null:e.repeat!=0&&e.begins(occurrence.toLocalDate())?occurrence.toLocalDate():e.start.toLocalDate());}catch(Exception err){toast("保存失败，请重试");}
   });
  }));
  dialog.show();
 }
}
