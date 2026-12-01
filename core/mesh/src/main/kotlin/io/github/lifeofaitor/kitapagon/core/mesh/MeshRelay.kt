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

    /** Sends a packet of this phone on every link, and remembers it so its echoes are ignored. */
    fun sendOwn(packet: MeshPacket) {
        duplicates.firstTime(packet)
        val frame = PacketCodec.encode(packet)
        links.current().forEach { links.send(it, frame) }
    }

    private fun scheduleRelay(
        frame: ByteArray,
        ingressLink: String,
        packet: MeshPacket,
    ) {
        val decision = RelayRule.decide(packet, localPeerId, links.current().size) ?: return
        val relayed = PacketCodec.withTimeToLive(frame, decision.timeToLive)
        val delay = random.nextInt(decision.delayMillis.first, decision.delayMillis.last + 1).toLong()
        scheduler.schedule(delay) {
            links.current().filter { it != ingressLink }.forEach { links.send(it, relayed) }
        }
    }
}
