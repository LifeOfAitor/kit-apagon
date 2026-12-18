package io.github.lifeofaitor.kitapagon.feature.packages

import android.app.Notification
import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ForegroundInfo
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadableEssential
import io.github.lifeofaitor.kitapagon.core.packageformat.essentialWikipedia
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * On a phone in French and Basque the notifications are in Basque, like the screens, although the libraries have texts
 * in French. In the app it is the web view of the Wikipedia that adds them (decision 0029).
 */
@RunWith(AndroidJUnit4::class)
class DownloadNotificationLanguageTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun startWithAPhoneInFrenchAndBasque() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        val resources = context.resources
        val configuration = Configuration(resources.configuration)
        configuration.setLocales(LocaleList.forLanguageTags("fr-FR,eu-ES"))
        @Suppress("DEPRECATION")
        resources.updateConfiguration(configuration, resources.displayMetrics)
    }

    @After
    fun closeTheDatabaseOfWorkManager() {
        WorkManagerTestInitHelper.closeWorkDatabase()
    }

    @Test
    fun theOneOfAMapIsInBasque() {
        val worker =
            TestListenableWorkerBuilder
                .from(context, PackageDownloadWorker::class.java)
                .setInputData(WorkManagerPackageDownloads.inputOf(downloadableIrun()))
                .setWorkerFactory(PackageDownloadWorkerFactory { _, _ -> error("Nothing is downloaded") })
                .build()

        assertEquals(listOf("Mapa deskargatzen: Irun", "Utzi"), textsOf(worker.getForegroundInfo()))
    }

    @Test
    fun theOneOfTheWikipediaIsInBasque() {
        val target = DownloadableEssential(essentialWikipedia(), listOf("https://example.org/a.zim"))
        val worker =
            TestListenableWorkerBuilder
                .from(context, EssentialWikipediaWorker::class.java)
                .setInputData(EssentialWikipediaWorker.inputOf(target))
                .setWorkerFactory(EssentialWikipediaWorkerFactory { _, _ -> error("Nothing is downloaded") })
                .build()

        assertEquals(listOf("Oinarrizko Wikipedia deskargatzen", "Utzi"), textsOf(worker.getForegroundInfo()))
    }

    private fun textsOf(foreground: ForegroundInfo): List<String?> =
        foreground.notification.run {
            listOf(extras.getString(Notification.EXTRA_TITLE), actions.single().title.toString())
        }
}
