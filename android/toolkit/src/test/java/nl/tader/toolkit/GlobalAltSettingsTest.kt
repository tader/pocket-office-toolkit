package nl.tader.toolkit

import android.app.AlertDialog
import android.os.Looper
import android.provider.Settings
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[27])
class GlobalAltSettingsTest {
    private lateinit var activity: EpocActivity
    private fun idle() = Shadows.shadowOf(Looper.getMainLooper()).idle()

    @Before fun setup() {
        activity=Robolectric.buildActivity(EpocActivity::class.java).setup().visible().get()
        Ui.setLanguage(activity,"en")
    }

    @After fun cleanup() {
        PopupRegistry.active().reversed().forEach { it.dismiss() }
        activity.finish(); idle()
    }

    @Test fun globalAltOptionExplainsKeyboardOnlyOptInAndOpensAccessibilitySettings() {
        GlobalSettings.show(activity)
        val settings=PopupRegistry.active().last() as AlertDialog
        val index=(0 until settings.listView.adapter.count).first{settings.listView.adapter.getItem(it)=="Global Alt"}
        settings.listView.performItemClick(settings.listView.getChildAt(index),index,settings.listView.adapter.getItemId(index))
        idle()

        val detail=PopupRegistry.active().last() as AlertDialog
        val message=detail.findViewById<android.widget.TextView>(android.R.id.message).text.toString()
        assertTrue(message.contains("does not read screen content"))
        assertTrue(message.contains("Alt shortcuts keep working"))
        detail.getButton(AlertDialog.BUTTON_POSITIVE).performClick(); idle()
        assertEquals(Settings.ACTION_ACCESSIBILITY_SETTINGS,Shadows.shadowOf(activity).nextStartedActivity.action)
    }
}
