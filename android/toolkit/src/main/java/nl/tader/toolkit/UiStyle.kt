package nl.tader.toolkit

import android.content.Context
import android.content.SharedPreferences
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import java.lang.ref.WeakReference

/** Immutable presentation values; custom drawers should read current() on each draw. */
data class ThemeTokens(
 val id:String,val paper:Int,val ink:Int,val surface:Int,val muted:Int,val border:Int,
 val accent:Int,val selection:Int,val selectionInk:Int,val disabled:Int,
 val toolbarHeightDp:Int=36,val controlHeightDp:Int=32,val cornerRadiusDp:Int=0
)
object UiStyle {
 private var base:Context?=null
 private val owners=mutableListOf<WeakReference<View>>()
 private val main=Handler(Looper.getMainLooper())
 private val palettes=listOf(
  ThemeTokens("light",0xfff8f8f1.toInt(),0xff20352f.toInt(),0xffe8ece2.toInt(),0xff52675c.toInt(),0xffb7c5b8.toInt(),0xff285d4b.toInt(),0xffc8dbca.toInt(),0xff16392c.toInt(),0xff77877b.toInt(),cornerRadiusDp=3),
  ThemeTokens("dark",0xff18231f.toInt(),0xffe4ede4.toInt(),0xff25342d.toInt(),0xffb2c4b5.toInt(),0xff536b5a.toInt(),0xffa8d8b8.toInt(),0xff3c604c.toInt(),0xfff0faf0.toInt(),0xff91a496.toInt(),cornerRadiusDp=3)
 )
 private val listener=SharedPreferences.OnSharedPreferenceChangeListener{_,key->if(key=="nativeStyle")refresh()}
 fun init(context:Context){val next=context.applicationContext;if(base!==next){base?.getSharedPreferences("global",0)?.unregisterOnSharedPreferenceChangeListener(listener);base=next;next.getSharedPreferences("global",0).registerOnSharedPreferenceChangeListener(listener)}}
 fun current():ThemeTokens {val id=base?.getSharedPreferences("global",0)?.getString("nativeStyle","light");return palettes.firstOrNull{it.id==id}?:palettes.first()}
 fun set(context:Context,style:String){require(palettes.any{it.id==style});init(context);context.getSharedPreferences("global",0).edit().putString("nativeStyle",style).commit()}
 @Suppress("UNCHECKED_CAST") fun watch(owner:View,key:String,callback:()->Unit){
  init(owner.context)
  val updates=(owner.getTag(R.id.native_style_updates) as? MutableMap<String,()->Unit>)?:linkedMapOf<String,()->Unit>().also{owner.setTag(R.id.native_style_updates,it);owners.add(WeakReference(owner))}
  updates[key]=callback;callback()
 }
 @Suppress("UNCHECKED_CAST") fun unwatch(owner:View,key:String){(owner.getTag(R.id.native_style_updates) as? MutableMap<String,()->Unit>)?.remove(key)}
 @Suppress("UNCHECKED_CAST") fun refreshView(owner:View){(owner.getTag(R.id.native_style_updates) as? Map<String,()->Unit>)?.values?.toList()?.forEach{it()}}
 fun refresh(){if(Looper.myLooper()!=Looper.getMainLooper()){main.post{refresh()};return};owners.removeAll{it.get()==null};owners.mapNotNull{it.get()}.toList().forEach{refreshView(it)}}
 fun label(en:String,nl:String)=if(Ui.locale().language=="nl")nl else en
 fun choose(context:Context){val ids=palettes.map{it.id};EpocDialogBuilder(context).titleUi{label("Appearance","Uiterlijk")}.itemsUi({arrayOf(label("Light","Licht"),label("Dark","Donker")).mapIndexed{i,s->(if(current().id==ids[i])"✓ "else "")+s}.toTypedArray()}){_,n->set(context,ids[n])}.negativeUi("Annuleren",null).showUi()}
 fun background(context:Context,fill:Int=current().surface,stroke:Boolean=true)=GradientDrawable().apply{setColor(fill);cornerRadius=current().cornerRadiusDp*context.resources.displayMetrics.density;if(stroke)setStroke(maxOf(1,context.resources.displayMetrics.density.toInt()),current().border)}
 /** Explicit UI-owned text binding. Never call this on a formatted document/cell editor. */
 fun bindText(view:TextView){watch(view,"native-text"){view.setTextColor(current().ink);if(view is EditText)view.setHintTextColor(current().muted)}}
 fun bindSurface(view:View){watch(view,"native-surface"){view.setBackgroundColor(current().paper)}}
 /** Invalidate existing drawers only. Never infer color ownership from a user's chosen color. */
 fun bindTree(root:View){watch(root,"native-tree"){
  fun visit(v:View){v.invalidate();if(v is ViewGroup)for(i in 0 until v.childCount)visit(v.getChildAt(i))}
  visit(root)
 }}

}
/** Alias retained for custom drawers adopting the initial NativeStyle naming. */
object NativeStyle {
 fun current()=UiStyle.current()
 fun watch(owner:View,key:String,callback:()->Unit)=UiStyle.watch(owner,key,callback)
}
