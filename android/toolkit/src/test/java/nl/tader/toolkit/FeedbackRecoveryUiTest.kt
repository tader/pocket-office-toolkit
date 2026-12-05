package nl.tader.toolkit

import android.app.AlertDialog
import android.os.Looper
import android.view.*
import android.widget.*
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

/** Requires Gradle's Android resource test configuration (not the fallback CLI R stubs). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[27])
class FeedbackRecoveryUiTest {
 private lateinit var activity:EpocActivity
 private fun writes()=FeedbackCapture.javaClass.getDeclaredField("captureWrites").apply{isAccessible=true}.get(FeedbackCapture) as java.util.concurrent.ExecutorService
 private fun drain(){repeat(2){Shadows.shadowOf(Looper.getMainLooper()).idle();writes().submit{}.get(5,java.util.concurrent.TimeUnit.SECONDS)};Shadows.shadowOf(Looper.getMainLooper()).idle()}
 private fun all(v:View):List<View> = listOf(v)+(if(v is ViewGroup)(0 until v.childCount).flatMap{all(v.getChildAt(it))}else emptyList())
 @Before fun setup(){activity=Robolectric.buildActivity(EpocActivity::class.java).setup().visible().get();activity.deleteDatabase("feedback.sqlite")}
 @After fun cleanup(){PopupRegistry.active().reversed().forEach{it.dismiss()};activity.finish();Shadows.shadowOf(Looper.getMainLooper()).idle()}
 @Test fun unavailableDraftStorageShowsAnErrorWithoutOpeningANewCapture(){
  val path=activity.getDatabasePath("feedback.sqlite");path.parentFile!!.mkdirs();assertTrue(path.mkdir())
  try{FeedbackCapture.open(activity);assertTrue("No editor may replace an unreadable draft",PopupRegistry.active().isEmpty());EpocNotifications.toggle(activity);assertTrue(all(activity.window.decorView).filterIsInstance<TextView>().any{it.text.toString().contains("Feedbackconcept kon niet worden gelezen")||it.text.toString().contains("Feedback draft could not be read")})}finally{path.delete()}
 }
 @Test fun draftAndScreenshotAreRestoredIfLocalDatabaseDisappearsWhileEditing(){
  FeedbackCapture.open(activity);val editor=PopupRegistry.active().last() as AlertDialog;drain();val before=FeedbackStore(activity).use{it.captureDraft()!!};assertTrue(before.second.isNotEmpty())
  all(editor.window!!.decorView).filterIsInstance<EditText>().single().setText("Restored draft");assertTrue(activity.deleteDatabase("feedback.sqlite"));editor.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();drain()
  FeedbackStore(activity).use{val after=it.captureDraft()!!;assertEquals(before.first.getString("id"),after.first.getString("id"));assertEquals("Restored draft",after.first.getString("text"));assertArrayEquals(before.second,after.second)}
  FeedbackCapture.open(activity);(PopupRegistry.active().last() as AlertDialog).getButton(AlertDialog.BUTTON_NEUTRAL).performClick();drain()
 }
 @Test fun failedInitialScreenshotSaveCanRecoverTextAndImageAfterStorageReturns(){
  FeedbackStore(activity).use{assertNull(it.captureDraft())};val gate=java.util.concurrent.CountDownLatch(1);writes().execute{gate.await()};val path=activity.getDatabasePath("feedback.sqlite")
  try{
   FeedbackCapture.open(activity);val editor=PopupRegistry.active().last() as AlertDialog;all(editor.window!!.decorView).filterIsInstance<EditText>().single().setText("Recover after storage failure")
   assertTrue(activity.deleteDatabase("feedback.sqlite"));assertTrue(path.mkdir());gate.countDown();drain()
   assertTrue("Screenshot bytes remain available after storage fails",all(editor.window!!.decorView).filterIsInstance<CheckBox>().single().isEnabled)
   assertTrue(path.delete());editor.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();Shadows.shadowOf(Looper.getMainLooper()).idle();drain()
   FeedbackStore(activity).use{store->val saved=store.captureDraft()!!;assertEquals("Recover after storage failure",saved.first.getString("text"));assertTrue(saved.second.isNotEmpty())}
   FeedbackCapture.open(activity);(PopupRegistry.active().last() as AlertDialog).getButton(AlertDialog.BUTTON_NEUTRAL).performClick();drain()
  }finally{gate.countDown();if(path.isDirectory)path.delete()}
 }
 @Test fun captureEditorOpensBeforeScreenshotIsStoredAndAnEarlySaveKeepsTheImage(){
  val gate=java.util.concurrent.CountDownLatch(1);writes().execute{gate.await()}
  try{
   FeedbackCapture.open(activity);val dialog=PopupRegistry.active().last() as AlertDialog;val field=all(dialog.window!!.decorView).filterIsInstance<EditText>().single();val image=all(dialog.window!!.decorView).filterIsInstance<CheckBox>().single();assertFalse("Screenshot is still being prepared",image.isEnabled);assertTrue(image.isChecked)
   field.setText("Early feedback");dialog.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();Shadows.shadowOf(Looper.getMainLooper()).idle();FeedbackCapture.open(activity);(PopupRegistry.active().last() as AlertDialog).getButton(AlertDialog.BUTTON_POSITIVE).performClick();Shadows.shadowOf(Looper.getMainLooper()).idle()
   val reopened=PopupRegistry.active().last() as AlertDialog;assertEquals("Early feedback",all(reopened.window!!.decorView).filterIsInstance<EditText>().single().text.toString());assertTrue(all(reopened.window!!.decorView).filterIsInstance<CheckBox>().single().isChecked)
   reopened.getButton(AlertDialog.BUTTON_POSITIVE).performClick();assertFalse(reopened.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled);gate.countDown();drain()
   FeedbackStore(activity).use{store->assertNull(store.captureDraft());val sent=store.pending().getJSONObject(0);assertEquals("Early feedback",sent.getJSONObject("payload").getString("text"));val ref=sent.getJSONObject("payload").getJSONArray("attachments").getJSONObject(0);assertTrue(store.blob(ref.getString("id"))!!.second.isNotEmpty())}
  }finally{gate.countDown()}
 }
 @Test fun recoveryRequiresExplicitResumeAndKeepsParentPopupDraft(){
  val parentText=EditText(activity).apply{setText("parent popup text")};val parent=EpocDialogBuilder(activity).setView(parentText).setNegativeButton("Close",null).show()
  val d=JSONObject().put("id","note").put("opId","stable-op").put("imageId","stable-image").put("text","recover this feedback").put("context",JSONObject().put("app","Word")).put("cursorStart",2).put("cursorEnd",8).put("includeImage",true)
  FeedbackStore(activity).use{it.saveCapture(d,byteArrayOf(1,2,3))}
  FeedbackCapture.open(activity);val recovery=PopupRegistry.active().last() as AlertDialog
  FeedbackStore(activity).use{assertEquals(0,it.pending().length())}
  recovery.getButton(AlertDialog.BUTTON_POSITIVE).performClick();Shadows.shadowOf(Looper.getMainLooper()).idle()
  val dialog=PopupRegistry.active().last() as AlertDialog;val field=all(dialog.window!!.decorView).filterIsInstance<EditText>().single();assertEquals("recover this feedback",field.text.toString());assertEquals(2,field.selectionStart);assertEquals(8,field.selectionEnd)
  assertTrue(all(dialog.window!!.decorView).filterIsInstance<CheckBox>().single().isChecked)
  field.setText("edited feedback");val gate=java.util.concurrent.CountDownLatch(1);writes().execute{gate.await()}
  dialog.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();Shadows.shadowOf(Looper.getMainLooper()).idle();assertTrue(parent.isShowing);assertEquals("parent popup text",parentText.text.toString())
  FeedbackCapture.open(activity);(PopupRegistry.active().last() as AlertDialog).getButton(AlertDialog.BUTTON_POSITIVE).performClick();Shadows.shadowOf(Looper.getMainLooper()).idle();val resumed=PopupRegistry.active().last() as AlertDialog;assertEquals("edited feedback",all(resumed.window!!.decorView).filterIsInstance<EditText>().single().text.toString());resumed.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();Shadows.shadowOf(Looper.getMainLooper()).idle();gate.countDown();drain()
  FeedbackStore(activity).use{assertEquals("edited feedback",it.captureDraft()!!.first.getString("text"));assertEquals(0,it.pending().length())}
  FeedbackCapture.open(activity);(PopupRegistry.active().last() as AlertDialog).getButton(AlertDialog.BUTTON_NEUTRAL).performClick();drain();FeedbackStore(activity).use{assertNull(it.captureDraft());assertEquals(0,it.pending().length())};assertTrue(parent.isShowing)
 }
}
