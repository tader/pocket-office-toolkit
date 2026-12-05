package nl.tader.toolkit
import android.content.*
import android.content.res.Configuration
import android.widget.TextView
import android.view.View
import android.os.Handler
import android.os.Looper
import java.util.Locale
import java.lang.ref.WeakReference
object Ui{
 private var base:Context?=null
 private val bindings=mutableListOf<WeakReference<View>>()
 private val main=Handler(Looper.getMainLooper())
 private val listener=SharedPreferences.OnSharedPreferenceChangeListener{_,key->if(key=="language")refresh()}
 @Suppress("UNCHECKED_CAST")
 fun watch(owner:View,key:String,update:()->Unit){
  val updates=(owner.getTag(R.id.ui_locale_updates) as? MutableMap<String,()->Unit>)?:linkedMapOf<String,()->Unit>().also{owner.setTag(R.id.ui_locale_updates,it);bindings.add(WeakReference(owner))}
  // The closure belongs to the view, never the global registry: captured view graphs can be collected.
  updates[key]=update;update()
 }
 @Suppress("UNCHECKED_CAST") fun unwatch(owner:View,key:String){(owner.getTag(R.id.ui_locale_updates) as? MutableMap<String,()->Unit>)?.remove(key)}
 @Suppress("UNCHECKED_CAST") fun refreshView(owner:View){(owner.getTag(R.id.ui_locale_updates) as? Map<String,()->Unit>)?.values?.toList()?.forEach{it()}}

