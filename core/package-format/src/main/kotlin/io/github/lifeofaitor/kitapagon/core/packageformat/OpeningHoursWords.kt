package io.github.lifeofaitor.kitapagon.core.packageformat

import java.time.DayOfWeek

/** How a language says the pieces of the opening hours and puts them together. */
internal interface OpeningHoursWords {
    val everyDay: String
    val holidays: String
    val closed: String
    val wholeDay: String

    /** The same day of each week, such as "sábados". */
    fun onDay(day: DayOfWeek): String

    fun dayRange(
        from: DayOfWeek,
        to: DayOfWeek,
    ): String

    fun timeSpan(
        from: String,
        to: String,
    ): String

    fun rule(
        days: String,
        hours: String,
    ): String

    /** A [rule] that only applies in a [period] of the year. */
    fun datedRule(
        period: String,
        rule: String,
    ): String

    fun list(items: List<String>): String
}

internal object SpanishOpeningHoursWords : OpeningHoursWords {
    override val everyDay = "todos los días"
    override val holidays = "festivos"
    override val closed = "cerrado"
    override val wholeDay = "las 24 horas"

    // Only the days of the weekend change in plural.
    override fun onDay(day: DayOfWeek) = if (day >= DayOfWeek.SATURDAY) "${nameOf(day)}s" else nameOf(day)

    override fun dayRange(
        from: DayOfWeek,
        to: DayOfWeek,
    ) = "de ${nameOf(from)} a ${nameOf(to)}"

    override fun timeSpan(
        from: String,
        to: String,
    ) = "de $from a $to"

    override fun rule(
        days: String,
        hours: String,
    ) = "$days, $hours"

    override fun datedRule(
        period: String,
        rule: String,
    ) = "$period: $rule"

    override fun list(items: List<String>) = items.joinedWith("y")

    private fun nameOf(day: DayOfWeek) = NAMES[day.ordinal]

    private val NAMES = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")
}

// The hours go as "9:30-13:45", as timetables in Basque do, instead of adding to each one the ending that depends on
// how it is said.
internal object BasqueOpeningHoursWords : OpeningHoursWords {
    override val everyDay = "egunero"
    override val holidays = "jaiegunetan"
    override val closed = "itxita"
    override val wholeDay = "24 orduz"

    override fun onDay(day: DayOfWeek) = ON_DAYS[day.ordinal]

    override fun dayRange(
        from: DayOfWeek,
        to: DayOfWeek,
    ) = "${FROM_DAYS[from.ordinal]} ${TO_DAYS[to.ordinal]}"

    override fun timeSpan(
        from: String,
        to: String,
    ) = "$from-$to"

    override fun rule(
        days: String,
        hours: String,
    ) = "$days: $hours"

    override fun datedRule(
        period: String,
        rule: String,
    ) = "$period, $rule"

    override fun list(items: List<String>) = items.joinedWith("eta")

    private val ON_DAYS =
        listOf(
            "astelehenetan",
            "asteartetan",
            "asteazkenetan",
            "ostegunetan",
            "ostiraletan",
            "larunbatetan",
            "igandeetan",
        )
    private val FROM_DAYS =
        listOf(
            "astelehenetik",
            "asteartetik",
            "asteazkenetik",
            "ostegunetik",
            "ostiraletik",
            "larunbatetik",
            "igandetik",
        )
    private val TO_DAYS =
        listOf(
            "astelehenera",
            "asteartera",
            "asteazkenera",
            "ostegunera",
            "ostiralera",
            "larunbatera",
            "igandera",
        )
}

private fun List<String>.joinedWith(and: String): String =
    if (size < 2) joinToString() else dropLast(1).joinToString(", ") + " $and " + last()
