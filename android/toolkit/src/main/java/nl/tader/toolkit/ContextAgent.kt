package nl.tader.toolkit

import android.content.Context
import android.content.ContextWrapper
import android.view.KeyEvent
import org.json.JSONObject

/** Explicit app-owned context only. Never scrape window text or credential controls. */
interface AgentContextProvider { fun agentContext():JSONObject }

/** An edit is bound to the active editor instance and a captured content digest. */
interface AgentDocumentEditor {
 fun validateAgentEdit(preview:JSONObject):String?
 fun applyAgentEdit(preview:JSONObject,done:(Boolean,String)->Unit)
}
fun agentDocumentDigest(value:String):String = java.security.MessageDigest.getInstance("SHA-256")
 .digest(value.toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it)}
fun agentSheetDigest(cells:JSONObject):String {
 val keys=cells.keys().asSequence().toList().sorted()
 return agentDocumentDigest(keys.joinToString("\n"){JSONObject.quote(it)+":"+JSONObject.quote(cells.optString(it))})
}

/** Suite wires the chat implementation; toolkit has no dependency on Chat or network. */
fun boundedAgentText(text:String,limit:Int=8192):String {
 val out=StringBuilder();var at=0;var used=0
 while(at<text.length){val cp=Character.codePointAt(text,at);val n=when{cp<128->1;cp<2048->2;cp<65536->3;else->4};if(used+n>limit)break;out.appendCodePoint(cp);used+=n;at+=Character.charCount(cp)}
 return out.toString()
}
object ContextAgent {
 var open:((EpocActivity)->Unit)?=null
 private var spaceHeld=false
 fun reset(){spaceHeld=false}
 fun shortcut(context:Context,event:KeyEvent):Boolean {
  if(event.keyCode!=KeyEvent.KEYCODE_SPACE)return false
  if(event.action==KeyEvent.ACTION_UP&&spaceHeld){spaceHeld=false;return true}
  if(!event.isAltPressed||event.isCtrlPressed||event.isMetaPressed||event.isShiftPressed)return false
  val action=open?:return false
  if(event.action!=KeyEvent.ACTION_DOWN)return false
  if(event.repeatCount!=0||spaceHeld)return true
  var owner=context
  while(owner is ContextWrapper&&owner !is EpocActivity){val next=owner.baseContext;if(next===owner)break;owner=next}
  if(owner !is EpocActivity)return false
  spaceHeld=true;action(owner);return true
 }
}

/** Dialog-owned typed drafts; no global closure retains a window or editor. */
object AgentPopupContext {
 fun bind(dialog:android.app.Dialog,provider:()->JSONObject){dialog.window?.decorView?.setTag(R.id.context_agent_popup,provider)}
 @Suppress("UNCHECKED_CAST") fun capture():JSONObject?{
  val dialog=PopupRegistry.active().lastOrNull()?:return null
  val provider=dialog.window?.decorView?.getTag(R.id.context_agent_popup) as? (() -> JSONObject)?:return null
  return provider()
 }
}
