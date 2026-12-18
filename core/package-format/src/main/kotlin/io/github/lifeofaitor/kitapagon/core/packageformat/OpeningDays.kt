package io.github.lifeofaitor.kitapagon.core.packageformat

import io.github.lifeofaitor.kitapagon.core.language.AppLanguage
import io.github.lifeofaitor.kitapagon.core.language.periodOf
import java.time.DayOfWeek
import java.time.Month
import java.time.MonthDay

/** The days and the periods of the year of the opening hours of OpenStreetMap, in the language of the app. */
internal class OpeningDays(
    private val words: OpeningHoursWords,
    private val language: AppLanguage,
) {
    // Holidays go last whatever their place, so that "PH,Mo-Su" reads as "todos los días y festivos".
    fun daysOf(selector: String): String? {
        val parts = selector.split(',').map { daysOfPart(it) ?: return null }
        val (holidays, days) = parts.partition { it == listOf(words.holidays) }
        return words.list((days + holidays).flatten())
    }

    /** A period such as "Jun 15-Sep 15". */
    fun periodOf(period: String): String? {
        val dates =
            DATE_RANGE
                .matchEntire(period)
                ?.groupValues
                ?.drop(1)
                ?.map(::dateOf)
        return dates?.let { (from, to) -> if (from != null && to != null) periodOf(from, to, language) else null }
    }

    private fun daysOfPart(part: String): List<String>? {
        val from = WEEKDAYS.indexOf(part.substringBefore('-'))
        val to = WEEKDAYS.indexOf(part.substringAfter('-'))
        return when {
            part == "PH" -> listOf(words.holidays)
            part == "Mo-Su" -> listOf(words.everyDay)
            from < 0 || to < 0 -> null
            from == to -> listOf(words.onDay(DayOfWeek.entries[from]))
            (from + 1) % WEEKDAYS.size == to -> listOf(from, to).map { words.onDay(DayOfWeek.entries[it]) }
            else -> listOf(words.dayRange(DayOfWeek.entries[from], DayOfWeek.entries[to]))
        }
    }

    private fun dateOf(date: String): MonthDay? {
        val month = Month.entries.getOrNull(MONTHS.indexOf(date.substringBefore(' ')))
        val day = date.substringAfter(' ').toIntOrNull()
        return if (month != null && day != null && day in 1..month.maxLength()) MonthDay.of(month, day) else null
    }

    private companion object {
        val DATE_RANGE = Regex("""([A-Z][a-z]{2} \d{1,2})-([A-Z][a-z]{2} \d{1,2})""")
        val WEEKDAYS = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
        val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    }
}
