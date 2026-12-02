package io.github.lifeofaitor.kitapagon.tools.packagegenerator

import com.github.luben.zstd.ZstdException
import com.github.luben.zstd.ZstdInputStream
import io.github.lifeofaitor.kitapagon.core.packageformat.EssentialWikipedia
import io.github.lifeofaitor.kitapagon.core.packageformat.GzipBytes
import io.github.lifeofaitor.kitapagon.core.packageformat.IndexSignature
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection
import io.github.lifeofaitor.kitapagon.core.packageformat.MunicipalityList
import io.github.lifeofaitor.kitapagon.core.packageformat.MunicipalityListParser
import io.github.lifeofaitor.kitapagon.core.packageformat.MunicipalityListResult
import io.github.lifeofaitor.kitapagon.core.packageformat.WikipediaIndex
import io.github.lifeofaitor.kitapagon.core.packageformat.WikipediaIndexJson
import io.github.lifeofaitor.kitapagon.core.zim.FileZimSource
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import io.github.lifeofaitor.kitapagon.core.zim.ZimEntry
import io.github.lifeofaitor.kitapagon.core.zim.ZimFormatException
import io.github.lifeofaitor.kitapagon.core.zim.ZstdDecompressor
import io.github.lifeofaitor.kitapagon.core.zim.readAtMost
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException

/** The commands of the Wikipedia of the app in the monthly publication (decision 0022). */
class WikipediaCommands(
    private val print: (String) -> Unit,
    private val kiwix: KiwixDownloads,
) {
    fun run(command: GeneratorCommand.WikipediaCommand) =
        when (command) {
            is GeneratorCommand.EssentialTitles -> essentialTitles(command)
            is GeneratorCommand.CheckEssential -> checkEssential(command)
            is GeneratorCommand.KiwixCollections -> kiwixCollections(command)
            is GeneratorCommand.PreviousWikipedia -> previousWikipedia(command)
        }

    fun essentialTitles(command: GeneratorCommand.EssentialTitles) {
        val titles = EssentialList.titlesOf(command.list.readText())
        command.output.writeText(titles.joinToString("\n", postfix = "\n"))
        print("titles: ${titles.size}")
    }

    /** Throws IllegalStateException when the file misses an article, has no main page or is too large. */
    fun checkEssential(command: GeneratorCommand.CheckEssential) {
        val titles =
            command.titles
                .readLines()
                .map(String::trim)
                .filter(String::isNotEmpty)
        val size = command.zim.length()
        check(size <= EssentialList.MAX_BYTES) {
            "The essential Wikipedia has $size bytes, more than ${EssentialList.MAX_BYTES}: review its list."
        }
        val missing =
            ZimArchive.open(FileZimSource(command.zim), JvmZstd).use { archive ->
                checkNotNull(archive.mainPage()) { "The essential Wikipedia has no main page." }
                titles.filterNot { isArticle(archive, it) }
            }
        check(missing.isEmpty()) { "The essential Wikipedia misses ${missing.size} articles: $missing" }
        print("articles: ${titles.size}\nsize: $size")
    }

    fun kiwixCollections(command: GeneratorCommand.KiwixCollections) {
        val listing = kiwix.text(KiwixCatalogue.LISTING_ADDRESS)
        val files = KiwixCatalogue.latestOf(listing)
        val collections = files.map { it.toCollection(kiwix) }
        command.output.writeText(WikipediaIndexJson.write(WikipediaIndex(null, collections)).toString())
        print("collections: ${collections.size}")
        KiwixCatalogue.unknownTopicsOf(listing).takeIf { it.isNotEmpty() }?.let { print("unknown topics: $it") }
    }

    /**
     * Throws IllegalStateException when the list is not the one the project signed. An essential file that is
     * missing or does not match the list is left out and said: the maps are published anyway.
     */
    fun previousWikipedia(command: GeneratorCommand.PreviousWikipedia) {
        val wikipedia = signedListIn(command.release, command.publicKey).wikipedia
        val collections = wikipedia?.collections.orEmpty()
        command.collections.writeText(WikipediaIndexJson.write(WikipediaIndex(null, collections)).toString())
        val lines = listOf("collections: ${collections.size}") + essentialLinesOf(wikipedia?.essential, command.release)
        print(lines.joinToString("\n"))
    }

    private fun signedListIn(
        release: File,
        publicKeyFile: File,
    ): MunicipalityList {
        val compressedList = File(release, MunicipalityList.FILE_NAME).readBytes()
        val signature = File(release, MunicipalityList.SIGNATURE_FILE_NAME).readBytes()
        val publicKey = IndexSignature.publicKeyFrom(publicKeyFile.readText().trim())
        check(IndexSignature.isValid(compressedList, signature, publicKey)) {
            "The list in $release is not signed with the key of the app."
        }
        val text = checkNotNull(GzipBytes.decompressOrNull(compressedList, MAXIMUM_LIST_BYTES)) { "Damaged list" }
        val result = MunicipalityListParser.parse(text.decodeToString())
        check(result is MunicipalityListResult.Valid) { "The list in $release is not valid: $result" }
        return result.list
    }

    private fun essentialLinesOf(
        essential: EssentialWikipedia?,
        release: File,
    ): List<String> {
        val file = essential?.let { File(release, it.file.name) }
        return when {
            essential == null || file == null -> {
                listOf("essential: none")
            }

            !file.isFile || file.length() != essential.file.sizeBytes || file.sha256() != essential.file.sha256 -> {
                listOf("essential: none", "essential problem: ${file.name} is missing or does not match the list")
            }

            else -> {
                listOf(
                    "essential: ${file.path}",
                    "essential date: ${essential.generatedOn}",
                    "essential articles: ${essential.articleCount}",
                )
            }
        }
    }

    // mwoffliner keeps the title with underscores as the path of each article.
    private fun isArticle(
        archive: ZimArchive,
        title: String,
    ): Boolean =
        try {
            archive.entry(title.replace(' ', '_'))?.let { archive.resolve(it).mimeType.startsWith(HTML) } == true
        } catch (expectedForBrokenFiles: ZimFormatException) {
            false
        }

    private fun KiwixFile.toCollection(kiwix: KiwixDownloads): KiwixCollection {
        val sha256 =
            kiwix
                .text("$url.sha256")
                .trim()
                .substringBefore(' ')
                .lowercase()
        require(Regex("^[0-9a-f]{64}$").matches(sha256)) { "Kiwix gives no valid SHA-256 for $url" }
        return collection(kiwix.size(url), sha256)
    }

    private companion object {
        const val HTML = "text/html"

        // As in the app: the list of all of Spain takes 0.54 MB once decompressed.
        const val MAXIMUM_LIST_BYTES = 16_000_000
    }
}

