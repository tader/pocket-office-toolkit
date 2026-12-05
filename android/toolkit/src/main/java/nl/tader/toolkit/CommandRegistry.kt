package nl.tader.toolkit

/** Flat commands retain the full hierarchy, so every nested shortcut remains reachable. */
internal object CommandRegistry {
 fun merge(vararg lists:List<EpocCommand>):List<EpocCommand>{
  val ids=mutableSetOf<String>();val labels=mutableSetOf<List<String>>()
  return lists.flatMap{it}.filter{c->val semantic=listOf(c.group)+c.menuPath+Ui.commandKey(c.label);if(c.identity() in ids||semantic in labels)false else{ids+=c.identity();labels+=semantic;true}}
 }
 data class Row(val key:String,val label:String,val command:EpocCommand?=null,val header:Boolean=false,val path:List<String> = emptyList(),val enabled:Boolean=true)
 fun rows(commands:List<EpocCommand>,group:String,path:List<String> = emptyList()):List<Row>{
  val members=commands.filter{it.enabled&&it.group==group&&it.menuPath.take(path.size)==path}
  val direct=members.filter{it.menuPath==path}
  // Legacy providers with only branches remain accessible without a parent-first trap.
  if(direct.none{it.available()})return members.map{Row(it.identity(),(it.menuPath.drop(path.size).map{p->Ui.text(p)}+Ui.text(Ui.commandKey(it.label))).joinToString(" · "),it)}
  val parents=members.filter{it.menuPath.size>path.size}.groupBy{it.menuPath[path.size]}
  return direct.map{Row(it.identity(),Ui.commandKey(it.label),it)}+parents.map{(name,children)->
   val childPath=path+name
   Row("submenu:"+(listOf(group)+childPath).joinToString("/"),name,path=childPath,enabled=children.any{it.available()})
  }
 }
}
