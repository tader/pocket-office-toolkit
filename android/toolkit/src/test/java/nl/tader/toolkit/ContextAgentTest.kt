package nl.tader.toolkit
import android.app.AlertDialog
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[27])
class ContextAgentTest{
 private lateinit var activity:EpocActivity
 private var previous:((EpocActivity)->Unit)?=null
 @Before fun before(){activity=Robolectric.buildActivity(EpocActivity::class.java).setup().visible().get();previous=ContextAgent.open;ContextAgent.reset()}
 @After fun after(){PopupRegistry.active().reversed().forEach{it.dismiss()};ContextAgent.open=previous;ContextAgent.reset();activity.finish()}
 private fun event(action:Int,key:Int,meta:Int=0,repeat:Int=0)=KeyEvent(SystemClock.uptimeMillis(),SystemClock.uptimeMillis(),action,key,repeat,meta)
 @Test fun altSpaceRunsOnceAndDoesNotOpenDockOnAltRelease(){var count=0;ContextAgent.open={assertSame(activity,it);count++};activity.dispatchKeyEvent(event(0,KeyEvent.KEYCODE_ALT_LEFT));activity.dispatchKeyEvent(event(0,KeyEvent.KEYCODE_SPACE,KeyEvent.META_ALT_ON));activity.dispatchKeyEvent(event(0,KeyEvent.KEYCODE_SPACE,KeyEvent.META_ALT_ON,1));activity.dispatchKeyEvent(event(1,KeyEvent.KEYCODE_SPACE));activity.dispatchKeyEvent(event(1,KeyEvent.KEYCODE_ALT_LEFT));assertEquals(1,count);assertEquals("",activity.captureUiContext().getString("overlay"))}
 @Test fun popupShortcutPreservesParentAndDraftSelection(){var count=0;ContextAgent.open={count++};val field=EditText(activity).apply{setText("Parent draft");setSelection(2,6)};val d=EpocDialogBuilder(activity).setView(field).negativeUi("Annuleren",null).showUi();d.window!!.callback.dispatchKeyEvent(event(0,KeyEvent.KEYCODE_SPACE,KeyEvent.META_ALT_ON));d.window!!.callback.dispatchKeyEvent(event(1,KeyEvent.KEYCODE_SPACE));assertEquals(1,count);assertTrue(d.isShowing);assertEquals("Parent draft",field.text.toString());assertEquals(2,field.selectionStart);assertEquals(6,field.selectionEnd)}
 @Test fun explicitActiveProviderExcludesPasswordAndUnregisteredDialogFields(){val box=object:LinearLayout(activity),AgentContextProvider{override fun agentContext()=JSONObject().put("kind","document").put("label","Visible document").put("excerpt","Allowed excerpt")};box.addView(EditText(activity).apply{inputType=129;setText("private-token-never-context")});activity.open(object:EpocApp{override val name="Word";override fun create(host:EpocHost):View=box});val d=EpocDialogBuilder(activity).setView(EditText(activity).apply{setText("unregistered-secret")}).showUi();val context=activity.captureAgentContext();assertTrue(context.toString().contains("Allowed excerpt"));assertFalse(context.toString().contains("private-token"));assertFalse(context.toString().contains("unregistered-secret"));AgentPopupContext.bind(d){JSONObject().put("kind","email.draft").put("label","Explicit draft").put("excerpt","Approved draft")};assertEquals("email.draft",activity.captureAgentContext().getJSONObject("context").getString("kind"))}
 @Test fun utf8LimitsNeverSplitSupplementaryCharacters(){val text="😀".repeat(5000);val bounded=boundedAgentText(text);assertEquals(8192,bounded.toByteArray(Charsets.UTF_8).size);assertEquals(2048,bounded.codePointCount(0,bounded.length));assertEquals("",boundedAgentText("😀",3))}
}
