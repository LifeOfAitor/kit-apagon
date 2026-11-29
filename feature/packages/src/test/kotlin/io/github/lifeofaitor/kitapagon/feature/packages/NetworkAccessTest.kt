package io.github.lifeofaitor.kitapagon.feature.packages

import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetwork

@RunWith(AndroidJUnit4::class)
class NetworkAccessTest {
    private val connectivityManager =
        ApplicationProvider.getApplicationContext<Context>().getSystemService(ConnectivityManager::class.java)

    @Test
    fun followsWhatTheSystemSaysAboutTheNetworkOfTheApp() =
        runBlocking {
            assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            val network = ShadowNetwork.newInstance(1)
            val statuses = mutableListOf<Boolean>()
            val collecting = launch { NetworkAccess(connectivityManager).isBlocked.take(3).toList(statuses) }
            while (shadowOf(connectivityManager).networkCallbacks.isEmpty()) yield()
            val callback = shadowOf(connectivityManager).networkCallbacks.single()

            callback.onBlockedStatusChanged(network, true)
            callback.onBlockedStatusChanged(network, true)
            callback.onBlockedStatusChanged(network, false)
            callback.onBlockedStatusChanged(network, true)
            collecting.join()

            assertEquals(listOf(true, false, true), statuses)
        }

    @Test
    fun withoutANetworkNothingIsBlocked() =
        runBlocking {
            assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            val network = ShadowNetwork.newInstance(1)
            val statuses = mutableListOf<Boolean>()
            val collecting = launch { NetworkAccess(connectivityManager).isBlocked.take(2).toList(statuses) }
            while (shadowOf(connectivityManager).networkCallbacks.isEmpty()) yield()
            val callback = shadowOf(connectivityManager).networkCallbacks.single()

            callback.onBlockedStatusChanged(network, true)
            callback.onLost(network)
            collecting.join()

            assertEquals(listOf(true, false), statuses)
        }

    @Test
    fun beforeAndroid10TheAppCannotKnowAndAssumesItIsNotBlocked() =
        runBlocking {
            assumeTrue(Build.VERSION.SDK_INT < Build.VERSION_CODES.Q)

            assertFalse(NetworkAccess(connectivityManager).isBlocked.first())
        }
}
