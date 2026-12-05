package nl.tader.toolkit

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.text.Spannable
import android.text.Spanned
import android.text.style.ImageSpan
import android.widget.TextView
import androidx.emoji2.bundled.BundledEmojiCompatConfig
import androidx.emoji2.text.EmojiCompat
import androidx.emoji2.text.EmojiSpan
import androidx.emoji2.widget.EmojiTextView
import org.json.JSONObject
import java.lang.ref.WeakReference
import java.util.Locale
import java.util.concurrent.Executors

/** Load shortcode names off the UI thread; the original message is never changed. */
object PocketEmoji{
 private val worker=Executors.newSingleThreadExecutor()
 private val main=Handler(Looper.getMainLooper())
 private val pending=mutableListOf<WeakReference<TextView>>()
 private val fontPending=mutableListOf<WeakReference<TextView>>()
 @Volatile private var aliases:Map<String,String>?=null
 private var started=false
 private val code=Regex(":([a-zA-Z0-9_+\\-]+):")
 private val tone=Regex("[\\x{1F3FB}-\\x{1F3FF}]")
 private val toneCodes=setOf("skin_tone_2","skin_tone_3","skin_tone_4","skin_tone_5","skin_tone_6","light_skin_tone","medium_light_skin_tone","medium_skin_tone","medium_dark_skin_tone","dark_skin_tone")
 @Synchronized fun prepare(context:Context){
  if(started)return
  started=true
  if(!EmojiCompat.isConfigured())EmojiCompat.init(BundledEmojiCompatConfig(context.applicationContext).setReplaceAll(true))
  EmojiCompat.get().registerInitCallback(object:EmojiCompat.InitCallback(){override fun onInitialized(){val waiting=fontPending.toList();fontPending.clear();waiting.forEach{ref->ref.get()?.let{view->(view.getTag(R.id.chat_emoji_source) as? String)?.let{display(view,it)}}}}})
  val app=context.applicationContext
  worker.execute{
   val loaded=try{val data=JSONObject(app.assets.open("emoji_aliases.json").bufferedReader().use{it.readText()});data.keys().asSequence().associateWith{data.getString(it)}}catch(_:Exception){emptyMap()}
   aliases=loaded
   main.post{val waiting=pending.toList();pending.clear();waiting.forEach{ref->ref.get()?.let{view->(view.getTag(R.id.chat_emoji_source) as? String)?.let{display(view,it)}}}}
  }
 }
 fun normalize(text:String):String{
  return normalize(text,aliases?:emptyMap())
 }
 internal fun normalize(text:String,lookup:Map<String,String>):String{
  val decoded=code.replace(text){match->val name=match.groupValues[1].lowercase(Locale.ROOT).replace('-','_');when{name in toneCodes->"";name=="check"->"✅";else->lookup[name]?:match.value}}
  return tone.replace(decoded,"")
 }
 /** Create an emoji-aware view; use bind to display text without changing its source. */
 fun view(context:Context):TextView{prepare(context);return EmojiTextView(context)}
 private fun display(view:TextView,source:String){
  val text=normalize(source);view.setText(text,TextView.BufferType.SPANNABLE)
  val content=view.text as? Spannable?:return
  var start=text.indexOf('✅')
  while(start>=0){
   val end=if(start+1<text.length&&text[start+1]=='\uFE0F')start+2 else start+1
   content.getSpans(start,end,EmojiSpan::class.java).forEach{content.removeSpan(it)}
   val icon=view.context.getDrawable(R.drawable.pocket_emoji_check)!!.mutate();val size=view.textSize.toInt().coerceAtLeast(1);icon.setBounds(0,0,size,size)
   content.setSpan(ImageSpan(icon,ImageSpan.ALIGN_BASELINE),start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
   start=text.indexOf('✅',end)
  }
 }
 fun bind(view:TextView,text:String){
  prepare(view.context);view.setTag(R.id.chat_emoji_source,text)
  if(aliases==null)pending.add(WeakReference(view))
  if(EmojiCompat.get().loadState==EmojiCompat.LOAD_STATE_LOADING)fontPending.add(WeakReference(view))
  display(view,text)
 }
}
