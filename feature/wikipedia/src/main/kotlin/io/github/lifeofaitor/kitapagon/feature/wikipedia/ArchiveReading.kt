package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.zim.ZimFormatException
import java.io.IOException

/**
 * What [read] gives, or [fallback] when the archive cannot be read: the file is damaged, the storage fails, or the
 * screen closed it while another thread was still reading. The screen then shows less, but the app never closes.
 */
internal inline fun <T> readOr(
    fallback: T,
    read: () -> T,
): T =
    try {
        read()
    } catch (expectedForADamagedFile: ZimFormatException) {
        fallback
    } catch (expectedWhenTheFileCannotBeRead: IOException) {
        fallback
    }
