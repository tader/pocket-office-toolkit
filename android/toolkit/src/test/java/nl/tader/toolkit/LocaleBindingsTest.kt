package nl.tader.toolkit

import android.app.AlertDialog
import android.os.Looper
import android.text.*
import android.view.*
import android.widget.*
import java.time.LocalDate
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[27])
class LocaleBindingsTest {
 private lateinit var activity:EpocActivity
 private fun all(v:View):List<View> = listOf(v)+(if(v is ViewGroup)(0 until v.childCount).flatMap{all(v.getChildAt(it))}else emptyList())
 @Before fun setup(){activity=Robolectric.buildActivity(EpocActivity::class.java).setup().visible().get();Ui.setLanguage(activity,"nl")}
 @After fun cleanup(){PopupRegistry.active().reversed().forEach{it.dismiss()};activity.finish();Shadows.shadowOf(Looper.getMainLooper()).idle()}
 @Test fun languageSwitchChangesOnlyBoundPresentationProperties(){
  val label=TextView(activity).apply{textUi("Bewaren")};val raw=TextView(activity).apply{text="Bewaren"};val field=EditText(activity).apply{setText("Bewaren");setSelection(2,5);hintUi("Bericht");descriptionUi("Chat invoer");errorUi("Vul geldige e-mailadressen in")}
  var edits=0;field.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){edits++};override fun afterTextChanged(s:Editable?) {}})
  Ui.setLanguage(activity,"en");assertEquals("Save",label.text.toString());assertEquals("Bewaren",raw.text.toString());assertEquals("Bewaren",field.text.toString());assertEquals(2,field.selectionStart);assertEquals(5,field.selectionEnd);assertEquals("Message",field.hint.toString());assertEquals("Chat input",field.contentDescription.toString());assertEquals("Enter valid email addresses",field.error.toString());assertEquals(0,edits)
  Ui.setLanguage(activity,"nl");assertEquals("Bewaren",label.text.toString());assertEquals(0,edits)
 }
 @Test fun retainedDialogUpdatesTitleButtonsAndChoiceLabelsWithoutChangingChoice(){
  var choices=0;val dialog=EpocDialogBuilder(activity).titleUi("Instellingen").singleChoiceUi(arrayOf("Bestand","Bewaren"),1){_,_->choices++}.positiveUi("Bewaren",null).negativeUi("Annuleren",null).showUi()
  Ui.setLanguage(activity,"en");assertEquals("File",dialog.listView.adapter.getItem(0));assertEquals("Save",dialog.listView.adapter.getItem(1));assertEquals(1,dialog.listView.checkedItemPosition);assertEquals(0,choices);assertTrue(dialog.getButton(-1).text.toString().startsWith("Save"));assertTrue(all(dialog.window!!.decorView).filterIsInstance<TextView>().any{it.text.toString()=="Settings"})
 }
 @Test fun providerDialogTitleAndUnknownTextAreOpaqueAndFormattingIsLocaleAware(){
  val dialog=EpocDialogBuilder(activity).setTitle("Bewaren").positiveUi("Sluiten",null).showUi();val date=LocalDate.of(2026,2,5);val dutch=Ui.date(date);Ui.setLanguage(activity,"en")
  assertTrue(all(dialog.window!!.decorView).filterIsInstance<TextView>().any{it.text.toString()=="Bewaren"});assertEquals("unknown provider title %s",Ui.text("unknown provider title %s"));assertEquals("Bewaren",Ui.errorText("Bewaren"));assertEquals("To: Bewaren",Ui.format("Aan: %1\$s","Bewaren"));assertNotEquals(dutch,Ui.date(date));assertEquals("Local cache · 1 message",Ui.count("email_cached",1));assertEquals("Local cache · 2 messages",Ui.count("email_cached",2));activity.getSharedPreferences("global",0).edit().putString("language","fr").commit();assertTrue(Ui.locale().language in listOf("en","nl"))
 }
 @Test fun openDateChooserKeepsTypedDateAndCursorWhileCalendarLabelsChange(){
  var selected=0;DateChooser.show(activity,LocalDate.of(2026,2,5)){selected++};val dialog=PopupRegistry.active().last() as AlertDialog;val field=all(dialog.window!!.decorView).filterIsInstance<EditText>().single();field.setText("2030-03-22");field.setSelection(3,8);Ui.setLanguage(activity,"en")
  assertEquals("2030-03-22",field.text.toString());assertEquals(3,field.selectionStart);assertEquals(8,field.selectionEnd);assertEquals(0,selected);assertTrue(all(dialog.window!!.decorView).filterIsInstance<TextView>().any{it.text.toString()=="February 2026"})
 }
 @Test fun unsubscribingStopsCallbacksForRetainedOwner(){val owner=View(activity);var calls=0;Ui.watch(owner,"test"){calls++};val before=calls;Ui.unwatch(owner,"test");Ui.setLanguage(activity,"en");assertEquals(before,calls)}
 @Test fun retainedMenuChangesLabelsWithoutRebuildingOrInvokingItsAction(){
  var saves=0;val input=EditText(activity).apply{setText("Bewaren");setSelection(1,5)}
  activity.open(object:EpocApp{override val name="Locale fixture";override fun create(host:EpocHost):View{host.commands(listOf(EpocCommand("Bewaren",id="fixture-save"){saves++}));return host.shell(name,input,listOf(EpocCommand("Bewaren"){saves++}))}})
  input.requestFocus();activity.commandMenu();val row=all(activity.window.decorView).first{it.tag=="fixture-save"};assertEquals("Bewaren",activity.captureUiContext().getString("menuItem"));Ui.setLanguage(activity,"en");assertSame(row,all(activity.window.decorView).first{it.tag=="fixture-save"});assertEquals("Save",activity.captureUiContext().getString("menuItem"));assertTrue(all(activity.window.decorView).filterIsInstance<TextView>().any{it.text.toString()=="File"});assertTrue(all(activity.window.decorView).filterIsInstance<TextView>().any{it.text.toString()=="Save"});assertEquals("Bewaren",input.text.toString());assertEquals(0,saves)
 }
 @Test fun feedbackRecoveryAndOpenCaptureUseBindingsWithoutSubmittingDraft(){
  activity.deleteDatabase("feedback.sqlite");val draft=org.json.JSONObject().put("id","fixture-feedback").put("opId","unchanged-operation").put("imageId","fixture-image").put("text","Bewaren").put("context",org.json.JSONObject().put("app","Word")).put("cursorStart",1).put("cursorEnd",5).put("includeImage",false)
  FeedbackStore(activity).use{it.saveCapture(draft,byteArrayOf())};FeedbackCapture.open(activity);val recovery=PopupRegistry.active().last() as AlertDialog;Ui.setLanguage(activity,"en");assertTrue(recovery.getButton(-1).text.toString().startsWith("Resume draft"));recovery.getButton(-1).performClick();Shadows.shadowOf(Looper.getMainLooper()).idle();val dialog=PopupRegistry.active().last() as AlertDialog;val field=all(dialog.window!!.decorView).filterIsInstance<EditText>().single();Ui.setLanguage(activity,"nl");assertEquals("Wat kan beter?",field.hint.toString());assertEquals("Bewaren",field.text.toString());assertEquals(1,field.selectionStart);assertEquals(5,field.selectionEnd);FeedbackStore(activity).use{assertEquals("unchanged-operation",it.captureDraft()!!.first.getString("opId"));assertEquals(0,it.pending().length())}
 }

}
