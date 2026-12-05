package nl.tader.toolkit
import android.app.*
import android.content.*
import android.database.sqlite.*
import android.graphics.*
import android.os.*
import android.text.*
import android.view.*
import android.widget.*
import org.json.*
import java.io.ByteArrayOutputStream
import java.lang.ref.WeakReference
import java.util.UUID

interface FeedbackContextProvider{fun feedbackContext():JSONObject}
class FeedbackStore(context:Context):SQLiteOpenHelper(context,"feedback.sqlite",null,3),java.io.Closeable{
 override fun close(){super.close()}
 override fun onCreate(db:SQLiteDatabase){db.execSQL("CREATE TABLE notes(id TEXT PRIMARY KEY,text TEXT NOT NULL,context TEXT NOT NULL,image TEXT NOT NULL,status TEXT NOT NULL,revision INTEGER NOT NULL DEFAULT 0,op TEXT NOT NULL,dirty INTEGER NOT NULL DEFAULT 1,deleted INTEGER NOT NULL DEFAULT 0)");upgradeParity(db);db.execSQL("ALTER TABLE feedback_blobs ADD COLUMN receipt TEXT")}
 private fun upgradeParity(db:SQLiteDatabase){
  db.execSQL("ALTER TABLE notes ADD COLUMN attachments TEXT NOT NULL DEFAULT '[]'")
  db.execSQL("CREATE TABLE capture_draft(id INTEGER PRIMARY KEY CHECK(id=1),data TEXT NOT NULL,image BLOB NOT NULL)")
  db.execSQL("CREATE TABLE feedback_blobs(id TEXT PRIMARY KEY,note TEXT NOT NULL,mime TEXT NOT NULL,body BLOB NOT NULL)")
  db.execSQL("CREATE TABLE feedback_outgoing(op TEXT PRIMARY KEY,body TEXT NOT NULL)")
 }
 override fun onUpgrade(db:SQLiteDatabase,a:Int,b:Int){if(a<2)upgradeParity(db);if(a<3)db.execSQL("ALTER TABLE feedback_blobs ADD COLUMN receipt TEXT")}
 fun captureDraft():Pair<JSONObject,ByteArray>?=readableDatabase.rawQuery("SELECT data,image FROM capture_draft WHERE id=1",null).use{c->if(c.moveToFirst())JSONObject(c.getString(0)) to c.getBlob(1)else null}
 fun saveCapture(data:JSONObject,image:ByteArray?=null){val db=writableDatabase;if(image!=null){db.execSQL("INSERT OR REPLACE INTO capture_draft VALUES(1,?,?)",arrayOf(data.toString(),image));return}
  db.beginTransaction();try{val existing=db.rawQuery("SELECT data FROM capture_draft WHERE id=1",null).use{if(it.moveToFirst())JSONObject(it.getString(0)).optString("id")else ""};check(existing.isNotEmpty()&&existing==data.optString("id")){"Feedback draft missing or replaced"};db.execSQL("UPDATE capture_draft SET data=? WHERE id=1",arrayOf(data.toString()));db.setTransactionSuccessful()}finally{db.endTransaction()}
 }
 /** Restore a missing draft, but never replace an unrelated capture or its screenshot. */
 fun saveCaptureChecked(data:JSONObject,image:ByteArray){val db=writableDatabase;db.beginTransaction();try{val existing=db.rawQuery("SELECT data FROM capture_draft WHERE id=1",null).use{if(it.moveToFirst())JSONObject(it.getString(0)).optString("id")else null};if(existing==null)db.execSQL("INSERT INTO capture_draft VALUES(1,?,?)",arrayOf(data.toString(),image))else{check(existing==data.optString("id")){"Feedback draft replaced"};db.execSQL("UPDATE capture_draft SET data=? WHERE id=1",arrayOf(data.toString()))};db.setTransactionSuccessful()}finally{db.endTransaction()}}
 fun discardCapture(){writableDatabase.delete("capture_draft",null,null)}
 fun commitCapture(expectedId:String?=null){val db=writableDatabase;db.beginTransaction();try{val saved=captureDraft()?:error("No saved Feedback draft");val d=saved.first;val id=d.getString("id");check(expectedId==null||id==expectedId){"Feedback draft replaced"};val refs=JSONArray();if(d.optBoolean("includeImage")&&saved.second.isNotEmpty()){require(saved.second.size<=3*1024*1024){"Screenshot too large"};val image=d.getString("imageId");refs.put(JSONObject().put("id",image).put("name","screenshot.png").put("mime","image/png").put("size",saved.second.size));db.execSQL("INSERT OR IGNORE INTO feedback_blobs(id,note,mime,body) VALUES(?,?,?,?)",arrayOf(image,id,"image/png",saved.second))};db.execSQL("INSERT INTO notes(id,text,context,image,status,op,attachments) VALUES(?,?,?,'','open',?,?)",arrayOf(id,d.getString("text"),d.getJSONObject("context").toString(),d.getString("opId"),refs.toString()));discardCapture();db.setTransactionSuccessful()}finally{db.endTransaction()}}
 fun uploaded(id:String,receipt:JSONObject){require(receipt.getString("id")==id);writableDatabase.execSQL("UPDATE feedback_blobs SET receipt=? WHERE id=?",arrayOf(receipt.toString(),id))}
 fun blob(id:String):Pair<String,ByteArray>?=readableDatabase.rawQuery("SELECT mime,body FROM feedback_blobs WHERE id=?",arrayOf(id)).use{c->if(c.moveToFirst())c.getString(0) to c.getBlob(1)else null}

