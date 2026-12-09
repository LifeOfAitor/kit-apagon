package io.github.lifeofaitor.kitapagon.core.packageformat

/**
 * The opening hours of OpenStreetMap, such as "Mo-Fr 09:00-14:00; Sa 10:00-13:00", in Spanish: one line per rule, in
 * the order they are written. Only the usual forms are translated, and anything else stays as written: a wrong
 * translation of when a place opens is worse than the original code.
 */
object OpeningHoursInSpanish {
    fun of(openingHours: String): String = translated(openingHours.trim()) ?: openingHours

    private fun translated(openingHours: String): String? =
        if (openingHours == ALWAYS_OPEN) {
            "Todos los días, las 24 horas"
        } else {
            openingHours
                .split(';')
                .map(String::trim)
                .filter(String::isNotEmpty)
                .map { rule -> ruleOf(rule)?.replaceFirstChar(Char::titlecase) ?: return null }
                .joinToString("\n")
                .ifEmpty { null }
        }

    private fun ruleOf(rule: String): String? {
        val dated = DATED_RULE.matchEntire(rule) ?: return undatedRuleOf(rule)
        val period = OpeningDaysInSpanish.periodOf(dated.groupValues[1])
        val undated = undatedRuleOf(dated.groupValues[2])
        return if (period != null && undated != null) "$period: $undated" else null
    }

    // A rule without days is for every day.
    private fun undatedRuleOf(rule: String): String? {
        val firstPart = rule.substringBefore(' ')
        val startsWithTheHours = firstPart.firstOrNull()?.isDigit() == true
        val days = if (startsWithTheHours) EVERY_DAY else OpeningDaysInSpanish.daysOf(firstPart)
        val hours = hoursOf(if (startsWithTheHours) rule else rule.substringAfter(' ', missingDelimiterValue = ""))
        return if (days != null && hours != null) "$days, $hours" else null
    }

    private fun hoursOf(hours: String): String? =
        if (hours == "off" || hours == "closed") {
            "cerrado"
        } else {
            listInSpanish(hours.split(',').map { span -> spanOf(span.trim()) ?: return null })
        }

    private fun spanOf(span: String): String? =
        if (span == WHOLE_DAY) {
            "las 24 horas"
        } else {
            TIME_SPAN.matchEntire(span)?.destructured?.let { (from, to) -> "de ${timeOf(from)} a ${timeOf(to)}" }
        }

    private fun timeOf(time: String) = time.removePrefix("0")

    private const val ALWAYS_OPEN = "24/7"
    private const val WHOLE_DAY = "00:00-24:00"
    private const val TIME = """(?:[01]\d|2[0-3]):[0-5]\d|24:00"""
    private val TIME_SPAN = Regex("""($TIME)-($TIME)""")
    private val DATED_RULE = Regex("""([A-Z][a-z]{2} \d{1,2}-[A-Z][a-z]{2} \d{1,2}):\s*(.+)""")
}
