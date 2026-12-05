package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import io.github.lifeofaitor.kitapagon.core.mesh.MeshLinks

/**
 * The links of the radio that are ready to carry frames, which are the ones the node sees. Every call comes from
 * the radio thread.
 */
internal class RadioLinks(
    private val onWriteStarted: (RadioLink, Int) -> Unit,
) : MeshLinks {
    private val ready = LinkedHashMap<String, RadioLink>()
    private var linksCreated = 0

    override fun current(): List<String> = ready.keys.toList()

    override fun maxFrameSize(link: String): Int = ready[link]?.maxFrameSize ?: 0

    override fun send(
        link: String,
        frame: ByteArray,
    ) {
        val target = ready[link] ?: return
        target.send(frame) { onWriteStarted(target, it) }
    }

    operator fun get(link: String): RadioLink? = ready[link]

    fun all(): List<RadioLink> = ready.values.toList()

    /** A name that never repeats within a session, so a frame of an old link is never taken for a new one's. */
    fun newName(role: String): String {
        linksCreated++
        return "$role-$linksCreated"
    }

    fun add(link: RadioLink) {
        ready[link.name] = link
    }

    fun remove(link: String): RadioLink? = ready.remove(link)

    fun clear() = ready.clear()
}
