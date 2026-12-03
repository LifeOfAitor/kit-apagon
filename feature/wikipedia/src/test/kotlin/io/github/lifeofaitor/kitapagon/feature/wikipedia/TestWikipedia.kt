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

/** The test ZIM file of core:zim, read with the zstd of the app, and a list of its own. */
class TestWikipedia(
    private val list: () -> String = { TEST_LIST },
    private val failure: Exception? = null,
    override val kind: WikipediaKind = WikipediaKind.Essential,
) : WikipediaSource {
    /** How many times the file was closed, to check that switching closes the one being read. */
    var closings = 0
        private set

    override fun open(): ZimArchive {
        failure?.let { throw it }
        val access = RandomAccessFile(TestArchives.file, "r")
        val owner =
            Closeable {
                closings++
                access.close()
            }
        return ZimArchive.open(
            RegionZimSource(access.channel, 0, TestArchives.file.length(), owner),
            ZstdJniDecompressor,
        )
    }

    override fun list(): String = list.invoke()
}

/** A shelf with only this Wikipedia, as on a phone without packages. */
fun shelfOf(vararg sources: WikipediaSource) = WikipediaShelf { sources.toList() }
