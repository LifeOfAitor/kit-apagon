package io.github.lifeofaitor.kitapagon.feature.wikipedia

import android.content.Context
import android.os.Environment
import io.github.lifeofaitor.kitapagon.core.packagedownload.DownloadFailure
import io.github.lifeofaitor.kitapagon.core.packagedownload.PackageVolume
import io.github.lifeofaitor.kitapagon.core.packagedownload.Transfer
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaInstall
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaPackageInstaller
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaPackageStorage
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection
import java.io.File

/** Follows a download: it can stop it, and learns how much of the file has arrived. */
interface DownloadObserver {
    fun shouldStop(): Boolean

    fun onProgress(
        receivedBytes: Long,
        totalBytes: Long,
    )
}

/** Downloads and keeps an optional package in the place with [volumeId]; the app gives the real one. */
fun interface WikipediaPackageInstallation {
    fun install(
        collection: KiwixCollection,
        volumeId: String,
        observer: DownloadObserver,
    ): WikipediaInstall
}

/**
 * The installation of the app: it finds the place by its identifier, which may be gone if the card was taken out, and
 * counts the progress from what a cut download had already received.
 */
class StorageWikipediaPackageInstallation(
    private val storage: () -> WikipediaPackageStorage,
    private val installer: (WikipediaPackageStorage) -> WikipediaPackageInstaller,
) : WikipediaPackageInstallation {
    override fun install(
        collection: KiwixCollection,
        volumeId: String,
        observer: DownloadObserver,
    ): WikipediaInstall {
        val current = storage()
        val volume =
            current.volumes.firstOrNull { it.id == volumeId } ?: return WikipediaInstall.Failed(DownloadFailure.STORAGE)
        val received = current.partFileOf(collection, volume).length()
        return installer(
            current,
        ).install(collection, volume, CountingTransfer(observer, received, collection.file.sizeBytes))
    }

    private class CountingTransfer(
        private val observer: DownloadObserver,
        private var receivedBytes: Long,
        private val totalBytes: Long,
    ) : Transfer {
        override fun shouldStop(): Boolean = observer.shouldStop()

        override fun onBytes(byteCount: Long) {
            receivedBytes += byteCount
            observer.onProgress(receivedBytes, totalBytes)
        }
    }
}

/** The places of the phone where the packages can be kept: its own memory and, if there is one, its SD card. */
object WikipediaPackageVolumes {
    const val PHONE = "telefono"
    const val CARD = "tarjeta"
    private const val FOLDER = "wikipedia"

    fun of(context: Context): List<PackageVolume> {
        val phone = PackageVolume(PHONE, File(context.filesDir, FOLDER), isRemovable = false)
        val cards =
            context
                .getExternalFilesDirs(null)
                .filterNotNull()
                .filter { Environment.isExternalStorageRemovable(it) }
                .filter { Environment.getExternalStorageState(it) == Environment.MEDIA_MOUNTED }
                .mapIndexed { position, directory ->
                    PackageVolume(
                        if (position ==
                            0
                        ) {
                            CARD
                        } else {
                            "$CARD-${position + 1}"
                        },
                        File(directory, FOLDER),
                        isRemovable = true,
                    )
                }
        return listOf(phone) + cards
    }
}
