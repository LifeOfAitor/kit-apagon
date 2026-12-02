package io.github.lifeofaitor.kitapagon.tools.packagegenerator

import java.io.File

/** What the package generator is asked to do from the command line. */
sealed interface GeneratorCommand {
    /** Development only: converts osmium output into the places of one package (scripts/install-test-package.sh). */
    data class Places(
        val input: File,
        val output: File,
    ) : GeneratorCommand

    /** Prints the code of every province with municipalities in the boundaries, one per line. */
    data class Provinces(
        val boundaries: File,
        val official: File,
    ) : GeneratorCommand

    /** Prints the rectangle the source map has to cover so that every package has its margin. */
    data class RegionArea(
        val boundaries: File,
        val official: File,
        val provinces: String?,
    ) : GeneratorCommand

    /** Writes the packages of a set of provinces and the index part that describes them. */
    data class BuildPackages(
        val boundaries: File,
        val official: File,
        val places: File,
        val sourceMap: File,
        val provinces: String?,
        val dataVersion: String,
        val output: File,
    ) : GeneratorCommand

    /**
     * Joins the index parts, signs the result with the key in [SignIndex.SIGNING_KEY_VARIABLE] and
     * checks the signature with [publicKey], the key of the app, before writing anything.
     */
    data class SignIndex(
        val parts: File,
        val publicKey: File,
        val output: File,
        /** Where the details of each province are published, with {data_version} and {file}. */
        val detailsAddress: String,
        /** Where the tars are published, with {data_version}, {province} and {file}. */
        val bundleAddress: String,
        val wikipedia: WikipediaInputs = WikipediaInputs(),
    ) : GeneratorCommand {
        companion object {
            const val SIGNING_KEY_VARIABLE = "KIT_APAGON_INDEX_SIGNING_KEY"
        }
    }

    /**
     * The Wikipedia of the index (decision 0022): the essential file, published with the index, with the day it
     * was generated and its number of articles, and the optional packages written by kiwix-collections.
     */
    data class WikipediaInputs(
        val essential: File? = null,
        val essentialDate: String? = null,
        val essentialArticles: Int? = null,
        val collections: File? = null,
    )

    /** The commands of the Wikipedia of the app (decision 0022), run by WikipediaCommands. */
    sealed interface WikipediaCommand : GeneratorCommand

    /** Writes the titles of the approved list of the essential Wikipedia, one per line. */
    data class EssentialTitles(
        val list: File,
        val output: File,
    ) : WikipediaCommand

    /** Checks that the generated essential Wikipedia has every title, a main page and a reasonable size. */
    data class CheckEssential(
        val zim: File,
        val titles: File,
    ) : WikipediaCommand

    /** Writes the optional packages of Kiwix with their size and SHA-256, asking Kiwix. */
    data class KiwixCollections(
        val output: File,
    ) : WikipediaCommand

    /**
     * Reads the Wikipedia of the last published version, for a month that cannot prepare its own: [release]
     * holds its signed list and, if it had one, its essential file. Writes its collections to [collections].
     */
    data class PreviousWikipedia(
        val release: File,
        val publicKey: File,
        val collections: File,
    ) : WikipediaCommand

    /** Creates the key pair of the index, once, in two files of [output]. */
    data class NewSigningKey(
        val output: File,
    ) : GeneratorCommand

    /** Once a year: converts the list of municipalities of the INE into the file kept in the repository. */
    data class OfficialMunicipalities(
        val spreadsheet: File,
        val output: File,
    ) : GeneratorCommand

    /** Compares the municipalities of OpenStreetMap with the official list and writes the report. */
    data class CheckMunicipalities(
        val boundaries: File,
        val official: File,
        val provinces: String?,
        val report: File,
    ) : GeneratorCommand

    /** Prints the code of every official municipality without a boundary of level 8, one per line. */
    data class MissingBoundaries(
        val boundaries: File,
        val official: File,
        val provinces: String? = null,
    ) : GeneratorCommand

