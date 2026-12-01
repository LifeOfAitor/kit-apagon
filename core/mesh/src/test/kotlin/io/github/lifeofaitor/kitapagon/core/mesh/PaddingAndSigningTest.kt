package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PaddingAndSigningTest {
    @Test
    fun bothAppsPadASmallFrameToTheFirstBlockRepeatingThePadLength() {
        val frame = ByteArray(100) { 7 }

        PaddingRule.entries.forEach { rule ->
            val padded = rule.pad(frame)

            assertEquals(256, padded.size)
            assertContentEquals(frame, padded.copyOf(100))
            assertEquals(List(156) { 156.toByte() }, padded.drop(100))
        }
    }

    // Android reserves 16 bytes before choosing a block, so near the end of a block it moves to the next one,
    // and when that needs more than 255 pad bytes it does not pad at all.
    @Test
    fun theAppsDisagreeNearTheEndOfABlockAndAboveFiveHundredAndTwelveBytes() {
        assertEquals(256, PaddingRule.IOS.pad(ByteArray(245)).size)
        assertEquals(245, PaddingRule.ANDROID.pad(ByteArray(245)).size)
        assertEquals(768, PaddingRule.IOS.pad(ByteArray(600)).size)
        assertEquals(600, PaddingRule.ANDROID.pad(ByteArray(600)).size)
    }

    @Test
    fun aFrameThatFillsItsBlockOrPassesTheLastOneIsLeftAsItIs() {
        PaddingRule.entries.forEach { rule ->
            assertEquals(2049, rule.pad(ByteArray(2049)).size)
        }
        assertEquals(256, PaddingRule.IOS.pad(ByteArray(256)).size)
    }

    @Test
    fun theSignedBytesHaveNoSignatureATimeToLiveOfZeroAndNoSyncMark() {
        val packet = assertNotNull(PacketCodec.decode(Frames.publicMessage("Hola")))

        val preimage = SigningPreimage.forSigning(packet)

        val signed = assertNotNull(PacketCodec.decode(preimage))
        assertEquals(0, signed.header.timeToLive)
        assertNull(signed.signature)
        assertEquals(256, preimage.size)
        assertContentEquals(PacketCodec.encode(packet.unsigned(), PaddingRule.IOS), preimage)
    }

    @Test
    fun aSmallPacketHasOnePreimageAndOneNearTheEndOfABlockHasTwo() {
        val small = assertNotNull(PacketCodec.decode(Frames.publicMessage("Hola")))
        // 30 bytes of header, sender and recipient plus 215 of text: 245 bytes before padding.
        val nearTheEnd = assertNotNull(PacketCodec.decode(Frames.publicMessage("a".repeat(215))))

        assertEquals(1, SigningPreimage.candidatesForVerifying(small).size)
        assertEquals(listOf(256, 245), SigningPreimage.candidatesForVerifying(nearTheEnd).map { it.size })
    }

    @Test
    fun aCompressedPayloadIsSignedAsItTravelled() {
        val text = "Agua potable en la plaza. ".repeat(10).toByteArray()
        val compressed = Frames.rawDeflate(text)
        val sizeField = byteArrayOf((text.size shr 8).toByte(), text.size.toByte())
        val frame =
            Frames.concat(
                Frames.header(1, 0x02, 7, 0x01 or 0x04, 2 + compressed.size),
                Frames.SENDER,
                Frames.EVERYONE,
                sizeField,
                compressed,
            )
        val packet = assertNotNull(PacketCodec.decode(frame))

        val preimage = SigningPreimage.forSigning(packet)

        assertContentEquals(compressed, preimage.copyOfRange(frame.size - compressed.size, frame.size))
    }
}
