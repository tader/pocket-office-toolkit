package nl.tader.toolkit

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout

/** Dynamic workspaces return only commands for their active source/mode. */
interface EpocCommandProvider { fun menuCommands():List<EpocCommand>; fun menuOrder():List<String> = emptyList() }
fun interface EpocStatusProvider { fun statusText():CharSequence }
internal fun EpocCommand.available()=enabled&&(enabledNow?.invoke()?:true)
internal fun EpocCommand.checked()=checkedNow?.invoke()?:false
internal fun EpocCommand.identity()=id.ifEmpty{(listOf(group)+menuPath+Ui.commandKey(label)).joinToString("/")}
internal fun EpocCommand.invokeCurrent():Boolean {if(!available())return false;action();return true}

class CommandToolbar internal constructor(context:Context,private val items:List<EpocCommand>,available:()->Boolean):LinearLayout(context),EpocCommandProvider {
 init{layoutParams=LayoutParams(-1,(36*resources.displayMetrics.density+.5f).toInt());orientation=HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;tag=TopToolbar(available);items.forEach{addView(NativeToolbar.button(context,it),LayoutParams(-2,-1))};UiStyle.watch(this,"toolbar"){setBackgroundColor(UiStyle.current().surface)}}
 override fun menuCommands()=items
}
object NativeToolbar {
 fun row(context:Context,commands:List<EpocCommand>,available:()->Boolean={true})=CommandToolbar(context,commands,available)
 fun button(context:Context,command:EpocCommand):Button=selector(context,command){Ui.text(Ui.commandKey(command.label))}
 /** Related tools share one outline with internal hairlines. Apps join a segment by command id:
  *  `NativeToolbar.segment("compose","mail.new","mail.reply")`. Adjacent visible buttons with the same key form one group. */
 private val segmentIds=mutableMapOf<String,String>()
 fun segment(key:String,vararg ids:String){ids.forEach{segmentIds[it]=key}}
 init{
  segment("calc","sheet.sum","sheet.formula")
  segment("compose","email.new","email.reply","email.replyAll","email.forward")
  segment("triage","email.archive","email.trash","email.flag","email.read")
 }
 internal fun segment(command:EpocCommand):String?{
  segmentIds[command.id]?.let{return it}
  // Word/Sheet format tools: `<app>.format.<tool>`.
  if(!command.id.contains(".format."))return null
  return when(command.id.substringAfterLast('.')){
   "bold","italic","underline"->"style"
   "align","border","bullets","fill","number"->"paragraph"
   else->null
  }
 }
 fun selector(context:Context,command:EpocCommand,label:()->CharSequence):Button = Button(context).apply{
  val button=this;isAllCaps=false;includeFontPadding=false;minWidth=0;minimumWidth=0;minHeight=0;minimumHeight=0;textSize=13f;stateListAnimator=null
  val d=resources.displayMetrics.density;setPadding((8*d).toInt(),0,(8*d).toInt(),0);gravity=Gravity.CENTER
  tag=command
  val shape=ToolShape(button,segment(command))
  fun update(){
   val t=UiStyle.current();val enabled=command.available();isEnabled=enabled;visibility=if(command.enabled)View.VISIBLE else View.GONE;isSelected=command.checked()
   val raw=label().toString();if(shape.segment==null&&raw.trimEnd().endsWith("▾"))shape.field=true // sticky: labels may be re-read from the stripped text
   // Field-like dropdowns draw their own ▾ at the right edge.
   text=if(shape.field)raw.trimEnd().removeSuffix("▾").trimEnd() else raw
   // Accessibility name is the command ("Lettertype"), not the value shown in the box ("Serif"); apps and tests find tools by it.
   contentDescription=Ui.text(Ui.commandKey(command.label)).ifBlank{raw.trimEnd().removeSuffix("▾").trimEnd()}
   if(shape.field)setPadding((8*d).toInt(),0,(22*d).toInt(),0)
   setTextColor(if(!enabled)t.disabled else if(isSelected)t.selectionInk else t.ink);background=shape;shape.invalidateSelf();compoundDrawables.filterNotNull().forEach{it.invalidateSelf()}
  }
  Ui.watch(button,"toolbar-label"){update()};UiStyle.watch(button,"toolbar-theme"){update()}
  setOnClickListener{if(command.available()){(context as?EpocActivity)?.recordCommand(command);command.invokeCurrent()};refresh(parent as?View?:button)}
 }
 fun refresh(root:View){UiStyle.refreshView(root);Ui.refreshView(root);if(root is ViewGroup)for(i in 0 until root.childCount)refresh(root.getChildAt(i))}
}