    /** Writes the boundaries of missing municipalities from the relations Overpass returned (decision 0016). */
    data class CompleteBoundaries(
        val boundaries: File,
        val official: File,
        val overpass: File,
        val output: File,
        val provinces: String? = null,
    ) : GeneratorCommand

    /** Prints the releases left by a failed run of [dataVersion], to delete before starting again. */
    data class ReleaseLeftovers(
        val releases: File,
        val dataVersion: String,
    ) : GeneratorCommand

    /** Prints the releases older than the last [keep] published versions. */
    data class ObsoleteReleases(
        val releases: File,
        val keep: Int,
    ) : GeneratorCommand

    companion object {
        val USAGE =
            """
            Usage:
              places OSMIUM_GEOJSON_INPUT PLACES_JSON_OUTPUT
              provinces --boundaries FILE --official FILE
              region-area --boundaries FILE --official FILE [--provinces 01,20,48]
              build-packages --boundaries FILE --official FILE --places FILE --map FILE
                             --data-version YYYY-MM-DD --output DIRECTORY [--provinces 01,20,48]
              sign-index --parts DIRECTORY --public-key FILE --output DIRECTORY
                         --details-address URL --bundle-address URL
                         [--essential FILE --essential-date YYYY-MM-DD --essential-articles N]
                         [--collections FILE]
                         (private key in the variable ${SignIndex.SIGNING_KEY_VARIABLE})
              essential-titles --list docs/wikipedia-esencial.md --output FILE
              check-essential --zim FILE --titles FILE
              kiwix-collections --output FILE
              previous-wikipedia --release DIRECTORY --public-key FILE --collections FILE
              new-signing-key --output DIRECTORY
              official-municipalities --spreadsheet 26codmun.xlsx --output FILE
              check-municipalities --boundaries FILE --official FILE --report FILE [--provinces 01,20,48]
              missing-boundaries --boundaries FILE --official FILE [--provinces 01,20,48]
              complete-boundaries --boundaries FILE --official FILE --overpass FILE --output FILE
                                  [--provinces 01,20,48]
              release-leftovers --releases FILE --data-version YYYY-MM-DD
              obsolete-releases --releases FILE --keep 2
            Boundaries and places are osmium exports in the geojsonseq format. Official is the list of
            municipalities of the INE kept in tools/package-generator/data: only its municipalities get a package. Releases are the output of
            gh release list --json tagName,isDraft,isPrerelease.
            """.trimIndent()

        /** Null when the arguments do not match any command of [USAGE]. */
        fun parseOrNull(arguments: List<String>): GeneratorCommand? {
            val name = arguments.firstOrNull()
            val rest = arguments.drop(1)
            val specification = SPECIFICATIONS[name]
            return when {
                name == "places" -> {
                    placesOrNull(rest)
                }

                specification == null -> {
                    null
                }

                else -> {
                    CommandOptions
                        .parseOrNull(
                            rest,
                            specification.required,
                            specification.optional,
                        )?.let(specification.create)
                }
            }
        }

        private fun wikipediaInputsOf(options: CommandOptions): WikipediaInputs =
            WikipediaInputs(
                essential = options.optional("essential")?.let(::File),
                essentialDate = options.optional("essential-date"),
                essentialArticles = options.optional("essential-articles")?.toIntOrNull(),
                collections = options.optional("collections")?.let(::File),
            )

        // The only command with positional arguments, kept as scripts/install-test-package.sh calls it.
        private fun placesOrNull(arguments: List<String>): Places? =
            if (arguments.size == 2) Places(File(arguments[0]), File(arguments[1])) else null

        private class Specification(
            val required: Set<String>,
            val optional: Set<String> = emptySet(),
            val create: (CommandOptions) -> GeneratorCommand?,
        )

        private val SPECIFICATIONS =
            mapOf(
                "provinces" to
                    Specification(
                        setOf("boundaries", "official"),
                    ) { Provinces(it.file("boundaries"), it.file("official")) },
                "region-area" to
                    Specification(setOf("boundaries", "official"), setOf("provinces")) {
                        RegionArea(it.file("boundaries"), it.file("official"), it.optional("provinces"))
                    },
                "build-packages" to
                    Specification(
                        setOf("boundaries", "official", "places", "map", "data-version", "output"),
                        setOf("provinces"),
                    ) {
                        BuildPackages(
                            boundaries = it.file("boundaries"),
                            official = it.file("official"),
                            places = it.file("places"),
                            sourceMap = it.file("map"),
                            provinces = it.optional("provinces"),
                            dataVersion = it.required("data-version"),
                            output = it.file("output"),
                        )
                    },
                "sign-index" to
                    Specification(
                        setOf("parts", "public-key", "output", "details-address", "bundle-address"),
                        setOf("essential", "essential-date", "essential-articles", "collections"),
                    ) {
                        SignIndex(
                            parts = it.file("parts"),
                            publicKey = it.file("public-key"),
                            output = it.file("output"),
                            detailsAddress = it.required("details-address"),
                            bundleAddress = it.required("bundle-address"),
                            wikipedia = wikipediaInputsOf(it),
                        )
                    },
                "essential-titles" to
                    Specification(setOf("list", "output")) { EssentialTitles(it.file("list"), it.file("output")) },
                "check-essential" to
                    Specification(setOf("zim", "titles")) { CheckEssential(it.file("zim"), it.file("titles")) },
                "kiwix-collections" to Specification(setOf("output")) { KiwixCollections(it.file("output")) },
                "previous-wikipedia" to
                    Specification(setOf("release", "public-key", "collections")) {
                        PreviousWikipedia(it.file("release"), it.file("public-key"), it.file("collections"))
                    },
                "new-signing-key" to Specification(setOf("output")) { NewSigningKey(it.file("output")) },
                "official-municipalities" to
                    Specification(setOf("spreadsheet", "output")) {
                        OfficialMunicipalities(it.file("spreadsheet"), it.file("output"))
                    },
                "check-municipalities" to
                    Specification(setOf("boundaries", "official", "report"), setOf("provinces")) {
                        CheckMunicipalities(
                            it.file("boundaries"),
                            it.file("official"),
                            it.optional("provinces"),
                            it.file("report"),
                        )
                    },
                "missing-boundaries" to
                    Specification(setOf("boundaries", "official"), setOf("provinces")) {
                        MissingBoundaries(it.file("boundaries"), it.file("official"), it.optional("provinces"))
                    },
                "complete-boundaries" to
                    Specification(setOf("boundaries", "official", "overpass", "output"), setOf("provinces")) {
                        CompleteBoundaries(
                            it.file("boundaries"),
                            it.file("official"),
                            it.file("overpass"),
                            it.file("output"),
                            it.optional("provinces"),
                        )
                    },
                "release-leftovers" to
                    Specification(setOf("releases", "data-version")) {
                        ReleaseLeftovers(it.file("releases"), it.required("data-version"))
                    },
                "obsolete-releases" to
                    Specification(setOf("releases", "keep")) { options ->
                        options.required("keep").toIntOrNull()?.let { keep ->
                            ObsoleteReleases(options.file("releases"), keep)
                        }
                    },
            )
    }
}

/** Options written as `--name value`, in any order and each one once. */
class CommandOptions private constructor(
    private val values: Map<String, String>,
) {
    fun required(name: String): String = values.getValue(name)

    fun optional(name: String): String? = values[name]

    fun file(name: String): File = File(required(name))

    companion object {
        private const val PREFIX = "--"

        /** Null when an option is unknown, repeated or without value, or a required one is missing. */
        fun parseOrNull(
            arguments: List<String>,
            required: Set<String>,
            optional: Set<String>,
        ): CommandOptions? {
            if (arguments.size % 2 != 0) return null
            val pairs = arguments.chunked(2) { (name, value) -> name.removePrefix(PREFIX) to value }
            val names = pairs.map { (name, _) -> name }
            val isWellFormed =
                arguments.chunked(2).all { (name, value) -> name.startsWith(PREFIX) && !value.startsWith(PREFIX) } &&
                    names.all { name -> name in required || name in optional } &&
                    names.distinct().size == names.size &&
                    names.containsAll(required)
            return if (isWellFormed) CommandOptions(pairs.toMap()) else null
        }
    }
}
