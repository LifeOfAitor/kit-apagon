package io.github.lifeofaitor.kitapagon.core.mesh

import java.security.MessageDigest
import java.util.PriorityQueue
import kotlin.random.Random

/** A clock that only moves when the scheduled actions run, so a whole mesh can be simulated in a test. */
class VirtualScheduler : RelayScheduler {
    var now = 0L
        private set
    private var order = 0L
    private val queue = PriorityQueue(compareBy<Task>({ it.time }, { it.order }))

    private class Task(
        val time: Long,
        val order: Long,
        val action: () -> Unit,
    )

    override fun schedule(
        delayMillis: Long,
        action: () -> Unit,
    ) {
        queue.add(Task(now + delayMillis, order++, action))
    }

    fun runUntilIdle() {
        while (queue.isNotEmpty()) {
            val task = queue.poll()
            now = task.time
            task.action()
        }
    }
}

/** Phones joined by direct links, each one with its own [MeshRelay], exchanging frames through the scheduler. */
class SimulatedMesh(
    seed: Int = 1,
) {
    val scheduler = VirtualScheduler()
    private val random = Random(seed)
    private val phones = mutableMapOf<String, Phone>()
    var framesSent = 0
        private set

    inner class Phone(
        val name: String,
    ) : MeshLinks {
        val peerId = PeerId.of(MessageDigest.getInstance("SHA-256").digest(name.toByteArray()).copyOf(8))
        val neighbours = mutableListOf<String>()
        val read = mutableListOf<MeshPacket>()
        val relay = MeshRelay(peerId, this, scheduler, random) { scheduler.now }

        override fun current(): List<String> = neighbours.toList()

        override fun maxFrameSize(link: String): Int = LARGE_LINK

        override fun send(
            link: String,
            frame: ByteArray,
        ) {
            framesSent++
            scheduler.schedule(TRANSIT_MILLIS) {
                val receiver = phones.getValue(link)
                receiver.relay.onFrameReceived(frame, name)?.let { receiver.read += it }
            }
        }

        fun sendPublicMessage(text: String): MeshPacket {
            val packet =
                MeshPacket(
                    header = PacketHeader(1, MessageTypes.MESSAGE, RelayRule.ORIGINAL_TIME_TO_LIVE, scheduler.now),
                    sender = peerId,
                    recipient = PeerId.BROADCAST,
                    route = emptyList(),
                    body = PacketBody.Plain(text.toByteArray()),
                    signature = ByteArray(64),
                )
            relay.sendOwn(packet)
            return packet
        }
    }

    fun phone(name: String): Phone = phones.getOrPut(name) { Phone(name) }

    fun link(
        first: String,
        second: String,
    ) {
        phone(first).neighbours += second
        phone(second).neighbours += first
    }

    fun chain(vararg names: String) = names.toList().zipWithNext().forEach { (first, second) -> link(first, second) }

    private companion object {
        const val TRANSIT_MILLIS = 5L
        const val LARGE_LINK = 514
    }
}
