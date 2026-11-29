package io.github.lifeofaitor.kitapagon.feature.guide

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GuideTextsTest {
    @Test
    fun theAppCarriesTheSixTopicsOfDocsGuiaInOrderWithTheirSources() {
        val guide = GuideTexts(ApplicationProvider.getApplicationContext<Context>().assets).guide()

        assertEquals(
            listOf(
                "Prepárate antes del apagón",
                "Durante el apagón",
                "Luz y calor sin riesgos",
                "La nevera y el congelador",
                "Cuándo llamar al 112",
                "Cuando vuelve la luz",
            ),
            guide.topics.map { it.title },
        )
        assertEquals("2026-11-29", guide.sources.reviewed)
        assertEquals(10, guide.sources.sources.size)
    }
}
