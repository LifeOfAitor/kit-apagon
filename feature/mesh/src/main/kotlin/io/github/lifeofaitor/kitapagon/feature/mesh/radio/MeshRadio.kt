package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import io.github.lifeofaitor.kitapagon.core.mesh.MeshIdentity
import io.github.lifeofaitor.kitapagon.core.mesh.MeshNode
import io.github.lifeofaitor.kitapagon.core.mesh.MeshNodeListener
import io.github.lifeofaitor.kitapagon.core.mesh.PeerId
import io.github.lifeofaitor.kitapagon.core.mesh.PublicMessage
import io.github.lifeofaitor.kitapagon.core.mesh.RadioConditions
import kotlin.random.Random

/** What the radio tells the session, from the radio thread. */
internal interface MeshRadioListener {
    fun onNearbyPhones(nicknames: List<String>)

    fun onPublicMessage(message: PublicMessage)

    /** Whether this phone keeps failing to advertise, so other phones cannot find it. */
    fun onAdvertisingFailing(isFailing: Boolean)
}

/**
 * The Bluetooth side of the mesh for one session: a GATT server that other phones connect to, the advertising
 * that makes it visible, the search that finds other phones and the connections to them as client, all feeding
 * one [MeshNode]. Everything runs on its own thread, so the node is never called from two threads at once.
 */
