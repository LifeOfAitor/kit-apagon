package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.zim.RegionZimSource
import io.github.lifeofaitor.kitapagon.core.zim.TestArchives
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive
import java.io.Closeable
import java.io.RandomAccessFile

/** A list for the test ZIM file: "Congelación" and the whole topic "Electricidad" are not in that file. */
val TEST_LIST =
    """
    # Wikipedia esencial

    ## Artículos (7)

    ### Frío y calor (3)

    - Hipotermia
    - Congelación
    - Quemadura

    ### Agua (2)

    - Agua potable
    - Deshidratación

    ### Química (1)

    - Ácido

    ### Electricidad (1)

    - Generador eléctrico
    """.trimIndent()

/**
 * The test ZIM file of core:zim, read with the zstd of the app, and a list of its own. With [losesTheFileOnceOpen]
 * the file can no longer be read as soon as it is open, as when the storage fails.
 */
class TestWikipedia(
    private val list: () -> String = { TEST_LIST },
    private val failure: Exception? = null,
    private val losesTheFileOnceOpen: Boolean = false,
) : WikipediaSource {
    /** How many times the file was closed, to check that switching closes the one being read. */
    var closings = 0
        private set

    private var access: RandomAccessFile? = null

    override fun open(): ZimArchive {
        failure?.let { throw it }
        val opened = RandomAccessFile(TestArchives.file, "r").also { access = it }
        val owner =
            Closeable {
                closings++
                opened.close()
            }
        val archive =
            ZimArchive.open(
                RegionZimSource(opened.channel, 0, TestArchives.file.length(), owner),
                ZstdJniDecompressor,
            )
        if (losesTheFileOnceOpen) loseTheFile()
        return archive
    }

    /** The file stops being readable under the reader, as when the screen closes it while a search reads it. */
    fun loseTheFile() {
        access?.close()
    }

    override fun list(): String = list.invoke()
}