/** The approved list of the essential Wikipedia (docs/wikipedia-esencial.md, decision 0022). */
object EssentialList {
    /** The limit of decision 0022: a larger file means the list has to be reviewed. */
    const val MAX_BYTES = 20L * 1024 * 1024
    private const val SECTION = "## Artículos"
    private const val NEXT_SECTION = "## "
    private const val ITEM = "- "
    private val DECLARED_COUNT = Regex("""\((\d+)\)""")

    /**
     * The titles under the section of the articles, in order. Throws IllegalArgumentException for a broken list,
     * including one whose heading declares another number of articles than it lists.
     */
    fun titlesOf(markdown: String): List<String> {
        val lines = markdown.lines()
        val start = lines.indexOfFirst { it.startsWith(SECTION) }
        require(start >= 0) { "The list has no \"$SECTION\" section." }
        val titles =
            lines
                .drop(start + 1)
                .takeWhile { !it.startsWith(NEXT_SECTION) }
                .filter { it.startsWith(ITEM) }
                .map { it.removePrefix(ITEM).trim() }
        require(titles.isNotEmpty() && titles.none(String::isEmpty)) { "The list has no titles, or an empty one." }
        val repeated = titles.groupBy { it }.filterValues { it.size > 1 }.keys
        require(repeated.isEmpty()) { "These titles appear more than once: $repeated" }
        DECLARED_COUNT.find(lines[start])?.let { declared ->
            require(declared.groupValues[1].toInt() == titles.size) {
                "The heading declares ${declared.groupValues[1]} articles but the list has ${titles.size}."
            }
        }
        return titles
    }
}

/** The zstd of the computer that runs the publication, read with the same bound as the app. */
object JvmZstd : ZstdDecompressor {
    override fun decompress(
        compressed: ByteArray,
        maxBytes: Int,
    ): ByteArray? =
        try {
            ZstdInputStream(ByteArrayInputStream(compressed)).use { readAtMost(it, maxBytes) }
        } catch (expectedForBrokenFrames: IOException) {
            null
        } catch (expectedForBrokenFrames: ZstdException) {
            null
        }
}

/** The two things the publication asks Kiwix; the tests give fixed answers. */
interface KiwixDownloads {
    fun text(url: String): String

    /** The size of the file at [url], following the redirects to the mirror. */
    fun size(url: String): Long
}

/** Reads the answer as text from Kiwix and asks for sizes without downloading. */
class HttpKiwixDownloads : KiwixDownloads {
    private val client =
        java.net.http.HttpClient
            .newBuilder()
            .followRedirects(java.net.http.HttpClient.Redirect.NORMAL)
            .build()

    override fun text(url: String): String =
        client
            .send(
                request(url, "GET"),
                java.net.http.HttpResponse.BodyHandlers
                    .ofString(),
            ).let { response ->
                check(response.statusCode() == OK) { "Kiwix answered ${response.statusCode()} for $url" }
                response.body()
            }

    override fun size(url: String): Long {
        val response =
            client.send(
                request(url, "HEAD"),
                java.net.http.HttpResponse.BodyHandlers
                    .discarding(),
            )
        check(response.statusCode() == OK) { "Kiwix answered ${response.statusCode()} for $url" }
        return response.headers().firstValueAsLong("content-length").orElseThrow()
    }

    private fun request(
        url: String,
        method: String,
    ): java.net.http.HttpRequest =
        java.net.http.HttpRequest
            .newBuilder(java.net.URI(url))
            .method(
                method,
                java.net.http.HttpRequest.BodyPublishers
                    .noBody(),
            ).header("User-Agent", USER_AGENT)
            .build()

    private companion object {
        const val OK = 200

        // No contact details: Kiwix serves files to anyone and asks for nothing more.
        const val USER_AGENT = "KitApagon-publicacion"
    }
}
