package io.github.lifeofaitor.kitapagon.core.ui.text

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private val LONG_SPANISH_DATE = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-ES"))
private val SPANISH_MONTH = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("es-ES"))

/**
 * The date of the data of a package as people read it, such as "2 de diciembre de 2026" for
 * 2026-12-02 (decision 0017). Null for a value that is not a date, so the screen leaves it out.
 */
fun spanishLongDateOf(isoDate: String): String? =
    try {
        LocalDate.parse(isoDate).format(LONG_SPANISH_DATE)
    } catch (expectedForValuesThatAreNotDates: DateTimeParseException) {
        null
    }

/** A month as people read it, such as "octubre de 2026" for 2026-10. Null for a value that is not a month. */
fun spanishMonthOf(isoMonth: String): String? =
    try {
        YearMonth.parse(isoMonth).format(SPANISH_MONTH)
    } catch (expectedForValuesThatAreNotMonths: DateTimeParseException) {
        null
    }
