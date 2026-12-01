package io.github.lifeofaitor.kitapagon.core.mesh

import io.kotest.property.Arb
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.byte
import io.kotest.property.arbitrary.byteArray
import io.kotest.property.arbitrary.constant
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.orNull
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertNotNull

class PacketCodecPropertyTest {
    private val peerIds = Arb.byteArray(Arb.constant(8), Arb.byte()).map(PeerId::of)

    private val packets =
        arbitrary {
            val version = Arb.int(1..2).bind()
            MeshPacket(
                header =
                    PacketHeader(
                        version = version,
                        type = Arb.int(0..255).bind(),
                        timeToLive = Arb.int(0..255).bind(),
                        timestampMillis = Arb.long().bind(),
                        isSyncResponse = Arb.boolean().bind(),
                    ),
                sender = peerIds.bind(),
                recipient = peerIds.orNull().bind(),
                route = if (version == 2) Arb.list(peerIds, 0..3).bind() else emptyList(),
                body = PacketBody.Plain(Arb.byteArray(Arb.int(0..1000), Arb.byte()).bind()),
                signature = Arb.byteArray(Arb.constant(64), Arb.byte()).orNull().bind(),
            )
        }

    @Test
    fun everyPacketReadsBackToTheSameBytesWithOrWithoutPadding() =
        runTest {
            checkAll(500, packets, Arb.boolean()) { packet, padded ->
                val frame = PacketCodec.encode(packet, PaddingRule.IOS.takeIf { padded })

                val read = assertNotNull(PacketCodec.decode(frame))

                assertContentEquals(PacketCodec.encode(packet), PacketCodec.encode(read))
            }
        }
}
