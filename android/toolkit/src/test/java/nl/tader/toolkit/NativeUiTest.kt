package nl.tader.toolkit

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Rect
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.*
import android.widget.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[27],qualifiers="w600dp-h320dp-land-xhdpi")
class NativeUiTest {
 private lateinit var activity:EpocActivity
 private fun all(view:View):List<View> = listOf(view)+(if(view is ViewGroup)(0 until view.childCount).flatMap{all(view.getChildAt(it))}else emptyList())
 private fun idle(){Shadows.shadowOf(Looper.getMainLooper()).idle()}
 private fun key(code:Int,meta:Int=0){activity.dispatchKeyEvent(KeyEvent(0,0,KeyEvent.ACTION_DOWN,code,0,meta));idle()}
 private fun row(id:String)=all(activity.window.decorView).first{it.tag==id}
 private fun commands():List<EpocCommand> = activity.javaClass.getDeclaredMethod("menuActions").apply{isAccessible=true}.invoke(activity) as List<EpocCommand>
 private fun open(name:String="Fixture",items:List<EpocCommand> = emptyList(),rail:List<EpocCommand> = emptyList(),content:View=EditText(activity),status:EpocStatusProvider?=null):EpocShell{
  lateinit var shell:EpocShell
  activity.open(object:EpocApp{override val name=name;override fun create(host:EpocHost):View{host.commands(items);shell=host.shell(name,content,rail,status) as EpocShell;return shell}});idle();return shell
 }
 @Before fun setup(){activity=Robolectric.buildActivity(EpocActivity::class.java).setup().visible().get();Ui.setLanguage(activity,"en");UiStyle.set(activity,"light")}
 @After fun cleanup(){PopupRegistry.active().reversed().forEach{it.dismiss()};UiStyle.set(activity,"light");activity.finish();idle()}
 @Test fun exactPalettesPersistAndRetainedThemeUsesLiveGetters(){
  val retained=EpocTheme();val fixed=EpocTheme(paper=Color.MAGENTA,ink=Color.RED)
  UiStyle.set(activity,"dark");assertEquals(0xff18231f.toInt(),retained.paper);assertEquals(0xffe4ede4.toInt(),retained.ink)
  assertEquals("dark",activity.getSharedPreferences("global",0).getString("nativeStyle",null));UiStyle.init(activity.applicationContext);assertEquals("dark",UiStyle.current().id);assertEquals(Color.MAGENTA,fixed.paper);assertEquals(Color.RED,fixed.ink)
  for(old in listOf("current","apple","fieldnotes","unrecognized")){activity.getSharedPreferences("global",0).edit().putString("nativeStyle",old).commit();assertEquals("light",UiStyle.current().id)}
 }
 @Test fun liveStyleChangePreservesEditorIdentityTextCursorScrollAndExplicitColors(){
  val input=EditText(activity).apply{setText("Provider text remains literal");setSelection(2,11);setTextColor(Color.RED);setBackgroundColor(Color.WHITE)}
  var edits=0;input.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){edits++};override fun afterTextChanged(s:Editable?) {}})
  val box=LinearLayout(activity).apply{orientation=1;addView(input)};val shell=open(content=box);box.scrollTo(0,37);var draws=0;UiStyle.watch(input,"custom-drawer"){draws++;input.invalidate()}
  for(style in listOf("light","dark")){UiStyle.set(activity,style);assertSame(input,box.getChildAt(0));assertEquals("Provider text remains literal",input.text.toString());assertEquals(2,input.selectionStart);assertEquals(11,input.selectionEnd);assertEquals(Color.RED,input.currentTextColor);assertEquals(Color.WHITE,(input.background as android.graphics.drawable.ColorDrawable).color);assertEquals(37,box.scrollY)}
  assertEquals(0,edits);assertEquals(2,draws);assertTrue(shell.rightVisible())
 }
 @Test fun styleWatchCanBeRemovedWithoutRefreshingItsOwner(){val view=View(activity);var calls=0;UiStyle.watch(view,"custom"){calls++};assertEquals(1,calls);UiStyle.unwatch(view,"custom");UiStyle.set(activity,"dark");assertEquals(1,calls)}
 @Test fun temporaryToolbarDisableKeepsLayoutAndStaticPlaceholdersStayInMenu(){
  var enabled=true;var checked=false;var actions=0
  val operation=EpocCommand("Bewaren",id="save",enabledNow={enabled},checkedNow={checked}){actions++}
  val placeholder=EpocCommand("Spelling",enabled=false,id="spelling"){}
  val toolbar=NativeToolbar.row(activity,listOf(operation,placeholder));val shell=open(content=LinearLayout(activity).apply{orientation=1;addView(toolbar);addView(EditText(activity))})
  val button=toolbar.getChildAt(0) as Button;assertTrue(shell.hasTop());assertEquals(36,(shell.getChildAt(0).layoutParams.height/activity.resources.displayMetrics.density).toInt())
  assertTrue(button.performClick());assertEquals(1,actions);enabled=false;NativeToolbar.refresh(toolbar);assertEquals(View.VISIBLE,button.visibility);assertFalse(button.isEnabled);button.performClick();assertEquals(1,actions);assertEquals(View.GONE,toolbar.getChildAt(1).visibility)
  enabled=true;checked=true;NativeToolbar.refresh(toolbar);assertTrue(button.isSelected);assertTrue(button.isEnabled);assertTrue(commands().any{it.id=="spelling"&&!it.available()})
 }
 @Test fun registryMergesExplicitToolbarSelectorAndRailAndRecursiveShortcutsUseLiveState(){
  var enabled=true;var fired=0
  val nested=EpocCommand("Custom action",shortcutKey=KeyEvent.KEYCODE_K,id="nested",menuPath=listOf("Format","Deep"),enabledNow={enabled}){fired++}
  val toolbar=NativeToolbar.row(activity,listOf(nested));val selectorCommand=EpocCommand("Select folder",group="Beeld",id="folder"){fired+=10}
  val selector=NativeToolbar.selector(activity,selectorCommand){"Opaque folder"}
  open(items=listOf(nested),rail=listOf(EpocCommand("Details",id="details"){fired+=100}),content=LinearLayout(activity).apply{orientation=1;addView(toolbar);addView(selector)})
  assertEquals(1,commands().count{it.id=="nested"});assertTrue(commands().any{it.id=="folder"});assertTrue(commands().any{it.id=="details"})
  key(KeyEvent.KEYCODE_K,KeyEvent.META_CTRL_ON);assertEquals(1,fired);enabled=false;key(KeyEvent.KEYCODE_K,KeyEvent.META_CTRL_ON);assertEquals(1,fired);selector.performClick();assertEquals(11,fired)
 }
 @Test fun sectionsRenderInlineHeadersAndSelectionMemoryAndDisabledInvocationShareOnePanel(){
  var fired=0;var enabled=true
  open(items=listOf(EpocCommand("Nested action",id="deep",menuPath=listOf("Outer","Inner"),enabledNow={enabled}){fired++},EpocCommand("Placeholder",enabled=false,id="placeholder",menuPath=listOf("Outer","Inner")){}))
  activity.commandMenu();assertNotNull(row("deep"))
  assertTrue(all(activity.window.decorView).none{it.tag?.toString()?.startsWith("submenu:")==true});assertEquals("deep",activity.captureUiContext().getString("commandId"));assertEquals(listOf("Bestand","Outer","Inner"),(0 until 3).map{activity.captureUiContext().getJSONArray("menuPath").getString(it)})
  enabled=false;row("deep").performClick();assertEquals(0,fired);enabled=true;row("deep").performClick();assertEquals(1,fired);assertEquals("",activity.captureUiContext().getString("overlay"))
  activity.commandMenu();assertEquals("deep",activity.captureUiContext().getString("commandId"));key(KeyEvent.KEYCODE_ESCAPE);assertEquals("",activity.captureUiContext().getString("overlay"))
 }
 @Test fun deepLeafRightSwitchesHeadersAndRestoresExactPosition(){
  open(items=listOf(EpocCommand("Root",id="root"){},EpocCommand("Middle",id="middle",menuPath=listOf("Outer")){},EpocCommand("Deep",id="deep",menuPath=listOf("Outer","Inner")){}))
  activity.commandMenu();assertEquals("root",activity.captureUiContext().getString("commandId"))
  row("submenu:Bestand/Outer").performClick();row("submenu:Bestand/Outer/Inner").performClick()
  assertEquals("deep",activity.captureUiContext().getString("commandId"))
  activity.commandMenu();activity.commandMenu();assertEquals("deep",activity.captureUiContext().getString("commandId"))
  key(KeyEvent.KEYCODE_DPAD_RIGHT);assertEquals("Beeld",activity.captureUiContext().getString("menuGroup"))
  key(KeyEvent.KEYCODE_DPAD_LEFT);assertEquals("deep",activity.captureUiContext().getString("commandId"))
  key(KeyEvent.KEYCODE_ESCAPE);assertEquals("",activity.captureUiContext().getString("commandId"))
  key(KeyEvent.KEYCODE_DPAD_RIGHT);assertEquals("deep",activity.captureUiContext().getString("commandId"))
 }
 @Test fun dropdownFollowsHeaderAndStaysWithinViewport(){
  open(items=listOf(EpocCommand("Save",id="save"){},EpocCommand("Bold",group="Tekst",id="bold"){},EpocCommand("Border",group="Alinea",id="border"){}))
  activity.commandMenu()
  fun layout(){
   val stage=EpocActivity::class.java.getDeclaredField("stage").apply{isAccessible=true}.get(activity) as View
   val metrics=activity.resources.displayMetrics
   repeat(3){stage.forceLayout();stage.measure(View.MeasureSpec.makeMeasureSpec(metrics.widthPixels,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(metrics.heightPixels,View.MeasureSpec.EXACTLY));stage.layout(0,0,metrics.widthPixels,metrics.heightPixels);idle()}
  }
  fun panel():View{var v=row(activity.captureUiContext().getString("commandId"));while(v.parent is View&&v.parent!==EpocActivity::class.java.getDeclaredField("overlay").apply{isAccessible=true}.get(activity))v=v.parent as View;return v}
  layout();val firstX=panel().left
  class Outline:android.graphics.Canvas(){
   val edges=mutableListOf<android.graphics.RectF>()
   override fun drawLine(x1:Float,y1:Float,x2:Float,y2:Float,paint:android.graphics.Paint){edges+=android.graphics.RectF(x1,y1,x2,y2)}
  }
  fun outline(view:View)=Outline().also{view.background.setBounds(0,0,view.width,view.height);view.background.draw(it)}
  val header=all(activity.window.decorView).first{it.tag=="menu-tab:Bestand"}
  val rootPanel=panel()
  assertEquals("header fills bar height",(header.parent as View).height,header.height)
  val lastHeader=all(activity.window.decorView).first{it.tag=="menu-tab:Extra"}
  assertTrue("inactive last header closes the right edge",outline(lastHeader).edges.any{it.left==it.right&&it.left>lastHeader.width/2&&it.top==0f&&it.bottom==lastHeader.height.toFloat()})
  val shadow=android.graphics.Outline();rootPanel.background.getOutline(shadow)
  assertTrue("dropdown has a subtle shadow outline",shadow.alpha>0f&&shadow.alpha<.5f)
  val midpoint=header.width/2f
  assertFalse("active header has no lower seam",outline(header).edges.any{it.top==it.bottom&&it.top>header.height/2&&it.left<midpoint&&it.right>midpoint})
  assertFalse("dropdown stays open beneath its header",outline(rootPanel).edges.any{it.top==it.bottom&&it.top<rootPanel.height/2&&it.left<midpoint&&it.right>midpoint})
  all(activity.window.decorView).filterIsInstance<TextView>().first{it.text.toString()=="Paragraph"}.performClick();layout()
  val p=panel();assertTrue("first=$firstX later=${p.left} width=${p.width}",p.left>firstX);assertTrue(p.right<=(p.parent as View).width)
 }
 @Test fun arrowsNeverTrapOnSectionHeaderTopItem(){
  // Regression: a sectioned first row used to make Right drill down and Left go back, trapping the arrows.
  open(items=listOf(EpocCommand("Toolbar",group="Beeld",id="view.toolbar",menuPath=listOf("Werkbalken")){},EpocCommand("Plain",group="Beeld",id="view.plain"){},EpocCommand("Open",id="file.open"){}))
  activity.commandMenu();assertEquals("Bestand",activity.captureUiContext().getString("menuGroup"))
  // Bewerken has no rows here, so it is hidden: one Right reaches Beeld.
  key(KeyEvent.KEYCODE_DPAD_RIGHT);assertEquals("Beeld",activity.captureUiContext().getString("menuGroup"))
  assertEquals("view.plain",activity.captureUiContext().getString("commandId"))
  row("submenu:Beeld/Werkbalken").performClick();assertEquals("view.toolbar",activity.captureUiContext().getString("commandId"))
  key(KeyEvent.KEYCODE_DPAD_RIGHT);assertEquals("Extra",activity.captureUiContext().getString("menuGroup"));key(KeyEvent.KEYCODE_DPAD_LEFT)
  assertEquals("view.toolbar",activity.captureUiContext().getString("commandId"));key(KeyEvent.KEYCODE_DPAD_LEFT);key(KeyEvent.KEYCODE_DPAD_LEFT);assertEquals("Bestand",activity.captureUiContext().getString("menuGroup"))
 }
 @Test fun longSectionScrollsFocusedRowIntoViewAndLocaleStyleDoNotReplaceRows(){
  open(items=(0..55).map{i->EpocCommand("Item $i",id="item-$i",menuPath=listOf("Long")){} })
  activity.commandMenu()
  val decor=activity.window.decorView;val metrics=activity.resources.displayMetrics
  decor.measure(View.MeasureSpec.makeMeasureSpec(metrics.widthPixels,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(metrics.heightPixels,View.MeasureSpec.EXACTLY));decor.layout(0,0,metrics.widthPixels,metrics.heightPixels);idle()
  val more=all(decor).filterIsInstance<TextView>().first{it.text.toString()=="▾"};assertEquals(View.VISIBLE,more.visibility)
  repeat(55){key(KeyEvent.KEYCODE_DPAD_DOWN)};idle();val last=row("item-55");val scroll=all(decor).filterIsInstance<ScrollView>().first{all(it).contains(last)}
  assertTrue("selected row should scroll",scroll.scrollY>0);assertEquals("item-55",activity.captureUiContext().getString("commandId"));val before=scroll.scrollY
  UiStyle.set(activity,"dark");Ui.setLanguage(activity,"nl");assertSame(last,row("item-55"));assertEquals(before,scroll.scrollY)
 }
 @Test fun contextMetadataSeparatesClosedDockAndCurrentMenuSelection(){
  var fired=0;open(items=listOf(EpocCommand("One",id="one"){fired++},EpocCommand("Two",id="two"){fired++}))
  assertEquals(0,activity.captureUiContext().getJSONArray("menuPath").length());assertEquals("",activity.captureUiContext().getString("commandId"))
  activity.commandMenu();assertEquals("one",activity.captureUiContext().getString("commandId"));key(KeyEvent.KEYCODE_DPAD_DOWN);assertEquals("two",activity.captureUiContext().getString("commandId"));row("two").performClick();assertEquals(1,fired);assertEquals("two",activity.captureUiContext().getString("lastCommandId"));assertEquals("",activity.captureUiContext().getString("commandId"));assertEquals(0,activity.captureUiContext().getJSONArray("menuPath").length())
  activity.javaClass.getDeclaredMethod("dock").apply{isAccessible=true}.invoke(activity);assertEquals("dock",activity.captureUiContext().getString("overlay"));assertEquals(0,activity.captureUiContext().getJSONArray("menuPath").length());assertEquals("",activity.captureUiContext().getString("commandId"));assertEquals("light",activity.captureUiContext().getString("nativeStyle"))
 }
 @Test fun dockCommandsAreSystemOnlyButAltRemainsGlobal(){
  open(name="Chat");assertFalse(commands().any{it.id.startsWith("dock.")});key(KeyEvent.KEYCODE_ALT_LEFT);activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP,KeyEvent.KEYCODE_ALT_LEFT));assertEquals("dock",activity.captureUiContext().getString("overlay"))
  open(name="System");assertTrue(commands().any{it.id=="dock.open"});assertTrue(commands().any{it.id=="dock.manage"})
 }
 @Test fun statusReadsOnlyAppProviderAndChromeTogglesPreserveContent(){
  var reads=0;val field=EditText(activity).apply{setText("unsent");setSelection(3)};val bar=NativeToolbar.row(activity,listOf(EpocCommand("Details"){}));val content=LinearLayout(activity).apply{orientation=1;addView(bar);addView(field)}
  val shell=open(content=content,status=EpocStatusProvider{reads++;"Local cached state"});assertEquals(0,reads);val status=commands().single{it.id=="app.status"};status.action();assertTrue(reads>0);assertTrue(all(PopupRegistry.active().last().window!!.decorView).filterIsInstance<TextView>().any{it.text.toString()=="Local cached state"});PopupRegistry.active().last().dismiss()
  shell.toggleTop();shell.toggleRight();assertFalse(shell.topVisible());assertFalse(shell.rightVisible());assertEquals("unsent",field.text.toString());assertEquals(3,field.selectionStart);shell.toggleRight();assertTrue(shell.rightVisible());assertSame(content,all(shell).first{it===content})
 }
 @Test fun globalSettingsIncludesLocalizedAppearanceAndThemeDoesNotResetOpenDialog(){
  GlobalSettings.show(activity);val settings=PopupRegistry.active().last() as AlertDialog;assertEquals("Appearance",settings.listView.adapter.getItem(1));settings.dismiss()
  val edit=EditText(activity).apply{setText("typed title");setSelection(1,7)};val dialog=EpocDialogBuilder(activity).titleUi("Nieuw").setView(edit).positiveUi("Bewaren",null).negativeUi("Annuleren",null).showUi();UiStyle.set(activity,"dark");assertTrue(dialog.isShowing);assertEquals("typed title",edit.text.toString());assertEquals(1,edit.selectionStart);assertEquals(7,edit.selectionEnd)
 }
 @Test fun safeAreaPaddingIsIdempotentAndApi27KeepsDecorManagedInsets(){
  val field=EditText(activity).apply{setText("safe draft");setSelection(2,6)};open(content=field)
  val stage=EpocActivity::class.java.getDeclaredField("stage").apply{isAccessible=true}.get(activity) as View
  assertEquals(0,stage.paddingTop);assertEquals(0,stage.paddingBottom)
  NativeSafeArea.apply(stage,7,24,9,28);NativeSafeArea.apply(stage,7,24,9,28)
  assertEquals(7,stage.paddingLeft);assertEquals(24,stage.paddingTop);assertEquals(9,stage.paddingRight);assertEquals(28,stage.paddingBottom)
  assertEquals("safe draft",field.text.toString());assertEquals(2,field.selectionStart);assertEquals(6,field.selectionEnd)
  NativeSafeArea.apply(stage,0,24,0,240);assertEquals(240,stage.paddingBottom)
 }
 @Test fun railStacksIconAboveCentredTwoLineLabelsAndFieldnotesTitleSwitchesTypefaceLive(){
  val shell=open(name="Word",rail=listOf(EpocCommand("Bewaren"){},EpocCommand("Zoeken…"){},EpocCommand("Nieuw bestand"){}))
  val rail=all(shell).filterIsInstance<CommandRail>().single();rail.measure(View.MeasureSpec.makeMeasureSpec(120,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(540,View.MeasureSpec.EXACTLY));rail.layout(0,0,120,540)
  val buttons=all(rail).filterIsInstance<Button>();assertEquals(3,buttons.size)
  val d=activity.resources.displayMetrics.density
  buttons.forEach{assertTrue(it.measuredHeight<=(64*d+.5f).toInt());assertTrue(it.measuredHeight>=(52*d+.5f).toInt());assertEquals(2,it.maxLines);assertNotNull(it.compoundDrawables[1]);assertNull(it.compoundDrawables[0]);assertEquals(Gravity.CENTER,it.gravity and Gravity.CENTER);assertEquals(android.text.Layout.BREAK_STRATEGY_BALANCED,it.breakStrategy)}
  // 120dp wide rail: every label fits in two lines without ellipsis.
  val wide=(120*d).toInt();rail.measure(View.MeasureSpec.makeMeasureSpec(wide,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec((540*d).toInt(),View.MeasureSpec.EXACTLY));rail.layout(0,0,wide,(540*d).toInt())
  buttons.forEach{val layout=it.layout;assertNotNull(layout);assertTrue(it.text.toString(),layout.lineCount<=2);for(i in 0 until layout.lineCount)assertEquals(it.text.toString(),0,layout.getEllipsisCount(i))}
  assertTrue(buttons[1].tooltipText.toString().startsWith("Find"))
  assertTrue(buttons.any{it.text.toString()=="New file"})
  val title=all(shell).filterIsInstance<TextView>().first{it.text.toString()=="Word"};UiStyle.set(activity,"dark");assertEquals(android.graphics.Typeface.BOLD,title.typeface.style);UiStyle.set(activity,"light");assertEquals(android.graphics.Typeface.BOLD,title.typeface.style)
  rail.measure(View.MeasureSpec.makeMeasureSpec(120,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(220,View.MeasureSpec.EXACTLY));assertTrue(buttons.all{it.measuredHeight>=(52*d+.5f).toInt()});assertTrue(rail.findViewWithTag<View>("rail-actions").measuredHeight<=220);assertEquals(View.GONE,rail.findViewWithTag<View>(RAIL_CLOCK).visibility)
 }
 @Test fun enlargedShortRailKeepsFullButtonHeightAndScrollsLastActionIntoReach(){
  val configuration=android.content.res.Configuration(activity.resources.configuration).apply{fontScale=1.3f}
  activity.resources.updateConfiguration(configuration,activity.resources.displayMetrics)
  var fired=0
  val labels=listOf("Gesprekken","Nieuw gesprek","Zoeken","Plakken")
  val shell=open(name="Chat",rail=labels.mapIndexed{i,label->EpocCommand(label,id="fixture.rail.$i"){fired=i+1}})
  val rail=all(shell).filterIsInstance<CommandRail>().single();val d=activity.resources.displayMetrics.density
  val w=(80*d).toInt();val h=(252*d).toInt()
  rail.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));rail.layout(0,0,w,h)
  val buttons=all(rail).filterIsInstance<Button>();assertEquals(4,buttons.size)
  assertEquals(View.GONE,rail.findViewWithTag<View>(RAIL_CLOCK).visibility)
  buttons.forEach{assertTrue(it.measuredHeight>=(64*d).toInt());assertTrue(it.measuredHeight>=it.compoundDrawables[1].bounds.height()+it.compoundDrawablePadding+it.paddingTop+it.paddingBottom+(it.layout?.height?:0));assertTrue(it.contentDescription.isNotEmpty())}
  val scroll=rail.findViewWithTag<ScrollView>("rail-actions");assertTrue(scroll.getChildAt(0).height>scroll.height)
  scroll.fullScroll(View.FOCUS_DOWN);idle();buttons.last().performClick();assertEquals(4,fired)
 }
 /** Every rail button has a bottom hairline; the clock has no horizontal separator.
  *  Checked with 1, 3 and 4 buttons in all three styles. */
 @Test fun everyRailButtonIsClosedByAHairlineIncludingTheLast(){
  class Rects:android.graphics.Canvas(){val rects=mutableListOf<Pair<android.graphics.RectF,Int>>();override fun drawRect(l:Float,t:Float,r:Float,b:Float,p:android.graphics.Paint){rects+=android.graphics.RectF(l,t,r,b) to p.color}}
  val d=activity.resources.displayMetrics.density
  for(style in listOf("light","dark"))for(n in listOf(1,3,4)){
   UiStyle.set(activity,style)
   val shell=open(name="Rail$n",rail=(1..n).map{EpocCommand("Ga naar $it"){}})
   val rail=all(shell).filterIsInstance<CommandRail>().single()
   val h=(540*d).toInt();val w=(120*d).toInt();rail.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));rail.layout(0,0,w,h)
   val border=UiStyle.current().border
   val buttons=all(rail).filterIsInstance<Button>();assertEquals(n,buttons.size)
   buttons.forEach{b->val c=Rects();b.background.setBounds(0,0,b.width,b.height);b.background.draw(c)
    assertTrue("$style/$n: bottom hairline on ${b.text}",c.rects.any{(r,color)->color==border&&r.bottom==b.height.toFloat()&&r.top>=b.height-d-.5f&&r.width()>=b.width-1f})
    assertFalse("$style/$n: no top line on ${b.text}",c.rects.any{(r,color)->color==border&&r.top==0f&&r.height()<=d+.5f&&r.width()>=b.width-1f})}
   val clock=rail.getChildAt(rail.childCount-1);val c=Rects();clock.background.setBounds(0,0,clock.width,clock.height);clock.background.draw(c)
   assertFalse("$style/$n: no separator above the clock",c.rects.any{(r,color)->color==border&&r.top==0f&&r.height()<=d+.5f&&r.width()>=clock.width-1f})
   // The spacer stays blank.
   assertNull(rail.findViewWithTag<View>(RAIL_SPACER).background)
  }
  UiStyle.set(activity,"light")
 }
 @Test fun chromeNeverTakesKeyboardFocusButStillRespondsToTouch(){
  var tapped=0
  val editor=EditText(activity).apply{setText("editor")}
  val toolbarButton=Button(activity).apply{text="Toolbar";setOnClickListener{tapped++}}
  val toolbar=LinearLayout(activity).apply{tag=TOP_TOOLBAR;addView(toolbarButton)}
  val content=LinearLayout(activity).apply{orientation=LinearLayout.VERTICAL;addView(toolbar);addView(editor)}
  val shell=open(name="Focus",content=content,rail=listOf(EpocCommand("Rail"){tapped+=10}))
  val rail=all(shell).filterIsInstance<CommandRail>().single();val button=all(rail).filterIsInstance<Button>().single()
  val title=all(shell).filterIsInstance<TextView>().first{it.text.toString()=="Focus"}
  editor.requestFocus();assertTrue(editor.hasFocus())
  assertFalse(toolbarButton.requestFocus());assertFalse(button.requestFocus());assertFalse(title.requestFocus());assertTrue(editor.hasFocus())
  toolbarButton.performClick();button.performClick();assertEquals(11,tapped)
  shell.toggleTop();idle();editor.requestFocus();assertFalse(title.requestFocus());assertFalse(button.requestFocus());assertTrue(editor.hasFocus())
  shell.toggleTop();idle();editor.requestFocus();assertFalse(toolbarButton.requestFocus());assertTrue(editor.hasFocus())
 }
 @Test fun railActionGlyphsAreDistinctFromDocumentFallback(){
  fun pixels(label:String):Int{val bitmap=android.graphics.Bitmap.createBitmap(40,40,android.graphics.Bitmap.Config.ARGB_8888);EpocRailIcon(label).apply{setBounds(0,0,40,40);draw(android.graphics.Canvas(bitmap))};val pixels=IntArray(1600);bitmap.getPixels(pixels,0,40,0,0,40,40);return pixels.contentHashCode()}
  val document=pixels("unmapped document")
  for(label in listOf("Bewaren","Zoeken…","Mappen","Beantwoorden","Postvak uit","Formule","Som"))assertNotEquals(label,document,pixels(label))
  assertNotEquals(pixels("Bewaren"),pixels("Zoeken…"))
 }

 @Test fun activityCollectsOnlyActiveContentCommandsButRetainsLiftedToolbarAndOfficeTraversal(){
  var flushed=0;var ghostActions=0
  val ghost=object:LinearLayout(activity),EpocCommandProvider,SyncFlushProvider{
   override fun menuCommands()=listOf(EpocCommand("Old run receipts",id="agent.receipts",shortcutKey=KeyEvent.KEYCODE_R){ghostActions++})
   override fun flushForSync(){flushed++}
  }.apply{addView(NativeToolbar.button(activity,EpocCommand("Old prompt",id="agent.prompt"){ghostActions++}))}
  val toolbar=NativeToolbar.row(activity,listOf(EpocCommand("Global selector",id="global.selector"){},EpocCommand("Logical placeholder",enabled=false,id="global.placeholder"){}))
  val parent=object:LinearLayout(activity),EpocCommandProvider{override fun menuCommands()=listOf(EpocCommand("Current context",id="current"){})}.apply{orientation=1;addView(toolbar);addView(ghost)}
  val shell=open(content=parent)
  assertTrue(commands().any{it.id=="agent.receipts"});assertTrue(commands().any{it.id=="agent.prompt"})
  ghost.visibility=View.GONE;shell.update();assertFalse(commands().any{it.id.startsWith("agent.")});for(style in listOf("light","dark")){UiStyle.set(activity,style);assertFalse(commands().any{it.id.startsWith("agent.")})};key(KeyEvent.KEYCODE_R,KeyEvent.META_CTRL_ON);assertEquals(0,ghostActions)
  activity.flushDocuments();assertEquals("hidden Office participants must still flush",1,flushed)
  shell.toggleTop();assertEquals(View.GONE,toolbar.visibility);assertTrue(commands().any{it.id=="global.selector"});assertTrue(commands().any{it.id=="global.placeholder"})
  ghost.visibility=View.VISIBLE;shell.update();assertTrue(commands().any{it.id=="agent.receipts"});assertTrue(commands().any{it.id=="agent.prompt"});key(KeyEvent.KEYCODE_R,KeyEvent.META_CTRL_ON);assertEquals(1,ghostActions)
  ghost.visibility=View.INVISIBLE;assertFalse(commands().any{it.id.startsWith("agent.")})
 }
 @Test fun actualShellRailResolvesCurrentLabelsGatesCheckedStateAndActionsById(){
  var agent=false;var protocol=true;var writable=true;var auth=false;var human=0;var native=0;var stale=0
  val baseChoose=EpocCommand("Gesprekken",id="chat.choose"){stale++}
  val baseNew=EpocCommand("Nieuw",id="chat.new"){stale++}
  val parent=object:LinearLayout(activity),EpocCommandProvider{
   override fun menuCommands()=listOf(
    EpocCommand(if(agent)"Sessions"else "Gesprekken",id="chat.choose",checkedNow={agent}){if(agent)native++ else human++},
    EpocCommand(if(agent)"New session"else "Nieuw",id="chat.new",enabledNow={!agent||(protocol&&writable&&!auth)}){if(agent)native++ else human++}
   )
  }
  val shell=open(content=parent,rail=listOf(baseChoose,baseNew));val rail=all(shell).filterIsInstance<CommandRail>().single();val buttons=all(rail).filterIsInstance<Button>();val choose=buttons[0];val create=buttons[1]
  assertEquals("Conversations",choose.text.toString());create.performClick();assertEquals(1,human);assertEquals(0,stale)
  agent=true;rail.measure(View.MeasureSpec.makeMeasureSpec(120,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(540,View.MeasureSpec.EXACTLY));rail.layout(0,0,120,540);rail.draw(android.graphics.Canvas(android.graphics.Bitmap.createBitmap(120,540,android.graphics.Bitmap.Config.ARGB_8888)));assertEquals("Sessions",choose.text.toString());assertTrue(choose.isSelected);assertEquals(railLabel("New session"),create.text.toString());assertEquals("New session",create.contentDescription.toString());create.performClick();assertEquals(1,native)
  for(block in listOf("auth","read-only","unsupported")){
   auth=block=="auth";writable=block!="read-only";protocol=block!="unsupported";NativeToolbar.refresh(rail)
   assertEquals(commands().first{it.id=="chat.new"}.available(),create.isEnabled);assertFalse(create.isEnabled);assertEquals(View.VISIBLE,create.visibility);create.performClick();assertEquals(1,native)
   for(style in listOf("light","dark")){UiStyle.set(activity,style);assertFalse(create.isEnabled);assertEquals("Sessions",choose.text.toString())}
  }
  // Use-time resolution must reject a stale enabled View and route to the latest action.
  auth=false;writable=true;protocol=true;NativeToolbar.refresh(rail);assertTrue(create.isEnabled);auth=true;create.performClick();assertEquals(1,native);assertFalse(create.isEnabled)
  agent=false;NativeToolbar.refresh(rail);assertEquals("Conversations",choose.text.toString());assertTrue(create.isEnabled);create.performClick();assertEquals(2,human);assertEquals(0,stale)
 }
 @Test fun commonMenuHierarchyAndCanonicalGroupOrderKeepExtraLast(){
  open(items=listOf(EpocCommand("Formatting",group="Opmaak"){},EpocCommand("Insert",group="Invoegen"){},EpocCommand("Data",group="Gegevens"){},EpocCommand("Message",group="Bericht"){}))
  val current=commands();assertTrue(current.first{it.id=="chrome.right"}.menuPath.isEmpty());assertTrue(current.first{it.id=="chrome.top"}.menuPath.isEmpty())
  for(id in listOf("zoom.in","zoom.out","zoom.reset"))assertTrue(current.first{it.id==id}.menuPath.isEmpty())
  activity.commandMenu();val groups=EpocActivity::class.java.getDeclaredField("groups").apply{isAccessible=true}.get(activity)
  // Empty groups (no Bestand/Bewerken commands here) are hidden, so the menu opens on Beeld.
  assertEquals(listOf("Beeld","Invoegen","Opmaak","Gegevens","Bericht","Extra"),groups)
  assertNotNull(row("chrome.right"));assertNotNull(row("zoom.in"));row("chrome.right").requestFocus();idle();val choice=activity.captureUiContext().getString("commandId");key(KeyEvent.KEYCODE_M,KeyEvent.META_CTRL_ON);key(KeyEvent.KEYCODE_M,KeyEvent.META_CTRL_ON)
  assertEquals(1,activity.captureUiContext().getJSONArray("menuPath").length());assertEquals("chrome.right",choice);assertEquals(choice,activity.captureUiContext().getString("commandId"))
 }
 @Test fun systemRailKeepsExplicitCreationLabelsInBothLocales(){
  val shell=open(name="System",rail=listOf(EpocCommand("Nieuw bestand"){},EpocCommand("Nieuwe map"){}));val rail=all(shell).filterIsInstance<CommandRail>().single();val buttons=all(rail).filterIsInstance<Button>()
  assertEquals(listOf("New file","New folder"),buttons.map{it.text.toString()});Ui.setLanguage(activity,"nl");assertEquals(listOf("Nieuw bestand","Nieuwe map"),buttons.map{it.text.toString()});assertEquals(listOf("Nieuw bestand","Nieuwe map"),buttons.map{it.contentDescription.toString()})
 }

 @Test fun shellRespectsToolbarMinimumHeightAndKeepsDefaultCompact(){
  val density=activity.resources.displayMetrics.density
  val normal=NativeToolbar.row(activity,emptyList())
  val first=open(content=LinearLayout(activity).apply{addView(normal)})
  assertEquals((36*density+.5f).toInt(),first.getChildAt(0).layoutParams.height)
  val taller=NativeToolbar.row(activity,emptyList()).apply{minimumHeight=(48*density+.5f).toInt()}
  val second=open(content=LinearLayout(activity).apply{addView(taller)})
  assertEquals(taller.minimumHeight,second.getChildAt(0).layoutParams.height)
 }

 @Test fun temporaryContentFocusRestoresChromeWithoutChangingPreferences(){
  val field=EditText(activity).apply{setText("retained")};val content=LinearLayout(activity).apply{addView(NativeToolbar.row(activity,emptyList()));addView(field)};val shell=open(content=content)
  assertTrue(shell.topVisible());assertTrue(shell.rightVisible());shell.focusContent(true);assertEquals(View.GONE,shell.getChildAt(0).visibility)
  assertTrue(shell.topVisible());assertTrue(shell.rightVisible());assertEquals("retained",field.text.toString())
  shell.focusContent(false);assertEquals(View.VISIBLE,shell.getChildAt(0).visibility);assertEquals("retained",field.text.toString())
 }
 @Test fun hiddenChromeDoesNotPaintItsOldSeparatorThroughTheConversation(){
  class Rects:android.graphics.Canvas(){val rects=mutableListOf<Pair<android.graphics.RectF,Int>>();override fun drawRect(l:Float,t:Float,r:Float,b:Float,p:android.graphics.Paint){rects+=android.graphics.RectF(l,t,r,b) to p.color}}
  val shell=open(content=LinearLayout(activity).apply{addView(NativeToolbar.row(activity,emptyList()))})
  fun layout(){shell.measure(View.MeasureSpec.makeMeasureSpec(960,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(480,View.MeasureSpec.EXACTLY));shell.layout(0,0,960,480)}
  fun hairline():Boolean{val canvas=Rects();EpocShell::class.java.getDeclaredMethod("dispatchDraw",android.graphics.Canvas::class.java).apply{isAccessible=true}.invoke(shell,canvas);return canvas.rects.any{(rect,color)->color==UiStyle.current().border&&rect.width()==shell.width.toFloat()&&rect.height()<=activity.resources.displayMetrics.density+1}}
  layout();assertTrue(hairline());shell.focusContent(true);layout();assertFalse(hairline());assertTrue(shell.topVisible());assertTrue(shell.rightVisible())
  shell.focusContent(false);layout();assertTrue(hairline())
 }

}
