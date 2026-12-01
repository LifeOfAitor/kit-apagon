package io.github.lifeofaitor.kitapagon.feature.mesh

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MeshMessagesTest {
    @Test
    fun aMessageIsNeitherEmptyNorLongerThanBitChatSignsUncompressed() {
        assertTrue(MeshMessages.isValid(" Hola "))
        assertTrue(MeshMessages.isValid("a".repeat(99)))
        assertFalse(MeshMessages.isValid("a".repeat(100)))
        assertFalse(MeshMessages.isValid("ñ".repeat(50)))
        assertFalse(MeshMessages.isValid("   "))
    }
}
