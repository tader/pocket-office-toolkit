package nl.tader.toolkit
import android.app.*
import android.os.Bundle
import android.view.*
import android.widget.*
class EpocTheme(paper:Int?=null,ink:Int?=null){private val fixedPaper=paper;private val fixedInk=ink;val paper:Int get()=fixedPaper?:UiStyle.current().paper;val ink:Int get()=fixedInk?:UiStyle.current().ink}
data class EpocCommand(val label:String,val enabled:Boolean=true,val shortcutKey:Int=0,val group:String="Bestand",val shortcutLabel:String?=null,val shortcutShift:Boolean=false,val id:String="",val menuPath:List<String> = emptyList(),val enabledNow:(()->Boolean)?=null,val checkedNow:(()->Boolean)?=null,val action:()->Unit)
data class DocumentSession(val id:Long)
interface EpocApp { val name:String; fun create(host:EpocHost):View }
/** An EpocApp that can open a target id (e.g. an ssh host) after activation. */
interface EpocTargetApp { fun openTarget(target:String) }
interface EpocHost { val activity:Activity; fun open(app:EpocApp); fun activate(name:String); fun openItem(item:DockItem){(activity as? EpocActivity)?.launchDockItem(item)}; fun forgetDocument(id:Long); fun commandMenu(); fun commands(items:List<EpocCommand>); fun documentRenamed(id:Long,title:String){(activity as? EpocActivity)?.renamed(id,title)}; fun pinToDock(item:DockItem){(activity as? EpocActivity)?.pinToDock(item)}; fun manageDock(){(activity as? EpocActivity)?.manageDock()}; /** Names of the registered suite apps, in registration order. */ fun appNames():List<String> = (activity as? EpocActivity)?.registeredApps()?:emptyList() }
open class EpocActivity:Activity(),EpocHost {
 override val activity:Activity get()=this
 protected val apps=mutableListOf<EpocApp>()
 private var actions=listOf<EpocCommand>()
 private val alt=AltMenuState()
 private lateinit var stage:FrameLayout
 private lateinit var workspace:FrameLayout
 private var overlay:FrameLayout?=null
 private var overlayKind=""
 private var returnFocus:View?=null
 private var choices=listOf<View>()
 private var groups=listOf<String>()
 private var lastCommand=""
 private var groupIndex=0
 private var choiceIndex=0
 private val menuMemory=MenuMemory(now={android.os.SystemClock.elapsedRealtime()})
 private var rememberedCommand=""
 private var menuPath=listOf<String>()
 private var paintingMenu=false
 private fun commandId(c:EpocCommand)=c.identity()
 private fun rememberMenu(view:View?=choices.getOrNull(choiceIndex)){if(overlayKind=="menu")menuMemory.remember(title.toString(),groups.getOrNull(groupIndex)?:"Bestand",view?.tag as? String?:"",menuPath)}
 private val sessionDocuments=mutableMapOf<String,Long>()
 private val remotePending=mutableSetOf<Long>()
 private val sessions=mutableMapOf<String,Pair<View,List<EpocCommand>>>()
 override fun onCreate(state:Bundle?){
  super.onCreate(state);Ui.init(this);UiStyle.init(this)
  window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
  window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_VISIBLE
  UiStyle.watch(window.decorView,"window-theme"){window.statusBarColor=if(android.os.Build.VERSION.SDK_INT>=35)UiStyle.current().paper else UiStyle.current().ink}
  stage=FrameLayout(this);workspace=FrameLayout(this)
  stage.addView(workspace,FrameLayout.LayoutParams(-1,-1));setContentView(stage)
  if(android.os.Build.VERSION.SDK_INT>=35){
   // Target 35+ enforces edge-to-edge. Own the content safe area explicitly;
   // API27 keeps its normal decor insets and receives no duplicate padding.
   window.setDecorFitsSystemWindows(false)
   UiStyle.bindSurface(stage)
   window.insetsController?.setSystemBarsAppearance(WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS)
   stage.setOnApplyWindowInsetsListener{view,insets->
    val bars=insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
    val ime=insets.getInsets(WindowInsets.Type.ime())
    NativeSafeArea.apply(view,bars.left,bars.top,bars.right,maxOf(bars.bottom,ime.bottom));insets
   }
   stage.requestApplyInsets()
  }
 }
 override fun onConfigurationChanged(configuration:android.content.res.Configuration){super.onConfigurationChanged(configuration);Ui.refresh()}
 override fun commands(items:List<EpocCommand>){actions=items;if(overlayKind=="menu")paintMenu()}
 override fun open(app:EpocApp){
  closeOverlay();actions=emptyList();val content=app.create(this)
  sessions[app.name]=content to actions;showApp(app.name,content)
 }
 private fun showApp(name:String,content:View){
  val previous=title.toString();val old=workspace.getChildAt(0)
  if(name=="System"&&previous!="System"&&apps.any{it.name==previous})beforeSystem=previous
  if(old!=null&&previous in listOf("Word","Sheet"))viewsForSync(old).mapNotNull{(it.tag as? DocumentSession)?.id}.firstOrNull()?.let{sessionDocuments[previous]=it}
  if(old!=null&&old!==content){viewsForSync(old).filterIsInstance<SyncFlushProvider>().forEach{it.flushForSync()};val ids=viewsForSync(old).mapNotNull{(it.tag as? DocumentSession)?.id};if(ids.any{it in remotePending}){if(sessions[previous]?.first===old)sessions.remove(previous);OfficeUpdates.request?.invoke()}}
  workspace.removeAllViews();workspace.addView(content,FrameLayout.LayoutParams(-1,-1));title=name;EpocNotifications.activate(this,name);(content as?EpocShell)?.update()}
 private fun viewsForSync(v:View):List<View> = listOf(v)+(if(v is ViewGroup)(0 until v.childCount).flatMap{viewsForSync(v.getChildAt(it))}else emptyList())
 fun releaseInactiveEditors(){val current=title.toString();sessions.keys.filter{it!=current}.toList().forEach{sessions.remove(it)}}
 fun flushDocuments(){sessions.values.flatMap{viewsForSync(it.first)}.filterIsInstance<SyncFlushProvider>().forEach{it.flushForSync()}}
 fun protectedDocuments():org.json.JSONArray=org.json.JSONArray(sessions.values.flatMap{viewsForSync(it.first)}.mapNotNull{(it.tag as? DocumentSession)?.id}.distinct())
 fun syncFinished(result:org.json.JSONObject){
  val changed=result.optJSONArray("changedDocuments")?:org.json.JSONArray();for(i in 0 until changed.length())remotePending.remove(changed.getLong(i))
  val deferred=result.optJSONArray("deferredDocuments")?:org.json.JSONArray();for(i in 0 until deferred.length())remotePending.add(deferred.getLong(i))
  var released=false
  val current=title.toString()
  sessions.entries.toList().forEach{(name,session)->val all=viewsForSync(session.first);if(name!=current&&all.any{(it.tag as? DocumentSession)?.id in remotePending}){all.filterIsInstance<SyncFlushProvider>().forEach{it.flushForSync()};sessions.remove(name);released=true}}
  if(result.optBoolean("refresh"))workspace.getChildAt(0)?.let{viewsForSync(it).filterIsInstance<SyncRefreshProvider>().forEach{v->v.refreshFromSync()}}
  if(released)OfficeUpdates.request?.invoke()
 }
 fun liveChanged(resource:String,connection:String?=null){workspace.getChildAt(0)?.let{root->viewsForSync(root).filterIsInstance<LiveRefreshProvider>().forEach{it.refreshFromLive(resource,connection)}}}
 fun renamed(id:Long,name:String){sessions.values.flatMap{viewsForSync(it.first)}.filterIsInstance<DocumentMetadataConsumer>().forEach{it.documentRenamed(id,name)};val store=DockStore(this);val pins=store.items();if(pins.any{it.id=="doc:$id"})store.save(pins.map{if(it.id=="doc:$id")it.copy(label=name)else it})}
 override fun forgetDocument(id:Long){sessionDocuments.keys.filter{sessionDocuments[it]==id}.toList().forEach{sessionDocuments.remove(it)};
  fun belongs(v:View):Boolean = (v.tag as? DocumentSession)?.id==id || (v is ViewGroup&&(0 until v.childCount).any{belongs(v.getChildAt(it))})
  sessions.keys.filter{belongs(sessions.getValue(it).first)}.forEach{sessions.remove(it)}
 }
 override fun activate(name:String){apps.firstOrNull{it.name==name}?.let{resumeApp(it)}}
 fun registeredApps()=apps.map{it.name}
 private fun resumeApp(app:EpocApp){val cached=sessions[app.name];val last=sessionDocuments[app.name];if(cached==null){if(last!=null&&app.name in listOf("Word","Sheet"))openDockDocument(DockItem.document(last,app.name,app.name)){open(app)}else open(app)}else{closeOverlay();actions=cached.second;showApp(app.name,cached.first)}}
 private fun dp(n:Int)=(n*resources.displayMetrics.density+.5f).toInt()
 private fun border()=android.graphics.drawable.GradientDrawable().apply{setColor(EpocTheme().paper);setStroke(dp(1),EpocTheme().ink)}
 private fun selectable(view:View,dark:Boolean=false){
  view.isFocusable=true;view.isFocusableInTouchMode=true
  UiStyle.watch(view,"selection-background"){
   val t=UiStyle.current();val colors=android.graphics.drawable.StateListDrawable()
   for(state in arrayOf(intArrayOf(android.R.attr.state_focused),intArrayOf(android.R.attr.state_pressed)))colors.addState(state,android.graphics.drawable.ColorDrawable(if(dark)t.ink else t.selection))
   colors.addState(intArrayOf(),android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));view.background=colors
  }
 }
 private fun closeOverlay(){
  val old=overlay?:return;if(overlayKind=="menu")rememberMenu();stage.removeView(old);overlay=null;overlayKind="";choices=emptyList()
  returnFocus?.takeIf{it.isAttachedToWindow}?.requestFocus();returnFocus=null
 }
 private fun startOverlay(kind:String):FrameLayout{
  val focus=returnFocus?:currentFocus;closeOverlay();returnFocus=focus
  return FrameLayout(this).also{overlay=it;overlayKind=kind;it.setOnClickListener{closeOverlay()};stage.addView(it,FrameLayout.LayoutParams(-1,-1))}
 }
 override fun commandMenu(){
  if(overlayKind=="menu"){closeOverlay();return}
  startOverlay("menu")
  groups=menuGroups()
  val saved=menuMemory.recall(title.toString());groupIndex=groups.indexOf(saved?.group).coerceAtLeast(0);rememberedCommand=saved?.command?:"";menuPath=saved?.path?:emptyList()
  paintMenu()
 }
 /** Menu groups in EPOC order; a group with no visible row is left out, so the menu never opens on "Geen commando’s". */
 private fun menuGroups():List<String>{
  val visible=menuActions().filter{it.enabled};val present=visible.map{it.group}.distinct().filter{g->CommandRegistry.rows(visible,g).any{!it.header}}
  val preferred=workspace.getChildAt(0)?.let{activeCommandViews(it).filterIsInstance<EpocCommandProvider>().map{p->p.menuOrder()}.firstOrNull{it.isNotEmpty()}}.orEmpty()
  return AppMenus.groups(present,preferred)
 }
 private fun selectGroup(index:Int){rememberMenu();groupIndex=index;val saved=menuMemory.recallGroup(title.toString(),groups[groupIndex]);rememberedCommand=saved?.command?:"";menuPath=saved?.path?:emptyList();paintMenu()}
 private fun changeGroup(delta:Int)=selectGroup(MenuKeys.nextGroup(groupIndex,delta,groups.size))
 private fun zoom():ContentZoom?{
  fun find(v:View):ContentZoom?{if(v is ContentZoom)return v;if(v is ViewGroup)for(i in 0 until v.childCount)find(v.getChildAt(i))?.let{return it};return null}
  return find(workspace)
 }
 internal fun recordCommand(command:EpocCommand){lastCommand=command.identity()}
 internal fun currentCommand(fallback:EpocCommand,owner:View):EpocCommand {
  val root=workspace.getChildAt(0)?:return fallback
  var ancestor:View?=owner
  while(ancestor!=null&&ancestor!==root)ancestor=ancestor.parent as?View
  if(ancestor!==root)return fallback // A new/inactive shell must not borrow another app's commands.
  return menuActions().firstOrNull{it.identity()==fallback.identity()}?:fallback
 }
 /** Explicit active workspace snapshot; hidden sessions and arbitrary dialog fields are excluded. */
 fun activeAgentDocumentEditor():AgentDocumentEditor? {
  if(PopupRegistry.active().isNotEmpty())return null
  fun find(v:View):AgentDocumentEditor?{if(v.visibility!=View.VISIBLE)return null;if(v is AgentDocumentEditor)return v;if(v is ViewGroup)for(i in 0 until v.childCount)find(v.getChildAt(i))?.let{return it};return null}
  return workspace.getChildAt(0)?.let{find(it)}
 }
 fun captureAgentContext():org.json.JSONObject {
  val root=workspace.getChildAt(0)
  fun find(v:View):AgentContextProvider?{if(v.visibility!=View.VISIBLE)return null;if(v is AgentContextProvider)return v;if(v is ViewGroup)for(i in 0 until v.childCount)find(v.getChildAt(i))?.let{return it};return null}
  val data=AgentPopupContext.capture()?:root?.let{find(it)?.agentContext()}?:org.json.JSONObject().put("kind","app").put("label",title.toString())
  data.put("label",boundedAgentText(data.optString("label"),256));if(data.has("excerpt"))data.put("excerpt",boundedAgentText(data.optString("excerpt")))
  return org.json.JSONObject().put("version",1).put("captureId",java.util.UUID.randomUUID().toString()).put("capturedAt",java.time.Instant.now().toString()).put("app",title.toString()).put("context",data)
 }
 fun captureUiContext():org.json.JSONObject = org.json.JSONObject().put("overlay",overlayKind).put("nativeStyle",UiStyle.current().id).put("menuPath",org.json.JSONArray(if(overlayKind=="menu")listOfNotNull(groups.getOrNull(groupIndex))+(choices.getOrNull(choiceIndex)?.tag?.let{id->menuActions().firstOrNull{it.identity()==id}?.menuPath}?:menuPath) else emptyList())).put("commandId",if(overlayKind=="menu")choices.getOrNull(choiceIndex)?.tag?.toString()?.takeUnless{it.startsWith("submenu:")}?:"" else "").put("lastCommandId",lastCommand).put("menuGroup",if(overlayKind=="menu")groups.getOrNull(groupIndex)?:"" else "").put("menuItem",if(overlayKind=="menu")choices.getOrNull(choiceIndex)?.contentDescription?.toString()?:"" else "")
 private fun shellView():EpocShell? = (workspace.getChildAt(0) as? EpocShell)
 private fun menuActions():List<EpocCommand>{
  val providers=workspace.getChildAt(0)?.let{activeCommandViews(it).flatMap{v->(if(v is EpocCommandProvider)v.menuCommands()else emptyList())+listOfNotNull(v.tag as?EpocCommand)}}?:emptyList()
  val chrome=listOf(
   EpocCommand("Werkbalk tonen/verbergen",group="Beeld",shortcutLabel="Ctrl+T",id="chrome.right",checkedNow={shellView()?.rightVisible()==true}){shellView()?.toggleRight()},
   EpocCommand("Bovenste werkbalk tonen/verbergen",group="Beeld",shortcutLabel="Ctrl+Shift+T",id="chrome.top",enabledNow={shellView()?.hasTop()==true},checkedNow={shellView()?.topVisible()==true}){shellView()?.toggleTop()},
   EpocCommand("Contextchat",group="Extra",shortcutLabel="Alt+Spatie",id="agent.context",enabledNow={ContextAgent.open!=null}){ContextAgent.open?.invoke(this)},
   EpocCommand("Feedback geven",group="Extra",shortcutLabel="Ctrl+Alt+F",id="feedback.capture"){FeedbackCapture.open(this)},
   EpocCommand("Inzoomen",group="Beeld",shortcutLabel="Ctrl + / Ctrl+Fn+I",id="zoom.in"){zoom()?.step(1)},
   EpocCommand("Uitzoomen",group="Beeld",shortcutLabel="Ctrl − / Ctrl+Fn+O",id="zoom.out"){zoom()?.step(-1)},
   EpocCommand("Zoom 100%",group="Beeld",shortcutLabel="Ctrl 0",id="zoom.reset"){zoom()?.setZoom(1f)},
   EpocCommand("Synchroniseren",group="Extra",shortcutKey=KeyEvent.KEYCODE_S,shortcutShift=true,shortcutLabel="Ctrl+Shift+S",id="sync.run"){OfficeUpdates.request?.invoke()},
   EpocCommand("Conflicten beheren",group="Extra",id="sync.conflicts"){OfficeUpdates.review?.invoke(this)},
   EpocCommand("Status",group="Extra",id="app.status"){EpocDialogBuilder(this).titleUi{UiStyle.label("Status","Status")}.messageUi{shellView()?.statusText()?:OfficeUpdates.status()}.negativeUi("Sluiten",null).showUi()},
   EpocCommand(UiStyle.label("Notifications","Meldingen"),group="Extra",id="app.notifications"){EpocNotifications.toggle(this)}
  )
  val dock=if(title.toString()=="System")listOf(EpocCommand("Applicaties",group="Extra",shortcutLabel="Alt",id="dock.open"){dock()},EpocCommand("App-balk beheren",group="Extra",id="dock.manage"){manageDock()})else emptyList()
  return CommandRegistry.merge(actions,providers,shellView()?.railCommands?:emptyList(),chrome.filter{it.id!="agent.context"||ContextAgent.open!=null},dock).map(AppMenus::place)
 }
 private fun paintMenu(){
  val layer=overlay?:return;paintingMenu=true;layer.removeAllViews()
  val shownGroup=groups.getOrNull(groupIndex);groups=menuGroups();groupIndex=groups.indexOf(shownGroup).coerceAtLeast(0)
  val col=LinearLayout(this).apply{tag="menu-panel";orientation=1;elevation=dp(4).toFloat();setPadding(dp(2),dp(2),dp(2),dp(2));setOnClickListener{}}
  UiStyle.watch(col,"menu-panel"){col.background=border()}
  var joinedRoot:View?=null
  val tabs=LinearLayout(this)
  groups.forEachIndexed{i,name->
   val tab=TextView(this).apply{tag="menu-tab:"+name;textUi(name);textSize=16f;gravity=Gravity.CENTER;includeFontPadding=false;setPadding(dp(12),0,dp(12),0);setOnClickListener{selectGroup(i)}}
   UiStyle.watch(tab,"menu-tab"){val t=UiStyle.current();tab.setTextColor(t.ink);tab.setTypeface(null,android.graphics.Typeface.NORMAL);tab.background=MenuJoinBorder(tab,true,i==groupIndex,i==groups.lastIndex){joinedRoot}}
   tabs.addView(tab,LinearLayout.LayoutParams(-2,-1))
  }
  val bar=HorizontalScrollView(this).apply{tag="menu-bar";isHorizontalScrollBarEnabled=false;addView(tabs,FrameLayout.LayoutParams(-2,-1));setOnClickListener{}}
  layer.addView(bar,FrameLayout.LayoutParams(-1,dp(36),Gravity.TOP))
  if(menuPath.isNotEmpty())col.addView(TextView(this).apply{text="‹ "+menuPath.joinToString(" › "){Ui.text(it)};setPadding(dp(12),0,dp(12),0);setTextColor(UiStyle.current().ink);setOnClickListener{menuBack()}},LinearLayout.LayoutParams(-1,dp(36)))
  val rows=LinearLayout(this).apply{orientation=1;setPadding(dp(2),dp(3),dp(2),dp(3))}
  // Static placeholders (enabled=false) stay reachable for lookups but are not shown; enabledNow=false still renders greyed.
  val available=menuActions().filter{it.enabled}
  while(menuPath.isNotEmpty()&&available.none{it.available()&&it.group==groups[groupIndex]&&it.menuPath.take(menuPath.size)==menuPath})menuPath=menuPath.dropLast(1)
  val entries=CommandRegistry.rows(available,groups[groupIndex],menuPath)
  var headers=0
  choices=entries.mapNotNull{entry->
   if(entry.header){
    // EPOC section header: small caps, muted, hairline above; never focusable, so arrows skip it.
    val header=MenuSectionHeader(this,rows.childCount>0).apply{tag=entry.key;isFocusable=false;textUi{entry.label.split(" · ").joinToString(" · "){Ui.text(it)}.uppercase(Ui.locale())}}
    rows.addView(header,LinearLayout.LayoutParams(-1,dp(24)));headers++;return@mapNotNull null
   }
   val cmd=entry.command
   val line=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;setPadding(dp(12),dp(6),dp(12),dp(6));tag=entry.key;descriptionUi(entry.label)}
   val label=TextView(this).apply{textUi{(if(cmd?.checked()==true)"✓ "else "")+Ui.text(entry.label)};textSize=16f;maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END}
   val shortcut=TextView(this).apply{textUi{Ui.text(cmd?.shortcutLabel?:cmd?.label?.substringAfter(" ·","")?:if(entry.path.isNotEmpty())"▶" else "")};textSize=13f;setPadding(dp(18),0,0,0)}
   line.addView(label,LinearLayout.LayoutParams(0,-2,1f));line.addView(shortcut)
   fun state(){val enabled=cmd?.available()?:entry.enabled;line.isEnabled=enabled;line.alpha=if(enabled)1f else .4f;val t=UiStyle.current();val ink=if(line.hasFocus())t.paper else t.ink;label.setTextColor(ink);shortcut.setTextColor(ink)}
   selectable(line,true);UiStyle.watch(line,"menu-state"){state()}
   line.setOnFocusChangeListener{_,focused->state();if(focused){if(!paintingMenu){choiceIndex=choices.indexOf(line).coerceAtLeast(0);rememberMenu(line)};line.post{line.requestRectangleOnScreen(android.graphics.Rect(0,0,line.width,line.height),false)}}}
   line.setOnClickListener{
    if(cmd!=null&&!cmd.available()){state();return@setOnClickListener}
    choiceIndex=choices.indexOf(line).coerceAtLeast(0);rememberMenu(line)
    if(cmd!=null){recordCommand(cmd);closeOverlay();cmd.invokeCurrent()}else if(entry.enabled){menuPath=entry.path;rememberedCommand="";paintMenu()}
   }
   // One tap runs the item: the default focusable-in-touch-mode handling would spend the first tap on focus.
   line.setOnTouchListener{v,e->when(e.actionMasked){MotionEvent.ACTION_DOWN->{v.isPressed=true;true};MotionEvent.ACTION_CANCEL->{v.isPressed=false;true};MotionEvent.ACTION_MOVE->{if(e.x<0||e.y<0||e.x>v.width||e.y>v.height)v.isPressed=false;true};MotionEvent.ACTION_UP->{val inside=v.isPressed;v.isPressed=false;if(inside)v.performClick();true};else->false}}
   rows.addView(line,LinearLayout.LayoutParams(-1,dp(MENU_ROW)));line
  }.filter{it.isEnabled}
  val items=rows.childCount-headers
  if(rows.childCount==0)rows.addView(TextView(this).apply{textUi("Geen commando’s");alpha=.45f;setPadding(dp(12),dp(8),dp(12),dp(8))})
  val scroll=ScrollView(this).apply{isFillViewport=false;isVerticalScrollBarEnabled=false;addView(rows)}
  val more=TextView(this).apply{text="▾";gravity=Gravity.CENTER or Gravity.BOTTOM;textSize=12f;isFocusable=false;visibility=View.GONE}
  UiStyle.watch(more,"menu-more"){val t=UiStyle.current();more.setTextColor(t.muted);more.background=android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,intArrayOf(t.paper and 0x00ffffff,t.paper))}
  fun hint(){more.visibility=if(scroll.canScrollVertically(1))View.VISIBLE else View.GONE}
  scroll.setOnScrollChangeListener{_,_,_,_,_->hint()};scroll.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->scroll.post{hint()}}
  val frame=FrameLayout(this).apply{addView(scroll,FrameLayout.LayoutParams(-1,-1));addView(more,FrameLayout.LayoutParams(-1,dp(22),Gravity.BOTTOM))}
  col.addView(frame,LinearLayout.LayoutParams(-1,0,1f))
  var viewport=(stage.height-stage.paddingTop-stage.paddingBottom).takeIf{it>0}?:resources.displayMetrics.heightPixels
  val width=(stage.width-stage.paddingLeft-stage.paddingRight).takeIf{it>0}?:resources.displayMetrics.widthPixels
  col.measure(View.MeasureSpec.makeMeasureSpec(minOf(dp(520),width),View.MeasureSpec.AT_MOST),View.MeasureSpec.makeMeasureSpec(viewport,View.MeasureSpec.AT_MOST))
  val textPaint=android.graphics.Paint()
  fun panelWidthFor(items:List<CommandRegistry.Row>):Int{
   val needed=items.maxOfOrNull{entry->
    textPaint.textSize=16*resources.displayMetrics.scaledDensity;val labelWidth=textPaint.measureText(Ui.text(entry.label))
    textPaint.textSize=13*resources.displayMetrics.scaledDensity
    (labelWidth+textPaint.measureText(entry.command?.shortcutLabel?:"▶")+dp(64)).toInt()
   }?:dp(240)
   return minOf(layer.width.takeIf{it>0}?:width,dp(520),maxOf(dp(240),needed))
  }
  var panelWidth=panelWidthFor(entries)
  var height=minOf((viewport-dp(48)).coerceAtLeast(dp(42)),dp(10+(if(menuPath.isEmpty())0 else 36))+maxOf(1,items)*dp(MENU_ROW)+headers*dp(24))
  val params=FrameLayout.LayoutParams(panelWidth,height,Gravity.TOP or Gravity.LEFT).apply{topMargin=dp(36)}
  layer.addView(col,params)
  val ancestors=menuPath.indices.map{depth->
   val path=menuPath.take(depth)
   val entriesAtLevel=CommandRegistry.rows(available,groups[groupIndex],path)
   val parentKey="submenu:"+(listOf(groups[groupIndex])+menuPath.take(depth+1)).joinToString("/")
   val content=LinearLayout(this).apply{orientation=1;setPadding(dp(2),dp(3),dp(2),dp(3))}
   entriesAtLevel.forEach{entry->
    val row=TextView(this).apply{
     textUi{Ui.text(entry.label)+(if(entry.path.isNotEmpty())"  ▶"else "")};textSize=16f;gravity=Gravity.CENTER_VERTICAL
     setPadding(dp(12),0,dp(12),0);isFocusable=false;isEnabled=entry.command?.available()?:entry.enabled
     setTextColor(if(entry.key==parentKey)UiStyle.current().paper else UiStyle.current().ink)
     setBackgroundColor(if(entry.key==parentKey)UiStyle.current().ink else UiStyle.current().paper)
     alpha=if(isEnabled)1f else .4f
     setOnClickListener{
      if(entry.command!=null){if(entry.command.available()){recordCommand(entry.command);val group=groups[groupIndex];closeOverlay();menuMemory.remember(title.toString(),group,entry.key,path);entry.command.invokeCurrent()}}
      else {rememberMenu();menuPath=entry.path;rememberedCommand="";paintMenu()}
     }
    }
    UiStyle.watch(row,"ancestor-palette"){val t=UiStyle.current();row.setTextColor(if(entry.key==parentKey)t.paper else t.ink);row.setBackgroundColor(if(entry.key==parentKey)t.ink else t.paper)}
    content.addView(row,LinearLayout.LayoutParams(-1,dp(MENU_ROW)))
   }
   val parent=ScrollView(this).apply{background=border();elevation=dp(4).toFloat();addView(content);setOnClickListener{}}
   UiStyle.watch(parent,"ancestor-border"){parent.background=border()}
   val w=panelWidthFor(entriesAtLevel)
   val h=minOf(viewport-dp(48),entriesAtLevel.size*dp(MENU_ROW)+dp(10)).coerceAtLeast(dp(42))
   val lp=FrameLayout.LayoutParams(w,h,Gravity.TOP or Gravity.LEFT).apply{topMargin=dp(36)}
   layer.addView(parent,layer.indexOfChild(col),lp)
   val rowIndex=entriesAtLevel.indexOfFirst{it.key==parentKey}.coerceAtLeast(0)
   Triple(parent,lp,rowIndex)
  }
  joinedRoot=ancestors.firstOrNull()?.first?:col
  val rootPanel=joinedRoot!!
  UiStyle.watch(rootPanel,if(ancestors.isEmpty())"menu-panel"else "ancestor-border"){
   rootPanel.background=MenuJoinBorder(rootPanel,false,true){tabs.getChildAt(groupIndex)}
  }
  fun position(){
   val tab=tabs.getChildAt(groupIndex)?:return
   viewport=(stage.height-stage.paddingTop-stage.paddingBottom).coerceAtLeast(dp(84))
   panelWidth=panelWidthFor(entries)
   height=minOf((viewport-dp(48)).coerceAtLeast(dp(42)),dp(10+(if(menuPath.isEmpty())0 else 36))+maxOf(1,items)*dp(MENU_ROW)+headers*dp(24))
   var x=(tab.left-bar.scrollX).coerceIn(0,(layer.width-(ancestors.firstOrNull()?.second?.width?:panelWidth)).coerceAtLeast(0))
   var y=dp(36)
   ancestors.forEachIndexed{index,(parent,lp,rowIndex)->
    val desiredWidth=panelWidthFor(CommandRegistry.rows(available,groups[groupIndex],menuPath.take(index)))
    val desiredHeight=minOf(viewport-dp(48),(parent.getChildAt(0) as ViewGroup).childCount*dp(MENU_ROW)+dp(10)).coerceAtLeast(dp(42))
    y=y.coerceIn(dp(36),(viewport-desiredHeight).coerceAtLeast(dp(36)))
    if(lp.leftMargin!=x||lp.topMargin!=y||lp.width!=desiredWidth||lp.height!=desiredHeight){lp.width=desiredWidth;lp.height=desiredHeight;lp.leftMargin=x;lp.topMargin=y;parent.layoutParams=lp}
    val scroll=(rowIndex*dp(MENU_ROW)-lp.height+dp(MENU_ROW)+dp(6)).coerceAtLeast(0)
    parent.scrollTo(0,scroll)
    val nextWidth=ancestors.getOrNull(index+1)?.second?.width?:panelWidth
    val right=x+lp.width
    val left=x-nextWidth
    x=when{right+nextWidth<=layer.width->right;left>=0->left;else->x.coerceIn(0,(layer.width-nextWidth).coerceAtLeast(0))}
    y=(y+rowIndex*dp(MENU_ROW)-scroll).coerceIn(dp(36),(viewport-height).coerceAtLeast(dp(36)))
   }
   if(params.leftMargin!=x||params.topMargin!=y||params.width!=panelWidth||params.height!=height){params.width=panelWidth;params.height=height;params.leftMargin=x;params.topMargin=y;col.layoutParams=params}
   rootPanel.invalidate();tab.invalidate()
  }
  bar.setOnScrollChangeListener{_,_,_,_,_->position()}
  bar.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->bar.post{val tab=tabs.getChildAt(groupIndex);if(tab!=null)bar.scrollTo((tab.right-bar.width).coerceAtLeast(0),0);position()}}
  layer.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->position()}
  tabs.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->position()}
  choiceIndex=choices.indexOfFirst{it.tag==rememberedCommand}.coerceAtLeast(0);paintingMenu=false;choices.getOrNull(choiceIndex)?.requestFocus();rememberMenu()
 }
 private fun menuBack(){
  if(menuPath.isEmpty()){changeGroup(-1);return}
  rememberedCommand="submenu:"+(listOf(groups[groupIndex])+menuPath).joinToString("/")
  menuPath=menuPath.dropLast(1);paintMenu()
 }
 private val MENU_ROW=42
 private var beforeSystem=""
 /** Alt double-tap: go to System, or from System back to the app used before it. */
 private fun systemSwap(){if(overlayKind=="dock")closeOverlay();val target=if(title.toString()=="System")beforeSystem else "System";if(target.isNotBlank()&&apps.any{it.name==target})activate(target)}
 /** Entry point used by the optional system-wide Alt accessibility shortcut. */
 fun globalAltShortcut(doubleTap:Boolean){if(doubleTap)systemSwap()else dock()}
 private fun dock(){
  if(overlayKind=="dock"){closeOverlay();return}
  val layer=startOverlay("dock")
  val items=DockStore(this).items(apps.map{it.name})
  val outer=LinearLayout(this).apply{elevation=dp(5).toFloat();setOnClickListener{}};UiStyle.watch(outer,"dock-panel"){outer.background=border()};UiStyle.bindTree(outer)
  outer.addView(ExtrasLabel(this),LinearLayout.LayoutParams(dp(20),-1))
  // Compact app bar: fixed 96dp tiles in a centred row with 4dp gaps; it scrolls (with a fade) when it overflows.
  val scroll=HorizontalScrollView(this).apply{isFillViewport=true;isHorizontalScrollBarEnabled=false;isFocusable=false}
  val strip=LinearLayout(this).apply{gravity=Gravity.CENTER;setPadding(dp(2),0,dp(2),0)}
  choices=items.map{item->
   val tile=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;contentDescription=item.label;tag=item.id;setPadding(dp(3),dp(4),dp(3),dp(2))}
   tile.isFocusable=true;tile.isFocusableInTouchMode=false
   UiStyle.watch(tile,"dock-tile"){
    val t=UiStyle.current();val states=android.graphics.drawable.StateListDrawable()
    val lit=android.graphics.drawable.GradientDrawable().apply{setColor(t.selection);setStroke(dp(1),t.ink);cornerRadius=dp(3).toFloat()}
    for(state in arrayOf(intArrayOf(android.R.attr.state_focused),intArrayOf(android.R.attr.state_pressed)))states.addState(state,lit)
    states.addState(intArrayOf(),android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));tile.background=states
   }
   tile.addView(dockIcon(item),LinearLayout.LayoutParams(dp(44),dp(44)))
   tile.addView(TextView(this).apply{text=item.label;textSize=12f;gravity=Gravity.CENTER;includeFontPadding=false;UiStyle.bindText(this);maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END},LinearLayout.LayoutParams(-1,dp(18)))
   tile.setOnFocusChangeListener{_,focused->if(focused){choiceIndex=choices.indexOf(tile).coerceAtLeast(0);tile.post{tile.requestRectangleOnScreen(android.graphics.Rect(0,0,tile.width,tile.height),false)}}}
   tile.setOnClickListener{closeOverlay();launchDockItem(item)}
   strip.addView(tile,LinearLayout.LayoutParams(dp(96),-1).apply{setMargins(dp(2),dp(3),dp(2),dp(3))});tile
  }
  scroll.addView(strip,FrameLayout.LayoutParams(-2,-1))
  val holder=FrameLayout(this).apply{addView(scroll,FrameLayout.LayoutParams(-1,-1));addView(OverflowFade(this@EpocActivity,scroll){UiStyle.current().paper},FrameLayout.LayoutParams(dp(28),-1,Gravity.END))}
  outer.addView(holder,LinearLayout.LayoutParams(0,-1,1f))
  layer.addView(outer,FrameLayout.LayoutParams(-1,dp(72),Gravity.BOTTOM))
  choiceIndex=items.indexOfFirst{it.kind=="app"&&it.target==title.toString()}.coerceAtLeast(0);choices.getOrNull(choiceIndex)?.requestFocus()
 }
 protected open fun dockDocuments(done:(List<DockItem>)->Unit){done(emptyList())}
 protected open fun openDockDocument(item:DockItem,missing:()->Unit){missing()}
 protected fun resumeDocument(id:Long):Boolean {
  fun belongs(v:View):Boolean=(v.tag as? DocumentSession)?.id==id||(v is ViewGroup&&(0 until v.childCount).any{belongs(v.getChildAt(it))})
  val entry=sessions.entries.firstOrNull{belongs(it.value.first)}?:return false
  closeOverlay();actions=entry.value.second;showApp(entry.key,entry.value.first);return true
 }
 internal fun dockIcon(item:DockItem):View {
  if(item.kind=="launch")try{return ImageView(this).apply{setImageDrawable(packageManager.getActivityIcon(android.content.ComponentName.unflattenFromString(item.target)!!));scaleType=ImageView.ScaleType.FIT_CENTER}}catch(_:Exception){}
  val base=EpocAppIcon(this,if(item.kind in listOf("document","ssh","bookmark"))item.app else if(item.kind=="app")item.target else "Android")
  return if(item.kind=="ssh")hostBadge(this,base,false)else base
 }
 internal fun launchDockItem(item:DockItem){
  fun missing(){EpocDialogBuilder(this).titleUi("Snelkoppeling niet beschikbaar").setMessage(item.label).negativeUi("Annuleren",null).positiveUi("Uit app-balk verwijderen"){_,_->DockStore(this).remove(item.id)}.showUi()}
  when(item.kind){
   "app"->if(apps.any{it.name==item.target})activate(item.target)else missing()
   "ssh"->openTarget(item,::missing)
   "document"->openDockDocument(item,::missing)
   "launch"->try{val component=android.content.ComponentName.unflattenFromString(item.target)?:throw IllegalArgumentException();startActivity(android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER).setComponent(component).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))}catch(_:Exception){missing()}
   else->if(item.app.isNotBlank())openTarget(item,::missing)else missing()
  }
 }
 private fun openTarget(item:DockItem,missing:()->Unit){val app=apps.firstOrNull{it.name==item.app}?:return missing();activate(app.name);(app as? EpocTargetApp)?.openTarget(item.target)}
 override fun openItem(item:DockItem){closeOverlay();launchDockItem(item)}
 override fun pinToDock(item:DockItem){DockStore(this,apps.map{it.name}).add(item)}
 override fun manageDock(){closeOverlay();DockManager(this,apps.map{it.name},::dockDocuments).show()}
 private fun commandShortcut(e:KeyEvent):Boolean {
  if(e.action==KeyEvent.ACTION_DOWN&&e.isCtrlPressed&&e.repeatCount==0){
   if(e.isAltPressed&&e.keyCode==KeyEvent.KEYCODE_F){FeedbackCapture.open(this);return true}
   if(e.isAltPressed||e.isMetaPressed)return false
   if(e.keyCode==KeyEvent.KEYCODE_S&&e.isShiftPressed){OfficeUpdates.request?.invoke();return true}
   if(e.keyCode==KeyEvent.KEYCODE_T){if(e.isShiftPressed)shellView()?.toggleTop()else shellView()?.toggleRight();return true}
   ZoomShortcut.resolve(e)?.let{if(it==0)zoom()?.setZoom(1f)else zoom()?.step(it);return true}
   if(e.keyCode==KeyEvent.KEYCODE_M){commandMenu();return true}
   run{val cmd=menuActions().firstOrNull{it.available()&&it.shortcutKey!=0&&it.shortcutKey==e.keyCode&&it.shortcutShift==e.isShiftPressed};if(cmd!=null){recordCommand(cmd);closeOverlay();cmd.invokeCurrent();return true}}
  }
  return false
 }
 override fun dispatchKeyShortcutEvent(e:KeyEvent):Boolean = if(overlay==null&&KeyPassthrough.passes(window.decorView.findFocus(),e))super.dispatchKeyShortcutEvent(e) else commandShortcut(e)||super.dispatchKeyShortcutEvent(e)
 override fun dispatchKeyEvent(e:KeyEvent):Boolean {
  if(EpocNotifications.handleKey(this,e))return true
  val left=e.keyCode==KeyEvent.KEYCODE_ALT_LEFT
  if(e.action==KeyEvent.ACTION_DOWN)alt.down(left,e.isCtrlPressed||e.isShiftPressed||e.isMetaPressed,e.repeatCount,e.eventTime)
  if(e.action==KeyEvent.ACTION_UP&&alt.up(left,e.isCanceled)){if(alt.doubleTap(e.eventTime))systemSwap() else dock();return true}
  if(overlay==null&&KeyPassthrough.passes(window.decorView.findFocus(),e))return super.dispatchKeyEvent(e)
  if(ContextAgent.shortcut(this,e))return true
  if(commandShortcut(e))return true
  if(overlay!=null){
   if(e.action==KeyEvent.ACTION_DOWN){when(e.keyCode){
    KeyEvent.KEYCODE_ESCAPE,KeyEvent.KEYCODE_BACK->if(overlayKind=="menu"&&menuPath.isNotEmpty())menuBack()else closeOverlay()
    // Right on a leaf advances the top-level header, at any depth.
    KeyEvent.KEYCODE_DPAD_LEFT,KeyEvent.KEYCODE_DPAD_RIGHT->{val delta=MenuKeys.groupDelta(e.keyCode);if(overlayKind=="menu"){if(delta<0)menuBack()else if(choices.getOrNull(choiceIndex)?.tag?.toString()?.startsWith("submenu:")==true)choices[choiceIndex].performClick()else changeGroup(1)}else moveChoice(delta)}
    KeyEvent.KEYCODE_DPAD_UP->moveChoice(-1)
    KeyEvent.KEYCODE_DPAD_DOWN,KeyEvent.KEYCODE_TAB->moveChoice(if(e.isShiftPressed)-1 else 1)
    KeyEvent.KEYCODE_ENTER,KeyEvent.KEYCODE_DPAD_CENTER,KeyEvent.KEYCODE_SPACE->choices.getOrNull(choiceIndex)?.performClick()
   }}
   return true
  }
  return super.dispatchKeyEvent(e)
 }
 private fun moveChoice(delta:Int){if(choices.isEmpty())return;val focused=choices.indexOf(currentFocus);choiceIndex=MenuKeys.nextItem(List(choices.size){true},if(focused>=0)focused else choiceIndex,delta);choices[choiceIndex].requestFocus()}
 override fun onWindowFocusChanged(focus:Boolean){super.onWindowFocusChanged(focus);if(!focus)alt.reset()}
 override fun onPause(){ContextAgent.reset();alt.reset();closeOverlay();super.onPause()}
}
/** The active header and root dropdown share an open edge, including right-clamped menus. */
private class MenuJoinBorder(private val owner:View,private val header:Boolean,private val active:Boolean,private val lastHeader:Boolean=false,private val mate:()->View?):android.graphics.drawable.Drawable(){
 private val paint=android.graphics.Paint()
 override fun draw(canvas:android.graphics.Canvas){
  val t=UiStyle.current();val stroke=maxOf(1f,owner.resources.displayMetrics.density);val half=stroke/2
  val w=bounds.width().toFloat();val h=bounds.height().toFloat()
  paint.style=android.graphics.Paint.Style.FILL;paint.color=if(header&&!active)t.surface else t.paper
  canvas.drawRect(0f,0f,w,h,paint)
  paint.color=t.ink;paint.strokeWidth=stroke
  var start=0f;var end=0f
  if(active||header){
   val other=mate()
   if(other!=null){
    val own=IntArray(2);val their=IntArray(2);owner.getLocationOnScreen(own);other.getLocationOnScreen(their)
    start=(their[0]-own[0]).toFloat().coerceIn(0f,w)
    end=(their[0]+other.width-own[0]).toFloat().coerceIn(0f,w)
   }
  }
  fun edge(y:Float){
   if(end<=start)canvas.drawLine(0f,y,w,y,paint)
   else{if(start>0)canvas.drawLine(0f,y,start,y,paint);if(end<w)canvas.drawLine(end,y,w,y,paint)}
  }
  if(header){
   if(active){
    canvas.drawLine(half,half,w-half,half,paint)
    canvas.drawLine(half,0f,half,h,paint);canvas.drawLine(w-half,0f,w-half,h,paint)
   }
   if(!active&&lastHeader)canvas.drawLine(w-half,0f,w-half,h,paint)
   edge(h-half)
  }else{
   edge(half)
   canvas.drawLine(half,0f,half,h,paint);canvas.drawLine(w-half,0f,w-half,h,paint)
   canvas.drawLine(0f,h-half,w,h-half,paint)
  }
 }
 override fun getOutline(outline:android.graphics.Outline){
  if(header)outline.setEmpty()else{outline.setRect(bounds);outline.alpha=.35f}
 }
 override fun setAlpha(alpha:Int){}
 override fun setColorFilter(filter:android.graphics.ColorFilter?){}
 @Suppress("DEPRECATION") override fun getOpacity()=android.graphics.PixelFormat.OPAQUE
}
/** Inline EPOC section header: muted small caps with a hairline above (omitted on the first row). */
private class MenuSectionHeader(context:android.content.Context,private val rule:Boolean):TextView(context){
 private val line=android.graphics.Paint()
 init{textSize=11f;letterSpacing=.08f;gravity=Gravity.CENTER_VERTICAL;includeFontPadding=false;val d=resources.displayMetrics.density;setPadding((12*d).toInt(),(4*d).toInt(),(12*d).toInt(),0);UiStyle.watch(this,"menu-section"){setTextColor(UiStyle.current().muted);invalidate()}}
 override fun onDraw(c:android.graphics.Canvas){super.onDraw(c);if(rule){line.color=UiStyle.current().border;c.drawRect(paddingLeft/2f,0f,width-paddingRight/2f,maxOf(1f,resources.displayMetrics.density),line)}}
}
private class SquareClock(context:android.content.Context):FrameLayout(context){
 init{addView(EpocClock(context),LayoutParams(-1,-1))}
 override fun onMeasure(widthSpec:Int,heightSpec:Int){val side=MeasureSpec.getSize(widthSpec);super.onMeasure(MeasureSpec.makeMeasureSpec(side,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(side,MeasureSpec.EXACTLY))}
}
internal const val RAIL_SPACER="rail-spacer"
internal const val RAIL_CLOCK="rail-clock"
fun EpocHost.shell(name:String,content:View,options:List<EpocCommand>,statusProvider:EpocStatusProvider?=null):View {
 fun dp(n:Int)=(n*activity.resources.displayMetrics.density+.5f).toInt()
 fun railLines(top:Boolean=false,first:Boolean=false,interactive:Boolean=false,bottom:Boolean=false,topWhen:()->Boolean={true})=object:android.graphics.drawable.Drawable(){
  private val paint=android.graphics.Paint()
  private var lit=false
  override fun isStateful()=interactive
  override fun onStateChange(state:IntArray):Boolean{val next=interactive&&state.any{it==android.R.attr.state_focused||it==android.R.attr.state_pressed||it==android.R.attr.state_selected};if(next==lit)return false;lit=next;invalidateSelf();return true}
  override fun draw(canvas:android.graphics.Canvas){
   // Focused, pressed or checked buttons carry the selection fill. Every button has a hairline under it,
   // the last one included, so the group is closed at the bottom; the empty space below gets no lines.
   val t=UiStyle.current();paint.color=if(lit)t.selection else t.surface;canvas.drawRect(bounds,paint);paint.color=t.border
   canvas.drawRect(bounds.left.toFloat(),bounds.top.toFloat(),(bounds.left+dp(1)).toFloat(),bounds.bottom.toFloat(),paint)
   if(top&&!first&&topWhen())canvas.drawRect(bounds.left.toFloat(),bounds.top.toFloat(),bounds.right.toFloat(),(bounds.top+dp(1)).toFloat(),paint)
   if(bottom)canvas.drawRect(bounds.left.toFloat(),(bounds.bottom-dp(1)).toFloat(),bounds.right.toFloat(),bounds.bottom.toFloat(),paint)
  }
  override fun setAlpha(alpha:Int){}
  override fun setColorFilter(filter:android.graphics.ColorFilter?){}
  @Suppress("DEPRECATION") override fun getOpacity()=android.graphics.PixelFormat.OPAQUE
 }
 val rail=CommandRail(activity).apply{background=railLines()}
 val title=TextView(activity).apply{background=railLines(interactive=true);text=name;gravity=17;textSize=15f;letterSpacing=.02f;setTypeface(null,android.graphics.Typeface.BOLD);includeFontPadding=false;setPadding(dp(4),0,dp(4),0);setSingleLine(true);UiStyle.bindText(this);UiStyle.watch(this,"app-title"){typeface=android.graphics.Typeface.DEFAULT_BOLD};EpocNotifications.bindTitle(this,name)}
 rail.addView(title,LinearLayout.LayoutParams(-1,dp(36)))
 options.filter{it.enabled}.forEach{c->
  val button=Button(activity).apply{
   val owner=this
   fun current()=(activity as?EpocActivity)?.currentCommand(c,owner)?:c
   // Stacked EPOC rail button: 24dp icon above a centred label of at most two balanced lines.
   textSize=11f;setSingleLine(false);maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END;breakStrategy=android.text.Layout.BREAK_STRATEGY_BALANCED;hyphenationFrequency=android.text.Layout.HYPHENATION_FREQUENCY_NONE
   setAutoSizeTextTypeUniformWithConfiguration(9,11,1,android.util.TypedValue.COMPLEX_UNIT_SP);isAllCaps=false;minWidth=0;minimumWidth=0;minHeight=0;minimumHeight=0;includeFontPadding=false;setLineSpacing(0f,.92f)
   gravity=Gravity.CENTER;textAlignment=View.TEXT_ALIGNMENT_CENTER;setPadding(dp(3),dp(4),dp(3),dp(3));compoundDrawablePadding=dp(2);stateListAnimator=null
   var presentation:List<Any?>?=null
   fun update(){
    val command=current();val enabled=command.available();val checked=command.checked();val label=railLabel(command.label);val description=Ui.text(Ui.commandKey(command.label))
    val next=listOf(UiStyle.current().id,command.enabled,enabled,checked,label,description)
    if(presentation==next)return
    presentation=next;background=railLines(interactive=true,bottom=true);visibility=if(command.enabled)View.VISIBLE else View.GONE;isEnabled=enabled;isSelected=checked;text=label;contentDescription=description
    tooltipText=description+(command.shortcutLabel?.let{" · "+Ui.text(it)}?:"")
    val icon=EpocRailIcon(Ui.commandKey(command.label)).apply{setBounds(0,0,dp(24),dp(24))};setCompoundDrawables(null,icon,null,null)
    setTextColor(UiStyle.current().ink);alpha=if(enabled)1f else .4f
   }
   UiStyle.watch(this,"rail-command"){update()};Ui.watch(this,"rail-label"){update()};rail.bindCommand{update()}
   setOnClickListener{val command=current();if(command.available()){(activity as?EpocActivity)?.recordCommand(command);command.invokeCurrent()};NativeToolbar.refresh(rail)}
  }
  rail.addCommand(button)
 }
 val spacer=View(activity).apply{tag=RAIL_SPACER};rail.addView(spacer,LinearLayout.LayoutParams(-1,0,1f))
 // Keep the vertical rail boundary, without a horizontal line above the clock.
 rail.addView(SquareClock(activity).apply{tag=RAIL_CLOCK;background=railLines()},LinearLayout.LayoutParams(-1,-2))
 UiStyle.bindTree(rail)
 return EpocShell(activity,name,if(name=="Agenda")ContentZoom(activity,name,content)else content,rail,options,statusProvider)
}
fun EpocHost.error(message:String){EpocDialogBuilder(activity).titleUi("Fout").messageUi{Ui.errorText(message)}.positiveUi("OK",null).showUi()}