/** Toolbar button outline: 28dp tall and centred in the 36dp bar, 4dp gaps, square in Huidig and 3dp round elsewhere.
 *  Segment members find their neighbours at draw time, so apps need no grouping code. */
internal class ToolShape(private val owner:Button,val segment:String?):android.graphics.drawable.Drawable(){
 var field=false
 private val p=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
 private var pressed=false
 override fun isStateful()=true
 override fun onStateChange(state:IntArray):Boolean{val next=state.contains(android.R.attr.state_pressed);if(next==pressed)return false;pressed=next;invalidateSelf();return true}
 private fun mate(step:Int):Boolean{
  val parent=owner.parent as? ViewGroup?:return false;if(segment==null)return false
  var i=parent.indexOfChild(owner)+step
  while(i in 0 until parent.childCount){val v=parent.getChildAt(i);if(v.visibility!=View.GONE)return v is Button&&(v.background as? ToolShape)?.segment==segment;i+=step}
  return false
 }
 private fun mix(a:Int,b:Int,f:Float):Int{
  fun c(s:Int):Int=(((a shr s) and 255)*(1-f)+((b shr s) and 255)*f).toInt() shl s
  return (0xff shl 24) or c(16) or c(8) or c(0)
 }
 override fun draw(c:android.graphics.Canvas){
  val t=UiStyle.current();val d=owner.resources.displayMetrics.density;val b=bounds
  val prev=mate(-1);val next=mate(1)
  val h=minOf(b.height().toFloat(),28*d);val top=b.top+(b.height()-h)/2;val bottom=top+h
  val left=b.left+if(prev)0f else 2*d;val right=b.right-if(next)0f else 2*d
  val r=3*d
  val checked=owner.isSelected
  val base=if(checked)t.selection else if(field)t.paper else t.surface
  p.style=android.graphics.Paint.Style.FILL;p.color=if(pressed)mix(base,t.ink,.14f)else base
  val path=android.graphics.Path();val radii=floatArrayOf(if(prev)0f else r,if(prev)0f else r,if(next)0f else r,if(next)0f else r,if(next)0f else r,if(next)0f else r,if(prev)0f else r,if(prev)0f else r)
  path.addRoundRect(android.graphics.RectF(left,top,right,bottom),radii,android.graphics.Path.Direction.CW);c.drawPath(path,p)
  p.style=android.graphics.Paint.Style.STROKE;val w=maxOf(1f,d.toInt().toFloat());p.strokeWidth=w
  p.color=if(checked)t.ink else t.border
  val inset=android.graphics.Path();val radiiIn=radii.map{maxOf(0f,it-w/2)}.toFloatArray()
  // Interior segment joints are drawn once, as a hairline on the left edge of the later member.
  inset.addRoundRect(android.graphics.RectF(left+w/2,top+w/2,right+(if(next)w else -w/2),bottom-w/2),radiiIn,android.graphics.Path.Direction.CW)
  if(next){c.save();c.clipRect(left,top,right,bottom);c.drawPath(inset,p);c.restore()}else c.drawPath(inset,p)
  if(field){p.style=android.graphics.Paint.Style.FILL;p.color=if(owner.isEnabled)t.ink else t.disabled;p.textSize=11*owner.resources.displayMetrics.scaledDensity;p.textAlign=android.graphics.Paint.Align.CENTER;c.drawText("▾",right-10*d,(top+bottom)/2+p.textSize*.35f,p)}
 }
 override fun setAlpha(alpha:Int){}
 override fun setColorFilter(filter:android.graphics.ColorFilter?){}
 @Suppress("DEPRECATION") override fun getOpacity()=android.graphics.PixelFormat.TRANSLUCENT
}

/** UI command traversal is deliberately distinct from lifecycle/Office flush traversal.
 * A retained hidden workspace is inactive; lifted chrome toolbars remain logical commands.
 */
internal fun activeCommandViews(root:View,chromeRoot:Boolean=false):List<View>{
 if(root.visibility!=View.VISIBLE&&!chromeRoot)return emptyList()
 if(root is EpocShell)return root.activeCommandViews()
 val out=mutableListOf(root)
 if(root is ViewGroup)for(i in 0 until root.childCount){
  val child=root.getChildAt(i)
  // Static placeholders hidden by NativeToolbar are still logical menu entries.
  val placeholder=(child.tag as?EpocCommand)?.enabled==false
  out+=activeCommandViews(child,placeholder)
 }
 return out
}
