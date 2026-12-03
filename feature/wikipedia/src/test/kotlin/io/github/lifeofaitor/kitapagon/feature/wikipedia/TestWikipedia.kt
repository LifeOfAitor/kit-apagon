package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.zim.FileZimSource
import io.github.lifeofaitor.kitapagon.core.zim.TestArchives
import io.github.lifeofaitor.kitapagon.core.zim.ZimArchive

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
) : WikipediaSource {
    override fun open(): ZimArchive {
        failure?.let { throw it }
        return ZimArchive.open(FileZimSource(TestArchives.file), ZstdJniDecompressor)
    }

    override fun list(): String = list.invoke()
}
