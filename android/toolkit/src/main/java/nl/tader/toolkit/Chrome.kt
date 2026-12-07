package nl.tader.toolkit
import android.content.Context
import android.view.*
import android.widget.*

/** Explicit marker used by the shell to lift an application's toolbar into its header. */
const val TOP_TOOLBAR="epoc.topToolbar"
class TopToolbar(val available:()->Boolean)
class EpocShell(context:Context,val app:String,content:View,rail:LinearLayout,val railCommands:List<EpocCommand> = emptyList(),var statusProvider:EpocStatusProvider?=null):LinearLayout(context){
 private val contentView=content
 override fun dispatchKeyEvent(e:KeyEvent):Boolean{if(app=="System"&&e.action==KeyEvent.ACTION_DOWN&&!e.isCtrlPressed&&!e.isAltPressed&&!e.isMetaPressed&&e.keyCode in listOf(KeyEvent.KEYCODE_DPAD_LEFT,KeyEvent.KEYCODE_DPAD_RIGHT,KeyEvent.KEYCODE_DPAD_UP,KeyEvent.KEYCODE_DPAD_DOWN))return contentView.dispatchKeyEvent(e);return super.dispatchKeyEvent(e)}
 private val prefs=context.getSharedPreferences("chrome",0)
 private val top=LinearLayout(context)
 private val body=LinearLayout(context)
 private val title=rail.getChildAt(0)
 private var toolbar:View?=null
 private val column=rail
 private val name=app
 private fun dp(n:Int)=(n*resources.displayMetrics.density+.5f).toInt()
 private val separator=android.graphics.Paint()
 override fun dispatchDraw(c:android.graphics.Canvas){super.dispatchDraw(c);if(immersive)return;separator.color=UiStyle.current().border;if(top.visibility==VISIBLE)c.drawRect(0f,(top.bottom-dp(1)).toFloat(),width.toFloat(),top.bottom.toFloat(),separator)else if(column.visibility==VISIBLE)c.drawRect(column.left.toFloat(),(body.top+title.bottom-dp(1)).toFloat(),width.toFloat(),(body.top+title.bottom).toFloat(),separator)}
 init{
  orientation=VERTICAL
  // Chrome controls remain touchable, while keyboard focus stays in the workspace.
  top.descendantFocusability=ViewGroup.FOCUS_BLOCK_DESCENDANTS
  column.descendantFocusability=ViewGroup.FOCUS_BLOCK_DESCENDANTS
  UiStyle.bindSurface(this);UiStyle.bindTree(content)
  fun find(v:View):View?{if(v.tag==TOP_TOOLBAR||v.tag is TopToolbar)return v;if(v is ViewGroup)for(i in 0 until v.childCount)find(v.getChildAt(i))?.let{return it};return null}
  toolbar=find(content);toolbar?.let{(it.parent as ViewGroup).removeView(it)};rail.removeView(title)
  val toolbarHeight=maxOf(dp(36),toolbar?.minimumHeight?:0)
  top.addView(FrameLayout(context),LayoutParams(0,toolbarHeight,8f));top.addView(title,LayoutParams(0,dp(36),1f));toolbar?.let{val holder=top.getChildAt(0) as FrameLayout;holder.addView(it,FrameLayout.LayoutParams(-1,-1));horizontalScroller(it)?.let{h->holder.addView(OverflowFade(context,h){UiStyle.current().surface},FrameLayout.LayoutParams(dp(24),-1,android.view.Gravity.END))}}
  top.setWillNotDraw(false)
  top.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->top.invalidate()}
  addView(top,LayoutParams(-1,toolbarHeight));body.addView(content,LayoutParams(0,-1,8f));body.addView(rail,LayoutParams(0,-1,1f));addView(body,LayoutParams(-1,0,1f));update()
 }
 internal fun activeCommandViews():List<View> = listOf(this)+activeCommandViews(contentView)+(toolbar?.let{activeCommandViews(it,chromeRoot=true)}?:emptyList())
 fun statusText():CharSequence {
  statusProvider?.let{return it.statusText()}
  fun find(v:View):EpocStatusProvider?{if(v is EpocStatusProvider)return v;if(v is ViewGroup)for(i in 0 until v.childCount)find(v.getChildAt(i))?.let{return it};return null}
  return find(contentView)?.statusText()?:OfficeUpdates.status()
 }
 fun hasTop()=toolbar!=null&&((toolbar?.tag as? TopToolbar)?.available?.invoke()?:true)
 fun rightVisible()=prefs.getBoolean("$name.right",true)
 fun topVisible()=hasTop()&&prefs.getBoolean("$name.top",true)
 fun toggleRight(){prefs.edit().putBoolean("$name.right",!rightVisible()).apply();update()}
 fun toggleTop(){if(hasTop()){prefs.edit().putBoolean("$name.top",!topVisible()).apply();update()}}
 private var contentFocused=false
 fun focusContent(value:Boolean){if(contentFocused==value)return;contentFocused=value;update()}
 private var immersive=false
 fun isImmersive()=immersive
 /** Session fullscreen: hides the top bar, the rail and the Android status/navigation bars. Not persisted and
  *  independent of the toggleRight/toggleTop prefs; restored on off, when the shell leaves the window or the app is left. */
 fun setImmersive(on:Boolean){if(immersive==on)return;immersive=on;systemBars(on);update()}
 /** API 27 lays the window out below the status bar; SYSTEM_UI_FLAG_FULLSCREEN alone (and LAYOUT_STABLE in
  *  particular) keeps that inset, which left a blank band. The window flag FLAG_FULLSCREEN removes it; the
  *  stage's NativeSafeArea padding (API 35+) is zeroed while hidden and re-derived from the insets on restore. */
 private fun systemBars(hidden:Boolean){
  val window=(context as? android.app.Activity)?.window
  val decor=window?.decorView?:rootView
  val flag=WindowManager.LayoutParams.FLAG_FULLSCREEN
  if(hidden)window?.addFlags(flag) else window?.clearFlags(flag)
  decor.systemUiVisibility=if(hidden)View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY else View.SYSTEM_UI_FLAG_VISIBLE
  val stage=(decor.findViewById<ViewGroup?>(android.R.id.content))?.getChildAt(0)
  if(hidden){if(android.os.Build.VERSION.SDK_INT>=35&&stage!=null)NativeSafeArea.apply(stage,0,0,0,0)}
  decor.requestApplyInsets();stage?.requestApplyInsets();decor.requestLayout()
 }
 override fun onDetachedFromWindow(){val focused=contentFocused;contentFocused=false;if(immersive){immersive=false;systemBars(false);update()}else if(focused)update();super.onDetachedFromWindow()}
 override fun onWindowVisibilityChanged(v:Int){super.onWindowVisibilityChanged(v);if(v!=VISIBLE&&immersive)setImmersive(false)}
 fun update(){
  val r=rightVisible()&&!immersive&&!contentFocused;val t=topVisible()&&!immersive&&!contentFocused;column.visibility=if(r)VISIBLE else GONE
  (title.parent as? ViewGroup)?.removeView(title)
  if(t){top.visibility=VISIBLE;top.addView(title,LayoutParams(0,-1,1f));title.visibility=VISIBLE}
  else{top.visibility=GONE;if(r)column.addView(title,0,LayoutParams(-1,dp(36)))}
  toolbar?.visibility=if(t)VISIBLE else GONE
  toolbar?.let{NativeToolbar.refresh(it)};NativeToolbar.refresh(column);requestLayout();invalidate()
 }
}


