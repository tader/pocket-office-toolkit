package nl.tader.toolkit

import android.app.AlertDialog
import android.app.Dialog
import android.content.DialogInterface
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.util.WeakHashMap

/** Only explicitly UI-owned properties are bound; editor text and provider labels are never scanned. */
fun TextView.textUi(source:String,vararg args:Any){check(this !is EditText){"Use hintUi/errorUi for editors"};UiStyle.bindText(this);Ui.watch(this,"text"){text=Ui.format(source,*args)}}
fun TextView.textUi(render:()->CharSequence){check(this !is EditText);UiStyle.bindText(this);Ui.watch(this,"text"){text=render()}}
fun TextView.hintUi(source:String){Ui.watch(this,"hint"){hint=Ui.text(source)}}
fun View.descriptionUi(source:String,vararg args:Any){Ui.watch(this,"description"){contentDescription=Ui.format(source,*args)}}
fun TextView.errorUi(source:String,vararg args:Any){error=Ui.format(source,*args);Ui.watch(this,"error"){if(error!=null)error=Ui.format(source,*args)}}
fun TextView.clearErrorUi(){Ui.unwatch(this,"error");error=null}


private class DialogLabels {
 var title:(()->CharSequence)?=null
 var message:(()->CharSequence)?=null
 val buttons=mutableMapOf<Int,()->String>()
 var items:(()->Array<String>)?=null
 var displayed:Array<String>?=null
 fun apply(dialog:AlertDialog){
  title?.let{dialog.setTitle(it())};message?.let{dialog.setMessage(it())}
  buttons.forEach{(id,render)->dialog.getButton(id)?.let{b->val label=render();val hint=if(id==-1)"Ctrl+Enter"else if(id==-2)"Esc"else "";b.text=if(hint.isNotEmpty()&&!label.contains("("))"$label ($hint)"else label;b.contentDescription=b.text}}
  items?.let{render->val next=render();displayed?.let{labels->if(labels.size==next.size){next.indices.forEach{labels[it]=next[it]};(dialog.listView?.adapter as? BaseAdapter)?.notifyDataSetChanged()}}}

 }
}
private val dialogLabels=WeakHashMap<AlertDialog.Builder,DialogLabels>()
private fun AlertDialog.Builder.labels()=dialogLabels.getOrPut(this){DialogLabels()}
fun AlertDialog.Builder.titleUi(source:String,vararg args:Any)=apply{labels().title={Ui.format(source,*args)};setTitle(Ui.format(source,*args))}
fun AlertDialog.Builder.titleUi(render:()->CharSequence)=apply{labels().title=render;setTitle(render())}
fun AlertDialog.Builder.messageUi(source:String,vararg args:Any)=apply{labels().message={Ui.format(source,*args)};setMessage(Ui.format(source,*args))}
fun AlertDialog.Builder.messageUi(render:()->CharSequence)=apply{labels().message=render;setMessage(render())}
fun AlertDialog.Builder.positiveUi(source:String,listener:DialogInterface.OnClickListener?=null)=apply{labels().buttons[-1]={Ui.text(source)};setPositiveButton(Ui.text(source),listener)}
fun AlertDialog.Builder.negativeUi(source:String,listener:DialogInterface.OnClickListener?=null)=apply{labels().buttons[-2]={Ui.text(source)};setNegativeButton(Ui.text(source),listener)}
fun AlertDialog.Builder.neutralUi(source:String,listener:DialogInterface.OnClickListener?=null)=apply{labels().buttons[-3]={Ui.text(source)};setNeutralButton(Ui.text(source),listener)}
fun AlertDialog.Builder.itemsUi(sources:Array<String>,listener:DialogInterface.OnClickListener?=null):AlertDialog.Builder=itemsUi({sources.map{Ui.text(it)}.toTypedArray()},listener)
fun AlertDialog.Builder.itemsUi(render:()->Array<String>,listener:DialogInterface.OnClickListener?=null)=apply{val shown=render();labels().items=render;labels().displayed=shown;setItems(shown,listener)}
fun AlertDialog.Builder.singleChoiceUi(sources:Array<String>,checked:Int,listener:DialogInterface.OnClickListener?=null)=apply{val original=sources.copyOf();val shown=original.map{Ui.text(it)}.toTypedArray();labels().items={original.map{Ui.text(it)}.toTypedArray()};labels().displayed=shown;setSingleChoiceItems(shown,checked,listener)}
fun AlertDialog.Builder.multiChoiceUi(sources:Array<String>,checked:BooleanArray,listener:DialogInterface.OnMultiChoiceClickListener?=null)=apply{val original=sources.copyOf();val shown=original.map{Ui.text(it)}.toTypedArray();labels().items={original.map{Ui.text(it)}.toTypedArray()};labels().displayed=shown;setMultiChoiceItems(shown,checked,listener)}
fun AlertDialog.Builder.createUi():AlertDialog{val dialog=create();val labels=dialogLabels.remove(this);if(labels!=null)Ui.watch(dialog.window!!.decorView,"dialog"){labels.apply(dialog)};return dialog}
fun AlertDialog.Builder.showUi():AlertDialog=createUi().also{it.showUi()}
fun AlertDialog.showUi(){show();Ui.refreshView(window!!.decorView);themeDialog(this);keyboardFocus(this)}
fun Dialog.showUi(){show();window?.decorView?.let{Ui.refreshView(it)};if(this is AlertDialog){themeDialog(this);keyboardFocus(this)}}
/** A dialog opened by touch starts in touch mode with nothing focused, so the first arrow key only left touch mode.
 *  Give it the same start as a keyboard-opened dialog: the first (or checked) row. Text fields keep their focus. */
