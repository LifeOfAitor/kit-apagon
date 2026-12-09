package io.github.lifeofaitor.kitapagon.core.ui.system

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class SystemSettingsTest {
    private val application = ApplicationProvider.getApplicationContext<Application>()

    // Starting a screen no activity answers fails as on a real phone.
    @Before
    fun checkThatEachScreenExists() {
        shadowOf(application).checkActivities(true)
    }

    @Test
    fun opensTheScreenAskedFor() {
        settingsScreens(Settings.ACTION_BLUETOOTH_SETTINGS, Settings.ACTION_SETTINGS)

        openSettings(application, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))

        assertEquals(Settings.ACTION_BLUETOOTH_SETTINGS, shadowOf(application).nextStartedActivity.action)
    }

    @Test
    fun withoutThatScreenItOpensTheGeneralSettings() {
        settingsScreens(Settings.ACTION_SETTINGS)

        openSettings(application, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))

        assertEquals(Settings.ACTION_SETTINGS, shadowOf(application).nextStartedActivity.action)
    }

    @Test
    fun withoutAnySettingsItDoesNothing() {
        openSettings(application, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))

        assertNull(shadowOf(application).nextStartedActivity)
    }

    @Test
    fun opensTheSettingsOfThisApp() {
        settingsScreens(Settings.ACTION_SETTINGS)
        settingsScreens(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, dataScheme = "package")

        openAppSettings(application)

        val opened = shadowOf(application).nextStartedActivity
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, opened.action)
        assertEquals("package:${application.packageName}", opened.dataString)
    }

    private fun settingsScreens(
        vararg actions: String,
        dataScheme: String? = null,
    ) {
        val packageManager = shadowOf(application.packageManager)
        val settings = ComponentName("com.android.settings", "com.android.settings.Settings")
        packageManager.addActivityIfNotPresent(settings)
        actions.forEach { action ->
            val filter =
                IntentFilter(action).apply {
                    addCategory(Intent.CATEGORY_DEFAULT)
                    dataScheme?.let(::addDataScheme)
                }
            packageManager.addIntentFilterForActivity(settings, filter)
        }
    }
}
