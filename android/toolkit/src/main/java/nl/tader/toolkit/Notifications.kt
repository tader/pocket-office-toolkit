package nl.tader.toolkit

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.*
import java.lang.ref.WeakReference
import org.json.JSONArray
import org.json.JSONObject

/** Interactive callbacks live for the activity session; persistent non-interactive notices survive restart. */
object EpocNotifications {
 private val main=Handler(Looper.getMainLooper())
 private enum class Mode { HIDDEN, PREVIEW, INBOX }
 private sealed class Input {
  class Progress(var value:Int?):Input()
  class YesNo(val result:(Boolean)->Unit):Input()
  class Options(val labels:List<String>,val result:(Int)->Unit,var selected:Int=0):Input()
 }
 private class Notice(val app:String,val message:String,val persistent:Boolean,val key:String?,val input:Input?)
 private class Title(val name:String,val view:WeakReference<TextView>)
 private class State(activity:Activity,content:FrameLayout){
  val activity=WeakReference(activity);val content=WeakReference(content)
  val notices=mutableListOf<Notice>();val titles=mutableListOf<Title>()
  var active=activity.title?.toString().orEmpty();var mode=Mode.HIDDEN;var preview:Notice?=null
  var overlay:View?=null;var returnFocus:WeakReference<View>?=null;var generation=0;var dismissKey=0
  init {try{val saved=JSONArray(activity.getSharedPreferences("notifications",0).getString("persistent","[]"));for(i in 0 until saved.length()){val row=saved.getJSONObject(i);val app=row.getString("app");val message=row.getString("message");val key=if(row.isNull("key"))null else row.getString("key");notices.add(Notice(app,message,true,key,null))}}catch(_:Exception){}}
 }
 private fun persist(s:State){val a=s.activity.get()?:return;val rows=JSONArray();s.notices.filter{it.persistent&&it.input==null}.forEach{rows.put(JSONObject().put("app",it.app).put("message",it.message).put("key",it.key?:JSONObject.NULL))};a.getSharedPreferences("notifications",0).edit().putString("persistent",rows.toString()).apply()}
 private class NoticeScroll(context:Context):ScrollView(context){
  override fun onMeasure(width:Int,height:Int){val cap=(resources.displayMetrics.heightPixels/3).coerceAtLeast(1);super.onMeasure(width,View.MeasureSpec.makeMeasureSpec(cap,View.MeasureSpec.AT_MOST))}
 }
 private fun dp(c:Context,n:Int)=(n*c.resources.displayMetrics.density+.5f).toInt()
 private fun activity(context:Context):Activity? {var c=context;while(c is ContextWrapper){if(c is Activity)return c;val next=c.baseContext;if(next===c)break;c=next};return c as? Activity}
 private fun state(a:Activity):State? {
  if(a.isFinishing || (android.os.Build.VERSION.SDK_INT>=17 && a.isDestroyed))return null
  val content=a.findViewById<FrameLayout>(android.R.id.content)?:return null
  return (content.getTag(R.id.notification_state) as? State)?:State(a,content).also{content.setTag(R.id.notification_state,it)}
 }
 private fun label(en:String,nl:String)=UiStyle.label(en,nl)
 private fun updateTitles(s:State){
  s.titles.removeAll{it.view.get()==null}
  for(binding in s.titles){val v=binding.view.get()?:continue;val count=s.notices.size;v.text=binding.name+(if(count>0)" · $count" else "");v.contentDescription=binding.name+" · "+label("Notifications","Meldingen")+" ($count)"}
 }
 /** Bind the app title wherever the shell places it; every app opens the same inbox. */
 fun bindTitle(title:TextView,name:String){
  val a=activity(title.context)?:return;val s=state(a)?:return
  s.titles.removeAll{it.view.get()==null||it.view.get()===title};s.titles.add(Title(name,WeakReference(title)))
  title.isFocusable=true;title.isClickable=true;title.setOnClickListener{toggle(a)};updateTitles(s)
 }
 /** Switch app context and hide the current presentation without removing its notices. */
 fun activate(a:Activity,name:String){val s=state(a)?:return;if(s.active!=name){s.active=name;s.mode=Mode.HIDDEN;s.preview=null;s.generation++;render(s)}}
 fun toggle(context:Context){val a=activity(context)?:return;val s=state(a)?:return
  if(s.mode==Mode.INBOX){hide(s);return}
  s.returnFocus=WeakReference(a.currentFocus?:s.content.get()?.findFocus());s.mode=Mode.INBOX;s.preview=null;s.generation++;render(s,true)
 }
 /** Let Escape and Back dismiss a presentation even when a child button has focus. */
 internal fun handleKey(a:Activity,event:KeyEvent):Boolean {
  if(event.keyCode!=KeyEvent.KEYCODE_ESCAPE&&event.keyCode!=KeyEvent.KEYCODE_BACK)return false
  val s=a.findViewById<FrameLayout>(android.R.id.content)?.getTag(R.id.notification_state) as? State?:return false
  if(event.action==KeyEvent.ACTION_UP&&s.dismissKey==event.keyCode){s.dismissKey=0;return true}
  if(s.mode==Mode.HIDDEN)return false
  if(event.action==KeyEvent.ACTION_DOWN){s.dismissKey=event.keyCode;hide(s)}
  return true
 }
 private fun hide(s:State){s.mode=Mode.HIDDEN;s.preview=null;s.generation++;render(s);s.returnFocus?.get()?.takeIf{it.isAttachedToWindow}?.requestFocus();s.returnFocus=null}
 private fun remove(s:State,n:Notice){s.notices.remove(n);if(n.persistent&&n.input==null)persist(s);if(s.preview===n||(s.mode==Mode.INBOX&&s.notices.isEmpty())){hide(s);return};s.generation++;render(s,focus=s.mode==Mode.INBOX)}
 /** Remove a keyed notice, such as the warning for a request that has recovered. */
 fun dismiss(context:Context,key:String,app:String?=null){if(Looper.myLooper()!=Looper.getMainLooper()){main.post{dismiss(context,key,app)};return};val a=activity(context)?:return;val s=state(a)?:return;val source=app?:a.title?.toString().orEmpty();val removed=s.notices.filter{it.key==key&&it.app==source};if(removed.isEmpty())return;s.notices.removeAll(removed.toSet());if(removed.any{it.persistent&&it.input==null})persist(s);if(s.preview in removed||(s.mode==Mode.INBOX&&s.notices.isEmpty())){hide(s);return};s.generation++;render(s,focus=s.mode==Mode.INBOX)}
 private fun put(context:Context,message:String,persistent:Boolean,key:String?,app:String?,input:Input?){
  if(Looper.myLooper()!=Looper.getMainLooper()){main.post{put(context,message,persistent,key,app,input)};return}
  val a=activity(context);val s=a?.let(::state);if(a==null||s==null){Toast.makeText(context,message,Toast.LENGTH_LONG).show();return}
  val source=app?:a.title?.toString().orEmpty().ifEmpty{label("Pocket Office","Pocket Office")}
  var removedPersistent=false
  if(key!=null){val old=s.notices.firstOrNull{it.key==key&&it.app==source};if(old!=null){if(old.message==message||old.input!=null)return;removedPersistent=old.persistent;s.notices.remove(old)}}
  val notice=Notice(source,message,persistent,key,input);s.notices.add(notice)
  if((persistent&&input==null)||removedPersistent)persist(s)
  // Bound passive history. Persistent notices and unanswered questions are never evicted.
  while(s.notices.count{!it.persistent&&it.input==null}>100){val oldest=s.notices.first{!it.persistent&&it.input==null};s.notices.remove(oldest)}
  if(s.mode!=Mode.INBOX&&source==s.active){s.mode=Mode.PREVIEW;s.preview=notice;s.generation++;val generation=s.generation;render(s);if(!persistent&&input==null){val weak=WeakReference(s);main.postDelayed({weak.get()?.let{if(it.generation==generation&&it.mode==Mode.PREVIEW&&it.preview===notice)hide(it)}},5000)}}else render(s)
 }
 /** Show or update one ongoing operation. Null means the progress is not known. */
 fun progress(context:Context,key:String,message:String,value:Int?=null,app:String?=null){
  require(key.isNotBlank());require(value==null||value in 0..100)
  if(Looper.myLooper()!=Looper.getMainLooper()){main.post{progress(context,key,message,value,app)};return}
  val a=activity(context)?:return;val s=state(a)?:return;val source=app?:a.title?.toString().orEmpty().ifEmpty{label("Pocket Office","Pocket Office")}
  val existing=s.notices.firstOrNull{it.app==source&&it.key==key};val progress=existing?.input as? Input.Progress
  if(existing!=null&&progress==null)return
  if(progress!=null&&existing.message==message){if(progress.value!=value){progress.value=value;render(s,focus=s.mode==Mode.INBOX)};return}
  if(existing!=null){s.notices.remove(existing);if(s.preview===existing)s.preview=null}
  put(context,message,false,key,source,Input.Progress(value))
 }
 /** A successfully completed operation disappears from the inbox. */
 fun completeProgress(context:Context,key:String,app:String?=null){dismiss(context,key,app)}
 /** Temporary notices hide after five seconds but remain in the session inbox; persistent ones stay visible until hidden or closed. */
 fun show(context:Context,message:String,persistent:Boolean=false,key:String?=null,app:String?=null)=put(context,message,persistent,key,app,null)
 /** Closing or hiding a question never invokes its callback. */
 fun confirm(context:Context,message:String,key:String?=null,app:String?=null,onResult:(Boolean)->Unit)=put(context,message,true,key,app,Input.YesNo(onResult))
 fun choose(context:Context,message:String,options:List<String>,key:String?=null,app:String?=null,onResult:(Int)->Unit){require(options.isNotEmpty());put(context,message,true,key,app,Input.Options(options.toList(),onResult))}
 private fun button(a:Activity,label:String,action:()->Unit)=Button(a).apply{text=label;isAllCaps=false;minWidth=0;minimumWidth=0;setOnClickListener{action()}}
 private class HideIcon:android.graphics.drawable.Drawable(){
  private val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{style=android.graphics.Paint.Style.STROKE;strokeWidth=1.6f;strokeCap=android.graphics.Paint.Cap.ROUND;strokeJoin=android.graphics.Paint.Join.ROUND}
  override fun draw(canvas:android.graphics.Canvas){
   val save=canvas.save();canvas.translate(bounds.left.toFloat(),bounds.top.toFloat());canvas.scale(bounds.width()/24f,bounds.height()/24f);paint.color=UiStyle.current().ink
   canvas.drawRect(3f,7f,17f,20f,paint);canvas.drawLine(11f,14f,21f,4f,paint);canvas.drawLine(16f,4f,21f,4f,paint);canvas.drawLine(21f,4f,21f,9f,paint);canvas.restoreToCount(save)
  }
  override fun setAlpha(alpha:Int){paint.alpha=alpha}
  override fun setColorFilter(filter:android.graphics.ColorFilter?){paint.colorFilter=filter}
  @Deprecated("Drawable compatibility") override fun getOpacity()=android.graphics.PixelFormat.TRANSLUCENT
 }
 private fun render(s:State,focus:Boolean=false){
  val a=s.activity.get()?:return;val content=s.content.get()?:return
  s.overlay?.let{content.removeView(it)};s.overlay=null;updateTitles(s)
  if(s.mode==Mode.HIDDEN)return
  val box=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(a,8),dp(a,4),dp(a,8),dp(a,4));UiStyle.watch(this,"notice-inbox"){background=UiStyle.background(a,UiStyle.current().paper)};elevation=dp(a,6).toFloat()}
  val scroll=NoticeScroll(a).apply{isVerticalScrollBarEnabled=true;addView(box,FrameLayout.LayoutParams(-1,-2))}
  val width=minOf(dp(a,440),a.resources.displayMetrics.widthPixels-dp(a,16)).coerceAtLeast(dp(a,160))
  content.addView(scroll,FrameLayout.LayoutParams(width,-2,Gravity.TOP or Gravity.END).apply{setMargins(dp(a,8),dp(a,8),dp(a,8),dp(a,8))});s.overlay=scroll
  scroll.setOnKeyListener{_,code,event->if(event.action==KeyEvent.ACTION_DOWN&&code==KeyEvent.KEYCODE_ESCAPE){hide(s);true}else false}
  val top=LinearLayout(a).apply{gravity=Gravity.CENTER_VERTICAL}
  val title=TextView(a).apply{text=if(s.mode==Mode.INBOX)label("Notifications","Meldingen") else s.preview?.app.orEmpty();setTypeface(null,android.graphics.Typeface.BOLD);textSize=13f;UiStyle.bindText(this)}
  top.addView(title,LinearLayout.LayoutParams(0,-2,1f))
  val hideButton=button(a,""){hide(s)}.apply{contentDescription=label("Hide notifications","Meldingen verbergen");minHeight=0;minimumHeight=0;setPadding(dp(a,8),0,dp(a,8),0);val icon=HideIcon().apply{setBounds(0,0,dp(a,24),dp(a,24))};setCompoundDrawables(icon,null,null,null);gravity=Gravity.CENTER;UiStyle.watch(this,"notice-hide-icon"){icon.invalidateSelf()}}
  top.addView(hideButton,LinearLayout.LayoutParams(dp(a,40),dp(a,40)));box.addView(top)
  val rows=if(s.mode==Mode.INBOX)s.notices.asReversed().toList() else listOfNotNull(s.preview)
  if(rows.isEmpty())box.addView(TextView(a).apply{text=label("No notifications","Geen meldingen");UiStyle.bindText(this)})
  for(n in rows){
   val card=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;setPadding(0,dp(a,4),0,dp(a,6))}
   if(s.mode==Mode.INBOX)card.addView(TextView(a).apply{text=n.app;textSize=11f;setTypeface(null,android.graphics.Typeface.BOLD);UiStyle.watch(this,"notice-source"){setTextColor(UiStyle.current().muted)}})
   val line=LinearLayout(a).apply{gravity=Gravity.CENTER_VERTICAL}
   val message=TextView(a).apply{text=n.message;textSize=14f;if(s.mode==Mode.PREVIEW){maxLines=3;ellipsize=android.text.TextUtils.TruncateAt.END};UiStyle.bindText(this)}
   line.addView(message,LinearLayout.LayoutParams(0,-2,1f));line.addView(button(a,label("Close","Sluiten")){remove(s,n)});card.addView(line)
   when(val input=n.input){
    is Input.Progress->{card.addView(ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal).apply{max=100;isIndeterminate=input.value==null;input.value?.let{progress=it};contentDescription=n.message},LinearLayout.LayoutParams(-1,dp(a,8)))}
    is Input.YesNo->{val actions=LinearLayout(a).apply{gravity=Gravity.END};actions.addView(button(a,label("No","Nee")){remove(s,n);input.result(false)});actions.addView(button(a,label("Yes","Ja")){remove(s,n);input.result(true)});card.addView(actions)}
    is Input.Options->{val actions=LinearLayout(a).apply{gravity=Gravity.CENTER_VERTICAL};val spinner=Spinner(a).apply{contentDescription=n.message;adapter=ArrayAdapter(a,android.R.layout.simple_spinner_item,input.labels).also{it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)};setSelection(input.selected);onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener{override fun onItemSelected(parent:android.widget.AdapterView<*>?,view:View?,position:Int,id:Long){input.selected=position};override fun onNothingSelected(parent:android.widget.AdapterView<*>?) {}}};actions.addView(spinner,LinearLayout.LayoutParams(0,-2,1f));actions.addView(button(a,"OK"){val selected=spinner.selectedItemPosition;remove(s,n);if(selected>=0)input.result(selected)});card.addView(actions)}
    null->Unit
   }
   box.addView(card)
  }
  if(focus)hideButton.requestFocus() else s.preview?.let{scroll.announceForAccessibility(it.message)}
 }
}
