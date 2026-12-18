package io.github.lifeofaitor.kitapagon.feature.mesh

import io.github.lifeofaitor.kitapagon.core.mesh.PeerId
import io.github.lifeofaitor.kitapagon.core.ui.theme.NicknamePalette
import org.junit.Assert.assertEquals
import org.junit.Test

class NicknameColorsTest {
    private fun peer(byte: Int) = PeerId.of(ByteArray(PeerId.SIZE_IN_BYTES) { byte.toByte() })

    @Test
    fun aPhoneKeepsItsColourAndDifferentPhonesGetDifferentOnes() {
        val colours = (0 until 40).map { NicknameColors.of(peer(it), isDarkMode = false) }

        assertEquals(NicknameColors.of(peer(7), isDarkMode = false), NicknameColors.of(peer(7), isDarkMode = false))
        assertEquals(NicknamePalette.light.toSet(), colours.toSet())
    }

    @Test
    fun aPhoneHasTheSameHueInLightAndDarkMode() {
        (0 until 40).forEach {
            val index = NicknamePalette.light.indexOf(NicknameColors.of(peer(it), isDarkMode = false))
            assertEquals(NicknamePalette.dark[index], NicknameColors.of(peer(it), isDarkMode = true))
        }
    }
}
