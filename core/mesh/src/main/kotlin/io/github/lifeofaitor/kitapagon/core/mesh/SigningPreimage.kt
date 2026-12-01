package io.github.lifeofaitor.kitapagon.core.mesh

/**
 * The bytes that a BitChat sender signs with Ed25519: the frame of the packet without its signature, with the
 * time to live at 0 so relays can lower it, and padded (`BitchatPacket.toBinaryDataForSigning` in both apps).
 * The payload is taken exactly as it travelled, compressed or not.
 */
object SigningPreimage {
    /** What this app signs. Its packets stay at sizes where both padding rules give the same bytes. */
    fun forSigning(packet: MeshPacket): ByteArray = PacketCodec.encode(packet.unsigned(), PaddingRule.IOS)

    /**
     * Every preimage a received signature may cover: iOS and Android pad some sizes differently, and a valid
     * signature from either must be accepted.
     */
    fun candidatesForVerifying(packet: MeshPacket): List<ByteArray> {
        val unsigned = packet.unsigned()
        return PaddingRule.entries
            .map { PacketCodec.encode(unsigned, it) }
            .distinctBy { it.toList() }
    }
}
