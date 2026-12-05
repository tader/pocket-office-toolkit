package nl.tader.toolkit

import android.app.Activity
import android.content.Intent
import android.net.Uri

/** System document picker shared by Word and Sheet. File I/O belongs on a worker thread. */
object OfficeFilePicker {
 private const val REQUEST=7194
 private var callback:((Uri?)->Unit)?=null

 @Suppress("DEPRECATION")
 fun open(activity:Activity,mime:String,done:(Uri?)->Unit):Boolean = launch(activity,
  Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime),done)

 @Suppress("DEPRECATION")
 fun create(activity:Activity,mime:String,name:String,done:(Uri?)->Unit):Boolean = launch(activity,
  Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE,name),done)

 @Suppress("DEPRECATION")
 private fun launch(activity:Activity,intent:Intent,done:(Uri?)->Unit):Boolean {
  if(callback!=null)return false
  callback=done
  return try{activity.startActivityForResult(intent,REQUEST);true}catch(_:Exception){callback=null;false}
 }

 fun result(request:Int,result:Int,data:Intent?):Boolean {
  if(request!=REQUEST)return false
  val done=callback;callback=null
  done?.invoke(if(result==Activity.RESULT_OK)data?.data else null)
  return true
 }
}
