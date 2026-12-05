package nl.tader.toolkit

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import android.text.Spanned
import android.text.style.ImageSpan
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[27])
class PocketEmojiTest{
 @Test fun providerCodesAndUnknownText(){
  val data=JSONObject(RuntimeEnvironment.getApplication().assets.open("emoji_aliases.json").bufferedReader().use{it.readText()})
  val aliases=data.keys().asSequence().associateWith{data.getString(it)}
  val codes=listOf("man-shrugging","speech_balloon","handshake","rocket","hourglass_flowing_sand","hammer_and_wrench","globe_with_meridians","robot_face","bulb","zap","no_good","dart","stopwatch","clipboard","mendingheart")
  val expected=listOf("🤷‍♂️","💬","🤝","🚀","⏳","🛠️","🌐","🤖","💡","⚡","🙅","🎯","⏱️","📋","❤️‍🩹")
  assertTrue(aliases.size>1800)
  assertEquals(expected.joinToString(" "),PocketEmoji.normalize(codes.joinToString(" "){":$it:"},aliases))
  assertEquals("https://example.org/a :unknown_code: rocket 12:30",PocketEmoji.normalize("https://example.org/a :unknown_code: rocket 12:30",aliases))
 }
 @Test fun hidesSkinTonesAndRecognizesCheckWithoutChangingSource(){
  val source="👍🏽 :thumbsup::skin-tone-2: 👩🏿‍💻 :check: :medium-dark-skin-tone: :skin-tone-7:"
  val displayed=PocketEmoji.normalize(source,mapOf("thumbsup" to "👍"))
  assertEquals("👍 👍 👩‍💻 ✅  :skin-tone-7:",displayed)
  assertEquals("👍🏽 :thumbsup::skin-tone-2: 👩🏿‍💻 :check: :medium-dark-skin-tone: :skin-tone-7:",source)
  assertEquals("✅ 👍",PocketEmoji.normalize(":check: 👍🏻",emptyMap()))
 }
 @Test fun checkUsesLegibleIconWhileKeepingUnicodeText(){
  val view=PocketEmoji.view(RuntimeEnvironment.getApplication())
  PocketEmoji.bind(view,"Done :check: ✅")
  assertEquals("Done ✅ ✅",view.text.toString())
  assertEquals(2,(view.text as Spanned).getSpans(0,view.text.length,ImageSpan::class.java).size)
 }
}
