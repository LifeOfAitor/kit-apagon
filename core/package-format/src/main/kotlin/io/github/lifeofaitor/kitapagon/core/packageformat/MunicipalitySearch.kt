package io.github.lifeofaitor.kitapagon.core.packageformat

import java.text.Normalizer
import java.util.Locale

/** A municipality found by a search, with the name of its province to tell apart repeated names. */
data class MunicipalityMatch(
    val municipality: MunicipalityEntry,
    val provinceName: String,
)

/**
 * Finds municipalities by any of their names, ignoring accents, capitals and punctuation (decision
 * 0017): "san sebastian" finds Donostia/San Sebastián. The names are prepared once, so each search
 * only compares short texts, fast enough for every key the person presses on a modest phone.
 */
class MunicipalitySearch(
    list: MunicipalityList,
) {
    private val provinceNames = list.provinces.associate { it.code to it.name }
    private val candidates =
        list.municipalities.map { municipality ->
            Candidate(
                municipality,
                comparable(municipality.names.official),
                municipality.names.alternatives.map(::comparable),
            )
        }

    /**
     * The best matches first: whole name, then start of the name, then start of a word, then any part. At the same
     * rank, a match by the official name goes before one by an alternative name, which may be wrong or shared.
     */
    fun search(
        query: String,
        maximumResults: Int = DEFAULT_MAXIMUM_RESULTS,
    ): List<MunicipalityMatch> {
        val comparableQuery = comparable(query)
        if (comparableQuery.isEmpty()) return emptyList()
        return candidates
            .mapNotNull { candidate -> candidate.closenessTo(comparableQuery)?.let { it to candidate } }
            .sortedWith(compareBy({ it.first }, { it.second.officialName }, { it.second.municipality.id.value }))
            .take(maximumResults)
            .map { (_, candidate) ->
                MunicipalityMatch(candidate.municipality, provinceNames[candidate.municipality.provinceCode].orEmpty())
            }
    }

    private class Candidate(
        val municipality: MunicipalityEntry,
        val officialName: String,
        private val alternativeNames: List<String>,
    ) {
        fun closenessTo(query: String): Closeness? {
            val byOfficialName = rankOf(officialName, query)?.let { rank -> Closeness(rank, isByOfficialName = true) }
            val byAlternativeName =
                alternativeNames
                    .mapNotNull { name -> rankOf(name, query) }
                    .minOrNull()
                    ?.let { rank -> Closeness(rank, isByOfficialName = false) }
            return listOfNotNull(byOfficialName, byAlternativeName).minOrNull()
        }

        private fun rankOf(
            name: String,
            query: String,
        ): Int? =
            when {
                name == query -> WHOLE_NAME
                name.startsWith(query) -> START_OF_NAME
                name.contains(" $query") -> START_OF_WORD
                name.contains(query) -> ANY_PART
                else -> null
            }
    }

    /** How well a municipality matches a search: the rank of its best name and whether it is the official one. */
    private data class Closeness(
        val rank: Int,
        val isByOfficialName: Boolean,
    ) : Comparable<Closeness> {
        override fun compareTo(other: Closeness): Int =
            compareValuesBy(this, other, { it.rank }, { !it.isByOfficialName })
    }

    companion object {
        const val DEFAULT_MAXIMUM_RESULTS = 50

        private const val WHOLE_NAME = 0
        private const val START_OF_NAME = 1
        private const val START_OF_WORD = 2
        private const val ANY_PART = 3

        private val COMBINING_MARKS = Regex("\\p{M}+")
        private val SEPARATORS = Regex("[^\\p{L}\\p{N}]+")

        /** Without accents or capitals, and with any run of punctuation or spaces as one space. */
        fun comparable(text: String): String =
            Normalizer
                .normalize(text, Normalizer.Form.NFD)
                .replace(COMBINING_MARKS, "")
                .lowercase(Locale.ROOT)
                .replace(SEPARATORS, " ")
                .trim()
    }
}