internal fun horizontalScroller(v:View):HorizontalScrollView?{if(v is HorizontalScrollView)return v;if(v is ViewGroup)for(i in 0 until v.childCount)horizontalScroller(v.getChildAt(i))?.let{return it};return null}
/** Right-edge fade with "›", shown only while the scroller has more content to the right. */
internal class OverflowFade(context:Context,private val scroll:HorizontalScrollView,private val fill:()->Int):View(context){
 private val p=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
 private fun sync(){val more=scroll.canScrollHorizontally(1);val next=if(more)VISIBLE else GONE;if(visibility!=next)visibility=next;invalidate()}
 init{isFocusable=false;isClickable=false;visibility=GONE
  scroll.viewTreeObserver.addOnScrollChangedListener{sync()};scroll.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->scroll.post{sync()}}
  UiStyle.watch(this,"overflow-fade"){invalidate()}}
 override fun onDraw(c:android.graphics.Canvas){
  val color=fill();p.shader=android.graphics.LinearGradient(0f,0f,width.toFloat(),0f,color and 0x00ffffff,color,android.graphics.Shader.TileMode.CLAMP);p.style=android.graphics.Paint.Style.FILL;c.drawRect(0f,0f,width.toFloat(),height.toFloat(),p);p.shader=null
  p.color=UiStyle.current().ink;p.textSize=16*resources.displayMetrics.scaledDensity;p.textAlign=android.graphics.Paint.Align.CENTER;c.drawText("›",width*.66f,height/2f+p.textSize*.33f,p)
 }
}

