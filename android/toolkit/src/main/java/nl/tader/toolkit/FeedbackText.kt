package nl.tader.toolkit

import android.content.Context
import android.content.res.Configuration

/** Resolve the chosen suite language without translating captured/user content. */
object FeedbackText {
 fun get(context:Context,id:Int,vararg args:Any):String {
  val config=Configuration(context.resources.configuration).apply{setLocale(Ui.locale())}
  return context.createConfigurationContext(config).getString(id,*args)
 }
}