internal fun keyboardFocus(dialog:AlertDialog){
 val root=dialog.window?.decorView?:return
 root.post{
  if(!dialog.isShowing||!root.isInTouchMode||root.findFocus() is EditText)return@post
  val list=dialog.listView
  if(list!=null&&(list.adapter?.count?:0)>0){val row=list.checkedItemPosition.takeIf{it>=0}?:0;if(list.requestFocusFromTouch())list.setSelection(row);return@post}
  fun first(v:View):View?{if(v.visibility!=View.VISIBLE||!v.isEnabled)return null;if(v.isFocusable&&v !is ViewGroup)return v;if(v is ViewGroup){for(i in 0 until v.childCount)first(v.getChildAt(i))?.let{return it}};return if(v.isFocusable)v else null}
  dialog.findViewById<View>(android.R.id.custom)?.let{first(it)}?.requestFocusFromTouch()
 }
}
fun Toast.showUi(){show()}

fun Spinner.choicesUi(sources:Array<String>){val original=sources.copyOf();val shown=original.map{Ui.text(it)}.toTypedArray();val labels=ArrayAdapter(context,android.R.layout.simple_spinner_dropdown_item,shown);adapter=labels;Ui.watch(this,"choices"){original.indices.forEach{shown[it]=Ui.text(original[it])};labels.notifyDataSetChanged()}}

fun AlertDialog.titleUi(render:()->CharSequence){Ui.watch(window!!.decorView,"title-override"){setTitle(render())}}
fun AlertDialog.Builder.multiChoiceUi(render:()->Array<String>,checked:BooleanArray,listener:DialogInterface.OnMultiChoiceClickListener?=null)=apply{val shown=render();labels().items=render;labels().displayed=shown;setMultiChoiceItems(shown,checked,listener)}
fun Spinner.choicesUi(render:()->Array<String>){val shown=render();val labels=ArrayAdapter(context,android.R.layout.simple_spinner_dropdown_item,shown);adapter=labels;Ui.watch(this,"choices"){val next=render();if(next.size==shown.size){next.indices.forEach{shown[it]=next[it]};labels.notifyDataSetChanged()}}}

fun AlertDialog.Builder.positiveUi(render:()->String,listener:DialogInterface.OnClickListener?=null)=apply{labels().buttons[-1]=render;setPositiveButton(render(),listener)}
fun AlertDialog.Builder.negativeUi(render:()->String,listener:DialogInterface.OnClickListener?=null)=apply{labels().buttons[-2]=render;setNegativeButton(render(),listener)}
fun AlertDialog.Builder.neutralUi(render:()->String,listener:DialogInterface.OnClickListener?=null)=apply{labels().buttons[-3]=render;setNeutralButton(render(),listener)}
fun TextView.errorUi(render:()->CharSequence){error=render();Ui.watch(this,"error"){if(error!=null)error=render()}}

internal fun themeDialog(dialog:AlertDialog){
 val root=dialog.window?.decorView?:return
 UiStyle.watch(root,"dialog-surface"){dialog.window?.setBackgroundDrawable(UiStyle.background(root.context,UiStyle.current().paper))}
 dialog.listView?.let{list->
  fun paintRows(){
   fun paint(v:View){if(v is TextView&&v !is EditText)v.setTextColor(UiStyle.current().ink);if(v is ViewGroup)for(n in 0 until v.childCount)paint(v.getChildAt(n))}
   for(n in 0 until list.childCount)paint(list.getChildAt(n))
  }
  // List rows can be created or recycled after the dialog was first themed.
  list.viewTreeObserver.addOnGlobalLayoutListener{paintRows()}
  UiStyle.watch(list,"dialog-list-text"){paintRows()};list.post{paintRows()}
 }
 for(id in listOf(android.R.id.message,root.resources.getIdentifier("alertTitle","id","android"))){(dialog.findViewById<View>(id) as?TextView)?.let{UiStyle.bindText(it)}}
 for(id in listOf(-1,-2,-3))dialog.getButton(id)?.let{button->UiStyle.watch(button,"dialog-button"){button.setTextColor(UiStyle.current().accent);button.background=UiStyle.background(button.context)}}
 UiStyle.bindTree(root)
}
