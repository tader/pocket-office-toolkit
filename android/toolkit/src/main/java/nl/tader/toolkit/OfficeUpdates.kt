package nl.tader.toolkit

/** Optional host hooks; toolkit-only applications need no storage or server dependency. */
interface SyncFlushProvider{fun flushForSync()}
interface SyncRefreshProvider{fun refreshFromSync()}
object OfficeUpdates{
 var review:((android.content.Context)->Unit)?=null
 var request:(()->Unit)?=null
 var status:()->String={Ui.text("Server niet ingesteld")}
 fun showStatus(context:android.content.Context){EpocDialogBuilder(context).titleUi("Synchronisatie").messageUi{status()}.negativeUi("Sluiten",null).positiveUi("Synchroniseren"){_,_->request?.invoke()}.showUi()}
}

interface DocumentMetadataConsumer{fun documentRenamed(id:Long,title:String)}

/** Foreground state is independent of window focus: an app-owned dialog stays active. */
interface LiveRefreshProvider{fun refreshFromLive(resource:String);fun refreshFromLive(resource:String,connection:String?){refreshFromLive(resource)}}
object LiveUpdates{
 var active=false
 var available=false
 var ready=false
 var authenticationBlocked=false
 var state=org.json.JSONObject()
 fun canRead(connection:String):Boolean{
  if(!active||!ready||authenticationBlocked)return false
  val upstream=state.optJSONObject("upstream");if(upstream?.optString("status") in listOf("auth_required","not_configured")||(upstream?.optLong("nextAllowed")?:0)>System.currentTimeMillis())return false
  val sources=state.optJSONArray("sources")?:return true
  for(i in 0 until sources.length()){val s=sources.getJSONObject(i);if(s.optString("connectionId")==connection){if(s.optString("status") in listOf("auth_required","access_revoked"))return false;return s.optLong("nextAllowed")<=System.currentTimeMillis()}}
  return true
 }
 fun sourceStatus(connection:String):String{
  if(state.optJSONObject("upstream")?.optString("status")=="auth_required")return Ui.text("Switchboard opnieuw verbinden")
  val sources=state.optJSONArray("sources")?:return ""
  for(i in 0 until sources.length()){val s=sources.getJSONObject(i);if(s.optString("connectionId")==connection)return when(s.optString("status")){"auth_required"->Ui.text("Opnieuw aanmelden bij de bron");"access_revoked"->Ui.text("Geen toegang tot deze bron");"backoff"->if(s.optLong("nextAllowed")>System.currentTimeMillis())Ui.text("Bron wacht op volgende poging") else "";else->""}}
  return ""
 }
}