internal class MeshRadio(
    private val context: Context,
    identity: MeshIdentity,
    private val listener: MeshRadioListener,
    sdkInt: Int = Build.VERSION.SDK_INT,
) {
    private val thread = HandlerThread(THREAD_NAME).apply { start() }
    private val handler = Handler(thread.looper)
    private val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
    private val links = RadioLinks(::watchWrite)
    private val node =
        MeshNode(identity, links, handler::postDelayedAction, Random.Default, System::currentTimeMillis, NodeEvents())
    private val serverSide = ServerSide()
    private val clientSide = ClientSide()
    private val server = MeshGattServer(context, handler, serverSide)
    private val rhythm =
        RadioRhythm(
            handler,
            adapter?.let { MeshScanner(it, handler, clientSide::onFound) },
            adapter?.let {
                MeshAdvertiser(SystemAdvertisingCalls(it, identity.peerId), handler, listener::onAdvertisingFailing)
            },
            sdkInt,
            node::announce,
        )
    private var conditions: RadioConditions? = null
    private var isRunning = false

    private val refreshNearby =
        object : Runnable {
            override fun run() {
                listener.onNearbyPhones(node.nearbyPeers().map { it.nickname })
                handler.postDelayed(this, NEARBY_REFRESH_MILLIS)
            }
        }

    fun start(conditions: RadioConditions) {
        handler.post {
            isRunning = true
            server.open()
            update(conditions)
            handler.post(refreshNearby)
        }
    }

    /** The battery, the charger or the open app changed. */
    fun update(conditions: RadioConditions) {
        handler.post {
            this.conditions = conditions
            if (isRunning) rhythm.apply(conditions.copy(hasDirectLinks = links.current().isNotEmpty()))
        }
    }

    /**
     * Up to Android 11 a search started with the location off finds nothing, and on some versions keeps finding
     * nothing after the location comes on; a fresh search does not depend on how each version behaves.
     */
    fun restartSearch() {
        handler.post { if (isRunning) rhythm.restartSearch() }
    }

    fun sendPublicMessage(text: String) {
        handler.post { if (isRunning) node.sendPublicMessage(text)?.let(listener::onPublicMessage) }
    }

    /** Stops for good, after a goodbye when [sayGoodbye]; without Bluetooth there is no one to say it to. */
    fun stop(sayGoodbye: Boolean) {
        handler.post {
            if (isRunning) {
                isRunning = false
                if (sayGoodbye) node.leave()
                handler.postDelayed(::shutDown, if (sayGoodbye) GOODBYE_MILLIS else 0L)
            }
        }
    }

    private fun shutDown() {
        handler.removeCallbacksAndMessages(null)
        rhythm.stop()
        clientSide.cancelAll()
        links.all().forEach(RadioLink::close)
        links.clear()
        server.close()
        listener.onNearbyPhones(emptyList())
        listener.onAdvertisingFailing(false)
        thread.quitSafely()
    }

    // Android may never confirm a write; the link then stops waiting, so it does not stay blocked.
    private fun watchWrite(
        link: RadioLink,
        number: Int,
    ) {
        handler.postDelayed(
            { if (links[link.name] === link && link.writeNumber == number) finishWrite(link) },
            WRITE_TIMEOUT_MILLIS,
        )
    }

    private fun finishWrite(link: RadioLink) = link.onWriteFinished { watchWrite(link, it) }

    private fun linkReady(link: RadioLink) {
        val wasAlone = links.current().isEmpty()
        links.add(link)
        node.onLinkConnected(link.name)
        if (wasAlone) conditions?.let(::update)
    }

    private fun linkGone(name: String) {
        links.remove(name) ?: return
        node.onLinkDisconnected(name)
        if (links.current().isEmpty()) conditions?.let(::update)
    }

    private inner class NodeEvents : MeshNodeListener {
        override fun onPublicMessage(message: PublicMessage) = listener.onPublicMessage(message)

        override fun onPeersChanged() = listener.onNearbyPhones(node.nearbyPeers().map { it.nickname })
    }

    private inner class ClientSide : ClientEvents {
        private val planner = ConnectionPlanner(System::currentTimeMillis)
        private val settingUp = mutableMapOf<MeshGattClient, PeerId?>()
        private val linkNames = mutableMapOf<MeshGattClient, String>()

        fun onFound(
            phone: FoundPhone,
            device: BluetoothDevice,
        ) {
            val profile = rhythm.profile
            if (isRunning && profile != null && planner.shouldConnect(phone, snapshot(), profile)) {
                val connection = MeshGattClient(phone.address, handler, this)
                settingUp[connection] = phone.peerId
                connection.connect(context, device)
            }
        }

        fun cancelAll() {
            (settingUp.keys + linkNames.keys).forEach(MeshGattClient::cancel)
        }

        override fun onServerReady(
            connection: MeshGattClient,
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            mtu: Int,
        ) {
            settingUp.remove(connection)
            if (!isRunning) return connection.cancel()
            planner.onLinked(connection.address)
            val name = links.newName("client")
            linkNames[connection] = name
            linkReady(ClientLink(name, connection.address, MeshGattProfile.maxFrameSize(mtu), gatt, characteristic))
        }

        override fun onServerFrame(
            connection: MeshGattClient,
            frame: ByteArray,
        ) {
            linkNames[connection]?.let { node.onFrameReceived(frame, it) }
        }

        override fun onServerWriteDone(connection: MeshGattClient) {
            linkNames[connection]?.let(links::get)?.let(::finishWrite)
        }

        override fun onServerClosed(connection: MeshGattClient) {
            settingUp.remove(connection)
            linkNames.remove(connection)?.let(::linkGone)
        }

        // Every phone linked or being linked, in either direction, so none is linked twice.
        private fun snapshot(): LinkSnapshot =
            LinkSnapshot(
                addresses =
                    (links.all().map { it.address } + settingUp.keys.map { it.address } + serverSide.addresses)
                        .toSet(),
                peerIds = (node.peersOnLinks.values + settingUp.values.filterNotNull()).toSet(),
            )
    }

    private inner class ServerSide : ServerEvents {
        private val linkNames = mutableMapOf<String, String>()
        private val mtus = mutableMapOf<String, Int>()

        val addresses: Set<String> get() = linkNames.keys

        override fun onServiceReady() = rhythm.onServiceReady()

        override fun onClientConnected(device: BluetoothDevice) {
            if (isRunning) linkNames.getOrPut(device.address) { links.newName("server") }
        }

        override fun onClientDisconnected(device: BluetoothDevice) {
            mtus.remove(device.address)
            linkNames.remove(device.address)?.let(::linkGone)
        }

        override fun onClientMtu(
            device: BluetoothDevice,
            mtu: Int,
        ) {
            mtus[device.address] = mtu
            linkNames[device.address]?.let(links::get)?.maxFrameSize = MeshGattProfile.maxFrameSize(mtu)
        }

        override fun onClientSubscribed(device: BluetoothDevice) {
            val name = linkNames[device.address]?.takeIf { isRunning && links[it] == null } ?: return
            val gattServer = server.gattServer ?: return
            val characteristic = server.characteristic
            val mtu = mtus[device.address] ?: MeshGattProfile.DEFAULT_MTU
            characteristic?.let {
                linkReady(ServerLink(name, device.address, MeshGattProfile.maxFrameSize(mtu), gattServer, device, it))
            }
        }

        override fun onClientFrame(
            device: BluetoothDevice,
            frame: ByteArray,
        ) {
            linkNames[device.address]?.let { node.onFrameReceived(frame, it) }
        }

        override fun onNotificationSent(device: BluetoothDevice) {
            linkNames[device.address]?.let(links::get)?.let(::finishWrite)
        }
    }

    private companion object {
        const val THREAD_NAME = "mensajes-cerca"
        const val WRITE_TIMEOUT_MILLIS = 1_000L
        const val GOODBYE_MILLIS = 500L
        const val NEARBY_REFRESH_MILLIS = 30_000L
    }
}

private fun Handler.postDelayedAction(
    delayMillis: Long,
    action: () -> Unit,
) {
    postDelayed(action, delayMillis)
}
