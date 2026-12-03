package io.github.lifeofaitor.kitapagon.core.packagedownload

import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection
import io.github.lifeofaitor.kitapagon.core.packageformat.PublishedFile
import io.github.lifeofaitor.kitapagon.core.packageformat.WikipediaIndex
import io.github.lifeofaitor.kitapagon.core.packageformat.WikipediaIndexJson
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/**
 * A place where the optional Wikipedia packages are kept: the memory of the phone or its SD card (decision 0022).
 * [freeSpaceOf] tells the bytes that can still be written; the tests give their own.
 */
class PackageVolume(
    val id: String,
    val directory: File,
    val isRemovable: Boolean,
    private val freeSpaceOf: (File) -> Long = File::getUsableSpace,
) {
    // The folder of the packages is created with the first one, so the space is read where it will be.
    val freeBytes: Long get() =
        freeSpaceOf(generateSequence(directory) { it.parentFile }.firstOrNull(File::exists) ?: directory)
}

/** An optional Wikipedia package on the phone, checked with its SHA-256 when it was downloaded. */
data class InstalledWikipediaPackage(
    val collection: KiwixCollection,
    val file: File,
    val volumeId: String,
)

/**
 * Where each optional Wikipedia package is downloaded and kept: its file has the name it has at Kiwix, and a small
 * description next to it says what it is, so the app lists the packages without opening them.
 */
class WikipediaPackageStorage(
    val volumes: List<PackageVolume>,
) {
    fun installed(): List<InstalledWikipediaPackage> = volumes.flatMap(::installedIn)

    fun partFileOf(
        collection: KiwixCollection,
        volume: PackageVolume,
    ): File = File(volume.directory, fileNameOf(collection) + PART_SUFFIX)

    /** Whether what is still missing fits and leaves the phone room to keep working. */
    fun fits(
        collection: KiwixCollection,
        volume: PackageVolume,
    ): Boolean {
        val missing = collection.file.sizeBytes - partFileOf(collection, volume).length()
        return volume.freeBytes - missing >= RESERVED_BYTES
    }

    /**
     * Keeps a complete and checked [partFile] as an installed package. The description is written first: until the
     * file has its final name, the package is not listed, and a cut install finishes on the next attempt.
     */
    fun install(
        collection: KiwixCollection,
        volume: PackageVolume,
        partFile: File,
    ): InstalledWikipediaPackage? {
        val file = File(volume.directory, fileNameOf(collection))
        val written =
            try {
                descriptionOf(file).writeText(describe(collection))
                partFile.renameTo(file)
            } catch (expectedWhenTheStorageFails: IOException) {
                false
            }
        return if (written) InstalledWikipediaPackage(collection, file, volume.id) else null
    }

    fun delete(installed: InstalledWikipediaPackage) {
        installed.file.delete()
        descriptionOf(installed.file).delete()
    }

    fun discardPart(
        collection: KiwixCollection,
        volume: PackageVolume,
    ) {
        partFileOf(collection, volume).delete()
    }

    private fun installedIn(volume: PackageVolume): List<InstalledWikipediaPackage> =
        volume.directory
            .listFiles { file -> file.isFile && file.name.endsWith(ZIM_SUFFIX) }
            .orEmpty()
            .sortedBy { it.name }
            .mapNotNull { file -> collectionOf(file)?.let { InstalledWikipediaPackage(it, file, volume.id) } }

    // A package whose description is missing or does not match its file is not listed.
    private fun collectionOf(file: File): KiwixCollection? =
        try {
            collectionOf(descriptionOf(file).readText())
                ?.takeIf { fileNameOf(it) == file.name && it.file.sizeBytes == file.length() }
        } catch (expectedWithoutADescription: IOException) {
            null
        } catch (expectedForAnotherName: IllegalArgumentException) {
            null
        }

    private fun descriptionOf(file: File) = File(file.parentFile, file.name + DESCRIPTION_SUFFIX)

    companion object {
        /** Room the phone keeps free after a download, so that it can still take photos or install an update. */
        const val RESERVED_BYTES = 200L * 1024 * 1024
        private const val ZIM_SUFFIX = ".zim"
        private const val PART_SUFFIX = ".part"
        private const val DESCRIPTION_SUFFIX = ".json"

        /** What a package is, as written next to its file; the download job carries it too. */
        fun describe(collection: KiwixCollection): String =
            WikipediaIndexJson.write(WikipediaIndex(null, listOf(collection))).toString()

        /** The package a description is about, or null for a broken one. */
        fun collectionOf(description: String): KiwixCollection? =
            try {
                WikipediaIndexJson.parseOrNull(Json.parseToJsonElement(description))?.collections?.singleOrNull()
            } catch (expectedForABrokenDescription: SerializationException) {
                null
            }

        /**
         * The name of the file at Kiwix, such as wikipedia_es_medicine_nopic_2026-10.zim. Throws
         * IllegalArgumentException for an address that does not end in a plain file name.
         */
        fun fileNameOf(collection: KiwixCollection): String {
            val name = collection.file.url.substringAfterLast('/')
            require(PublishedFile.isValidName(name) && name.endsWith(ZIM_SUFFIX)) { "Not a ZIM file name: $name" }
            return name
        }
    }
}

/** What became of the download of a package. */
sealed interface WikipediaInstall {
    data class Installed(
        val installed: InstalledWikipediaPackage,
    ) : WikipediaInstall

    /** The person or the system stopped it; what arrived is kept for the next attempt. */
    data object Stopped : WikipediaInstall

    /** It does not fit in the chosen place, leaving the room the phone needs. */
    data object NoRoom : WikipediaInstall

    data class Failed(
        val failure: DownloadFailure,
    ) : WikipediaInstall
}

/** Downloads an optional package from Kiwix, checks it with the SHA-256 of the signed index and keeps it. */
class WikipediaPackageInstaller(
    private val storage: WikipediaPackageStorage,
    private val downloader: VerifiedDownloader,
) {
    fun install(
        collection: KiwixCollection,
        volume: PackageVolume,
        transfer: Transfer,
    ): WikipediaInstall =
        when {
            !storage.fits(collection, volume) -> {
                WikipediaInstall.NoRoom
            }

            !volume.directory.isDirectory && !volume.directory.mkdirs() -> {
                WikipediaInstall.Failed(
                    DownloadFailure.STORAGE,
                )
            }

            else -> {
                download(collection, volume, transfer)
            }
        }

    private fun download(
        collection: KiwixCollection,
        volume: PackageVolume,
        transfer: Transfer,
    ): WikipediaInstall {
        val partFile = storage.partFileOf(collection, volume)
        return when (val fetched = downloader.download(DownloadSource.of(collection.file), partFile, transfer)) {
            RangeFetch.Complete -> {
                storage.install(collection, volume, partFile)?.let(WikipediaInstall::Installed)
                    ?: WikipediaInstall.Failed(DownloadFailure.STORAGE)
            }

            RangeFetch.Stopped -> {
                WikipediaInstall.Stopped
            }

            is RangeFetch.Failed -> {
                WikipediaInstall.Failed(fetched.failure)
            }
        }
    }
}
