package nl.tader.toolkit

/** Menu presentation only: identity, handlers, shortcuts and state closures are retained. */
object AppMenus {
 private val orders=mapOf(
  "Agenda" to listOf("Bewerken","Vermelding","Beeld","Extra"),
  "Email" to listOf("Bewerken","Bericht","Beeld","Overdracht","Extra"),
  "Browser" to listOf("Bestand","Beeld","Navigeren","Bladwijzers","Extra"),
  "Chat" to listOf("Bestand","Bewerken","Bericht","Beeld","Extra"),
  "SSH" to listOf("Bestand","Bewerken","Beeld","Hosts","Extra"),
  "Mijnenveger" to listOf("Bestand","Beeld","Extra"),
  "Memo" to listOf("Bestand","Beeld","Opnemen","Afspelen","Extra"))
 fun order(app:String):List<String> = orders[app].orEmpty()
 fun groups(present:List<String>,preferred:List<String>):List<String>{
  val canonical=listOf("Bestand","Bewerken","Beeld","Invoegen","Tekst","Alinea","Opmaak","Gegevens","Bericht")
  return ((preferred+canonical+present).filter{it in present&&it!="Extra"}.distinct()+listOf("Extra").filter{it in present}).ifEmpty{listOf("Extra")}
 }
 private val placements=mapOf(
  "agenda.edit" to ("Bewerken" to listOf()),
  "agenda.delete" to ("Bewerken" to listOf()),
  "agenda.today" to ("Bewerken" to listOf("Ga naar")),
  "agenda.go-to" to ("Bewerken" to listOf("Ga naar")),
  "agenda.previous" to ("Bewerken" to listOf("Ga naar")),
  "agenda.next" to ("Bewerken" to listOf("Ga naar")),
  "agenda.time-mode" to ("Bewerken" to listOf("Ga naar")),
  "agenda.change-time" to ("Bewerken" to listOf("Ga naar")),
  "agenda.new" to ("Vermelding" to listOf()),
  "agenda.cross-out" to ("Vermelding" to listOf()),
  "agenda.view" to ("Beeld" to listOf()),
  "agenda.calendars" to ("Beeld" to listOf()),
  "agenda.calendar-sets" to ("Beeld" to listOf()),
  "agenda.day" to ("Beeld" to listOf("Wissel weergave")),
  "agenda.busy" to ("Beeld" to listOf("Wissel weergave")),
  "agenda.year" to ("Beeld" to listOf("Wissel weergave")),
  "agenda.week" to ("Beeld" to listOf("Wissel weergave")),
  "agenda.commands" to ("Extra" to listOf()),
  "email.new" to ("Bericht" to listOf()),
  "email.open" to ("Bericht" to listOf()),
  "email.forward" to ("Bericht" to listOf()),
  "email.archive" to ("Bericht" to listOf()),
  "email.move" to ("Bericht" to listOf()),
  "email.reply" to ("Bericht" to listOf("Antwoord aan")),
  "email.replyAll" to ("Bericht" to listOf("Antwoord aan")),
  "email.flag" to ("Bericht" to listOf("Status")),
  "email.read" to ("Bericht" to listOf("Status")),
  "email.markRead" to ("Bericht" to listOf("Status")),
  "email.markUnread" to ("Bericht" to listOf("Status")),
  "email.trash" to ("Bewerken" to listOf()),
  "email.refresh" to ("Overdracht" to listOf()),
  "email.outbox" to ("Overdracht" to listOf()),
  "email.accounts" to ("Extra" to listOf()),
  "email.help" to ("Extra" to listOf()),
  "browser.tab.new" to ("Bestand" to listOf()),
  "browser.tab.close" to ("Bestand" to listOf()),
  "browser.address" to ("Bestand" to listOf()),
  "browser.downloads" to ("Bestand" to listOf()),
  "browser.back" to ("Navigeren" to listOf()),
  "browser.forward" to ("Navigeren" to listOf()),
  "browser.reload" to ("Navigeren" to listOf()),
  "browser.stop" to ("Navigeren" to listOf()),
  "browser.bookmark.add" to ("Bladwijzers" to listOf()),
  "browser.bookmark.open" to ("Bladwijzers" to listOf()),
  "browser.bookmark.remove" to ("Bladwijzers" to listOf()),
  "browser.bookmark.system" to ("Bladwijzers" to listOf()),
  "browser.bookmark.dock" to ("Bladwijzers" to listOf()),
  "browser.tabs.visible" to ("Beeld" to listOf()),
  "browser.navigation.visible" to ("Beeld" to listOf()),
  "chat.new" to ("Bestand" to listOf()),
  "chat.exact" to ("Bestand" to listOf()),
  "chat.choose" to ("Bestand" to listOf()),
  "chat.tab.close" to ("Bestand" to listOf()),
  "chat.search" to ("Bewerken" to listOf()),
  "chat.paste" to ("Bewerken" to listOf()),
  "chat.pin" to ("Extra" to listOf()),
  "chat.collections" to ("Extra" to listOf()),
  "chat.agent.activity" to ("Beeld" to listOf()),
  "chat.collection.filter" to ("Beeld" to listOf()),
  "chat.agent.runs" to ("Extra" to listOf("Agent")),
  "chat.agent.receipts" to ("Extra" to listOf("Agent")),
  "ssh.connect" to ("Bestand" to listOf()),
  "ssh.session.new" to ("Bestand" to listOf()),
  "ssh.disconnect" to ("Bestand" to listOf()),
  "ssh.paste" to ("Bewerken" to listOf()),
  "ssh.host.new" to ("Hosts" to listOf()),
  "ssh.host.edit" to ("Hosts" to listOf()),
  "ssh.host.delete" to ("Hosts" to listOf()),
  "ssh.host.pin.dock" to ("Hosts" to listOf()),
  "ssh.host.pin.system" to ("Hosts" to listOf()),
  "ssh.key.install" to ("Extra" to listOf()),
  "ssh.host.forget" to ("Extra" to listOf()),
  "ssh.keys.view" to ("Extra" to listOf()),
  "ssh.key.new" to ("Extra" to listOf("Sleutels")),
  "ssh.key.import" to ("Extra" to listOf("Sleutels")),
  "ssh.key.rename" to ("Extra" to listOf("Sleutels")),
  "ssh.key.delete" to ("Extra" to listOf("Sleutels")),
  "ssh.key.copy" to ("Extra" to listOf("Sleutels")),
  "ssh.key.fingerprint" to ("Extra" to listOf("Sleutels")),
  "ssh.scheme.pick" to ("Extra" to listOf("Kleuren")),
  "ssh.scheme.manage" to ("Extra" to listOf("Kleuren")),
  "ssh.scheme.import" to ("Extra" to listOf("Kleuren")),
  "ssh.send.esc" to ("Extra" to listOf("Toets sturen")),
  "ssh.send.ctrlc" to ("Extra" to listOf("Toets sturen")),
  "ssh.send.ctrld" to ("Extra" to listOf("Toets sturen")),
  "ssh.send.ctrlz" to ("Extra" to listOf("Toets sturen")),
  "ssh.send.tab" to ("Extra" to listOf("Toets sturen")),
  "ssh.font.default" to ("Beeld" to listOf()),
  "mines.new" to ("Bestand" to listOf()),
  "mines.reveal" to ("Bestand" to listOf()),
  "mines.flag" to ("Bestand" to listOf()),
  "mines.chord" to ("Bestand" to listOf()),
  "mines.best" to ("Extra" to listOf()),
  "mines.flagmode" to ("Extra" to listOf()),
  "mines.questions" to ("Extra" to listOf()),
  "mines.level" to ("Extra" to listOf()),
  "memo.delete" to ("Bestand" to listOf()),
  "memo.record" to ("Opnemen" to listOf()),
  "memo.play" to ("Afspelen" to listOf()),
  "memo.side" to ("Extra" to listOf()),
  "memo.side.disable" to ("Extra" to listOf()))
 fun place(command:EpocCommand):EpocCommand{
  val id=command.id
  val placement=placements[id] ?: when{
   id.startsWith("mines.level.")->"Extra" to listOf("Moeilijkheid")
   id.startsWith("chat.agent.control.")->"Bericht" to emptyList()
   id.startsWith("ssh.tab.")->"Beeld" to emptyList()
   id.startsWith("zoom.")&&command.menuPath==listOf("Zoom")->"Beeld" to emptyList()
   else->return command
  }
  val label=when(id){"agenda.change-time"->"Cursor 30 minuten later";"browser.address"->"Adres";"mines.level"->"Niveau kiezen…";else->command.label}
  return command.copy(label=label,group=placement.first,menuPath=placement.second)
 }
}
