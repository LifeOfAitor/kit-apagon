package io.github.lifeofaitor.kitapagon.feature.wikipedia

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PicturePlaceholdersTest {
    @Test
    fun anArchiveTaggedWithoutPicturesLeavesThemOut() {
        assertTrue(PicturePlaceholders.areLeftOut("wikipedia;_category:wikipedia;_pictures:no;_videos:no"))
        assertTrue(PicturePlaceholders.areLeftOut("_pictures:no"))
    }

    @Test
    fun anyOtherArchiveKeepsItsPictures() {
        assertFalse(PicturePlaceholders.areLeftOut(null))
        assertFalse(PicturePlaceholders.areLeftOut(""))
        assertFalse(PicturePlaceholders.areLeftOut("wikipedia;_pictures:yes;_videos:no"))
        assertFalse(PicturePlaceholders.areLeftOut("wikipedia;_pictures:no_really"))
    }
}
