package io.github.lifeofaitor.kitapagon.core.packageformat

import io.github.lifeofaitor.kitapagon.core.language.AppLanguage

/**
 * The opening hours of OpenStreetMap, such as "Mo-Fr 09:00-14:00; Sa 10:00-13:00", in the language of the app: one
 * line per rule, in the order they are written. Only the usual forms are translated, and anything else stays as
 * written: a wrong translation of when a place opens is worse than the original code.
 */
object OpeningHours {
    fun describe(
        openingHours: String,
        language: AppLanguage,
    ): String = OpeningHoursReader(wordsOf(language), language).read(openingHours.trim()) ?: openingHours

    private fun wordsOf(language: AppLanguage): OpeningHoursWords =
        when (language) {
            AppLanguage.SPANISH -> SpanishOpeningHoursWords
            AppLanguage.BASQUE -> BasqueOpeningHoursWords
        }
}

private class OpeningHoursReader(
    private val words: OpeningHoursWords,
    language: AppLanguage,
) {
    private val days = OpeningDays(words, language)

    fun read(openingHours: String): String? =
        if (openingHours == ALWAYS_OPEN) {
            words.rule(words.everyDay, words.wholeDay).capitalised()
        } else {
            openingHours
                .split(';')
                .map(String::trim)
                .filter(String::isNotEmpty)
                .map { rule -> ruleOf(rule)?.capitalised() ?: return null }
                .joinToString("\n")
                .ifEmpty { null }
        }

    private fun ruleOf(rule: String): String? {
        val dated = DATED_RULE.matchEntire(rule) ?: return undatedRuleOf(rule)
        val period = days.periodOf(dated.groupValues[1])
        val undated = undatedRuleOf(dated.groupValues[2])
        return if (period != null && undated != null) words.datedRule(period, undated) else null
    }

    // A rule without days is for every day.
    private fun undatedRuleOf(rule: String): String? {
        val firstPart = rule.substringBefore(' ')
        val startsWithTheHours = firstPart.firstOrNull()?.isDigit() == true
        val ruleDays = if (startsWithTheHours) words.everyDay else days.daysOf(firstPart)
        val hours = hoursOf(if (startsWithTheHours) rule else rule.substringAfter(' ', missingDelimiterValue = ""))
        return if (ruleDays != null && hours != null) words.rule(ruleDays, hours) else null
    }

    private fun hoursOf(hours: String): String? =
        if (hours == "off" || hours == "closed") {
            words.closed
        } else {
            words.list(hours.split(',').map { span -> spanOf(span.trim()) ?: return null })
        }

    private fun spanOf(span: String): String? =
        if (span == WHOLE_DAY) {
            words.wholeDay
        } else {
            TIME_SPAN.matchEntire(span)?.destructured?.let { (from, to) -> words.timeSpan(timeOf(from), timeOf(to)) }
        }

    private fun timeOf(time: String) = time.removePrefix("0")

    private fun String.capitalised() = replaceFirstChar(Char::titlecase)

    private companion object {
        const val ALWAYS_OPEN = "24/7"
        const val WHOLE_DAY = "00:00-24:00"
        const val TIME = """(?:[01]\d|2[0-3]):[0-5]\d|24:00"""
        val TIME_SPAN = Regex("""($TIME)-($TIME)""")
        val DATED_RULE = Regex("""([A-Z][a-z]{2} \d{1,2}-[A-Z][a-z]{2} \d{1,2}):\s*(.+)""")
    }
}
