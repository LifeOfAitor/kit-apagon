package io.github.lifeofaitor.kitapagon.core.mesh

import kotlin.random.Random

/** What the mesh tells the app. */
interface MeshNodeListener {
    fun onPublicMessage(message: PublicMessage)

    /** A phone announced itself for the first time, changed its nickname or said goodbye. */
    fun onPeersChanged()
}

/**
 * This phone on the mesh during one session: it reads what arrives, relays it, keeps the phones nearby and the
 * public chat, and sends its own announcements and messages (decision 0020). The Bluetooth layer only reports
 * links and frames and calls [announce] at the rhythm of its radio profile.
 *
 * It is not thread-safe: the Bluetooth layer calls it from a single thread.
 */
class MeshNode(
    private val identity: MeshIdentity,
    private val links: MeshLinks,
    private val scheduler: RelayScheduler,
    random: Random,
    clockMillis: () -> Long,
    private val listener: MeshNodeListener,
) {
    private val peers = PeerDirectory(clockMillis)
    private val chat = PublicChat(identity, peers, clockMillis)
    private val relay = MeshRelay(identity.peerId, links, scheduler, random, clockMillis)
    private val fragments = FragmentAssembler(READ_TYPES, clockMillis)
    private val directPeers = mutableMapOf<String, PeerId>()

    val peerId: PeerId get() = identity.peerId

    /**
     * The phone at the other end of each link, once it announced itself on it with every hop left, which only a
     * direct neighbour does. The Bluetooth layer uses it to avoid linking twice to the same phone.
     */
    val peersOnLinks: Map<String, PeerId> get() = directPeers

    /** Introduces this phone on a link that has just connected, once the other phone listens (as BitChat). */
    fun onLinkConnected(link: String) {
        scheduler.schedule(ANNOUNCE_DELAY_MILLIS) {
            if (link in links.current()) relay.sendOwn(chat.announcement(), toLinks = listOf(link))
        }
    }

    fun onLinkDisconnected(link: String) {
        directPeers.remove(link)
    }

    fun onFrameReceived(
        frame: ByteArray,
        link: String,
    ) {
        val packet = relay.onFrameReceived(frame, link) ?: return
        if (packet.header.type == MessageTypes.FRAGMENT) readFragment(packet, link) else read(packet, link)
    }

    /** Sends this phone's announcement to every link; nearby phones forget those they stop hearing from. */
    fun announce() = relay.sendOwn(chat.announcement())

    /** Sends a public message and returns it as this phone shows it, or null if the text is empty or too long. */
    fun sendPublicMessage(text: String): PublicMessage? {
        val packet = chat.compose(text) ?: return null
        relay.sendOwn(packet)
        return PublicMessage(identity.peerId, identity.nickname, text.trim(), packet.header.timestampMillis)
    }

    /** Says goodbye on every link, before the mesh is turned off. */
    fun leave() = relay.sendOwn(chat.leave())

    /** The phones heard from in the last 3 minutes, as BitChat counts them (`STALE_PEER_TIMEOUT_MS`). */
    fun nearbyPeers(): List<KnownPeer> = peers.seenWithin(NEARBY_MILLIS)

    private fun read(
        packet: MeshPacket,
        link: String,
    ) {
        when (packet.header.type) {
            MessageTypes.ANNOUNCE -> readAnnouncement(packet, link)
            MessageTypes.LEAVE -> if (peers.onLeave(packet)) listener.onPeersChanged()
            MessageTypes.MESSAGE -> chat.read(packet)?.let(listener::onPublicMessage)
        }
    }

    private fun readAnnouncement(
        packet: MeshPacket,
        link: String,
    ) {
        val before = peers.peer(packet.sender)
        val peer = peers.onAnnouncement(packet) ?: return
        if (packet.header.timeToLive == RelayRule.ORIGINAL_TIME_TO_LIVE) directPeers[link] = peer.peerId
        if (peer.nickname != before?.nickname) listener.onPeersChanged()
    }

    // The joined packet must come from the same phone as its fragments, or anyone could wrap someone else's.
    private fun readFragment(
        fragmentPacket: MeshPacket,
        link: String,
    ) {
        PayloadReader
            .payloadOf(fragmentPacket)
            ?.let(Fragment::decode)
            ?.let { fragments.add(fragmentPacket.sender, it) }
            ?.let(PacketCodec::decode)
            ?.takeIf { it.sender == fragmentPacket.sender && relay.isFirstJoined(it) }
            ?.let { read(it, link) }
    }

    private companion object {
        val READ_TYPES = setOf(MessageTypes.ANNOUNCE, MessageTypes.MESSAGE, MessageTypes.LEAVE)
        const val ANNOUNCE_DELAY_MILLIS = 200L
        const val NEARBY_MILLIS = 3 * 60 * 1000L
    }
}
