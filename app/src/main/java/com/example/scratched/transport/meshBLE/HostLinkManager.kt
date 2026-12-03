@file:Suppress("DEPRECATION")
package com.example.scratched.transport.meshBLE

import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.example.scratched.constants.AppConstants.GATT
import com.example.scratched.transport.LinkListener
import com.example.scratched.transport.Transport
import java.util.ArrayDeque

/** One GATT server, independent logical links, one serialized indication pipeline. */
@SuppressLint("MissingPermission")
internal class HostLinkManager(
    private val context: Context,
    private val manager: BluetoothManager,
    private val listener: LinkListener,
    private val onIncoming: (Transport) -> Unit,
    private val onListening: () -> Unit,
    private val onFailure: (String) -> Unit
) : BluetoothGattServerCallback() {
    private val handler = Handler(Looper.getMainLooper())
    private var server: BluetoothGattServer? = null
    private var closed = false
    var isListening = false
        private set
    private val links = mutableMapOf<String, ServerLink>()
    private val channel = BluetoothGattCharacteristic(GATT.CHARACTERISTIC_UUID,
        BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_INDICATE,
        BluetoothGattCharacteristic.PERMISSION_WRITE)
    private val subscription = BluetoothGattDescriptor(GATT.DESCRIPTOR_UUID, BluetoothGattDescriptor.PERMISSION_WRITE)

    private inner class ServerLink(val device: BluetoothDevice) : Transport {
        var subscribed = false
        override fun open() = Unit // incoming connection is already open
        override fun write(bytes: ByteArray): Boolean {
            if (!isCurrent(this) || !subscribed || bytes.isEmpty() || bytes.size > 20 ||
                pending.any { it.link === this } || inFlight?.link === this) return false
            pending.addLast(Pending(this, bytes.copyOf()))
            pump()
            return true
        }
        override fun close() { remove(this, true) }
    }

    private inner class Pending(val link: ServerLink, val bytes: ByteArray)
    private val pending = ArrayDeque<Pending>()
    private var inFlight: Pending? = null
    private val indicationTimeout = Runnable {
        // Without completion Android may still own the shared characteristic. Do not
        // advance the queue or misattribute a late callback; reset the server instead.
        if (inFlight != null) fail("Нет подтверждения GATT-индикации")
    }
    private val registrationTimeout = Runnable {
        if (!isListening && !closed) fail("Не удалось зарегистрировать GATT-сервис")
    }

    fun open() {
        val service = BluetoothGattService(GATT.SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)
        check(channel.addDescriptor(subscription))
        check(service.addCharacteristic(channel))
        server = checkNotNull(manager.openGattServer(context, this))
        check(server?.addService(service) == true)
        handler.postDelayed(registrationTimeout, 10_000L)
    }

    private fun dispatch(action: () -> Unit) {
        handler.post {
            if (!closed) {
                try { action() }
                catch (e: RuntimeException) { fail(e.message ?: "Ошибка GATT-сервера") }
            }
        }
    }

    override fun onServiceAdded(status: Int, service: BluetoothGattService) = dispatch {
        if (status == BluetoothGatt.GATT_SUCCESS && service.uuid == GATT.SERVICE_UUID) {
            handler.removeCallbacks(registrationTimeout)
            isListening = true
            onListening()
        } else fail("Не удалось зарегистрировать GATT-сервис (" + status + ")")
    }

    override fun onConnectionStateChange(device: BluetoothDevice?, status: Int, newState: Int) = dispatch {
        if (device == null) return@dispatch
        if (status == BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_CONNECTED) {
            if (!isListening || links.size >= 8) {
                if (!links.containsKey(device.address)) server?.cancelConnection(device)
                return@dispatch
            }
            if (!links.containsKey(device.address)) {
                val link = ServerLink(device)
                links[device.address] = link
                onIncoming(link)
                if (isCurrent(link)) listener.onConnected(link)
            }
        } else if (status != BluetoothGatt.GATT_SUCCESS || newState == BluetoothProfile.STATE_DISCONNECTED) {
            links[device.address]?.let { link ->
                remove(link, false)
                if (status == BluetoothGatt.GATT_SUCCESS) listener.onDisconnected(link)
                else listener.onError(link, "Ошибка BLE-соединения (" + status + ")")
            }
        }
    }

    private fun isCurrent(link: ServerLink): Boolean = !closed && links[link.device.address] === link
    private fun remove(link: ServerLink, disconnect: Boolean) {
        if (links[link.device.address] !== link) return
        links.remove(link.device.address)
        link.subscribed = false
        pending.removeAll { it.link === link }
        if (disconnect) runCatching { server?.cancelConnection(link.device) }
        // Keep an in-flight operation until its callback or watchdog, even after disconnect.
    }

    private fun respond(device: BluetoothDevice, id: Int, accepted: Boolean): Boolean {
        val status = if (accepted) BluetoothGatt.GATT_SUCCESS else BluetoothGatt.GATT_REQUEST_NOT_SUPPORTED
        val sent = server?.sendResponse(device, id, status, 0, null) == true
        if (!sent) links[device.address]?.let { listener.onError(it, "Не удалось отправить GATT-ответ") }
        return sent
    }

    override fun onDescriptorWriteRequest(device: BluetoothDevice, requestId: Int,
        descriptor: BluetoothGattDescriptor, preparedWrite: Boolean, responseNeeded: Boolean,
        offset: Int, value: ByteArray) {
        val bytes = value.copyOf()
        dispatch {
            val link = links[device.address]
            val enable = bytes.contentEquals(BluetoothGattDescriptor.ENABLE_INDICATION_VALUE)
            val disable = bytes.contentEquals(BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE)
            val accepted = link != null && descriptor.uuid == subscription.uuid && offset == 0 &&
                !preparedWrite && (enable || disable)
            if (responseNeeded && !respond(device, requestId, accepted)) return@dispatch
            if (accepted && link != null && isCurrent(link)) {
                if (enable && !link.subscribed) {
                    link.subscribed = true
                    listener.onReady(link)
                } else if (disable && link.subscribed) {
                    listener.onDisconnected(link)
                }
            }
        }
    }

    override fun onCharacteristicWriteRequest(device: BluetoothDevice, requestId: Int,
        characteristic: BluetoothGattCharacteristic, preparedWrite: Boolean, responseNeeded: Boolean,
        offset: Int, value: ByteArray) {
        val bytes = value.copyOf()
        dispatch {
            val link = links[device.address]
            val accepted = link?.subscribed == true && characteristic.uuid == channel.uuid &&
                !preparedWrite && responseNeeded && offset == 0 && bytes.size in 1..20
            if (responseNeeded && !respond(device, requestId, accepted)) return@dispatch
            if (accepted && link != null && isCurrent(link)) listener.onDataReceived(link, bytes)
        }
    }

    private fun pump() {
        if (closed || inFlight != null) return
        while (pending.isNotEmpty()) {
            val operation = pending.removeFirst()
            if (!isCurrent(operation.link) || !operation.link.subscribed) continue
            val active = server ?: return
            inFlight = operation
            val accepted = runCatching {
                if (Build.VERSION.SDK_INT >= 33) {
                    active.notifyCharacteristicChanged(operation.link.device, channel, true, operation.bytes) ==
                        BluetoothStatusCodes.SUCCESS
                } else {
                    channel.value = operation.bytes
                    active.notifyCharacteristicChanged(operation.link.device, channel, true)
                }
            }.getOrDefault(false)
            if (accepted) {
                handler.postDelayed(indicationTimeout, 10_000L)
                return
            }
            inFlight = null
            listener.onError(operation.link, "Не удалось отправить GATT-индикацию")
            if (inFlight != null || closed) return
        }
    }

    override fun onNotificationSent(device: BluetoothDevice, status: Int) = dispatch {
        val operation = inFlight ?: return@dispatch
        if (operation.link.device.address != device.address) return@dispatch
        handler.removeCallbacks(indicationTimeout)
        inFlight = null
        if (isCurrent(operation.link)) {
            if (status == BluetoothGatt.GATT_SUCCESS) listener.onDataSent(operation.link)
            else listener.onError(operation.link, "Ошибка GATT-индикации (" + status + ")")
        }
        pump()
    }

    private fun fail(reason: String) {
        if (closed) return
        val affected = links.values.toList()
        close()
        affected.forEach { listener.onError(it, reason) }
        onFailure(reason)
    }

    fun close() {
        if (closed) return
        closed = true
        isListening = false
        handler.removeCallbacks(indicationTimeout)
        handler.removeCallbacks(registrationTimeout)
        pending.clear()
        inFlight = null
        val old = server
        server = null
        links.values.forEach { runCatching { old?.cancelConnection(it.device) } }
        links.clear()
        runCatching { old?.close() }
    }
}
