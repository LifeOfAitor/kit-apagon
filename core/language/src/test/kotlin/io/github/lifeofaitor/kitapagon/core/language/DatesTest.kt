package io.github.lifeofaitor.kitapagon.core.language

import io.kotest.property.Arb
import io.kotest.property.arbitrary.localDate
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import java.time.Month
import java.time.MonthDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DatesTest {
    @Test
    fun writesTheDateAsItIsReadInSpanish() {
        assertEquals("2 de diciembre de 2026", longDateOf("2026-12-02", AppLanguage.SPANISH))
        assertEquals("28 de febrero de 2027", longDateOf("2027-02-28", AppLanguage.SPANISH))
    }

    @Test
    fun writesTheDateAsItIsReadInBasque() {
        assertEquals("2026ko abenduaren 2a", longDateOf("2026-12-02", AppLanguage.BASQUE))
        assertEquals("2025eko apirilaren 28a", longDateOf("2025-04-28", AppLanguage.BASQUE))
        assertEquals("2026ko abenduaren 11", longDateOf("2026-12-11", AppLanguage.BASQUE))
        assertEquals("2027ko urtarrilaren 31", longDateOf("2027-01-31", AppLanguage.BASQUE))
    }

    @Test
    fun leavesOutWhatIsNotADate() =
        runTest {
            AppLanguage.entries.forEach { language ->
                listOf("2026-13-45", "diciembre", "2026-12", "").forEach { assertNull(longDateOf(it, language)) }
                checkAll(Arb.string()) { text -> longDateOf(text, language) }
            }
        }

    @Test
    fun everyDateKeepsItsDayAndItsYearInEveryLanguage() =
        runTest {
            checkAll(Arb.localDate()) { date ->
                AppLanguage.entries.forEach { language ->
                    val written = assertNotNull(longDateOf(date.toString(), language))
                    val figures = Regex("""\d+""").findAll(written).map { it.value.toInt() }.toSet()
                    assertEquals(setOf(date.dayOfMonth, date.year), figures)
                }
            }
        }

    @Test
    fun everyMonthHasItsOwnNameInEveryLanguage() {
        AppLanguage.entries.forEach { language ->
            val names = Month.entries.map { month -> longDateOf("2026-%02d-01".format(month.value), language) }
            assertEquals(Month.entries.size, names.toSet().size)
        }
    }

    @Test
    fun writesAPeriodOfTheYear() {
        val from = MonthDay.of(Month.JUNE, 15)
        val to = MonthDay.of(Month.SEPTEMBER, 14)

        assertEquals("del 15 de junio al 14 de septiembre", periodOf(from, to, AppLanguage.SPANISH))
        assertEquals("ekainaren 15etik irailaren 14ra", periodOf(from, to, AppLanguage.BASQUE))
        assertTrue(AppLanguage.entries.all { periodOf(to, from, it).isNotBlank() })
    }
}
