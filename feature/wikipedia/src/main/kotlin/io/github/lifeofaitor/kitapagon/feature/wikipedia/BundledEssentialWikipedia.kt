package io.github.lifeofaitor.kitapagon.feature.wikipedia

import android.content.res.AssetManager
import io.github.lifeofaitor.kitapagon.core.zim.RegionZimSource
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import java.io.Closeable
import java.io.IOException

/** Where the screen reads the Wikipedia and the approved list whose topics make its index. */
interface WikipediaSource {
    /** Throws IOException or ZimFormatException when there is none or it cannot be read. */
    fun open(): ZimArchive

    /** The text of the approved list (docs/wikipedia-esencial.md). Throws IOException when there is none. */
    fun list(): String
}

/**
 * The essential Wikipedia the app carries (decision 0022), opened in place inside the APK: the build stores it
 * without compression, so it is a plain region of the APK file and nothing is copied to the phone.
 */
class BundledEssentialWikipedia(
    private val assets: AssetManager,
) : WikipediaSource {
    override fun open(): ZimArchive {
        val descriptor = assets.openFd(ASSET_PATH)
        val input =
            try {
                descriptor.createInputStream()
            } catch (failure: IOException) {
                descriptor.close()
                throw failure
            }
        val owner =
            Closeable {
                input.close()
                descriptor.close()
            }
        return ZimArchive.open(
            RegionZimSource(input.channel, descriptor.startOffset, descriptor.length, owner),
            ZstdJniDecompressor,
        )
    }

    override fun list(): String = assets.open(LIST_ASSET_PATH).bufferedReader().use { it.readText() }

    companion object {
        /** Where the build puts it among the assets of the app (FetchEssentialWikipedia, in build-logic). */
        const val ASSET_PATH = "wikipedia/esencial.zim"

        /** Where this module copies the approved list when it is built. */
        const val LIST_ASSET_PATH = "wikipedia/lista.md"
    }
}
