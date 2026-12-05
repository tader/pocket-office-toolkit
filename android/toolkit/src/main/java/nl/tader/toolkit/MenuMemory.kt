package nl.tader.toolkit

/** Selection identities outlive menu Views, but never outlive ten minutes of inactivity. Each app/group retains its focused row and open submenu path. */
class MenuMemory(private val now:()->Long, private val ttl:Long=10*60*1000L) {
 data class Selection(val group:String,val command:String,val touched:Long,val path:List<String> = emptyList())
 private val selections=mutableMapOf<String,Selection>()
 private val groups=mutableMapOf<List<String>,Selection>()
 fun remember(app:String,group:String,command:String,path:List<String> = emptyList()){val value=Selection(group,command,now(),path.toList());selections[app]=value;groups[listOf(app,group)]=value}
 fun recall(app:String):Selection? = valid(selections[app])
 fun recallGroup(app:String,group:String):Selection? = valid(groups[listOf(app,group)])
 private fun valid(value:Selection?)=value?.takeIf{now()-it.touched in 0 until ttl}
}
