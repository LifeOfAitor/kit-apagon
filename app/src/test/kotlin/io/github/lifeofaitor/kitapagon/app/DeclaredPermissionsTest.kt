package io.github.lifeofaitor.kitapagon.app

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Checks the final, merged manifest: libraries must not add permissions the app does not use. */
@RunWith(AndroidJUnit4::class)
class DeclaredPermissionsTest {
    // The map shows where the phone is on every version, and Android 12 requires both together (decision 0025).
    @Test
    fun theAppDeclaresThePreciseAndTheApproximateLocationOnEveryVersion() {
        val declaredPermissions = declaredPermissions()

        assertTrue(declaredPermissions.contains(Manifest.permission.ACCESS_FINE_LOCATION))
        assertTrue(declaredPermissions.contains(Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    // The privacy policy lists every permission of the app, so a library cannot add one unnoticed.
    @Test
    fun theAppDeclaresOnlyThePermissionsItsPrivacyPolicyExplains() {
        val upToAndroid11 =
            setOf(
                "android.permission.BLUETOOTH",
                "android.permission.BLUETOOTH_ADMIN",
            )
        val explained =
            setOf(
                Manifest.permission.INTERNET,
                Manifest.permission.ACCESS_NETWORK_STATE,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.FOREGROUND_SERVICE,
                "android.permission.FOREGROUND_SERVICE_DATA_SYNC",
                Manifest.permission.WAKE_LOCK,
                Manifest.permission.RECEIVE_BOOT_COMPLETED,
                "android.permission.BLUETOOTH_SCAN",
                "android.permission.BLUETOOTH_ADVERTISE",
                "android.permission.BLUETOOTH_CONNECT",
                "android.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE",
                "android.permission.POST_NOTIFICATIONS",
            ) + if (Build.VERSION.SDK_INT <= ANDROID_11) upToAndroid11 else emptySet()
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val ownToTheApp = "${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"

        assertEquals(explained, declaredPermissions() - ownToTheApp)
    }

    @Test
    fun theMeshServiceSaysItKeepsAConnectedDeviceAndIsNotExported() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val service =
            context.packageManager.getServiceInfo(
                ComponentName(context, "io.github.lifeofaitor.kitapagon.feature.mesh.MeshService"),
                0,
            )

        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE, service.foregroundServiceType)
        assertFalse(service.exported)
    }

    private companion object {
        const val ANDROID_11 = 30
    }

    private fun declaredPermissions(): Set<String> {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        return packageInfo.requestedPermissions.orEmpty().toSet()
    }
}
