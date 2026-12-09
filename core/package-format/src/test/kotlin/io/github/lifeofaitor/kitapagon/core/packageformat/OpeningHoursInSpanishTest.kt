package io.github.lifeofaitor.kitapagon.core.packageformat

import io.kotest.property.Arb
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// The examples are among the most common in the packages of Madrid and Gipuzkoa of 2026-12-03.
class OpeningHoursInSpanishTest {
    @Test
    fun alwaysOpen() {
        assertEquals("Todos los días, las 24 horas", OpeningHoursInSpanish.of("24/7"))
        assertEquals("De lunes a viernes, las 24 horas", OpeningHoursInSpanish.of("Mo-Fr 00:00-24:00"))
    }

    @Test
    fun daysAndHours() {
        assertEquals("De lunes a sábado, de 9:30 a 21:30", OpeningHoursInSpanish.of("Mo-Sa 09:30-21:30"))
        assertEquals("Todos los días, de 9:00 a 21:00", OpeningHoursInSpanish.of("Mo-Su 09:00-21:00"))
        assertEquals("Todos los días, de 9:00 a 21:00", OpeningHoursInSpanish.of("09:00-21:00"))
        assertEquals("Lunes, miércoles y viernes, de 10:00 a 12:00", OpeningHoursInSpanish.of("Mo,We,Fr 10:00-12:00"))
    }

    @Test
    fun severalRulesGoOnePerLine() {
        assertEquals(
            "De lunes a viernes, de 9:30 a 13:45 y de 17:00 a 20:00\nSábados, de 10:00 a 13:45",
            OpeningHoursInSpanish.of("Mo-Fr 09:30-13:45, 17:00-20:00; Sa 10:00-13:45"),
        )
        assertEquals(
            "De lunes a viernes, de 8:00 a 22:00\nSábados, de 9:00 a 15:00\nDomingos, cerrado",
            OpeningHoursInSpanish.of("Mo-Fr 08:00-22:00; Sa 09:00-15:00; Su off"),
        )
        assertEquals(
            "De lunes a viernes, de 8:00 a 21:30\nSábados y domingos, cerrado",
            OpeningHoursInSpanish.of("Mo-Fr 08:00-21:30; Sa-Su off"),
        )
    }

    @Test
    fun holidaysGoLast() {
        assertEquals("Todos los días y festivos, de 9:30 a 21:30", OpeningHoursInSpanish.of("Mo-Su,PH 09:30-21:30"))
        assertEquals("Todos los días y festivos, de 9:30 a 21:30", OpeningHoursInSpanish.of("PH,Mo-Su 09:30-21:30"))
        assertEquals("Domingos y festivos, cerrado", OpeningHoursInSpanish.of("Su,PH off"))
    }

    @Test
    fun aPeriodOfTheYear() {
        assertEquals(
            "Del 15 de junio al 15 de septiembre: de lunes a viernes, de 9:30 a 13:45 y de 17:30 a 20:30\n" +
                "Sábados, de 10:00 a 13:45",
            OpeningHoursInSpanish.of("Jun 15-Sep 15: Mo-Fr 09:30-13:45,17:30-20:30; Sa 10:00-13:45"),
        )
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
        ).forEach { openingHours -> assertEquals(openingHours, OpeningHoursInSpanish.of(openingHours)) }
    }

    @Test
    fun neverFailsAndNeverLosesTheText() =
        runTest {
            checkAll(Arb.string()) { openingHours ->
                val text = OpeningHoursInSpanish.of(openingHours)
                assertTrue(text == openingHours || text.isNotBlank())
            }
        }
}
