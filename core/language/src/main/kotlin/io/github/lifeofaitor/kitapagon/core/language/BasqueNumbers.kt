package io.github.lifeofaitor.kitapagon.core.language

/**
 * The endings that Basque adds to a number written in figures. They depend on how the number is said: one that ends
 * in a consonant, such as 5 ("bost"), takes an "e" before the ending, and one that ends in a vowel, such as 6
 * ("sei"), does not. So it is "2025eko" and "2026ko" (rule 37 of Euskaltzaindia has examples of both).
 */
internal object BasqueNumbers {
    /** "2026ko", of 2026. */
    fun of(number: Int): String = withEnding(number, "ko")

    /** "5etik", from the 5th. */
    fun from(number: Int): String = withEnding(number, "tik")

    /** "7ra", to the 7th. */
    fun to(number: Int): String = withEnding(number, "ra")

    /** "7a", the 7th. Eleven is "hamaika" and already ends in the "a" of the article, and so does 31. */
    fun the(number: Int): String = if (number % TWENTY == ELEVEN) "$number" else "${number}a"

    private fun withEnding(
        number: Int,
        ending: String,
    ): String = if (isSaidWithAFinalConsonant(number)) "${number}e$ending" else "$number$ending"

    // Basque counts by twenties: 1 "bat", 5 "bost", 10 "hamar" and 15 "hamabost" close every group of twenty. The
    // round hundreds end in "ehun" and the round thousands in "mila".
    private fun isSaidWithAFinalConsonant(number: Int): Boolean =
        when {
            number % THOUSAND == 0 -> false
            number % HUNDRED == 0 -> true
            else -> number % HUNDRED % TWENTY in FINAL_CONSONANTS
        }

    private const val ELEVEN = 11
    private const val TWENTY = 20
    private const val HUNDRED = 100
    private const val THOUSAND = 1000
    private val FINAL_CONSONANTS = setOf(1, 5, 10, 15)
}
