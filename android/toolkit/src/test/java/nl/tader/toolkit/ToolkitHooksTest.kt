package nl.tader.toolkit

import android.os.Looper
import android.view.*
import android.widget.*
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[27],qualifiers="w600dp-h320dp-land-xhdpi")
class ToolkitHooksTest {
 private lateinit var activity:EpocActivity
 private fun all(view:View):List<View> = listOf(view)+(if(view is ViewGroup)(0 until view.childCount).flatMap{all(view.getChildAt(it))}else emptyList())
 private fun idle(){Shadows.shadowOf(Looper.getMainLooper()).idle()}
 private fun apps():MutableList<EpocApp> = EpocActivity::class.java.getDeclaredField("apps").apply{isAccessible=true}.get(activity) as MutableList<EpocApp>
 @Before fun setup(){activity=Robolectric.buildActivity(EpocActivity::class.java).setup().visible().get();Ui.setLanguage(activity,"en");UiStyle.set(activity,"light")}
 @After fun cleanup(){PopupRegistry.active().reversed().forEach{it.dismiss()};activity.finish();idle()}

 @Test fun sshDockItemsRoundTripAndRejectMismatchedIds(){
  val item=DockItem.ssh("h1","Server");assertEquals(DockItem("ssh:h1","ssh","Server","h1","SSH"),item)
  assertEquals(item,DockItem.read(item.json()))
  assertNull(DockItem.read(JSONObject().put("id","ssh:other").put("kind","ssh").put("label","x").put("target","h1")))
  assertNull(DockItem.read(JSONObject().put("id","ssh:").put("kind","ssh").put("label","x").put("target","")))
  val store=DockStore(activity);store.add(item);assertTrue(store.items().any{it.id=="ssh:h1"})
 }
 @Test fun bookmarkPinsPersistAndRejectUnsafeOrForgedTargets(){
  val item=DockItem.bookmark("https://example.org/path?q=one","Example")!!
  assertEquals(item,DockItem.read(item.json()));assertEquals("Browser",item.app)
  assertNull(DockItem.bookmark("javascript:alert(1)","Bad"));assertNull(DockItem.bookmark("https://user:secret@example.org/","Bad"))
  assertNull(DockItem.read(item.json().put("target","https://other.example/")))
  val pins=PinStore(activity);pins.add(item);assertEquals(item,PinStore(activity).items().single())
  val dock=DockStore(activity);dock.add(item);assertTrue(DockStore(activity).items().contains(item))
  pins.remove(item.id);assertTrue(PinStore(activity).items().isEmpty());assertTrue(dock.items().contains(item))
 }
 @Test fun pinStoreAddsReplacesAndRemoves(){
  val pins=PinStore(activity);assertTrue(pins.items().isEmpty())
  pins.add(DockItem.ssh("h1","One"));pins.add(DockItem.suite("Word"));pins.add(DockItem.ssh("h1","Renamed"))
  assertEquals(listOf("ssh:h1","app:Word"),pins.items().map{it.id});assertEquals("Renamed",pins.items()[0].label)
  pins.remove("ssh:h1");assertEquals(listOf("app:Word"),PinStore(activity).items().map{it.id})
 }
 @Test fun openingTargetItemActivatesAppThenOpensTarget(){
  val opened=mutableListOf<String>()
  val app=object:EpocApp,EpocTargetApp{override val name="SSH";override fun create(host:EpocHost):View=host.shell(name,TextView(activity),emptyList());override fun openTarget(target:String){opened+="${activity.title}:$target"}}
  apps().add(app);activity.openItem(DockItem.ssh("h1","Server"));idle()
  assertEquals(listOf("SSH:h1"),opened);assertEquals("SSH",activity.title.toString())
 }
 @Test fun passthroughViewReceivesRawKeysButMenuAndAppBarStayGlobal(){
  val seen=mutableListOf<Int>()
  val terminal=object:View(activity),EpocKeyPassthrough{init{isFocusable=true;isFocusableInTouchMode=true};override fun onKeyDown(keyCode:Int,event:KeyEvent):Boolean{seen+=keyCode;return true}}
  activity.open(object:EpocApp{override val name="SSH";override fun create(host:EpocHost):View=host.shell(name,terminal,listOf(EpocCommand("Verbreken",shortcutKey=KeyEvent.KEYCODE_D,id="ssh.close"){seen+=-1}))});idle();assertTrue(terminal.requestFocus());assertSame(terminal,activity.window.decorView.findFocus())
  for(code in listOf(KeyEvent.KEYCODE_D,KeyEvent.KEYCODE_T,KeyEvent.KEYCODE_C))activity.dispatchKeyEvent(KeyEvent(0,0,KeyEvent.ACTION_DOWN,code,0,KeyEvent.META_CTRL_ON))
  activity.dispatchKeyEvent(KeyEvent(0,0,KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_ESCAPE,0));idle()
  assertEquals(listOf(KeyEvent.KEYCODE_D,KeyEvent.KEYCODE_T,KeyEvent.KEYCODE_C,KeyEvent.KEYCODE_ESCAPE),seen)
  activity.dispatchKeyEvent(KeyEvent(0,0,KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_M,0,KeyEvent.META_CTRL_ON));idle();assertEquals("menu",activity.captureUiContext().getString("overlay"))
  activity.dispatchKeyEvent(KeyEvent(0,0,KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_ESCAPE,0));idle();assertEquals("",activity.captureUiContext().getString("overlay"))
  activity.dispatchKeyEvent(KeyEvent(0,0,KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_ALT_LEFT,0));activity.dispatchKeyEvent(KeyEvent(0,0,KeyEvent.ACTION_UP,KeyEvent.KEYCODE_ALT_LEFT,0));idle();assertEquals("dock",activity.captureUiContext().getString("overlay"))
 }
 @Test fun toolbarSegmentsFieldsAndCheckedStateShareOneShape(){
  var bold=true
  val bar=LinearLayout(activity)
  val ids=listOf("word.format.paragraph","word.format.bold","word.format.italic","word.format.underline","word.format.align")
  val buttons=ids.map{id->NativeToolbar.selector(activity,EpocCommand(id,id=id,checkedNow={id.endsWith("bold")&&bold}){}){if(id.endsWith("paragraph"))"Normal ▾" else id.substringAfterLast('.')}.also{bar.addView(it,LinearLayout.LayoutParams(120,72))}}
  val shapes=buttons.map{it.background as ToolShape}
  assertNull(shapes[0].segment);assertTrue(shapes[0].field);assertEquals("Normal",buttons[0].text.toString())
  assertEquals(listOf("style","style","style","paragraph"),shapes.drop(1).map{it.segment});assertTrue(buttons[1].isSelected)
  bar.measure(View.MeasureSpec.makeMeasureSpec(600,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(72,View.MeasureSpec.EXACTLY));bar.layout(0,0,600,72)
  val bitmap=android.graphics.Bitmap.createBitmap(600,72,android.graphics.Bitmap.Config.ARGB_8888);bar.draw(android.graphics.Canvas(bitmap))
  for(style in listOf("light","dark")){UiStyle.set(activity,style);bar.draw(android.graphics.Canvas(bitmap))}
  bold=false;NativeToolbar.refresh(bar);assertFalse(buttons[1].isSelected)
 }
 @Test fun appBarUsesCompactFixedTiles(){
  DockStore(activity).add(DockItem.suite("Word"));DockStore(activity).add(DockItem.ssh("h1","Server"))
  activity.javaClass.getDeclaredMethod("dock").apply{isAccessible=true}.invoke(activity);idle()
  val d=activity.resources.displayMetrics.density;val tiles=all(activity.window.decorView).filter{it.tag?.toString()?.startsWith("app:")==true}
  assertTrue(tiles.isNotEmpty());tiles.forEach{assertEquals((96*d+.5f).toInt(),it.layoutParams.width)}
  val bar=tiles.first().parent.parent.parent.parent as View;assertEquals((72*d+.5f).toInt(),bar.layoutParams.height)
 }
 @Test fun segmentHookGroupsEmailAndCustomIds(){
  fun seg(id:String)=NativeToolbar.segment(EpocCommand(id,id=id){})
  assertEquals(listOf("compose","compose","compose","compose"),listOf("email.new","email.reply","email.replyAll","email.forward").map{seg(it)})
  assertEquals(listOf("triage","triage","triage","triage"),listOf("email.archive","email.trash","email.flag","email.read").map{seg(it)})
  assertNull(seg("email.move"));assertEquals("calc",seg("sheet.sum"));assertEquals("style",seg("word.format.bold"))
  NativeToolbar.segment("custom","x.one","x.two");assertEquals("custom",seg("x.two"))
 }
 private fun fixture(items:List<EpocCommand>){activity.open(object:EpocApp{override val name="Fixture";override fun create(host:EpocHost):View{host.commands(items);return host.shell(name,TextView(activity),emptyList())}});idle()}
 private fun groups()=EpocActivity::class.java.getDeclaredField("groups").apply{isAccessible=true}.get(activity) as List<*>
 @Test fun menuHidesGroupsWithOnlyPlaceholdersAndNeverOpensOnThem(){
  fixture(listOf(EpocCommand("Placeholder",enabled=false,id="file.placeholder"){},EpocCommand("Connect",group="Host",id="host.connect"){}))
  activity.commandMenu();idle()
  assertFalse("Bestand" in groups());assertFalse("Bewerken" in groups());assertTrue("Host" in groups());assertEquals(groups().first(),activity.captureUiContext().getString("menuGroup"))
  assertTrue(all(activity.window.decorView).none{(it as? TextView)?.text?.toString()=="No commands"||(it as? TextView)?.text?.toString()=="Geen commando’s"})
 }
 @Test fun oneTouchTapRunsMenuItem(){
  var fired=0;fixture(listOf(EpocCommand("Run",id="file.run"){fired++},EpocCommand("Other",id="file.other"){}))
  activity.commandMenu();idle();val row=all(activity.window.decorView).first{it.tag=="file.other"}
  row.dispatchTouchEvent(android.view.MotionEvent.obtain(0,0,android.view.MotionEvent.ACTION_DOWN,5f,5f,0));row.dispatchTouchEvent(android.view.MotionEvent.obtain(0,10,android.view.MotionEvent.ACTION_UP,5f,5f,0));idle()
  assertEquals("",activity.captureUiContext().getString("overlay"))
  activity.commandMenu();idle();val run=all(activity.window.decorView).first{it.tag=="file.run"}
  run.dispatchTouchEvent(android.view.MotionEvent.obtain(0,0,android.view.MotionEvent.ACTION_DOWN,5f,5f,0));run.dispatchTouchEvent(android.view.MotionEvent.obtain(0,10,android.view.MotionEvent.ACTION_UP,5f,5f,0));idle()
  assertEquals(1,fired)
 }
 @Test fun menuPanelHeightEndsAtLastRow(){
  fixture(listOf(EpocCommand("One",id="file.one"){},EpocCommand("Two",id="file.two"){}))
  activity.commandMenu();idle();val d=activity.resources.displayMetrics.density;fun dp(n:Int)=(n*d+.5f).toInt()
  val row=all(activity.window.decorView).first{it.tag=="file.one"};assertEquals(dp(42),row.layoutParams.height)
  var panel=row.parent as View;while(panel.parent !is FrameLayout||(panel.parent as View).parent==null||panel.layoutParams !is FrameLayout.LayoutParams||(panel.layoutParams as FrameLayout.LayoutParams).gravity!=(Gravity.TOP or Gravity.LEFT))panel=panel.parent as View
  assertEquals(dp(10)+2*dp(42),panel.layoutParams.height)
 }
 @Test fun hostAppNamesAndSshTileBadge(){
  apps().add(object:EpocApp{override val name="SSH";override fun create(host:EpocHost):View=host.shell(name,TextView(activity),emptyList())})
  assertTrue("SSH" in (activity as EpocHost).appNames())
  val tile=activity.dockIcon(DockItem.ssh("h1","Server")) as ViewGroup;assertTrue(all(tile).any{(it as? TextView)?.text?.toString()=="@"})
  assertFalse(activity.dockIcon(DockItem.suite("SSH")) is FrameLayout&&all(activity.dockIcon(DockItem.suite("SSH"))).any{(it as? TextView)?.text?.toString()=="@"})
 }
 @Test fun touchOpenedListDialogFocusesFirstRow(){
  val d=EpocDialogBuilder(activity).itemsUi(arrayOf("Taal","Uiterlijk")){_,_->}.createUi()
  activity.window.decorView.let{org.robolectric.Shadows.shadowOf(it.rootView)};d.showUi();idle()
  if(d.window!!.decorView.isInTouchMode){assertTrue(d.listView.hasFocus());assertEquals(0,d.listView.selectedItemPosition)}
  d.dismiss()
 }
 @Test fun staticPlaceholdersAreHiddenFromMenuButLiveDisabledRowsStay(){
  activity.open(object:EpocApp{override val name="Fixture";override fun create(host:EpocHost):View{host.commands(listOf(EpocCommand("Hidden",enabled=false,id="hidden"){},EpocCommand("Greyed",id="greyed",enabledNow={false}){},EpocCommand("Live",id="live"){}));return host.shell(name,TextView(activity),emptyList())}});idle()
  activity.commandMenu();idle();val tags=all(activity.window.decorView).mapNotNull{it.tag as? String}
  assertFalse("hidden" in tags);assertTrue("greyed" in tags);assertTrue("live" in tags)
 }
 @Test @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE) fun newRailIconsAreDistinctFromFallback(){
  fun pixels(label:String):IntArray{val b=android.graphics.Bitmap.createBitmap(40,40,android.graphics.Bitmap.Config.ARGB_8888);EpocRailIcon(label).apply{setBounds(0,0,40,40)}.draw(android.graphics.Canvas(b));return IntArray(1600).also{b.getPixels(it,0,40,0,0,40,40)}}
  val fallback=pixels("zz-unknown");val seen=mutableListOf(fallback)
  for(label in listOf("Plakken","Paste","Stop uitvoering","Stop run","Activiteit","Activity","Archiveren","Archive","Verbinden","Nieuwe host","Bewerken","Verbreken","Publieke sleutel kopiëren")){val px=pixels(label);assertFalse("fallback $label",px.contentEquals(fallback));if(label !in listOf("Paste","Stop run","Activity","Archive"))assertTrue("dup $label "+seen.indexOfFirst{it.contentEquals(px)},seen.none{it.contentEquals(px)});seen+=px}
 }
 @Test fun newCatalogLabelsTranslateToEnglish(){
  assertEquals("Connect",Ui.text("Verbinden"));assertEquals("Copy public key",Ui.text("Publieke sleutel kopiëren"));assertEquals("Archive",Ui.text("Archiveren"));assertEquals("List view",Ui.text("Lijstweergave"));assertEquals("Paste",Ui.text("Plakken"))
  assertEquals("3 selected",Ui.format("%1\$d geselecteerd",3));assertEquals("▴ 2 earlier (06:30)",Ui.format("▴ %1\$d eerder (%2\$s)",2,"06:30"))
  assertEquals("Verbinden",Ui.commandKey("Connect"));Ui.setLanguage(activity,"nl");assertEquals("Verbinden",Ui.text("Verbinden"));Ui.setLanguage(activity,"en")
 }
}
