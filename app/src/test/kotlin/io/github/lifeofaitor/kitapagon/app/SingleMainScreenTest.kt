package io.github.lifeofaitor.kitapagon.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The app has one main screen however it is opened. Opened from the installer and then from its icon, or from the
 * notification of the mesh, Android piled up one more each time, until the app ran out of memory and closed (seen on
 * the emulator with Android 8, 2026-12-18).
 */
@RunWith(AndroidJUnit4::class)
class SingleMainScreenTest {
    @Test
    fun openingTheAppAgainReturnsToTheScreenAlreadyOpen() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val activity = context.packageManager.getActivityInfo(ComponentName(context, MainActivity::class.java), 0)

        assertEquals(ActivityInfo.LAUNCH_SINGLE_TASK, activity.launchMode)
    }
}
