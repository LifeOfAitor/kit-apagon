package io.github.lifeofaitor.kitapagon.core.language

import java.time.LocalDate
import java.time.Month
import java.time.MonthDay
import java.time.format.DateTimeParseException

// The names are written here instead of asked to the phone: those of Basque change between Android versions.
private val SPANISH_MONTHS =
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

private val BASQUE_MONTHS =
    listOf(
        "urtarrila",
        "otsaila",
        "martxoa",
        "apirila",
        "maiatza",
        "ekaina",
        "uztaila",
        "abuztua",
        "iraila",
        "urria",
        "azaroa",
        "abendua",
    )

/**
 * The date of some data as people read it, such as "2 de diciembre de 2026" or "2026ko abenduaren 2a" for 2026-12-02
 * (decision 0017). Null for a value that is not a date, so the screen leaves it out.
 */
fun longDateOf(
    isoDate: String,
    language: AppLanguage,
): String? {
    val date = dateOrNull(isoDate) ?: return null
    return when (language) {
        AppLanguage.SPANISH -> "${date.dayOfMonth} de ${date.month.inSpanish()} de ${date.year}"

        AppLanguage.BASQUE -> "${BasqueNumbers.of(
            date.year,
        )} ${date.month.ofInBasque()} ${BasqueNumbers.the(date.dayOfMonth)}"
    }
}

/** Part of the year, such as "del 15 de junio al 15 de septiembre" or "ekainaren 15etik irailaren 15era". */
fun periodOf(
    from: MonthDay,
    to: MonthDay,
    language: AppLanguage,
): String =
    when (language) {
        AppLanguage.SPANISH -> {
            "del ${from.dayOfMonth} de ${from.month.inSpanish()} al ${to.dayOfMonth} de ${to.month.inSpanish()}"
        }

        AppLanguage.BASQUE -> {
            "${from.month.ofInBasque()} ${BasqueNumbers.from(from.dayOfMonth)} " +
                "${to.month.ofInBasque()} ${BasqueNumbers.to(to.dayOfMonth)}"
        }
    }

private fun dateOrNull(isoDate: String): LocalDate? =
    try {
        LocalDate.parse(isoDate)
    } catch (expectedForValuesThatAreNotDates: DateTimeParseException) {
        null
    }

private fun Month.inSpanish(): String = SPANISH_MONTHS[ordinal]

// "abenduaren", of December, as every date says it.
private fun Month.ofInBasque(): String = "${BASQUE_MONTHS[ordinal]}ren"
