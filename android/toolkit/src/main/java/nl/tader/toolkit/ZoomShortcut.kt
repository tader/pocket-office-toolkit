package nl.tader.toolkit

import android.view.KeyEvent

object ZoomShortcut {
 /** Resolve through the device's active KCM: Gemini Fn+I/O keep keycodes I/O. */
 fun resolve(e:KeyEvent):Int? {
  if(!e.isCtrlPressed||e.isAltPressed||e.isMetaPressed)return null
  val char=e.getUnicodeChar(e.metaState and (KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON or KeyEvent.META_CTRL_RIGHT_ON).inv())
  return when {
   char=='+'.code || e.keyCode==KeyEvent.KEYCODE_PLUS || e.keyCode==KeyEvent.KEYCODE_EQUALS -> 1
   char=='-'.code || e.keyCode==KeyEvent.KEYCODE_MINUS -> -1
   e.keyCode==KeyEvent.KEYCODE_0 && !e.isFunctionPressed -> 0
   else -> null
  }
 }
}