 fun items(includeImages:Boolean=true,id:String?=null):List<JSONObject>{val out=mutableListOf<JSONObject>();readableDatabase.rawQuery("SELECT id,text,context,"+(if(includeImages)"image"else "''")+",status,revision,op,dirty,deleted FROM notes WHERE deleted=0"+(if(id!=null)" AND id=?"else "")+" ORDER BY rowid DESC",if(id!=null)arrayOf(id)else null).use{c->while(c.moveToNext())out+=JSONObject().put("id",c.getString(0)).put("text",c.getString(1)).put("context",JSONObject(c.getString(2))).put("image",c.getString(3)).put("status",c.getString(4)).put("revision",c.getLong(5)).put("dirty",c.getInt(7)!=0)};return out}
 fun save(id:String,text:String,context:JSONObject,image:String,status:String="open",baseline:JSONObject?=null){if(baseline!=null){val current=items(false,id).firstOrNull();if(current==null){save(UUID.randomUUID().toString(),text,JSONObject(context.toString()).put("conflictOf",id),image,status);return};if(current.getLong("revision")!=baseline.getLong("revision")&&(current.getString("text")!=baseline.getString("text")||current.getString("status")!=baseline.getString("status"))){save(UUID.randomUUID().toString(),text,JSONObject(context.toString()).put("conflictOf",id),image,status);return}};val db=writableDatabase;db.beginTransaction();try{db.execSQL("INSERT OR IGNORE INTO notes(id,text,context,image,status,op) VALUES(?,?,?,?,?,?)",arrayOf(id,text,context.toString(),image,status,UUID.randomUUID().toString()));writableDatabase.execSQL("UPDATE notes SET text=?,status=?,op=?,dirty=1 WHERE id=?",arrayOf(text,status,UUID.randomUUID().toString(),id));db.setTransactionSuccessful()}finally{db.endTransaction()}}
 fun delete(id:String){writableDatabase.execSQL("UPDATE notes SET deleted=1,dirty=1,op=? WHERE id=?",arrayOf(UUID.randomUUID().toString(),id))}
 // Freeze the exact operation before the first network attempt. New edits keep their own op.
 fun pending():JSONArray{val db=writableDatabase;db.beginTransaction();try{val existing=db.rawQuery("SELECT body FROM feedback_outgoing ORDER BY rowid LIMIT 1",null).use{c->if(c.moveToFirst())c.getString(0)else null};if(existing!=null){db.setTransactionSuccessful();return JSONArray().put(JSONObject(existing))};val out=JSONArray();db.rawQuery("SELECT * FROM notes WHERE dirty=1 LIMIT 1",null).use{c->if(c.moveToFirst()){val op=c.getString(6);val frozen=db.rawQuery("SELECT body FROM feedback_outgoing WHERE op=?",arrayOf(op)).use{f->if(f.moveToFirst())f.getString(0)else null};val body=if(frozen!=null)JSONObject(frozen)else JSONObject().put("entityId",c.getString(0)).put("opId",op).put("baseRevision",c.getLong(5)).put("kind","feedback").put("deleted",c.getInt(8)!=0).put("payload",JSONObject().put("text",c.getString(1)).put("context",JSONObject(c.getString(2))).put("image",c.getString(3)).put("status",c.getString(4)).also{p->val refs=JSONArray(c.getString(9));if(refs.length()>0)p.put("attachments",refs)})
 db.execSQL("INSERT OR IGNORE INTO feedback_outgoing VALUES(?,?)",arrayOf(op,body.toString()));out.put(body)}};db.setTransactionSuccessful();return out}finally{db.endTransaction()}}
 fun applyRemote(change:JSONObject){val id=change.getString("entityId");val revision=change.getLong("revision");val payload=change.optJSONObject("payload")?:return
  readableDatabase.rawQuery("SELECT revision,dirty FROM notes WHERE id=?",arrayOf(id)).use{c->if(c.moveToFirst()&&(c.getLong(0)>=revision||c.getInt(1)!=0))return}
  writableDatabase.execSQL("INSERT OR REPLACE INTO notes(id,text,context,image,status,revision,op,dirty,deleted,attachments) VALUES(?,?,?,?,?,?,?,0,?,?)",arrayOf(id,payload.optString("text"),payload.optJSONObject("context")?.toString()?:"{}",payload.optString("image"),payload.optString("status","open"),revision,"",if(change.optBoolean("deleted"))1 else 0,payload.optJSONArray("attachments")?.toString()?:"[]"))
 }
 fun fork(id:String){val item=items(true,id).firstOrNull()?:return;save(UUID.randomUUID().toString(),item.getString("text"),item.getJSONObject("context").put("conflictOf",id),item.getString("image"),item.getString("status"));writableDatabase.execSQL("UPDATE notes SET dirty=0 WHERE id=?",arrayOf(id))}
 fun ack(id:String,op:String,revision:Long){val db=writableDatabase;db.beginTransaction();try{db.execSQL("UPDATE notes SET revision=MAX(revision,?),dirty=CASE WHEN op=? THEN 0 ELSE dirty END WHERE id=?",arrayOf<Any>(revision,op,id));db.delete("feedback_outgoing","op=?",arrayOf(op));db.setTransactionSuccessful()}finally{db.endTransaction()}}
}
object PopupRegistry{
 private val primary=java.util.WeakHashMap<Dialog,WeakReference<View>>()
 fun primary(d:Dialog,v:View){primary[d]=WeakReference(v);if(v is TextView){val text=v.text.toString().replace(" (Enter)","");v.text=if(text.contains("Ctrl+Enter"))text else "$text (Ctrl+Enter)";v.contentDescription=v.text}}
 val windows=mutableListOf<WeakReference<Dialog>>()
 fun multiline(v:View):Boolean = (v is EditText&&v.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE!=0)||(v is ViewGroup&&(0 until v.childCount).any{multiline(v.getChildAt(it))})
 fun active()=windows.mapNotNull{it.get()}.filter{it.isShowing}
 fun install(d:Dialog){windows.removeAll{it.get()==null};windows.add(WeakReference(d));val w=d.window?:return;val original=w.callback;var initialFocus=true;var chord=false
  fun shortcut(e:KeyEvent):Boolean{if(e.keyCode==KeyEvent.KEYCODE_ENTER&&e.action==KeyEvent.ACTION_UP&&chord){chord=false;return true};if(e.keyCode!=KeyEvent.KEYCODE_ENTER||!e.isCtrlPressed||e.isAltPressed||e.isMetaPressed)return false;if(e.action==KeyEvent.ACTION_DOWN&&!chord&&e.repeatCount==0){chord=true;val button=primary[d]?.get()?:((d as? AlertDialog)?.getButton(-1));if(button?.isEnabled==true)button.performClick()};if(e.action==KeyEvent.ACTION_UP)chord=false;return true}
  w.callback=object:Window.Callback by original{
   override fun onWindowFocusChanged(focused:Boolean){original.onWindowFocusChanged(focused);if(!focused)chord=false;if(focused&&d is AlertDialog){themeDialog(d);if(initialFocus){initialFocus=false;val positive=d.getButton(-1)?.text?.toString()?:"";if(positive.startsWith("Verwijderen")||positive.startsWith("Delete")||positive.startsWith("Ja")||positive.startsWith("Yes"))d.getButton(-2)?.requestFocus()};for((id,hint) in listOf(-1 to "Ctrl+Enter",-2 to "Esc")){d.getButton(id)?.let{b->if(id == -1)b.text=b.text.toString().replace(" (Enter)","");if(id == -1&&!b.text.contains("Ctrl+Enter"))b.text="${b.text} (Ctrl+Enter)" else if(id == -2&&!b.text.contains("("))b.text="${b.text} ($hint)";b.contentDescription=b.text}}}}

   override fun dispatchKeyEvent(e:KeyEvent):Boolean{if(global(w.context,e)||shortcut(e))return true;return original.dispatchKeyEvent(e)}
   override fun dispatchKeyShortcutEvent(e:KeyEvent):Boolean{if(global(w.context,e)||shortcut(e))return true;if(e.action==KeyEvent.ACTION_DOWN&&e.repeatCount==0&&e.isCtrlPressed&&d is AlertDialog){val button=d.getButton(-1);if(e.keyCode==KeyEvent.KEYCODE_ENTER||(e.keyCode==KeyEvent.KEYCODE_S&&(button?.text?.startsWith("Save")==true||button?.text?.startsWith("Bewaren")==true))){button?.performClick();return true}};return original.dispatchKeyShortcutEvent(e)}
  }
 }
 private fun global(context:Context,e:KeyEvent):Boolean{if(ContextAgent.shortcut(context,e))return true;if(e.keyCode!=KeyEvent.KEYCODE_F||!e.isCtrlPressed||!e.isAltPressed)return false;if(e.action==KeyEvent.ACTION_DOWN&&e.repeatCount==0){var c:Context=context;while(c is ContextWrapper&&c !is EpocActivity)c=c.baseContext;if(c is EpocActivity)FeedbackCapture.open(c)};return true}
}
class EpocDialogBuilder(context:Context):AlertDialog.Builder(context){
 override fun create():AlertDialog=super.create().also{PopupRegistry.install(it);it.setOnKeyListener{d,key,e->if(e.action!=KeyEvent.ACTION_DOWN)false else when(key){KeyEvent.KEYCODE_ESCAPE->{val b=(d as AlertDialog).getButton(-2);if(b!=null&&b.isEnabled)b.performClick()else d.cancel();true};KeyEvent.KEYCODE_S->{val a=d as AlertDialog;val b=a.getButton(-1);if(e.isCtrlPressed&&(b?.text?.startsWith("Bewaren")==true||b?.text?.startsWith("Save")==true)){b?.performClick();true}else false};KeyEvent.KEYCODE_ENTER->{val a=d as AlertDialog;if(e.isCtrlPressed){a.getButton(-1)?.performClick();return@setOnKeyListener true};val focus=a.currentFocus;if(focus is EditText&&focus.inputType and android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE==0){val b=a.getButton(-1);if(e.repeatCount==0&&b?.isEnabled==true)b.performClick();true}else false};else->false}}}
 override fun show():AlertDialog=create().also{it.showUi();listOf(AlertDialog.BUTTON_NEGATIVE to "Esc",AlertDialog.BUTTON_POSITIVE to "Ctrl+Enter").forEach{(id,key)->it.getButton(id)?.let{b->b.contentDescription="${b.text} ($key)"}}}
}
object FeedbackCapture{
 private var showing=false
 private var discarding=false
 private val captureWrites=java.util.concurrent.Executors.newSingleThreadExecutor()
 private class CaptureImage(@Volatile var bytes:ByteArray,@Volatile var pending:Boolean=false){var onReady:(()->Unit)?=null}
 private var cachedCapture:Pair<JSONObject,CaptureImage>?=null
 private fun saveSnapshot(context:Context,data:JSONObject,image:CaptureImage){FeedbackStore(context.applicationContext).use{it.saveCaptureChecked(data,image.bytes)}}
 var changed:(()->Unit)?=null
 var synced:(()->Unit)?=null
 fun open(a:EpocActivity){if(showing)return
  val saved=try{cachedCapture?:if(discarding)null else FeedbackStore(a).use{it.captureDraft()?.let{draft->draft.first to CaptureImage(draft.second)}}}catch(e:Exception){val message=Ui.errorText(e.message?:"Opslagfout");EpocNotifications.show(a,UiStyle.label("Feedback draft could not be read: $message","Feedbackconcept kon niet worden gelezen: $message"),persistent=true,app=a.title.toString());return}
  if(saved!=null){showing=true;val prompt=EpocDialogBuilder(a).titleUi{FeedbackText.get(a,R.string.feedback_resume_title)}.messageUi{FeedbackText.get(a,R.string.feedback_resume_message)}.positiveUi({FeedbackText.get(a,R.string.feedback_resume)}){_,_->Handler(Looper.getMainLooper()).post{edit(a,saved.first,saved.second)}}.neutralUi({FeedbackText.get(a,R.string.feedback_discard)}){_,_->cachedCapture=null;discarding=true;captureWrites.execute{try{FeedbackStore(a.applicationContext).use{it.discardCapture()}}catch(e:Exception){Handler(Looper.getMainLooper()).post{EpocNotifications.show(a,Ui.errorText(e.message?:"Opslagfout"),persistent=true,app="Feedback")}}finally{Handler(Looper.getMainLooper()).post{discarding=false}}}}.negativeUi("Sluiten",null).createUi();prompt.setOnDismissListener{showing=false};prompt.showUi();return}
  showing=true
  // Any failure before the editor is up must release [showing], or Ctrl+Alt+F stays dead for the whole process.
  try{capture(a)}catch(e:Exception){showing=false;Toast.makeText(a,Ui.errorText(e.message?:"Opslagfout"),Toast.LENGTH_LONG).show()}
 }
 private fun capture(a:EpocActivity){
  fun views(v:View):List<View> = listOf(v)+(if(v is ViewGroup)(0 until v.childCount).flatMap{views(v.getChildAt(it))}else emptyList())
  val popup=PopupRegistry.active();val root=a.window.decorView;val descriptions=views(root).filter{it.visibility==View.VISIBLE&&it.contentDescription!=null}.map{it.contentDescription.toString()}
  val meta=JSONObject().put("schemaVersion",1).put("app",a.title.toString()).put("uiLocale",Ui.locale().toLanguageTag()).put("capturedAt",java.time.Instant.now().toString()).put("android",Build.VERSION.RELEASE).put("model",Build.MODEL).put("locale",a.resources.configuration.locales[0].toLanguageTag()).put("visible",JSONArray(descriptions)).put("popups",JSONArray(popup.map{d->views(d.window!!.decorView).filterIsInstance<TextView>().filter{it !is EditText}.map{it.text.toString()}.take(12).joinToString(" | ")}))
  meta.put("workspaces",JSONArray(views(root).filterIsInstance<FeedbackContextProvider>().map{it.feedbackContext()}));meta.put("zooms",JSONArray(views(root).filterIsInstance<ContentZoom>().map{it.value()}));meta.put("host",a.captureUiContext()).put("appVersion",a.packageManager.getPackageInfo(a.packageName,0).versionName).put("languagePreference",a.getSharedPreferences("global",0).getString("language","system"));views(root).mapNotNull{it.tag as? DocumentSession}.firstOrNull()?.let{meta.put("documentId",it.id)};(root.findFocus() as? EditText)?.let{meta.put("selectionStart",it.selectionStart).put("selectionEnd",it.selectionEnd)};meta.put("focusedControl",root.findFocus()?.contentDescription?.toString()?:root.findFocus()?.javaClass?.simpleName?:"");meta.put("popupFocus",JSONArray(popup.map{it.currentFocus?.contentDescription?.toString()?:it.currentFocus?.javaClass?.simpleName?:""}));meta.put("width",root.width).put("height",root.height).put("density",a.resources.displayMetrics.density).put("fontScale",a.resources.configuration.fontScale);views(root).filterIsInstance<EpocShell>().firstOrNull()?.let{meta.put("chrome",JSONObject().put("right",it.rightVisible()).put("top",it.topVisible()))}
  meta.put("popupSelection",JSONArray(popup.flatMap{views(it.window!!.decorView).filter{v->v.isSelected||v.isFocused}.map{v->JSONObject().put("control",v.contentDescription?.toString()?:v.javaClass.simpleName)}}))
  val ratio=minOf(1f,1600f/root.width.coerceAtLeast(1));val bitmap=Bitmap.createBitmap((root.width*ratio).toInt().coerceAtLeast(1),(root.height*ratio).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888);val canvas=Canvas(bitmap);canvas.scale(ratio,ratio);root.draw(canvas)
  val base=IntArray(2);root.getLocationOnScreen(base);popup.forEach{d->if(d.window!!.attributes.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND!=0)canvas.drawColor(Color.argb((d.window!!.attributes.dimAmount*255).toInt().coerceIn(0,255),0,0,0));val view=d.window!!.decorView;val xy=IntArray(2);view.getLocationOnScreen(xy);canvas.save();canvas.translate((xy[0]-base[0]).toFloat(),(xy[1]-base[1]).toFloat());view.draw(canvas);canvas.restore()}
  // Draw the underlying UI first, then let the user type while PNG compression and storage run.
  val draft=JSONObject().put("id",UUID.randomUUID().toString()).put("opId",UUID.randomUUID().toString()).put("imageId",UUID.randomUUID().toString()).put("text","").put("context",meta).put("cursorStart",0).put("cursorEnd",0).put("includeImage",true)
  val initial=JSONObject(draft.toString());val captureImage=CaptureImage(byteArrayOf(),pending=true);cachedCapture=draft to captureImage
  val progressKey="feedback-capture:"+UUID.randomUUID().toString();val progressApp=a.title.toString();EpocNotifications.progress(a,progressKey,UiStyle.label("Preparing feedback…","Feedback voorbereiden…"),app=progressApp)
  captureWrites.execute{
   var failure:Exception?=null
   try{val output=ByteArrayOutputStream();check(bitmap.compress(Bitmap.CompressFormat.PNG,100,output)){"Screenshot kon niet worden opgeslagen"};val raw=output.toByteArray();captureImage.bytes=if(raw.size<=3*1024*1024)raw else byteArrayOf();saveSnapshot(a,initial,captureImage)}catch(e:Exception){failure=e}finally{bitmap.recycle()}
   Handler(Looper.getMainLooper()).post{EpocNotifications.completeProgress(a,progressKey,app=progressApp);captureImage.pending=false;captureImage.onReady?.invoke();failure?.let{EpocNotifications.show(a,Ui.errorText(it.message?:"Opslagfout"),persistent=true,app=progressApp)}}
  }
  if(a.isFinishing||a.isDestroyed)showing=false else edit(a,draft,captureImage)
 }
 private fun edit(a:EpocActivity,draft:JSONObject,captureImage:CaptureImage){
  cachedCapture=draft to captureImage;showing=true;var saving=false;var committed=false;val savedStart=draft.optInt("cursorStart");val savedEnd=draft.optInt("cursorEnd")
  val field=object:EditText(a){override fun onSelectionChanged(start:Int,end:Int){super.onSelectionChanged(start,end);selectionChanged?.invoke(start,end)};var selectionChanged:((Int,Int)->Unit)?=null}.apply{inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE;hintUi("Wat kan beter?");filters=arrayOf(InputFilter.LengthFilter(16000));minLines=3;maxLines=6;gravity=Gravity.TOP;setText(draft.optString("text"));setSelection(draft.optInt("cursorStart").coerceIn(0,length()),draft.optInt("cursorEnd").coerceIn(0,length()))}
  val image=CheckBox(a).apply{Ui.bind(this,"Screenshot bijvoegen");isEnabled=!captureImage.pending&&captureImage.bytes.isNotEmpty();isChecked=draft.optBoolean("includeImage")&&(captureImage.pending||isEnabled)}
  val panel=LinearLayout(a).apply{orientation=1;addView(TextView(a).apply{text=draft.getJSONObject("context").optString("app")});addView(field);addView(image)}
  val dialog=EpocDialogBuilder(a).titleUi("Feedback").setView(panel).positiveUi("Bewaren (Ctrl+Enter)",null).negativeUi({FeedbackText.get(a,R.string.feedback_keep_draft)},null).createUi()
  fun snapshot():JSONObject{draft.put("text",field.text.toString()).put("cursorStart",field.selectionStart.coerceAtLeast(0)).put("cursorEnd",field.selectionEnd.coerceAtLeast(0)).put("includeImage",image.isChecked);return JSONObject(draft.toString())}
  fun persist(){if(committed)return;val data=snapshot();cachedCapture=data to captureImage;captureWrites.execute{try{saveSnapshot(a,data,captureImage)}catch(e:Exception){Handler(Looper.getMainLooper()).post{val message=Ui.errorText(e.message?:"Opslagfout");if(dialog.isShowing)field.errorUi{message}else EpocNotifications.show(a,UiStyle.label("Feedback draft could not be saved: $message","Feedbackconcept kon niet worden opgeslagen: $message"),persistent=true,app=a.title.toString())}}}}
  // Coalesce rapid text and cursor changes; closing and submitting still flush the latest draft.
  val draftHandler=Handler(Looper.getMainLooper());val saveDraft=Runnable{persist()}
  fun scheduleDraft(){draftHandler.removeCallbacks(saveDraft);draftHandler.postDelayed(saveDraft,300)}
  field.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){scheduleDraft()};override fun afterTextChanged(s:Editable?) {}})
  field.selectionChanged={_,_->scheduleDraft()};image.setOnCheckedChangeListener{_,_->scheduleDraft()}
  val imageReady:()->Unit={if(dialog.isShowing){image.isEnabled=!saving&&captureImage.bytes.isNotEmpty();if(captureImage.bytes.isEmpty())image.isChecked=false}}
  captureImage.onReady=imageReady
  dialog.setOnDismissListener{if(captureImage.onReady===imageReady)captureImage.onReady=null;draftHandler.removeCallbacks(saveDraft);if(!committed)persist();showing=false}
  fun save(){if(saving)return;if(field.text.isBlank()){field.errorUi("Vul feedback in");return};draftHandler.removeCallbacks(saveDraft);val data=snapshot();cachedCapture=data to captureImage;saving=true;dialog.setCancelable(false);dialog.getButton(-2).isEnabled=false;dialog.getButton(-1).isEnabled=false;field.isEnabled=false;image.isEnabled=false
   captureWrites.execute{try{if(data.optBoolean("includeImage")&&captureImage.bytes.isEmpty())error("Screenshot kon niet worden opgeslagen");saveSnapshot(a,data,captureImage);FeedbackStore(a.applicationContext).use{it.commitCapture(data.getString("id"))};Handler(Looper.getMainLooper()).post{committed=true;cachedCapture=null;changed?.invoke();dialog.dismiss()}}catch(e:Exception){Handler(Looper.getMainLooper()).post{saving=false;dialog.setCancelable(true);dialog.getButton(-2).isEnabled=true;dialog.getButton(-1).isEnabled=true;field.isEnabled=true;image.isEnabled=!captureImage.pending&&captureImage.bytes.isNotEmpty();field.errorUi{Ui.errorText(e.message?:"Opslagfout")}}}}
  }
  dialog.showUi();dialog.getButton(-1).setOnClickListener{save()};dialog.setOnKeyListener{_,k,e->if(e.action==0&&k==KeyEvent.KEYCODE_ENTER&&e.isCtrlPressed){save();true}else if(e.action==0&&k==KeyEvent.KEYCODE_ESCAPE){if(!saving)dialog.cancel();true}else false};field.requestFocus();field.setSelection(savedStart.coerceIn(0,field.length()),savedEnd.coerceIn(0,field.length()))
 }
}
