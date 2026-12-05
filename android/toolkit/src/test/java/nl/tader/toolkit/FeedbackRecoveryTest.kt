package nl.tader.toolkit

import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.json.JSONObject
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[27])
class FeedbackRecoveryTest {
 private val context get()=RuntimeEnvironment.getApplication()
 @Before fun clean(){context.deleteDatabase("feedback.sqlite")}
 private fun draft()=JSONObject().put("id",UUID.randomUUID().toString()).put("opId",UUID.randomUUID().toString()).put("imageId",UUID.randomUUID().toString()).put("text","Unsent typed feedback").put("context",JSONObject().put("app","Word").put("popup","parent draft untouched")).put("cursorStart",4).put("cursorEnd",9).put("includeImage",true)
 @Test fun unsentDraftSurvivesDatabaseReopenWithoutEnteringTheQueue(){val d=draft();val bytes=byteArrayOf(1,2,3);FeedbackStore(context).use{it.saveCapture(d,bytes);assertEquals(0,it.pending().length())};FeedbackStore(context).use{val restored=it.captureDraft()!!;assertEquals(d.toString(),restored.first.toString());assertArrayEquals(bytes,restored.second);it.discardCapture();assertNull(it.captureDraft());assertEquals(0,it.pending().length())}}
 @Test fun staleOrMissingDraftUpdatesCannotSilentlyOverwriteAnotherCapture(){
  FeedbackStore(context).use{store->val old=draft();try{store.saveCapture(old);fail("Missing capture must not be reported saved")}catch(_:IllegalStateException){}
   val current=draft().put("id","new-capture");store.saveCapture(current,byteArrayOf(4));try{store.saveCapture(old.put("text","stale"));fail("Stale capture must not overwrite a newer one")}catch(_:IllegalStateException){}
   assertEquals("new-capture",store.captureDraft()!!.first.getString("id"));assertArrayEquals(byteArrayOf(4),store.captureDraft()!!.second)
  }
 }
 @Test fun checkedSaveRestoresMissingDraftButRejectsAReplacementAndWrongCommit(){
  val original=draft();val image=byteArrayOf(1,2,3);FeedbackStore(context).use{store->store.saveCaptureChecked(original,image);store.discardCapture();val updated=JSONObject(original.toString()).put("text","recovered");store.saveCaptureChecked(updated,image);assertEquals("recovered",store.captureDraft()!!.first.getString("text"));assertArrayEquals(image,store.captureDraft()!!.second)
   val other=draft();try{store.saveCaptureChecked(other,byteArrayOf(9));fail("A different draft must not replace the current one")}catch(_:IllegalStateException){}
   try{store.commitCapture(other.getString("id"));fail("A different draft must not be submitted")}catch(_:IllegalStateException){};assertEquals(original.getString("id"),store.captureDraft()!!.first.getString("id"));assertEquals(0,store.pending().length())
  }
 }
 @Test fun explicitCommitAtomicallyQueuesStableReferencesAndRetiresDraft(){val d=draft();val image=byteArrayOf(1,2,3);FeedbackStore(context).use{it.saveCapture(d,image);it.commitCapture();assertNull(it.captureDraft());val pending=it.pending().getJSONObject(0);assertEquals(d.getString("opId"),pending.getString("opId"));assertEquals("",pending.getJSONObject("payload").getString("image"));assertEquals(d.getString("imageId"),pending.getJSONObject("payload").getJSONArray("attachments").getJSONObject(0).getString("id"));assertArrayEquals(image,it.blob(d.getString("imageId"))!!.second)};FeedbackStore(context).use{assertEquals(d.getString("opId"),it.pending().getJSONObject(0).getString("opId"))}}
 @Test fun inFlightOperationSurvivesNewerEditsAndOldAcknowledgment(){FeedbackStore(context).use{store->val d=draft().put("includeImage",false);store.saveCapture(d,byteArrayOf());store.commitCapture();val old=store.pending().getJSONObject(0);store.save(d.getString("id"),"newer text",JSONObject(),"");assertEquals(old.toString(),store.pending().getJSONObject(0).toString());store.ack(d.getString("id"),old.getString("opId"),1);val next=store.pending().getJSONObject(0);assertNotEquals(old.getString("opId"),next.getString("opId"));assertEquals(1,next.getLong("baseRevision"));assertEquals("newer text",next.getJSONObject("payload").getString("text"))}}
 @Test fun schemaOneMigrationKeepsLegacyImageAndExactOperation(){val db=context.openOrCreateDatabase("feedback.sqlite",0,null);db.execSQL("CREATE TABLE notes(id TEXT PRIMARY KEY,text TEXT NOT NULL,context TEXT NOT NULL,image TEXT NOT NULL,status TEXT NOT NULL,revision INTEGER NOT NULL DEFAULT 0,op TEXT NOT NULL,dirty INTEGER NOT NULL DEFAULT 1,deleted INTEGER NOT NULL DEFAULT 0)");db.execSQL("INSERT INTO notes VALUES('legacy','note','{}','legacy-base64','open',0,'exact-legacy-op',1,0)");db.version=1;db.close();FeedbackStore(context).use{val op=it.pending().getJSONObject(0);assertEquals("exact-legacy-op",op.getString("opId"));assertEquals("legacy-base64",op.getJSONObject("payload").getString("image"));assertFalse(op.getJSONObject("payload").has("attachments"))}}
}
