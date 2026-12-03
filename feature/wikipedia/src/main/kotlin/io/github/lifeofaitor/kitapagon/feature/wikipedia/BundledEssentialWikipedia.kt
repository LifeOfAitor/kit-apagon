package io.github.lifeofaitor.kitapagon.feature.wikipedia

import android.content.res.AssetManager
import io.github.lifeofaitor.kitapagon.core.zim.RegionZimSource
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import java.io.Closeable
import java.io.IOException

/**
 * The essential Wikipedia the app carries (decision 0022), opened in place inside the APK: the build stores it
 * without compression, so it is a plain region of the APK file and nothing is copied to the phone.
 */
object BundledEssentialWikipedia {
    /** Where the build puts it among the assets of the app (FetchEssentialWikipedia, in build-logic). */
    const val ASSET_PATH = "wikipedia/esencial.zim"

    /** Throws IOException when the app has no essential Wikipedia, and ZimFormatException when it is damaged. */
    fun open(assets: AssetManager): ZimArchive {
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
}
