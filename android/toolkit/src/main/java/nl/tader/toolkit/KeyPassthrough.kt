package nl.tader.toolkit
import android.view.KeyEvent
import android.view.View

/** A focused view (or ancestor) implementing this receives raw keys; EpocActivity skips its own
 *  shortcut handling for them, except Ctrl+M (menu) and the app-bar key. */
interface EpocKeyPassthrough { fun wantsKey(e:KeyEvent):Boolean = true }

internal object KeyPassthrough {
 fun owner(focus:View?):EpocKeyPassthrough?{var v:View?=focus;while(v!=null){if(v is EpocKeyPassthrough)return v;v=v.parent as? View};return null}
 /** Suite-level escapes that always stay global: Ctrl+M opens the menu, a bare Alt tap opens the app bar. */
 fun suiteKey(e:KeyEvent)=(e.isCtrlPressed&&e.keyCode==KeyEvent.KEYCODE_M&&!e.isAltPressed&&!e.isMetaPressed)||e.keyCode==KeyEvent.KEYCODE_ALT_LEFT
 fun passes(focus:View?,e:KeyEvent):Boolean = !suiteKey(e)&&owner(focus)?.wantsKey(e)==true
}
