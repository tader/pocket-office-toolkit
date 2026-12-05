package nl.tader.toolkit

import android.content.Context

data class DocumentChoice(val id:Long,val title:String,val folder:String)
object DocumentChooser {
 fun show(context:Context,items:List<DocumentChoice>,choose:(Long)->Unit){
  val sorted=items.sortedWith(compareBy<DocumentChoice>{it.folder}.thenBy{it.title}.thenBy{it.id})
  if(sorted.isEmpty()){EpocDialogBuilder(context).titleUi("Openen").messageUi("Niet gevonden").negativeUi("Sluiten",null).showUi();return}
  EpocDialogBuilder(context).titleUi("Openen").itemsUi({sorted.map{it.title+" — /"+it.folder}.toTypedArray()}){_,index->choose(sorted[index].id)}.negativeUi("Annuleren",null).showUi()
 }
}
