package io.github.lifeofaitor.kitapagon.tools.packagegenerator

import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixFlavour
import io.github.lifeofaitor.kitapagon.core.packageformat.RemoteFile

/** A file of the Spanish Wikipedia in the catalogue of Kiwix, which names it by topic, flavour and month. */
data class KiwixFile(
    val topic: String,
    val title: String,
    val flavour: KiwixFlavour,
    val period: String,
    val name: String,
) {
    val url: String get() = KiwixCatalogue.LISTING_ADDRESS + name

    fun collection(
        sizeBytes: Long,
        sha256: String,
    ): KiwixCollection = KiwixCollection(topic, title, flavour, period, RemoteFile(url, sizeBytes, sha256))
}

/**
 * Chooses the optional packages of decision 0022 from the list of files of Kiwix: the newest file of every
 * known collection of the Spanish Wikipedia, without pictures and with pictures, and only the introductions as
 * well for the whole Wikipedia. Topics without a Spanish name are left out and reported, so a new one is named
 * on purpose before the app offers it.
 */
object KiwixCatalogue {
    const val LISTING_ADDRESS = "https://download.kiwix.org/zim/wikipedia/"
    private const val WHOLE_WIKIPEDIA = "all"
    private val FILE = Regex("""href="(wikipedia_es_([a-z0-9-]+)_(nopic|maxi|mini)_([0-9]{4}-[0-9]{2})\.zim)"""")
    private const val NAME_GROUP = 1
    private const val TOPIC_GROUP = 2
    private const val FLAVOUR_GROUP = 3
    private const val PERIOD_GROUP = 4

    /** The Spanish names, in the order the app offers them: Medicina first, then the most read (decision 0022). */
    val TITLES: Map<String, String> =
        linkedMapOf(
            "medicine" to "Medicina",
            "top" to "Lo más consultado",
            "history" to "Historia",
            "geography" to "Geografía",
            "chemistry" to "Química",
            "physics" to "Física",
            "mathematics" to "Matemáticas",
            "molcell" to "Biología molecular y celular",
            "climate-change" to "Cambio climático",
            "computer" to "Informática",
            "football" to "Fútbol",
            "movies" to "Cine",
            "comics" to "Cómics",
            "basketball" to "Baloncesto",
            "venezuela" to "Venezuela",
            WHOLE_WIKIPEDIA to "Toda la Wikipedia",
        )

    fun latestOf(listing: String): List<KiwixFile> =
        filesIn(listing)
            .filter { it.flavour != KiwixFlavour.MINI || it.topic == WHOLE_WIKIPEDIA }
            .groupBy { it.topic to it.flavour }
            .map { (_, versions) -> versions.maxBy { it.period } }
            .sortedWith(compareBy({ TITLES.keys.indexOf(it.topic) }, { it.flavour.ordinal }))

    fun unknownTopicsOf(listing: String): Set<String> =
        FILE
            .findAll(listing)
            .map { it.groupValues[TOPIC_GROUP] }
            .filterNot(TITLES::containsKey)
            .toSet()

    private fun filesIn(listing: String): List<KiwixFile> =
        FILE
            .findAll(listing)
            .mapNotNull { match -> fileOf(match.groupValues) }
            .toList()

    private fun fileOf(groups: List<String>): KiwixFile? {
        val title = TITLES[groups[TOPIC_GROUP]]
        val flavour = KiwixFlavour.ofWireName(groups[FLAVOUR_GROUP])
        return if (title != null && flavour != null) {
            KiwixFile(groups[TOPIC_GROUP], title, flavour, groups[PERIOD_GROUP], groups[NAME_GROUP])
        } else {
            null
        }
    }
}
