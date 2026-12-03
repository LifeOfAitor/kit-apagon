package io.github.lifeofaitor.kitapagon.app.wikipedia

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.lifeofaitor.kitapagon.core.documents.EssentialWikipediaList
import io.github.lifeofaitor.kitapagon.feature.wikipedia.BundledEssentialWikipedia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The essential Wikipedia the build puts among the assets opens in place, as the screen opens it. */
@RunWith(AndroidJUnit4::class)
class EssentialWikipediaInTheAppTest {
    private val assets = ApplicationProvider.getApplicationContext<Context>().assets

    @Test
    fun theAppOpensTheEssentialWikipediaItCarries() {
        BundledEssentialWikipedia(assets).open().use { archive ->
            val firstAid = checkNotNull(archive.entry("Primeros_auxilios"))

            assertEquals("Primeros_auxilios", archive.mainPage()?.path)
            assertEquals("spa", archive.metadata("Language"))
            assertTrue(String(archive.content(firstAid), Charsets.UTF_8).contains("Primeros auxilios"))
            assertEquals(listOf("Hipotermia"), archive.searchTitles("hipoterm", 1).map { it.title })
        }
    }

    @Test
    fun theAppCarriesTheApprovedListThatMakesTheIndex() {
        val topics = EssentialWikipediaList.topicsOf(BundledEssentialWikipedia(assets).list())

        assertEquals("Primeros auxilios y urgencias", topics.first().name)
        assertTrue(topics.first().titles.contains("Primeros auxilios"))
    }
}
