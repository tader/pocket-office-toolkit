package nl.tader.toolkit

import android.app.Activity
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.KeyEvent
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Spinner
import android.widget.ProgressBar
import android.widget.TextView
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[27])
class NotificationsTest {
 private fun all(v:View):List<View> = listOf(v)+(if(v is ViewGroup)(0 until v.childCount).flatMap{all(v.getChildAt(it))}else emptyList())
 private fun button(a:Activity,vararg labels:String)=all(a.window.decorView).filterIsInstance<Button>().first{it.text.toString() in labels}
 private fun hideButton(a:Activity)=all(a.window.decorView).filterIsInstance<Button>().first{it.contentDescription?.toString() in listOf("Meldingen verbergen","Hide notifications")}
 private fun texts(a:Activity)=all(a.window.decorView).filterIsInstance<TextView>().map{it.text.toString()}
 private fun setup():Pair<Activity,TextView>{val a=Robolectric.buildActivity(EpocActivity::class.java).setup().visible().get();a.title="Email";Ui.init(a);val root=FrameLayout(a);a.setContentView(root);val title=TextView(a);root.addView(title);EpocNotifications.bindTitle(title,"Email");EpocNotifications.activate(a,"Email");return a to title}
 @Test fun temporaryPreviewHidesButRemainsInSharedInbox(){
  val(a,title)=setup();EpocNotifications.show(a,"E-mail mislukt",key="email:a",app="Email");assertTrue(texts(a).contains("E-mail mislukt"));assertTrue(title.text.toString().contains("1"))
  shadowOf(Looper.getMainLooper()).idleFor(6,TimeUnit.SECONDS);assertFalse(texts(a).contains("E-mail mislukt"));assertTrue(title.text.toString().contains("1"))
  title.performClick();assertTrue(texts(a).contains("E-mail mislukt"));assertTrue(texts(a).contains("Email"));hideButton(a).performClick();assertFalse(texts(a).contains("E-mail mislukt"))
  title.performClick();button(a,"Sluiten","Close").performClick();assertFalse(title.text.toString().contains("1"));assertFalse(texts(a).contains("E-mail mislukt"))
 }
 @Test fun closingLastNoticeHidesInboxAndRestoresEditorFocus(){
  val(a,title)=setup();val root=a.findViewById<FrameLayout>(android.R.id.content);val editor=EditText(a);root.addView(editor);editor.requestFocus();assertTrue("editor initially focused",editor.hasFocus());assertTrue("editor attached",editor.isAttachedToWindow)
  EpocNotifications.show(a,"First",true,"one","Email");EpocNotifications.show(a,"Second",true,"two","Email");assertTrue("editor focused before open",editor.hasFocus());title.performClick();assertTrue(texts(a).contains("First"));assertTrue(texts(a).contains("Second"))
  button(a,"Sluiten","Close").performClick();assertNotNull(hideButton(a));assertTrue(title.text.toString().contains("1"))
  button(a,"Sluiten","Close").performClick();assertFalse(texts(a).contains("Geen meldingen"));assertFalse(all(a.window.decorView).any{it.contentDescription?.toString() in listOf("Meldingen verbergen","Hide notifications")});assertTrue("Focus returns to the editor",editor.hasFocus())
 }
 @Test fun clearingLastKeyedNoticeClosesInboxAndRestoresFocus(){
  val(a,title)=setup();val editor=EditText(a);a.findViewById<FrameLayout>(android.R.id.content).addView(editor);editor.requestFocus();assertTrue("editor initially focused",editor.hasFocus());assertTrue("editor attached",editor.isAttachedToWindow)
  EpocNotifications.show(a,"Offline",true,"network","Email");assertTrue("editor focused before open",editor.hasFocus());title.performClick();EpocNotifications.dismiss(a,"network",app="Email")
  assertFalse(all(a.window.decorView).any{it.contentDescription?.toString() in listOf("Meldingen verbergen","Hide notifications")});assertTrue(editor.hasFocus());assertFalse(title.text.toString().contains("1"))
 }
 @Test fun progressCanUpdateAndDisappearsWhenFinished(){
  val(a,title)=setup();EpocNotifications.progress(a,"upload","Upload",app="Email");var bar=all(a.window.decorView).filterIsInstance<ProgressBar>().single();assertTrue(bar.isIndeterminate);assertTrue(title.text.toString().contains("1"))
  EpocNotifications.progress(a,"upload","Upload",45,app="Email");bar=all(a.window.decorView).filterIsInstance<ProgressBar>().single();assertFalse(bar.isIndeterminate);assertEquals(45,bar.progress);assertTrue(title.text.toString().contains("1"))
  EpocNotifications.completeProgress(a,"upload",app="Email");assertFalse(all(a.window.decorView).any{it is ProgressBar});assertFalse(title.text.toString().contains("1"))
 }
 @Test fun hidingQuestionsPreservesThemAndChoiceRunsOnce(){
  val(a,title)=setup();val yes=mutableListOf<Boolean>();EpocNotifications.confirm(a,"Doorgaan?",app="Agenda"){yes.add(it)};assertFalse(texts(a).contains("Doorgaan?"));title.performClick();assertTrue(texts(a).contains("Agenda"));hideButton(a).performClick();assertTrue(yes.isEmpty());title.performClick();button(a,"Ja","Yes").performClick();assertEquals(listOf(true),yes)
  var choice=-1;EpocNotifications.choose(a,"Kies",listOf("Eerste","Tweede"),app="Email"){choice=it};val spinner=all(a.window.decorView).filterIsInstance<Spinner>().single();spinner.setSelection(1);shadowOf(Looper.getMainLooper()).idle();button(a,"OK").performClick();assertEquals(1,choice)
 }
 @Test fun keyedWarningsAreDeduplicatedAndRetiredIndividually(){
  val(a,title)=setup();EpocNotifications.show(a,"Fout A",true,"a","Email");EpocNotifications.show(a,"Fout A",true,"a","Email");EpocNotifications.show(a,"Fout B",true,"b","Email");assertTrue(title.text.toString().contains("2"));EpocNotifications.dismiss(a,"a");title.performClick();assertFalse(texts(a).contains("Fout A"));assertTrue(texts(a).contains("Fout B"));assertTrue(title.text.toString().contains("1"))
 }
 @Test fun keysAreScopedBySourceApp(){
  val(a,title)=setup();EpocNotifications.show(a,"E-mailfout",true,"same","Email");EpocNotifications.show(a,"Agendafout",true,"same","Agenda");EpocNotifications.dismiss(a,"same",app="Email");title.performClick();assertFalse(texts(a).contains("E-mailfout"));assertTrue(texts(a).contains("Agendafout"));assertTrue(title.text.toString().contains("1"))
 }
 @Test fun permanentMessagesSurviveActivityRecreationButQuestionsDoNot(){
  val(a,_)=setup();EpocNotifications.show(a,"Bewaar mij",true,"persist","Email");EpocNotifications.confirm(a,"Vraag mij",app="Email"){};a.finish()
  val(b,title)=setup();title.performClick();assertTrue(texts(b).contains("Bewaar mij"));assertFalse(texts(b).contains("Vraag mij"));button(b,"Sluiten","Close").performClick();b.finish()
  val(c,again)=setup();again.performClick();assertFalse(texts(c).contains("Bewaar mij"))
 }
 @Test fun manyNoticesKeepPreviewBoundedAndDoNotDiscardUnansweredWork(){
  val(a,title)=setup();var answer:Boolean?=null
  EpocNotifications.show(a,"Blijvende melding",true,"keep","Email")
  EpocNotifications.confirm(a,"Onbeantwoorde vraag",app="Email"){answer=it}
  repeat(105){EpocNotifications.show(a,"Tijdelijk $it",app="Email")}
  assertTrue(texts(a).contains("Tijdelijk 104"));assertFalse(texts(a).contains("Tijdelijk 103"))
  val content=a.findViewById<FrameLayout>(android.R.id.content);val preview=content.getChildAt(content.childCount-1)
  val cap=a.resources.displayMetrics.heightPixels/3
  preview.measure(View.MeasureSpec.makeMeasureSpec(800,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(a.resources.displayMetrics.heightPixels,View.MeasureSpec.AT_MOST))
  assertTrue("Preview mag hoogstens een derde van het scherm beslaan",preview.measuredHeight<=cap)
  hideButton(a).performClick();assertNull(answer)
  title.performClick();assertTrue(texts(a).contains("Blijvende melding"));assertTrue(texts(a).contains("Onbeantwoorde vraag"))
  val hide=hideButton(a);assertTrue("Inbox krijgt toetsenbordfocus",hide.isFocused)
  assertTrue(a.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_ESCAPE)))
  assertTrue(a.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP,KeyEvent.KEYCODE_ESCAPE)))
  assertFalse(texts(a).contains("Onbeantwoorde vraag"));assertNull(answer)
  title.performClick();assertTrue(texts(a).contains("Blijvende melding"));assertTrue(texts(a).contains("Onbeantwoorde vraag"))
  button(a,"Ja","Yes").performClick();assertEquals(true,answer)
 }
}