/** Insets are absolute, never cumulative; updating them retains the entire view tree. */
internal object NativeSafeArea {
 fun apply(view:View,left:Int,top:Int,right:Int,bottom:Int){if(view.paddingLeft!=left||view.paddingTop!=top||view.paddingRight!=right||view.paddingBottom!=bottom)view.setPadding(left,top,right,bottom)}
}
/** Preserve label and touch height; short windows surrender the clock and scroll commands. */
internal class CommandRail(context:Context):LinearLayout(context){
 private val bindings=mutableListOf<()->Unit>()
 private val actions=LinearLayout(context).apply{orientation=VERTICAL}
 private val scroller=ScrollView(context).apply{tag="rail-actions";isFillViewport=false;isScrollbarFadingEnabled=false;addView(actions,FrameLayout.LayoutParams(-1,-2))}
 internal fun addCommand(button:Button){if(scroller.parent==null)addView(scroller,LayoutParams(-1,-2));actions.addView(button,LayoutParams(-1,-2))}
 internal fun bindCommand(update:()->Unit){bindings+=update}
 override fun dispatchDraw(canvas:android.graphics.Canvas){bindings.toList().forEach{it()};super.dispatchDraw(canvas)}
 init{orientation=VERTICAL}
 override fun onMeasure(widthSpec:Int,heightSpec:Int){
  val width=MeasureSpec.getSize(widthSpec)
  val buttons=(0 until actions.childCount).map{actions.getChildAt(it)}.filterIsInstance<Button>().filter{it.visibility!=GONE}
  val title=(0 until childCount).map{getChildAt(it)}.filterIsInstance<TextView>().filter{it !is Button&&it.visibility!=GONE}.sumOf{it.layoutParams.height.coerceAtLeast(0)}
  val density=resources.displayMetrics.density
  val total=buttons.sumOf{button->
   button.measure(MeasureSpec.makeMeasureSpec(width,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED))
   maxOf((64*density+.5f).toInt(),button.measuredHeight).also{button.layoutParams.height=it}
  }
  val height=MeasureSpec.getSize(heightSpec)
  val clock=(0 until childCount).map{getChildAt(it)}.firstOrNull{it.tag==RAIL_CLOCK}
  clock?.visibility=if(title+total+width<=height)VISIBLE else GONE
  if(scroller.parent===this)scroller.layoutParams.height=minOf(total,(height-title-(if(clock?.visibility==VISIBLE)width else 0)).coerceAtLeast(0))
  super.onMeasure(widthSpec,heightSpec)
 }
}

internal fun railLabel(label:String):String=when(Ui.commandKey(label).trimEnd('…','.',' ')){
 "Nieuw bestand"->Ui.text("Nieuw bestand")
 "Nieuwe map"->Ui.text("Nieuwe map")
 "Recente bestanden","Recent files"->Ui.text("Recent")
 "Android-app toevoegen","Android-app"->"Android"
 "Nieuwe afspraak","Nieuwe sessie","New session"->Ui.text("Nieuw")
 "Zoeken"->Ui.text("Zoeken")
 "Wissel weergave"->Ui.text("Weergave")
 "Beantwoorden","Reply"->UiStyle.label("Reply","Antwoord")
 else->Ui.text(Ui.commandKey(label)).trimEnd('…','.',' ')
}
