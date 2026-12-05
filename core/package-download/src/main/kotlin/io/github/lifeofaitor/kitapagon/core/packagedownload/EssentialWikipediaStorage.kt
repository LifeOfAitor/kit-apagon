package io.github.lifeofaitor.kitapagon.core.packagedownload

import io.github.lifeofaitor.kitapagon.core.packageformat.EssentialWikipedia
import java.io.File

/**
 * Where the essential Wikipedia downloaded with an update is kept, in the storage of the app (decision 0022). The
 * file takes the name it was published with only once checked, so every file listed here is complete.
 */
class EssentialWikipediaStorage(
    val directory: File,
) {
    /** The downloaded essential Wikipedias: one or none, or two if the phone stopped while replacing one. */
    fun downloaded(): List<File> = filesEndingWith(ZIM_SUFFIX)

    fun partFileOf(essential: EssentialWikipedia): File = File(directory, essential.file.name + PART_SUFFIX)

    /** Puts a complete and checked [partFile] in place with one rename, and deletes the essential it replaces. */
    fun install(
        essential: EssentialWikipedia,
        partFile: File,
    ): File? {
        val file = File(directory, essential.file.name)
        if (!partFile.renameTo(file)) return null
        downloaded().filter { it != file }.forEach(::delete)
        return file
    }

    fun delete(file: File) {
        file.delete()
    }

    /** What arrived of another essential is never finished: a newer one replaced it in the list. */
    fun discardPartsExcept(partFile: File) {
        filesEndingWith(PART_SUFFIX).filter { it != partFile }.forEach(File::delete)
    }

    private fun filesEndingWith(suffix: String): List<File> =
        directory
            .listFiles { file -> file.isFile && file.name.endsWith(suffix) }
            .orEmpty()
            .sortedBy { it.name }

    private companion object {
        const val ZIM_SUFFIX = ".zim"
        const val PART_SUFFIX = ".part"
    }
}

/** What became of the download of the essential Wikipedia. */
sealed interface EssentialWikipediaInstall {
    data class Installed(
        val file: File,
    ) : EssentialWikipediaInstall

    data class NotEnoughSpace(
        val neededBytes: Long,
    ) : EssentialWikipediaInstall

    /** The person or the system stopped it; what arrived is kept for the next attempt. */
    data object Stopped : EssentialWikipediaInstall

    data class Failed(
        val failure: DownloadFailure,
    ) : EssentialWikipediaInstall
}

/**
 * Downloads the essential Wikipedia of the signed list, checks it with its SHA-256 and keeps it. Every call blocks,
 * so it must run on a background thread.
 */
class EssentialWikipediaInstaller(
    private val storage: EssentialWikipediaStorage,
    private val downloader: VerifiedDownloader,
    private val usableBytesOf: (File) -> Long = File::getUsableSpace,
) {
    fun install(
        target: DownloadableEssential,
        observer: InstallObserver,
    ): EssentialWikipediaInstall {
        val partFile = storage.partFileOf(target.essential)
        val neededBytes = target.essential.file.sizeBytes - partFile.length() + PackageInstaller.SPACE_MARGIN_BYTES
        return when {
            !storage.directory.isDirectory && !storage.directory.mkdirs() -> {
                EssentialWikipediaInstall.Failed(DownloadFailure.STORAGE)
            }

            usableBytesOf(storage.directory) < neededBytes -> {
                EssentialWikipediaInstall.NotEnoughSpace(neededBytes)
            }

            else -> {
                storage.discardPartsExcept(partFile)
                download(target, partFile, observer)
            }
        }
    }

    private fun download(
        target: DownloadableEssential,
        partFile: File,
        observer: InstallObserver,
    ): EssentialWikipediaInstall {
        val progress =
            ProgressCounter(
                partFile.length(),
                target.essential.file.sizeBytes,
                observer,
            ).also { it.report() }
        return when (val fetched = downloader.download(target.source, partFile, progress)) {
            RangeFetch.Complete -> {
                storage.install(target.essential, partFile)?.let(EssentialWikipediaInstall::Installed)
                    ?: EssentialWikipediaInstall.Failed(DownloadFailure.STORAGE)
            }

            RangeFetch.Stopped -> {
                EssentialWikipediaInstall.Stopped
            }

            is RangeFetch.Failed -> {
                EssentialWikipediaInstall.Failed(fetched.failure)
            }
        }
    }
}
