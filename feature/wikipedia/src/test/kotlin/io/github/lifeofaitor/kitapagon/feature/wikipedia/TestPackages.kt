package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.packagedownload.InstalledWikipediaPackage
import io.github.lifeofaitor.kitapagon.core.packagedownload.PackageVolume
import io.github.lifeofaitor.kitapagon.core.packagedownload.WikipediaPackageStorage
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixCollection
import io.github.lifeofaitor.kitapagon.core.packageformat.KiwixFlavour
import io.github.lifeofaitor.kitapagon.core.packageformat.RemoteFile
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

/** A package as the signed index lists it, with the address it has at Kiwix. */
fun kiwixPackage(
    topic: String,
    title: String,
    flavour: KiwixFlavour,
    sizeBytes: Long,
) = KiwixCollection(
    topic,
    title,
    flavour,
    "2026-10",
    RemoteFile(
        "https://download.kiwix.org/zim/wikipedia/wikipedia_es_${topic}_${flavour.wireName}_2026-10.zim",
        sizeBytes,
        "a".repeat(64),
    ),
)

val MEDICINE = kiwixPackage("medicine", "Medicina", KiwixFlavour.NOPIC, 171_000_000)
val MEDICINE_WITH_PICTURES = kiwixPackage("medicine", "Medicina", KiwixFlavour.MAXI, 469_000_000)
val WHOLE_WIKIPEDIA = kiwixPackage("all", "Toda la Wikipedia", KiwixFlavour.NOPIC, 13_298_000_000)
val TEST_CATALOGUE = listOf(MEDICINE, MEDICINE_WITH_PICTURES, WHOLE_WIKIPEDIA)

/** Remembers what the screen asks and lets the test say how each download goes. */
class FakePackageDownloads : WikipediaPackageDownloads {
    val started = mutableListOf<Triple<KiwixCollection, String, Boolean>>()
    val cancelled = mutableListOf<KiwixCollection>()
    override val states = MutableStateFlow<Map<String, PackageDownloadState>>(emptyMap())

    override suspend fun start(
        collection: KiwixCollection,
        volumeId: String,
        mobileDataAllowed: Boolean,
    ) {
        started += Triple(collection, volumeId, mobileDataAllowed)
    }

    override fun cancel(collection: KiwixCollection) {
        cancelled += collection
    }
}

/** The phone and, if [cardFreeBytes] is given, a card, in [root], with the free room the test decides. */
class TestPlaces(
    private val root: File,
    var phoneFreeBytes: Long = 50_000_000_000,
    var cardFreeBytes: Long? = null,
) {
    val storage: () -> WikipediaPackageStorage = {
        val phone = PackageVolume(WikipediaPackageVolumes.PHONE, File(root, "telefono"), false) { phoneFreeBytes }
        val card =
            cardFreeBytes?.let { free ->
                PackageVolume(WikipediaPackageVolumes.CARD, File(root, "tarjeta"), true) { free }
            }
        WikipediaPackageStorage(listOfNotNull(phone, card))
    }

    /** A package already on the phone, as if downloaded and checked; its file is not a real ZIM file. */
    fun installed(collection: KiwixCollection): InstalledWikipediaPackage {
        val current = storage()
        val volume = current.volumes.first()
        volume.directory.mkdirs()
        val part = current.partFileOf(collection, volume)
        java.io.RandomAccessFile(part, "rw").use { it.setLength(collection.file.sizeBytes) }
        return checkNotNull(current.install(collection, volume, part))
    }
}
