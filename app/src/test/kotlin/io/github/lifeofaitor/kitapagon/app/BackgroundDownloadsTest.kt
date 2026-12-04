package io.github.lifeofaitor.kitapagon.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.startup.InitializationProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.testing.TestListenableWorkerBuilder
import io.github.lifeofaitor.kitapagon.feature.packages.EssentialWikipediaWorker
import io.github.lifeofaitor.kitapagon.feature.packages.PackageDownloadWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Checks the final, merged manifest for what the background downloads need (decisions 0017 and 0022). */
@RunWith(AndroidJUnit4::class)
class BackgroundDownloadsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    // The builder of the test asks the factory of the app first; without it, it could not create these jobs.
    @Test
    fun workManagerCreatesBothDownloadJobsWithTheFactoryOfTheApp() {
        val factory = (context as KitApagonApplication).workManagerConfiguration.workerFactory
        val jobs = listOf(PackageDownloadWorker::class.java, EssentialWikipediaWorker::class.java)

        jobs.forEach { job ->
            val created = TestListenableWorkerBuilder.from(context, job).setWorkerFactory(factory).build()
            assertTrue(job.isInstance(created))
        }
    }

    // The automatic start would use a factory that cannot create the download job.
    @Test
    fun workManagerDoesNotStartWithItsDefaultConfiguration() {
        val provider =
            context.packageManager.getProviderInfo(
                ComponentName(context, InitializationProvider::class.java),
                PackageManager.GET_META_DATA,
            )

        assertFalse(provider.metaData?.containsKey("androidx.work.WorkManagerInitializer") ?: false)
    }

    @Test
    fun theDownloadServiceSaysItSynchronisesData() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
        val service =
            context.packageManager.getServiceInfo(
                ComponentName(context, "androidx.work.impl.foreground.SystemForegroundService"),
                0,
            )

        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC, service.foregroundServiceType)
        assertTrue(declaredPermissions().contains("android.permission.FOREGROUND_SERVICE_DATA_SYNC"))
    }

    private fun declaredPermissions(): Set<String> =
        context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions
            .orEmpty()
            .toSet()
}
