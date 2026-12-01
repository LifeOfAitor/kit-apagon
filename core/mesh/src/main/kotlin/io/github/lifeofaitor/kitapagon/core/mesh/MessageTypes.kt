package io.github.lifeofaitor.kitapagon.core.mesh

/**
 * The packet types of the BitChat protocol that this app reads (WHITEPAPER.md, section 4). Packets of any
 * other type are not read, only relayed.
 */
object MessageTypes {
    const val ANNOUNCE = 0x01
    const val MESSAGE = 0x02
    const val LEAVE = 0x03
    const val FRAGMENT = 0x20
}

/** The other packet types of BitChat (`MessageType.swift`): this app only relays them, by their rules. */
internal object RelayedMessageTypes {
    const val COURIER_ENVELOPE = 0x04
    const val NOISE_HANDSHAKE = 0x10
    const val NOISE_ENCRYPTED = 0x11
    const val REQUEST_SYNC = 0x21
    const val FILE_TRANSFER = 0x22
    const val BOARD_POST = 0x23
    const val PREKEY_BUNDLE = 0x24
    const val PING = 0x26
    const val PONG = 0x27
    const val NOSTR_CARRIER = 0x28
    const val VOICE_FRAME = 0x29
    const val ANNOUNCE_V2 = 0x2C
}

/**
 * The largest payload BitChat accepts for each packet type, before and after decompression, and how much a
 * compressed payload may expand. The same limits as the iOS app (`PacketPayloadLimits.swift`), so this app never
 * accepts what BitChat would refuse, and an attacker cannot make it allocate more than that.
 */
internal object PayloadLimits {
    private const val FRAGMENT_BYTES = 1_280
    private const val CONTROL_BYTES = 4 * 1024
    private const val REQUEST_SYNC_BYTES = 8 * 1024
    private const val ENVELOPE_BYTES = 64 * 1024

    // iOS lets file transfers and encrypted frames reach about 1 MiB, but they only travel the radio in
    // fragments, which this app relays without joining. Keeping them to the default protects modest phones.
    private const val DEFAULT_BYTES = 128 * 1024

    private const val MAX_DEFLATE_RATIO = 1_032
    private const val MAX_MEDIA_DEFLATE_RATIO = 32

    private val controlTypes =
        setOf(
            MessageTypes.ANNOUNCE,
            RelayedMessageTypes.ANNOUNCE_V2,
            MessageTypes.LEAVE,
            RelayedMessageTypes.BOARD_POST,
            RelayedMessageTypes.PREKEY_BUNDLE,
            RelayedMessageTypes.VOICE_FRAME,
            RelayedMessageTypes.NOISE_HANDSHAKE,
            RelayedMessageTypes.PING,
            RelayedMessageTypes.PONG,
        )

    fun maxPayloadBytes(type: Int): Int =
        when (type) {
            in controlTypes -> CONTROL_BYTES
            MessageTypes.FRAGMENT -> FRAGMENT_BYTES
            RelayedMessageTypes.REQUEST_SYNC -> REQUEST_SYNC_BYTES
            RelayedMessageTypes.COURIER_ENVELOPE, RelayedMessageTypes.NOSTR_CARRIER -> ENVELOPE_BYTES
            else -> DEFAULT_BYTES
        }

    fun maxDeflateRatio(type: Int): Int =
        when (type) {
            RelayedMessageTypes.FILE_TRANSFER, RelayedMessageTypes.NOISE_ENCRYPTED -> MAX_MEDIA_DEFLATE_RATIO
            else -> MAX_DEFLATE_RATIO
        }
}
