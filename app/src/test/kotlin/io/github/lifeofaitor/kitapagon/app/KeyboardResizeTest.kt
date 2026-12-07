package io.github.lifeofaitor.kitapagon.app

import android.content.ComponentName
import android.content.Context
import android.view.WindowManager.LayoutParams
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The window makes room for the keyboard instead of sliding up. The screens leave that room themselves; a window that
 * also slid up hid the fixed top of the chat and left a gap above the keyboard (seen on the A51, 2026-12-07).
 */
@RunWith(AndroidJUnit4::class)
class KeyboardResizeTest {
    // The constant is deprecated for apps that read the keyboard insets with a listener of their own. Compose reads
    // them itself and its documentation still asks for adjustResize, so the test checks that value.
    @Suppress("DEPRECATION")
    @Test
    fun theWindowResizesWithTheKeyboard() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val activity = context.packageManager.getActivityInfo(ComponentName(context, MainActivity::class.java), 0)

        assertEquals(
            LayoutParams.SOFT_INPUT_ADJUST_RESIZE,
            activity.softInputMode and LayoutParams.SOFT_INPUT_MASK_ADJUST,
        )
    }
}
