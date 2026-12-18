package io.github.lifeofaitor.kitapagon.core.packageformat

import io.github.lifeofaitor.kitapagon.core.language.AppLanguage
import io.kotest.property.Arb
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The examples are among the most common in the packages of Madrid and Gipuzkoa of 2026-12-03.
class OpeningHoursTest {
    @Test
    fun alwaysOpen() {
        assertEquals("Todos los días, las 24 horas", inSpanish("24/7"))
        assertEquals("De lunes a viernes, las 24 horas", inSpanish("Mo-Fr 00:00-24:00"))
    }

    @Test
    fun daysAndHours() {
        assertEquals("De lunes a sábado, de 9:30 a 21:30", inSpanish("Mo-Sa 09:30-21:30"))
        assertEquals("Todos los días, de 9:00 a 21:00", inSpanish("Mo-Su 09:00-21:00"))
        assertEquals("Todos los días, de 9:00 a 21:00", inSpanish("09:00-21:00"))
        assertEquals("Lunes, miércoles y viernes, de 10:00 a 12:00", inSpanish("Mo,We,Fr 10:00-12:00"))
    }

    @Test
    fun severalRulesGoOnePerLine() {
        assertEquals(
            "De lunes a viernes, de 9:30 a 13:45 y de 17:00 a 20:00\nSábados, de 10:00 a 13:45",
            inSpanish("Mo-Fr 09:30-13:45, 17:00-20:00; Sa 10:00-13:45"),
        )
        assertEquals(
            "De lunes a viernes, de 8:00 a 22:00\nSábados, de 9:00 a 15:00\nDomingos, cerrado",
            inSpanish("Mo-Fr 08:00-22:00; Sa 09:00-15:00; Su off"),
        )
        assertEquals(
            "De lunes a viernes, de 8:00 a 21:30\nSábados y domingos, cerrado",
            inSpanish("Mo-Fr 08:00-21:30; Sa-Su off"),
        )
    }

    @Test
    fun holidaysGoLast() {
        assertEquals("Todos los días y festivos, de 9:30 a 21:30", inSpanish("Mo-Su,PH 09:30-21:30"))
        assertEquals("Todos los días y festivos, de 9:30 a 21:30", inSpanish("PH,Mo-Su 09:30-21:30"))
        assertEquals("Domingos y festivos, cerrado", inSpanish("Su,PH off"))
    }

    @Test
    fun aPeriodOfTheYear() {
        assertEquals(
            "Del 15 de junio al 15 de septiembre: de lunes a viernes, de 9:30 a 13:45 y de 17:30 a 20:30\n" +
                "Sábados, de 10:00 a 13:45",
            inSpanish("Jun 15-Sep 15: Mo-Fr 09:30-13:45,17:30-20:30; Sa 10:00-13:45"),
        )
    }

    @Test
    fun inBasque() {
        assertEquals("Egunero: 24 orduz", inBasque("24/7"))
        assertEquals("Egunero: 9:00-21:00", inBasque("09:00-21:00"))
        assertEquals("Astelehenetan, asteazkenetan eta ostiraletan: 10:00-12:00", inBasque("Mo,We,Fr 10:00-12:00"))
        assertEquals(
            "Astelehenetik ostiralera: 9:30-13:45 eta 17:00-20:00\nLarunbatetan: 10:00-13:45\nIgandeetan: itxita",
            inBasque("Mo-Fr 09:30-13:45, 17:00-20:00; Sa 10:00-13:45; Su off"),
        )
        assertEquals("Egunero eta jaiegunetan: 9:30-21:30", inBasque("PH,Mo-Su 09:30-21:30"))
        assertEquals(
            "Ekainaren 15etik irailaren 15era, astelehenetik ostiralera: 9:30-13:45",
            inBasque("Jun 15-Sep 15: Mo-Fr 09:30-13:45"),
        )
    }

    // A translation that loses or changes an hour would send someone to a closed pharmacy.
    @Test
    fun everyLanguageKeepsTheHours() {
        val written = "Mo-Th 09:05-13:45,17:00-20:30; Fr,PH 10:15-24:00; Su off"
        val hours = listOf("9:05", "13:45", "17:00", "20:30", "10:15", "24:00")

        AppLanguage.entries.forEach { language ->
            val described = OpeningHours.describe(written, language)
            assertEquals(hours, Regex("""\d{1,2}:\d{2}""").findAll(described).map { it.value }.toList())
        }
    }

    @Test
    fun whatItDoesNotUnderstandStaysAsWritten() {
        listOf(
            "Mo-Fr 09:30-14:00, 17:30-20:30, Sa 10:00-14:00",
            "Mo-Fr 09:00-14:00 \"cita previa\"",
            "sunrise-sunset",
            "Mo-Fr",
            "Mo-Fr 25:00-26:00",
            "Feb 30-Mar 1: 10:00-12:00",
            "Mo-Fr 9:00-14:00",
            "We[1] 10:00-12:00",
            ";",
            "",
        ).forEach { openingHours ->
            AppLanguage.entries.forEach { language ->
                assertEquals(openingHours, OpeningHours.describe(openingHours, language))
            }
        }
    }

    @Test
    fun neverFailsAndNeverLosesTheText() =
        runTest {
            checkAll(Arb.string()) { openingHours ->
                AppLanguage.entries.forEach { language ->
                    val text = OpeningHours.describe(openingHours, language)
                    assertTrue(text == openingHours || text.isNotBlank())
                }
            }
        }

    private fun inSpanish(openingHours: String) = OpeningHours.describe(openingHours, AppLanguage.SPANISH)

    private fun inBasque(openingHours: String) = OpeningHours.describe(openingHours, AppLanguage.BASQUE)
}
