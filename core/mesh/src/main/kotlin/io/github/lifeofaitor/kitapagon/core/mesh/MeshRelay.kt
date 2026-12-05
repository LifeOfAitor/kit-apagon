package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.random.Random

/** Runs an action after a delay; the Bluetooth layer gives the real one, tests a virtual clock. */
fun interface RelayScheduler {
    fun schedule(
        delayMillis: Long,
        action: () -> Unit,
    )
}

/** The direct links of this phone and how to write a frame on one of them. */
interface MeshLinks {
    fun current(): List<String>

    /** The largest frame one write carries on [link]: on Bluetooth, the negotiated MTU minus its 3-byte header. */
    fun maxFrameSize(link: String): Int

    fun send(
        link: String,
        frame: ByteArray,
    )
}

/**
 * The part of the mesh that needs no radio: every frame that arrives is read once, handed to the app, and relayed
 * once with the hop limits and random waits of BitChat; the frames of this phone go out on every link
 * (decision 0020). The Bluetooth layer only moves frames; everything that decides is here, and tested with several
 * phones simulated in memory.
 *
 * BitChat also sends a public message to only about log2 of the links and cancels its relay when a copy arrives
 * first (WHITEPAPER.md section 4.2). What that leaves undelivered, its history sync recovers later. This app has
 * no history sync, so every relay goes to every link but the one it came from: in an emergency, reaching the phone
 * behind a single bridge matters more than the airtime saved. It is a choice of each phone and changes nothing on
 * the wire.
 *
 * A frame bigger than what a link carries in one write goes out in fragments sized for that link, as in the iOS
 * app. Those fragments are remembered like the phone's own packets, so their echoes are not relayed again.
 */
class MeshRelay(
    private val localPeerId: PeerId,
    private val links: MeshLinks,
    private val scheduler: RelayScheduler,
    private val random: Random,
    clockMillis: () -> Long,
) {
    private val duplicates = DuplicateFilter(clockMillis)

    /**
     * The packet in a frame received on [link], the first time it arrives; null for copies, for this phone's own
     * packets coming back and for frames that break the protocol. BitChat does not filter repeated fragments; this
     * app does, because it relays to every link and a repeated piece would otherwise be relayed again each time.
     */
    fun onFrameReceived(
        frame: ByteArray,
        link: String,
    ): MeshPacket? {
        val packet = PacketCodec.decode(frame) ?: return null
        val isForTheApp = duplicates.firstTime(packet) && packet.sender != localPeerId
        if (isForTheApp) scheduleRelay(frame, link, packet)
        return packet.takeIf { isForTheApp }
    }

    /**
     * Sends a packet of this phone on [toLinks], every link unless told otherwise, and remembers it so its echoes
     * are ignored.
     */
    fun sendOwn(
        packet: MeshPacket,
        toLinks: List<String> = links.current(),
    ) {
        duplicates.firstTime(packet)
        val frame = PacketCodec.encode(packet)
        toLinks.forEach { deliver(it, frame, packet) }
    }

    /**
     * Remembers a packet joined from its fragments and says whether it is the first time it is seen. It is not
     * relayed: its fragments already went to every link.
     */
    fun isFirstJoined(packet: MeshPacket): Boolean = duplicates.firstTime(packet)

    private fun scheduleRelay(
        frame: ByteArray,
        ingressLink: String,
        packet: MeshPacket,
    ) {
        val decision = RelayRule.decide(packet, localPeerId, links.current().size) ?: return
        val relayed = PacketCodec.withTimeToLive(frame, decision.timeToLive)
        val relayedPacket = packet.withTimeToLive(decision.timeToLive)
        val delay = random.nextInt(decision.delayMillis.first, decision.delayMillis.last + 1).toLong()
        scheduler.schedule(delay) {
            links.current().filter { it != ingressLink }.forEach { deliver(it, relayed, relayedPacket) }
        }
    }

    private fun deliver(
        link: String,
        frame: ByteArray,
        packet: MeshPacket,
    ) {
        val maxFrameSize = links.maxFrameSize(link)
        if (frame.size <= maxFrameSize) {
            links.send(link, frame)
        } else {
            FragmentSplitter.split(packet, frame, maxFrameSize, random).orEmpty().forEach {
                duplicates.firstTime(it)
                links.send(link, PacketCodec.encode(it))
            }
        }
    }
}