 private val ids=mapOf(
"Dagweergave" to R.string.agenda_day,
"Weekweergave" to R.string.agenda_week,
"Weergave" to R.string.agenda_view,
"Vorige periode" to R.string.agenda_previous,
"Volgende periode" to R.string.agenda_next,
"Hele dag" to R.string.agenda_all_day,
"Bestand" to R.string.ui_0,
"Bewerken" to R.string.ui_1,
"Beeld" to R.string.ui_2,
"Extra" to R.string.ui_3,
"Bewaren" to R.string.ui_4,
"Annuleren" to R.string.ui_5,
"Sluiten" to R.string.ui_6,
"Ja" to R.string.ui_7,
"Nee" to R.string.ui_8,
"Verwijderen" to R.string.ui_9,
"Vernieuwen" to R.string.ui_10,
"Adres" to R.string.browser_address,
"Terug" to R.string.browser_back,
"Vooruit" to R.string.browser_forward,
"Stoppen" to R.string.browser_stop,
"Pagina" to R.string.browser_page,
"Bladwijzers" to R.string.browser_bookmarks,
"Gesprekstabel links" to R.string.chat_table_split,
"Terug naar gesprek" to R.string.chat_table_back,
"Tabbalk tonen" to R.string.browser_show_tabs,
"Navigatiebalk tonen" to R.string.browser_show_navigation,
"Bladwijzer" to R.string.browser_bookmark,
"Bladwijzer toevoegen" to R.string.browser_bookmark_add,
"Bladwijzer verwijderen" to R.string.browser_bookmark_remove,
"Nieuwe tab" to R.string.browser_tab_new,
"Tab sluiten" to R.string.browser_tab_close,
"Bladwijzer op System plaatsen" to R.string.browser_pin_system,
"Bladwijzer op app-balk plaatsen" to R.string.browser_pin_dock,
"Opname starten / stoppen" to R.string.memo_record,
"Afspelen / stoppen" to R.string.memo_play,
"Zijknop instellen" to R.string.memo_side,
"Memo" to R.string.memo_name,
"Doorgaan" to R.string.memo_continue,
"Instellingen" to R.string.ui_11,
"Taal" to R.string.ui_12,
"Android volgen" to R.string.ui_13,
"Nederlands" to R.string.ui_14,
"Werkbalk tonen/verbergen" to R.string.ui_15,
"Bovenste werkbalk tonen/verbergen" to R.string.ui_16,
"Feedback geven" to R.string.ui_17,
"Inzoomen" to R.string.ui_18,
"Uitzoomen" to R.string.ui_19,
"Applicaties" to R.string.ui_20,
"Fout" to R.string.ui_21,
"Geen commando’s" to R.string.ui_22,
"Nieuwe afspraak" to R.string.ui_23,
"Doorstrepen / herstellen" to R.string.ui_24,
"Vorige week" to R.string.ui_25,
"Volgende week" to R.string.ui_26,
"Hele dag / tijdstip" to R.string.ui_27,
"Tijdstip eerder / later" to R.string.ui_28,
"Vandaag" to R.string.ui_29,
"Ga naar" to R.string.ui_30,
"Datum kiezen" to R.string.ui_31,
"Datum" to R.string.ui_32,
"Tekst" to R.string.ui_33,
"Met tijdstip" to R.string.ui_34,
"Begintijd" to R.string.ui_35,
"Duur" to R.string.ui_36,
"Eindtijd" to R.string.ui_37,
"Taak" to R.string.ui_38,
"Nieuwe dagafspraak" to R.string.ui_39,
"Dagafspraak bewerken" to R.string.ui_40,
"Vul een tekst in" to R.string.ui_41,
"Gebruik uu:mm" to R.string.ui_42,
"Normaal ▾" to R.string.ui_43,
"Normaal" to R.string.ui_44,
"Kop 1" to R.string.ui_45,
"Kop 2" to R.string.ui_46,
"Alineastijl" to R.string.ui_47,
"Lettertype" to R.string.ui_48,
"Lettergrootte" to R.string.ui_49,
"Vet" to R.string.ui_50,
"Cursief" to R.string.ui_51,
"Onderstrepen" to R.string.ui_52,
"Uitlijning" to R.string.ui_53,
"Links" to R.string.ui_54,
"Midden" to R.string.ui_55,
"Rechts" to R.string.ui_56,
"Alineakader" to R.string.ui_57,
"Geen kader" to R.string.ui_58,
"Kader" to R.string.ui_59,
"Opsomming" to R.string.ui_60,
"Alles selecteren" to R.string.ui_61,
"Zoeken…" to R.string.ui_62,
"Zoeken" to R.string.ui_63,
"Zoektekst" to R.string.ui_64,
"Volgende" to R.string.ui_65,
"Niet gevonden" to R.string.ui_66,
"Spelling" to R.string.ui_67,
"Afbeelding" to R.string.ui_68,
"Grafiek" to R.string.ui_69,
"Afdrukken" to R.string.ui_70,
"Cel bewerken" to R.string.ui_71,
"Cel wissen" to R.string.ui_72,
"Ga naar cel…" to R.string.ui_73,
"Eerste cel" to R.string.ui_74,
"Som invoegen" to R.string.ui_75,
"Formule bewerken" to R.string.ui_76,
"Werkblad" to R.string.ui_77,
"Sorteren" to R.string.ui_78,
"Celrand" to R.string.ui_79,
"Geen extra rand" to R.string.ui_80,
"Zwarte rand" to R.string.ui_81,
"Celkleur" to R.string.ui_82,
"Papier" to R.string.ui_83,
"Lichtgroen" to R.string.ui_84,
"Lichtgeel" to R.string.ui_85,
"Lichtblauw" to R.string.ui_86,
"Getalnotatie" to R.string.ui_87,
"Automatisch" to R.string.ui_88,
"Twee decimalen" to R.string.ui_89,
"Percentage" to R.string.ui_90,
"Som" to R.string.ui_91,
"Formule" to R.string.ui_92,
"Celadres" to R.string.ui_93,
"Celinhoud" to R.string.ui_94,
"Openen" to R.string.ui_95,
"Nieuw bestand" to R.string.ui_96,
"Nieuwe map" to R.string.ui_97,
"Android-app toevoegen" to R.string.ui_98,
"App-snelkoppeling toevoegen" to R.string.ui_99,
"Verplaatsen naar…" to R.string.ui_100,
"Naam wijzigen…" to R.string.ui_101,
"Naam wijzigen" to R.string.ui_102,
"Bovenliggende map" to R.string.ui_103,
"Map openen" to R.string.ui_104,
"Word-document" to R.string.ui_105,
"Sheet-werkblad" to R.string.ui_106,
"Nieuw Word-document" to R.string.ui_107,
"Nieuw Sheet-werkblad" to R.string.ui_108,
"Vul een naam in" to R.string.ui_109,
"Nieuwe feedback" to R.string.ui_110,
"Screenshot bijvoegen" to R.string.ui_111,
"Wat kan beter?" to R.string.ui_112,
"Vul feedback in" to R.string.ui_113,
"Feedback bewerken" to R.string.ui_114,
"Afgehandeld" to R.string.ui_115,
"Feedback verwijderen?" to R.string.ui_116,
"Synchroniseren" to R.string.ui_117,
"Gesprekken" to R.string.ui_118,
"Nieuw" to R.string.ui_119,
"Bronnen" to R.string.ui_120,
"Details" to R.string.ui_121,
"Nieuw gesprek" to R.string.ui_122,
"Gesprek kiezen" to R.string.ui_123,
"Zoeken in gesprek" to R.string.ui_124,
"Tab sluiten" to R.string.ui_125,
"Volgende tab" to R.string.ui_126,
"Vorige tab" to R.string.ui_127,
"Indeling…" to R.string.ui_128,
"Vastzetten / losmaken" to R.string.ui_129,
"Collecties…" to R.string.ui_130,
"Server instellen…" to R.string.ui_131,
"Stop agent" to R.string.ui_132,
"Open gesprekken" to R.string.ui_133,
"Recent" to R.string.ui_134,
"Alle gesprekken" to R.string.ui_135,
"Tabs boven" to R.string.ui_136,
"Tabs links" to R.string.ui_137,
"Tabs verborgen" to R.string.ui_138,
"Tabpositie" to R.string.ui_139,
"Gesprekslijst links" to R.string.ui_140,
"Altijd zichtbaar" to R.string.ui_141,
"Oproepbaar" to R.string.ui_142,
"Breedte zijpaneel" to R.string.ui_143,
"Naam collectie" to R.string.ui_144,
"Nieuwe collectie" to R.string.ui_145,
"Maken" to R.string.ui_146,
"Gereed" to R.string.ui_147,
"Eigen server" to R.string.ui_148,
"Apparaattoken" to R.string.ui_149,
"Bron of profiel kiezen" to R.string.ui_150,
"Exacte ID…" to R.string.ui_151,
"Bestaande sessie-ID" to R.string.ui_152,
"Exacte ontvanger of kanaal-ID" to R.string.ui_153,
"Naam, bron of profiel…" to R.string.ui_154,
"Zoek tekst in geladen berichten" to R.string.ui_155,
"Zoek" to R.string.ui_156,
"Alles tonen" to R.string.ui_157,
"App-balk beheren" to R.string.dock_0,
"Aan app-balk toevoegen" to R.string.dock_1,
"Toegevoegd aan app-balk" to R.string.dock_2,
"Uit app-balk verwijderen" to R.string.dock_3,
"Snelkoppeling niet beschikbaar" to R.string.dock_4,
"Alleen snelkoppelingen; System blijft altijd bereikbaar." to R.string.dock_5,
"App-balk items" to R.string.dock_6,
"Toevoegen" to R.string.dock_7,
"Omhoog" to R.string.dock_8,
"Omlaag" to R.string.dock_9,
"Standaard herstellen" to R.string.dock_10,
"Standaard herstellen?" to R.string.dock_11,
"Alleen de indeling van de app-balk wordt hersteld." to R.string.dock_12,
"Applicatie" to R.string.dock_13,
"Android-app" to R.string.dock_14,
"Document" to R.string.dock_15,
"Geen items beschikbaar" to R.string.dock_16,
"Android-apps laden…" to R.string.dock_17,
"Android-apps laden mislukt" to R.string.dock_18,
"Kies een app of een Word/Sheet-document" to R.string.dock_19)
 private val catalog by lazy{ids+LocaleCatalog.ids}
 private var resourceLocale=""
 private var selectedResources:android.content.res.Resources?=null
 private var englishSources:Map<String,String>?=null
 private fun sources():Map<String,String>{englishSources?.let{return it};val c=base?:return emptyMap();val en=c.createConfigurationContext(Configuration(c.resources.configuration).apply{setLocale(Locale.ENGLISH)});return catalog.entries.associate{en.getString(it.value) to it.key}.also{englishSources=it}}
 fun init(context:Context){UiStyle.init(context);val next=context.applicationContext;if(base!==next){base?.getSharedPreferences("global",0)?.unregisterOnSharedPreferenceChangeListener(listener);base=next;selectedResources=null;englishSources=null;next.getSharedPreferences("global",0).registerOnSharedPreferenceChangeListener(listener)}}
 fun resources():android.content.res.Resources?{val c=base?:return null;val chosen=locale();if(selectedResources==null||resourceLocale!=chosen.toLanguageTag()){resourceLocale=chosen.toLanguageTag();selectedResources=c.createConfigurationContext(Configuration(c.resources.configuration).apply{setLocale(chosen)}).resources};return selectedResources}
 fun resource(id:Int,vararg args:Any):String=resources()?.getString(id,*args)?:""
 fun plural(id:Int,count:Int,vararg args:Any):String=resources()?.getQuantityString(id,count,*args)?:count.toString()
 fun count(kind:String,count:Int):String{val id=when(kind){"email_cached"->R.plurals.email_cached;"email_synced"->R.plurals.email_synced;"chat_directory"->R.plurals.chat_directory;"pairing_pending"->R.plurals.pairing_pending;else->return count.toString()};return plural(id,count,count)}
 private val ownedErrors=setOf("Deze Android-app is niet meer beschikbaar. Je kunt de snelkoppeling verwijderen en opnieuw toevoegen.","Deze agenda heeft een vaste naam.","Selecteer een cel onder de getallen die je wilt optellen.","Schakel eerst schrijfrechten voor deze kalender in.","Schrijven is niet toegestaan voor deze kalender.","De oorspronkelijke afspraak is verwijderd. Maak zo nodig een nieuwe afspraak.","Kalenderbron is niet meer beschikbaar","Ongeldig tijdstip","De duur moet groter zijn dan nul","Dit tijdstip bestaat niet door de overgang naar zomertijd","Vul een setnaam in","Threads zijn niet beschikbaar voor dit gesprek.","Deze bron biedt voor de geladen berichten geen threads aan.","Geen oudere berichten beschikbaar bij deze bron.","Dit gesprek is geen agentsessie.","Versturen is niet toegestaan voor deze bron.","Er zijn nog geen bronnen ingesteld op de server.","Gebruik HTTPS (HTTP alleen lokaal).","Gebruik een geldige HTTPS-server","Ongeldige URL","Vul het apparaattoken in","Serverinstelling kon niet worden opgeslagen","Verbinding mislukt","Ongeldige server","Lokale opslag","Opslagfout","Ongeldige gesprekspagina","Ongeldige vervolgpaginacursor","Herhaalde of ongeldige vervolgpaginacursor","Te veel gesprekspagina’s; lijst is nog onvolledig","Gesprek hoort bij een andere bron","Verzendbewijs hoort bij een ander bericht","Onbekende verzendstatus","Deze server biedt nog geen dataset-identiteit. Werk de server eerst bij.","Deze server ondersteunt Office-sync nog niet","Server hersteld of verplaatst: controleer de binding via Eigen server","Android-apps laden mislukt","Apps konden niet worden geladen","Screenshot te groot","Geen bewaard feedbackconcept","Feedback-protocol 1 vereist; notities blijven in de wachtrij","Feedbackantwoord te groot","Ongeldig feedbackantwoord","Verbindingsgegevens niet beschikbaar","Feedbackstatus kon niet worden bewaard","Ontbrekend of extra feedbackbewijs","Feedbackbewijs hoort bij een andere actie","Uploadbewijs hoort bij een andere feedbackafbeelding","Event exceeds limit","Event stream ended","Invalid change","Invalid event cursor","Invalid event stream","Invalid heartbeat","Invalid state","Line exceeds limit","Response exceeds limit","Unknown event type")
 fun errorText(raw:String):String{
  val http=Regex("^Serverfout ([0-9]+)$").matchEntire(raw);if(http!=null)return format("Serverfout %1\$s",http.groupValues[1])
  val invalid="Ongeldig serverantwoord: ";if(raw.startsWith(invalid))return format("Ongeldig serverantwoord: %1\$s",raw.removePrefix(invalid))
  val native="Native library niet beschikbaar: ";if(raw.startsWith(native))return format("Native library niet beschikbaar: %1\$s",raw.removePrefix(native))
  if(raw.startsWith("Feedback receipt: ")&&raw.endsWith("; queued operation retained"))return format("Feedbackantwoord: %1\$s; actie blijft in de wachtrij",raw.removePrefix("Feedback receipt: ").removeSuffix("; queued operation retained"))
  val source=if(raw in ownedErrors)raw else sources()[raw]?.takeIf{it in ownedErrors};return source?.let{ text(it) }?:raw
 }

