package nl.tader.toolkit

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fails when a translatable UI literal in an app module has no LocaleCatalog/Ui entry, so English shows Dutch.
 *  Covers Ui.text/Ui.bind/Ui.format, *Ui(...) builders, EpocCommand/cmd labels, groups and menu sections.
 *  Literals with "$" (interpolation) are skipped: those use t("nl","en") pairs. */
class CatalogCoverageTest {
 private val root=File("..").canonicalFile.takeIf{File(it,"toolkit").isDirectory}?:File(".").canonicalFile
 private val modules=listOf("toolkit","ssh","agenda","system","email","chat","word","sheet")
 // Names, brands, formats and protocol values that are the same in every language.
 private val untranslated=setOf("%1\\\$s","180 dp","Feedback","Hermes","Zoom","PgDn ›","‹ PgUp","dd-MM-yyyy / yyyy-MM-dd","deny","https://pocket.example.org")
 private val lit="\"((?:[^\"\\\\$]|\\\\.)*)\""
 private val patterns=listOf("Ui\\.text\\($lit","Ui\\.bind\\([^,()]+,\\s*$lit","\\b(?:textUi|titleUi|messageUi|descriptionUi|hintUi|errorUi)\\($lit",
  "\\b(?:negativeUi|positiveUi|neutralUi)\\($lit","\\bEpocCommand\\($lit","\\bcmd\\($lit","\\blabeled\\([^,()]+,\\s*$lit","Ui\\.format\\($lit",
  "menuPath=listOf\\($lit","group=$lit","\\bcmd\\($lit,\\s*$lit,\\s*$lit","(?:itemsUi|choicesUi|singleChoiceUi|multiChoiceUi)\\(arrayOf\\($lit").map{Regex(it)}
 private fun keys():Set<String> = listOf("Ui.kt","LocaleCatalog.kt").flatMap{f->Regex("\"((?:[^\"\\\\]|\\\\.)*)\"\\s+to\\s+R\\.string\\.").findAll(File(root,"toolkit/src/main/java/nl/tader/toolkit/$f").readText()).map{it.groupValues[1]}.toList()}.toSet()
 @Test fun everyUiLiteralHasACatalogEntry(){
  val keys=keys();assertTrue("catalog not found under $root",keys.size>300)
  val missing=sortedSetOf<String>()
  for(m in modules)File(root,"$m/src/main/java").walkTopDown().filter{it.extension=="kt"}.forEach{f->val s=f.readText()
   for(p in patterns)for(match in p.findAll(s)){
    val v=match.groupValues.drop(1).last{it.isNotEmpty()}.takeIf{p.pattern.startsWith("\\bcmd\\(")&&match.groupValues.size==4}?:match.groupValues[1]
    if(v.none{it.isLetter()}||v in keys||v in untranslated)continue
    val split=v.indexOf(" (");if(split>0&&v.substring(0,split) in keys)continue
    missing+="${f.name}: $v"
   }}
  assertTrue("UI literals without a catalog entry:\n"+missing.joinToString("\n"),missing.isEmpty())
 }
}
