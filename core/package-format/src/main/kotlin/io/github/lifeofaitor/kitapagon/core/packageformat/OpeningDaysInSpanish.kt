package io.github.lifeofaitor.kitapagon.core.packageformat

import java.time.Month

/** The days and the periods of the year of the opening hours of OpenStreetMap, in Spanish. */
internal object OpeningDaysInSpanish {
    // Holidays go last whatever their place, so that "PH,Mo-Su" reads as "todos los días y festivos".
    fun daysOf(selector: String): String? {
        val parts = selector.split(',').map { daysOfPart(it) ?: return null }
        val (holidays, days) = parts.partition { it == listOf(HOLIDAYS) }
        return listInSpanish((days + holidays).flatten())
    }

    /** A period such as "Jun 15-Sep 15". */
    fun periodOf(period: String): String? {
        val dates =
            DATE_RANGE
                .matchEntire(period)
                ?.groupValues
                ?.drop(1)
                ?.map(::dateOf)
        return dates?.takeIf { null !in it }?.let { (from, to) -> "del $from al $to" }
    }

    private fun daysOfPart(part: String): List<String>? {
        val from = WEEKDAYS.indexOf(part.substringBefore('-'))
        val to = WEEKDAYS.indexOf(part.substringAfter('-'))
        return when {
            part == "PH" -> listOf(HOLIDAYS)
            part == "Mo-Su" -> listOf(EVERY_DAY)
            from < 0 || to < 0 -> null
            from == to -> listOf(WEEKDAYS_IN_PLURAL[from])
            (from + 1) % WEEKDAYS.size == to -> listOf(WEEKDAYS_IN_PLURAL[from], WEEKDAYS_IN_PLURAL[to])
            else -> listOf("de ${WEEKDAYS_IN_SINGULAR[from]} a ${WEEKDAYS_IN_SINGULAR[to]}")
        }
    }

    private fun dateOf(date: String): String? {
        val month = MONTHS.indexOf(date.substringBefore(' '))
        val day = date.substringAfter(' ').toIntOrNull()
        val isValid = month >= 0 && day != null && day in 1..Month.entries[month].maxLength()
        return if (isValid) "$day de ${MONTH_NAMES[month]}" else null
    }

    private const val HOLIDAYS = "festivos"
    private val DATE_RANGE = Regex("""([A-Z][a-z]{2} \d{1,2})-([A-Z][a-z]{2} \d{1,2})""")
    private val WEEKDAYS = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
    private val WEEKDAYS_IN_SINGULAR = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")
    private val WEEKDAYS_IN_PLURAL = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábados", "domingos")
    private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val MONTH_NAMES =
        listOf(
            "enero",
            "febrero",
            "marzo",
            "abril",
            "mayo",
            "junio",
            "julio",
            "agosto",
            "septiembre",
            "octubre",
            "noviembre",
            "diciembre",
        )
}

internal const val EVERY_DAY = "todos los días"

internal fun listInSpanish(items: List<String>): String? =
    when (items.size) {
        0 -> null
        1 -> items.single()
        else -> items.dropLast(1).joinToString(", ") + " y " + items.last()
    }
