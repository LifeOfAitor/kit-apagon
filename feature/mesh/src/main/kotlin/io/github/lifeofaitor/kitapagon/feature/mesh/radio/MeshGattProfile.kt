package io.github.lifeofaitor.kitapagon.feature.mesh.radio

import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattService
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanSettings
import android.os.ParcelUuid
import io.github.lifeofaitor.kitapagon.core.mesh.PeerId
import io.github.lifeofaitor.kitapagon.core.mesh.RadioMode
import java.util.UUID

/**
 * The Bluetooth side of the BitChat protocol, as both published apps use it (investigación 14, apartado 8): one
 * service with one characteristic that takes writes and sends notifications, advertised with the 8-byte
 * identifier of the phone in the scan response and without the phone's name.
 */
internal object MeshGattProfile {
    /** The service of the published apps; the iOS development builds use a test one that never meets this one. */
    val serviceUuid: UUID = UUID.fromString("F47B5E2D-4A9E-4C5A-9B3F-8E1D2C3A4B5C")
    val characteristicUuid: UUID = UUID.fromString("A1B2C3D4-E5F6-4A5B-8C9D-0E1F2A3B4C5D")

    /** The standard descriptor where a client turns notifications on. */
    val notificationsDescriptorUuid: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    /** What BitChat asks for; a link that cannot get more than the default is closed. */
    const val REQUESTED_MTU = 517
    const val DEFAULT_MTU = 23

    /** Each write or notification loses 3 bytes of the MTU to the ATT header. */
    private const val ATT_HEADER_BYTES = 3

    fun maxFrameSize(mtu: Int): Int = mtu - ATT_HEADER_BYTES

    fun service(): BluetoothGattService {
        val characteristic =
            BluetoothGattCharacteristic(
                characteristicUuid,
                BluetoothGattCharacteristic.PROPERTY_READ or
                    BluetoothGattCharacteristic.PROPERTY_WRITE or
                    BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE or
                    BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                BluetoothGattCharacteristic.PERMISSION_READ or BluetoothGattCharacteristic.PERMISSION_WRITE,
            )
        characteristic.addDescriptor(
            BluetoothGattDescriptor(
                notificationsDescriptorUuid,
                BluetoothGattDescriptor.PERMISSION_READ or BluetoothGattDescriptor.PERMISSION_WRITE,
            ),
        )
        return BluetoothGattService(serviceUuid, BluetoothGattService.SERVICE_TYPE_PRIMARY).apply {
            addCharacteristic(characteristic)
        }
    }

    fun advertiseData(): AdvertiseData =
        AdvertiseData
            .Builder()
            .addServiceUuid(ParcelUuid(serviceUuid))
            .setIncludeDeviceName(false)
            .setIncludeTxPowerLevel(false)
            .build()

    /** The identifier lets a phone that finds this one again under a new address know it is already linked. */
    fun scanResponse(peerId: PeerId): AdvertiseData =
        AdvertiseData
            .Builder()
            .addServiceData(ParcelUuid(serviceUuid), peerId.toByteArray())
            .setIncludeDeviceName(false)
            .setIncludeTxPowerLevel(false)
            .build()

    /** Android stops searches without a filter when the screen turns off, and Samsung refuses empty filters. */
    fun scanFilters(): List<ScanFilter> = listOf(ScanFilter.Builder().setServiceUuid(ParcelUuid(serviceUuid)).build())

    fun scanSettings(mode: RadioMode): ScanSettings {
        val builder = ScanSettings.Builder().setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES).setReportDelay(0)
        when (mode) {
            RadioMode.PERFORMANCE -> {
                builder
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                    .setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE)
                    .setNumOfMatches(ScanSettings.MATCH_NUM_MAX_ADVERTISEMENT)
            }

            RadioMode.BALANCED -> {
                builder
                    .setScanMode(ScanSettings.SCAN_MODE_BALANCED)
                    .setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE)
                    .setNumOfMatches(ScanSettings.MATCH_NUM_ONE_ADVERTISEMENT)
            }

            RadioMode.POWER_SAVER, RadioMode.ULTRA_LOW_POWER -> {
                builder
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_POWER)
                    .setMatchMode(ScanSettings.MATCH_MODE_STICKY)
                    .setNumOfMatches(ScanSettings.MATCH_NUM_ONE_ADVERTISEMENT)
            }
        }
        return builder.build()
    }

    fun advertiseSettings(mode: RadioMode): AdvertiseSettings {
        val (advertiseMode, power) =
            when (mode) {
                RadioMode.PERFORMANCE -> {
                    AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY to AdvertiseSettings.ADVERTISE_TX_POWER_HIGH
                }

                RadioMode.BALANCED -> {
                    AdvertiseSettings.ADVERTISE_MODE_BALANCED to AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM
                }

                RadioMode.POWER_SAVER -> {
                    AdvertiseSettings.ADVERTISE_MODE_LOW_POWER to AdvertiseSettings.ADVERTISE_TX_POWER_LOW
                }

                RadioMode.ULTRA_LOW_POWER -> {
                    AdvertiseSettings.ADVERTISE_MODE_LOW_POWER to AdvertiseSettings.ADVERTISE_TX_POWER_ULTRA_LOW
                }
            }
        return AdvertiseSettings
            .Builder()
            .setAdvertiseMode(advertiseMode)
            .setTxPowerLevel(power)
            .setConnectable(true)
            .setTimeout(0)
            .build()
    }
}
