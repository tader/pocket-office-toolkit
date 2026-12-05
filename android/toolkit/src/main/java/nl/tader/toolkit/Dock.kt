package nl.tader.toolkit

import android.app.AlertDialog
import android.content.*
import android.os.Handler
import android.os.Looper
import android.view.*
import android.widget.*
import org.json.*
import java.util.concurrent.Executors

data class DockItem(val id:String,val kind:String,val label:String,val target:String,val app:String="") {
 fun json()=JSONObject().put("id",id).put("kind",kind).put("label",label).put("target",target).put("app",app)
 companion object {
  fun suite(name:String)=DockItem("app:$name","app",name,name)
  fun android(label:String,component:ComponentName)=DockItem("launch:${component.flattenToString()}","launch",label,component.flattenToString())
  fun document(id:Long,label:String,app:String)=DockItem("doc:$id","document",label,id.toString(),app)
  fun ssh(hostId:String,label:String)=DockItem("ssh:$hostId","ssh",label,hostId,"SSH")
  fun bookmark(url:String,label:String):DockItem? {
   val uri=try{android.net.Uri.parse(url)}catch(_:Exception){return null}
   if(uri.scheme?.lowercase() !in setOf("http","https")||uri.host.isNullOrBlank()||uri.userInfo!=null||label.isBlank())return null
   val hash=java.security.MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it)}
   return DockItem("bookmark:$hash","bookmark",label,url,"Browser")
  }
  fun read(o:JSONObject):DockItem? = try {
   val item=DockItem(o.getString("id"),o.getString("kind"),o.getString("label"),o.getString("target"),o.optString("app"))
   when(item.kind){
    "app"->item.takeIf{it.target.isNotBlank()&&it.id=="app:${it.target}"}
    "launch"->item.takeIf{ComponentName.unflattenFromString(it.target)!=null&&it.id=="launch:${it.target}"}
    "ssh"->item.takeIf{it.target.isNotBlank()&&it.id=="ssh:${it.target}"}?.copy(app=item.app.ifBlank{"SSH"})
    "document"->item.takeIf{it.target.toLongOrNull()!=null&&it.id=="doc:${it.target}"&&it.app in listOf("Word","Sheet")}
    "bookmark"->bookmark(item.target,item.label)?.takeIf{it.id==item.id&&item.app=="Browser"}
    else->null
   }?.takeIf{it.label.isNotBlank()}
  }catch(_:Exception){null}
 }
}

/** Only references are stored here: removing a pin never touches the target. */
class DockStore(context:Context,private val defaults:List<String> = listOf("System","Agenda","Word","Sheet","Chat","Email")) {
 private val prefs=context.getSharedPreferences("app-dock",Context.MODE_PRIVATE)
 fun items(names:List<String> = defaults):List<DockItem> {
  val raw=prefs.getString("items",null)?:return names.map{DockItem.suite(it)}
  return try{val array=JSONArray(raw);normalize((0 until array.length()).mapNotNull{DockItem.read(array.getJSONObject(it))},names)}catch(_:Exception){names.map{DockItem.suite(it)}}
 }
 private fun normalize(items:List<DockItem>,names:List<String> = defaults):List<DockItem> {
  val unique=items.filterNot{it.kind=="app"&&it.target=="Feedback"}.distinctBy{it.id}.toMutableList()
  if("System" in names&&unique.none{it.id=="app:System"})unique.add(0,DockItem.suite("System"))
  return unique
 }
 fun save(items:List<DockItem>){prefs.edit().putString("items",JSONArray(normalize(items).map{it.json()}).toString()).apply()}
 fun add(item:DockItem){val current=items();save(if(current.any{it.id==item.id})current.map{if(it.id==item.id)item else it}else current+item)}
 fun remove(id:String){save(items().filter{it.id!=id})}
 fun move(id:String,delta:Int){val current=items().toMutableList();val from=current.indexOfFirst{it.id==id};val to=from+delta;if(from>=0&&to in current.indices){val item=current.removeAt(from);current.add(to,item);save(current)}}
 fun reset(){prefs.edit().remove("items").apply()}
}

/** Pins shown in System's root, the same shape as dock items (prefs "system-pins"). */
/** The "@" host badge drawn over an SSH-host tile (app bar and System). */
fun hostBadge(context:Context,base:View,small:Boolean):View {
 val d=context.resources.displayMetrics.density;val t=UiStyle.current()
 fun dp(n:Int):Int{return (n*d+.5f).toInt()}
 return FrameLayout(context).apply{addView(base,FrameLayout.LayoutParams(-1,-1));addView(TextView(context).apply{text="@";textSize=if(small)7f else 10f;gravity=Gravity.CENTER;includeFontPadding=false;setTextColor(t.selectionInk);background=android.graphics.drawable.GradientDrawable().apply{setColor(t.selection);setStroke(dp(1),t.ink);cornerRadius=dp(6).toFloat()};contentDescription=Ui.text("SSH-host")},FrameLayout.LayoutParams(dp(if(small)12 else 20),dp(if(small)12 else 20),Gravity.BOTTOM or Gravity.END))}
}

class PinStore(context:Context) {
 private val prefs=context.getSharedPreferences("system-pins",Context.MODE_PRIVATE)
 fun items():List<DockItem> = try{val array=JSONArray(prefs.getString("items","[]"));(0 until array.length()).mapNotNull{DockItem.read(array.getJSONObject(it))}.distinctBy{it.id}}catch(_:Exception){emptyList()}
 private fun save(items:List<DockItem>){prefs.edit().putString("items",JSONArray(items.map{it.json()}).toString()).apply()}
 fun add(item:DockItem){val current=items();save(if(current.any{it.id==item.id})current.map{if(it.id==item.id)item else it}else current+item)}
 fun remove(id:String){save(items().filter{it.id!=id})}
}

