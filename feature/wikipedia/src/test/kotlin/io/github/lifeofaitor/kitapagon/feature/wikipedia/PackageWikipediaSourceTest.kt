package io.github.lifeofaitor.kitapagon.feature.wikipedia

import io.github.lifeofaitor.kitapagon.core.packagedownload.InstalledWikipediaPackage
import io.github.lifeofaitor.kitapagon.core.zim.TestArchives
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.IOException

class PackageWikipediaSourceTest {
    private val installed = InstalledWikipediaPackage(MEDICINE, TestArchives.file, WikipediaPackageVolumes.CARD)

    @Test
    fun opensTheDownloadedFileWhereItWasKept() {
        val source = PackageWikipediaSource(installed)

        source.open().use { archive -> assertNotNull(archive.entry("Hipotermia")) }
        assertEquals(WikipediaKind.Package(MEDICINE, WikipediaPackageVolumes.CARD), source.kind)
    }

    @Test(expected = IOException::class)
    fun aPackageHasNoListOfTopics() {
        PackageWikipediaSource(installed).list()
    }

    @Test
    fun aPackageOpensWithoutAnIndexByTopic() {
        val opened = checkNotNull(openWikipedia(PackageWikipediaSource(installed)))

        opened.archive.use { assertEquals(ArticleIndex.EMPTY, opened.ready.index) }
    }
}
