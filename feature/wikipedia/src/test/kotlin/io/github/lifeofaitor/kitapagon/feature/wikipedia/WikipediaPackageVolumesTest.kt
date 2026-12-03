package io.github.lifeofaitor.kitapagon.feature.wikipedia

import android.content.Context
import android.os.Environment
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowEnvironment
import java.io.File

@RunWith(AndroidJUnit4::class)
class WikipediaPackageVolumesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun withoutACardThePackagesGoToTheMemoryOfTheApp() {
        val volumes = WikipediaPackageVolumes.of(context)

        assertEquals(listOf("telefono"), volumes.map { it.id })
        assertEquals(File(context.filesDir, "wikipedia"), volumes.single().directory)
        assertEquals(false, volumes.single().isRemovable)
    }

    @Test
    fun aMountedCardIsASecondPlace() {
        val card = checkNotNull(context.getExternalFilesDirs(null).first())
        ShadowEnvironment.setExternalStorageRemovable(card, true)
        ShadowEnvironment.setExternalStorageState(card, Environment.MEDIA_MOUNTED)

        val volumes = WikipediaPackageVolumes.of(context)

        assertEquals(listOf("telefono", "tarjeta"), volumes.map { it.id })
        assertEquals(File(card, "wikipedia"), volumes.last().directory)
        assertEquals(true, volumes.last().isRemovable)
    }

    @Test
    fun aCardThatIsNotMountedIsLeftOut() {
        val card = checkNotNull(context.getExternalFilesDirs(null).first())
        ShadowEnvironment.setExternalStorageRemovable(card, true)
        ShadowEnvironment.setExternalStorageState(card, Environment.MEDIA_UNMOUNTED)

        assertEquals(listOf("telefono"), WikipediaPackageVolumes.of(context).map { it.id })
    }
}
