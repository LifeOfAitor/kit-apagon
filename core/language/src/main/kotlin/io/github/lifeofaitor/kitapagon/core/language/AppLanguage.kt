package io.github.lifeofaitor.kitapagon.core.language

/** The languages of the app (decision 0029). */
enum class AppLanguage(
    /** The tag the resources of the app use for it, as in BCP 47. */
    val tag: String,
) {
    SPANISH("es"),
    BASQUE("eu"),
    ;

    companion object {
        /** The language with that [tag], or Spanish, the language of reserve, for any other one. */
        fun ofTag(tag: String): AppLanguage = entries.firstOrNull { it.tag == tag } ?: SPANISH
    }
}