class DockManager(private val host:EpocActivity,private val apps:List<String>,private val documents:((List<DockItem>)->Unit)->Unit) {
 companion object{private val worker=Executors.newSingleThreadExecutor()}
 private val store=DockStore(host,apps)
 private var selected=""
 private lateinit var list:ListView
 private lateinit var dialog:AlertDialog
 private lateinit var remove:Button
 private lateinit var up:Button
 private lateinit var down:Button
 private fun dp(n:Int)=(n*host.resources.displayMetrics.density+.5f).toInt()
 fun show(){
  val panel=LinearLayout(host).apply{orientation=1;setPadding(dp(12),0,dp(12),0)}
  panel.addView(TextView(host).apply{textUi("Alleen snelkoppelingen; System blijft altijd bereikbaar.");textSize=13f})
  list=ListView(host).apply{descriptionUi("App-balk items");choiceMode=ListView.CHOICE_MODE_SINGLE;isFocusableInTouchMode=true}
  list.onItemClickListener=AdapterView.OnItemClickListener{_,_,position,_->selected=store.items().getOrNull(position)?.id?:"";updateButtons()}
  list.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
   override fun onItemSelected(p:AdapterView<*>?,v:View?,position:Int,id:Long){selected=store.items().getOrNull(position)?.id?:"";updateButtons()}
   override fun onNothingSelected(p:AdapterView<*>?){}
  }
  panel.addView(list,LinearLayout.LayoutParams(-1,dp(170)))
  val row=LinearLayout(host)
  fun action(label:String,run:()->Unit):Button=Button(host).apply{textUi(label);descriptionUi(label);isAllCaps=false;minWidth=0;textSize=13f;setOnClickListener{run()};row.addView(this,LinearLayout.LayoutParams(0,-2,1f))}
  action("Toevoegen"){chooseKind()}
  up=action("Omhoog"){store.move(selected,-1);refresh()}
  down=action("Omlaag"){store.move(selected,1);refresh()}
  remove=action("Uit app-balk verwijderen"){store.remove(selected);selected="";refresh()}
  panel.addView(row)
  dialog=EpocDialogBuilder(host).titleUi("App-balk beheren").setView(panel).negativeUi("Sluiten",null).neutralUi("Standaard herstellen"){_,_->}.createUi()
  dialog.setOnShowListener{dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener{EpocDialogBuilder(host).titleUi("Standaard herstellen?").messageUi("Alleen de indeling van de app-balk wordt hersteld.").negativeUi("Nee",null).positiveUi("Ja"){_,_->store.reset();selected="";refresh()}.showUi()};refresh();list.requestFocus()}
  dialog.showUi();Ui.watch(panel,"dock-locale"){refresh()}
 }
 private fun updateButtons(){if(!::remove.isInitialized)return;val items=store.items();val index=items.indexOfFirst{it.id==selected};remove.isEnabled=index>=0&&selected!="app:System";up.isEnabled=index>0;down.isEnabled=index>=0&&index<items.lastIndex}
 private fun refresh(){
  val items=store.items();val index=items.indexOfFirst{it.id==selected}.coerceAtLeast(0);selected=items.getOrNull(index)?.id?:""
  list.adapter=ArrayAdapter(host,android.R.layout.simple_list_item_single_choice,items.map{it.label+" · "+Ui.text(when(it.kind){"app"->"Applicatie";"launch"->"Android-app";"ssh"->"SSH-host";"bookmark"->"Bladwijzer";else->"Document"})})
  list.setItemChecked(index,true);list.setSelection(index);updateButtons()
 }
 private fun chooseKind(){EpocDialogBuilder(host).titleUi("Aan app-balk toevoegen").itemsUi(arrayOf("Applicatie","Android-app","Document")){_,index->when(index){
  0->chooseItems(apps.map{DockItem.suite(it)})
  1->androidApps()
  else->documents{items->if(dialog.isShowing)chooseItems(items)}
 }}.negativeUi("Annuleren",null).showUi()}
 private fun chooseItems(items:List<DockItem>){
  if(items.isEmpty()){EpocDialogBuilder(host).messageUi("Geen items beschikbaar").positiveUi("OK",null).showUi();return}
  EpocDialogBuilder(host).titleUi("Aan app-balk toevoegen").setItems(items.map{it.label}.toTypedArray()){_,index->store.add(items[index]);selected=items[index].id;refresh()}.negativeUi("Annuleren",null).showUi()
 }
 private fun androidApps(){
  val progress=EpocDialogBuilder(host).messageUi("Android-apps laden…").createUi();progress.showUi()
  worker.execute{try{
   val pm=host.packageManager
   val items=pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0).filter{it.activityInfo.packageName!=host.packageName}.map{DockItem.android(it.loadLabel(pm).toString(),ComponentName(it.activityInfo.packageName,it.activityInfo.name))}.sortedBy{it.label.lowercase()}
   Handler(Looper.getMainLooper()).post{val active=progress.isShowing;progress.dismiss();if(active&&dialog.isShowing)chooseItems(items)}
  }catch(_:Exception){Handler(Looper.getMainLooper()).post{progress.dismiss();if(dialog.isShowing)host.error(Ui.text("Android-apps laden mislukt"))}}}
 }
}
