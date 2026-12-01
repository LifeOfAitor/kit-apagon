package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class FragmentAssemblerTest {
    private val frame = Frames.publicMessage("Mensaje largo. ".repeat(40))
    private val sender = PeerId.of(Frames.SENDER)
    private val otherSender = PeerId.of(ByteArray(8) { 0x44 })
    private var now = 0L

    private fun assembler(limits: FragmentAssembler.Limits = FragmentAssembler.Limits()) =
        FragmentAssembler(setOf(MessageTypes.MESSAGE), { now }, limits)

    private fun fragments(
        identifier: ByteArray = ByteArray(8) { it.toByte() },
        pieceSize: Int = 200,
    ) = Frames
        .fragmentPayloads(frame, MessageTypes.MESSAGE, identifier, pieceSize)
        .map { assertNotNull(Fragment.decode(it)) }

    @Test
    fun joinsThePiecesInAnyOrderIgnoringRepeatedOnes() {
        val assembler = assembler()
        val pieces = fragments()

        val order = listOf(pieces.last()) + pieces.reversed()

        val results = order.map { assembler.add(sender, it) }

        assertEquals(order.size - 1, results.count { it == null })
        assertContentEquals(frame, results.last())
        assertNotNull(PacketCodec.decode(frame))
    }

    @Test
    fun keepsThePiecesOfDifferentSendersApart() {
        val assembler = assembler()
        val pieces = fragments()

        pieces.dropLast(1).forEach { assembler.add(sender, it) }

        assertNull(assembler.add(otherSender, pieces.last()))
        assertContentEquals(frame, assembler.add(sender, pieces.last()))
    }

    @Test
    fun onlyJoinsPacketsThisAppReads() {
        val assembler = assembler()
        val fileTransfer = Frames.fragmentPayloads(frame, 0x22).map { assertNotNull(Fragment.decode(it)) }

        assertEquals(List(fileTransfer.size) { null }, fileTransfer.map { assembler.add(sender, it) })
    }

    @Test
    fun forgetsAPacketWhenAPieceDisagreesAboutTheTotal() {
        val assembler = assembler()
        val pieces = fragments()
        val disagreeing = Frames.fragmentPayloads(frame, MessageTypes.MESSAGE, pieceSize = 100).first()

        assembler.add(sender, pieces[0])
        assembler.add(sender, assertNotNull(Fragment.decode(disagreeing)))

        assertNull(pieces.drop(1).map { assembler.add(sender, it) }.last())
    }

    @Test
    fun forgetsAPacketThatDoesNotCompleteInThirtySeconds() {
        val assembler = assembler()
        val pieces = fragments()

        pieces.dropLast(1).forEach { assembler.add(sender, it) }
        now += 30_001

        assertNull(assembler.add(sender, pieces.last()))
    }

    @Test
    fun refusesAPacketLargerThanTheLimitForOne() {
        val assembler = assembler(FragmentAssembler.Limits(maxBytesPerPacket = frame.size - 1))

        assertEquals(List(fragments().size) { null }, fragments().map { assembler.add(sender, it) })
    }

    @Test
    fun dropsTheOldestPacketWhenTooManyAreIncomplete() {
        val assembler = assembler(FragmentAssembler.Limits(maxPacketsAtOnce = 1))
        val first = fragments(identifier = ByteArray(8) { 1 })
        val second = fragments(identifier = ByteArray(8) { 2 })

        assembler.add(sender, first[0])

        assertContentEquals(frame, second.map { assembler.add(sender, it) }.last())
        assertNull(first.drop(1).map { assembler.add(sender, it) }.last())
    }

    @Test
    fun dropsTheOldestPacketWhenTheIncompleteOnesTakeTooMuchMemory() {
        val assembler = assembler(FragmentAssembler.Limits(maxBytesInTotal = frame.size + 100))
        val first = fragments(identifier = ByteArray(8) { 1 })
        val second = fragments(identifier = ByteArray(8) { 2 })

        assembler.add(sender, first[0])

        assertContentEquals(frame, second.map { assembler.add(sender, it) }.last())
        assertNull(first.drop(1).map { assembler.add(sender, it) }.last())
    }

    @Test
    fun aFragmentNeedsAHeaderDataAndAnIndexBelowItsTotal() {
        val header = Frames.fragmentPayloads(frame, MessageTypes.MESSAGE).first().copyOf(13)
        val noTotal = Frames.fragmentPayloads(frame, MessageTypes.MESSAGE).first()
        noTotal[10] = 0
        noTotal[11] = 0
        val indexTooHigh = Frames.fragmentPayloads(frame, MessageTypes.MESSAGE).first().also { it[9] = 0x7F }

        assertNull(Fragment.decode(header))
        assertNull(Fragment.decode(noTotal))
        assertNull(Fragment.decode(indexTooHigh))
    }
}