 fun format(source:String,vararg args:Any):String=if(args.isEmpty())text(source)else try{String.format(locale(),text(source),*args)}catch(_:java.util.IllegalFormatException){text(source)}
 fun date(date:java.time.LocalDate,style:java.time.format.FormatStyle=java.time.format.FormatStyle.MEDIUM)=date.format(java.time.format.DateTimeFormatter.ofLocalizedDate(style).withLocale(locale()))
 fun time(millis:Long)=time(millis,java.text.DateFormat.SHORT)
 fun time(millis:Long,style:Int)=java.text.DateFormat.getTimeInstance(style,locale()).format(java.util.Date(millis))
 fun dateTime(millis:Long)=java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM,java.text.DateFormat.SHORT,locale()).format(java.util.Date(millis))
 fun timestamp(raw:String):String=try{dateTime(java.time.Instant.parse(raw).toEpochMilli())}catch(_:Exception){raw}

 fun locale():Locale{val c=base?:return Locale.ENGLISH;return when(c.getSharedPreferences("global",0).getString("language","system")){"nl"->Locale.forLanguageTag("nl-NL");"en"->Locale.ENGLISH;else->android.content.res.Resources.getSystem().configuration.locales[0].let{if(it.language=="nl")Locale.forLanguageTag("nl-NL")else Locale.ENGLISH}}}
 fun text(source:String):String{if(base==null)return source;val key=catalog[source]?:sources()[source]?.let{catalog[it]};if(key!=null)return resources()!!.getString(key);val split=source.indexOf(" (");return if(split>0)text(source.substring(0,split))+source.substring(split)else source}
 fun commandKey(label:String):String{val source=label.substringBefore(" ·");return if(catalog.containsKey(source))source else sources()[source]?:source}
 fun bind(view:TextView,source:String){view.textUi(source)}
 fun refresh(){if(Looper.myLooper()!=Looper.getMainLooper()){main.post{refresh()};return};selectedResources=null;bindings.removeAll{it.get()==null};bindings.mapNotNull{it.get()}.toList().forEach{refreshView(it)}}
 fun setLanguage(context:Context,language:String){require(language in listOf("en","nl","system"));init(context);context.getSharedPreferences("global",0).edit().putString("language",language).commit()}
 fun choose(context:Context){val prefs=context.getSharedPreferences("global",0);EpocDialogBuilder(context).titleUi("Taal").singleChoiceUi(arrayOf("Android volgen","Nederlands","English"),listOf("system","nl","en").indexOf(prefs.getString("language","system"))){dialog,n->setLanguage(context,listOf("system","nl","en")[n]);dialog.dismiss()}.showUi()}

}
object GlobalSettings{
 var server:((Context)->Unit)?=null
 var update:((Context)->Unit)?=null
 var sprints:((Context)->Unit)?=null
 fun show(context:Context){EpocDialogBuilder(context).titleUi("Instellingen").itemsUi({arrayOf(Ui.text("Taal"),UiStyle.label("Appearance","Uiterlijk"),Ui.text("Eigen server"),UiStyle.label("App update","App bijwerken"),Ui.text("Global Alt"),"Android")}){_,n->when(n){0->Ui.choose(context);1->UiStyle.choose(context);2->server?.invoke(context);3->update?.invoke(context);4->globalAlt(context);else->context.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))}}.showUi()}
 private fun globalAlt(context:Context){
  val component=android.content.ComponentName(context.packageName,"nl.tader.suite.GlobalAltAccessibilityService").flattenToString()
  val enabled=android.provider.Settings.Secure.getString(context.contentResolver,android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty().split(':').any{it.equals(component,true)}
  val dutch=Ui.locale().language=="nl"
  val state=if(enabled){if(dutch)"Ingeschakeld" else "On"}else{if(dutch)"Uitgeschakeld" else "Off"}
  val detail=if(dutch)"Status: $state. Schakel Pocket Office in bij Android → Toegankelijkheid → Geïnstalleerde apps. De service leest geen scherminhoud. Een enkele Alt-toets opent de app-balk; dubbel tikken wisselt van app. Toetsen blijven ook naar de actieve app gaan, zodat Alt-sneltoetsen blijven werken; een losse Alt-toets kan daar ook een actie starten." else "Status: $state. Enable Pocket Office under Android → Accessibility → Installed apps. The service does not read screen content. A single Alt tap opens the app bar; a double tap switches apps. Keys continue to the active app so Alt shortcuts keep working; a bare Alt may also trigger an action there."
  EpocDialogBuilder(context).titleUi(if(dutch)"Alt overal gebruiken" else "Use Alt globally").messageUi(detail).negativeUi("Sluiten",null).positiveUi(if(dutch)"Toegankelijkheidsinstellingen" else "Accessibility settings"){_,_->context.startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))}.showUi()
 }
}
