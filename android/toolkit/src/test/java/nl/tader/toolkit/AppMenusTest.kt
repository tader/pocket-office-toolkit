package nl.tader.toolkit

import org.junit.Assert.*
import org.junit.Test

class AppMenusTest {
 @Test fun appOrderOverridesCanonicalWithoutLosingSharedOrUnknownGroups(){
  assertEquals(listOf("Bewerken","Bericht","Beeld","Overdracht","Other","Extra"),AppMenus.groups(listOf("Extra","Beeld","Other","Bericht","Overdracht","Bewerken"),AppMenus.order("Email")))
  assertEquals(listOf("Bestand","Bewerken","Beeld","Tekst","Alinea","Extra"),AppMenus.groups(listOf("Extra","Alinea","Tekst","Beeld","Bewerken","Bestand"),emptyList()))
  assertEquals(listOf("Beeld","Extra"),AppMenus.groups(listOf("Beeld","Extra"),listOf("Missing","Beeld","Beeld")))
 }
 @Test fun presentationRetainsIdentityStateAndAction(){
  var invoked=false
  val original=EpocCommand("Reply",id="email.reply",shortcutKey=5,shortcutLabel="Ctrl+R",enabledNow={false},checkedNow={true}){invoked=true}
  val mapped=AppMenus.place(original)
  assertEquals("Bericht",mapped.group);assertEquals(listOf("Antwoord aan"),mapped.menuPath)
  assertEquals(original.id,mapped.id);assertEquals(original.shortcutKey,mapped.shortcutKey);assertSame(original.enabledNow,mapped.enabledNow);assertSame(original.checkedNow,mapped.checkedNow)
  mapped.action();assertTrue(invoked)
 }
 @Test fun toolbarOnlyAndDynamicCommandsHaveExplicitPlacements(){
  for((id,group) in listOf("mines.level" to "Extra","memo.side" to "Extra","chat.agent.control.dynamic" to "Bericht","ssh.tab.dynamic" to "Beeld","agenda.new" to "Vermelding","email.refresh" to "Overdracht","browser.bookmark.add" to "Bladwijzers")){
   assertEquals(id,group,AppMenus.place(EpocCommand("Command",id=id){}).group)
  }
  assertEquals(listOf("Moeilijkheid"),AppMenus.place(EpocCommand("Beginner",id="mines.level.beginner"){}).menuPath)
  val unchanged=EpocCommand("Save",id="word.save"){}
  assertSame(unchanged,AppMenus.place(unchanged))
 }
 @Test fun labelsReflectActualBehavior(){
  assertEquals("Adres",AppMenus.place(EpocCommand("Address…",id="browser.address"){}).label)
  assertEquals("Cursor 30 minuten later",AppMenus.place(EpocCommand("Earlier/later",id="agenda.change-time"){}).label)
 }
}
