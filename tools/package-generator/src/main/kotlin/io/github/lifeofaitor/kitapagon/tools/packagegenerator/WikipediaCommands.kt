package io.github.lifeofaitor.kitapagon.tools.packagegenerator

import com.github.luben.zstd.ZstdException
import com.github.luben.zstd.ZstdInputStream
import io.github.lifeofaitor.kitapagon.core.documents.EssentialWikipediaList
import io.github.lifeofaitor.kitapagon.core.packageformat.EssentialWikipedia
import io.github.lifeofaitor.kitapagon.core.packageformat.GzipBytes
import io.github.lifeofaitor.kitapagon.core.packageformat.IndexSignature
import io.github.lifeofaitor.kitapagon.core.packageformat.MunicipalityList
import io.github.lifeofaitor.kitapagon.core.packageformat.MunicipalityListParser
import io.github.lifeofaitor.kitapagon.core.packageformat.MunicipalityListResult
import io.github.lifeofaitor.kitapagon.core.zim.FileZimSource
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import io.github.lifeofaitor.kitapagon.core.zim.ZimFormatException
import io.github.lifeofaitor.kitapagon.core.zim.ZstdDecompressor
import io.github.lifeofaitor.kitapagon.core.zim.readAtMost
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException

/** The commands of the essential Wikipedia in the monthly publication (decisions 0022 and 0023). */
class WikipediaCommands(
    private val print: (String) -> Unit,
) {
    fun run(command: GeneratorCommand.WikipediaCommand) =
        when (command) {
            is GeneratorCommand.EssentialTitles -> essentialTitles(command)
            is GeneratorCommand.CheckEssential -> checkEssential(command)
            is GeneratorCommand.PreviousWikipedia -> previousWikipedia(command)
        }

    fun essentialTitles(command: GeneratorCommand.EssentialTitles) {
        val titles = EssentialWikipediaList.titlesOf(command.list.readText())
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
        check(size <= EssentialLimits.MAX_BYTES) {
            "The essential Wikipedia has $size bytes, more than ${EssentialLimits.MAX_BYTES}: review its list."
        }
        val missing =
            ZimArchive.open(FileZimSource(command.zim), JvmZstd).use { archive ->
                checkNotNull(archive.mainPage()) { "The essential Wikipedia has no main page." }
                titles.filterNot { isArticle(archive, it) }
            }
        check(missing.isEmpty()) { "The essential Wikipedia misses ${missing.size} articles: $missing" }
        print("articles: ${titles.size}\nsize: $size")
    }

    /**
     * Throws IllegalStateException when the list is not the one the project signed. An essential file that is
     * missing or does not match the list is left out and said: the maps are published anyway.
     */
    fun previousWikipedia(command: GeneratorCommand.PreviousWikipedia) {
        val essential = signedListIn(command.release, command.publicKey).wikipedia?.essential
        print(essentialLinesOf(essential, command.release).joinToString("\n"))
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

    private companion object {
        const val HTML = "text/html"

        // As in the app: the list of all of Spain takes 0.54 MB once decompressed.
        const val MAXIMUM_LIST_BYTES = 16_000_000
    }
}

/** The size of the essential Wikipedia (decision 0022). */
object EssentialLimits {
    /** A larger file means the list has to be reviewed. */
    const val MAX_BYTES = 20L * 1024 * 1024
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
