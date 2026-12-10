package io.github.lifeofaitor.kitapagon.feature.guide

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    // The battery tips have no sources (decision 0026); reading them proves the copy of docs/consejos is in the app.
    @Test
    fun theAppCarriesTheBatteryTipsOfDocsConsejos() {
        val tips = GuideTexts(ApplicationProvider.getApplicationContext<Context>().assets).batteryTips()

        assertEquals("Ahorrar batería del móvil", tips.title)
        assertEquals(listOf("Antes del apagón", "Durante el apagón", "El modo avión"), tips.sections.map { it.heading })
        assertTrue(tips.sections.all { section -> section.lines.all { it.sourceIds.isEmpty() } })
    }
}
