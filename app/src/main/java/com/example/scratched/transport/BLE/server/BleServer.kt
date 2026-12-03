package com.example.scratched.transport.BLE.server

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.content.Context
import android.util.Log
import com.example.scratched.constants.AppConstants
import com.example.scratched.transport.ConnectionListener

/**
 * Manages server-side connections:
 * - opens up a GATT-server,
 * - registers GATT-service,
 * - accepts connections,
 * - retrieves raw data,
 * - stops GATT-server
 *
 * NOTE: BleServer (GATT-server) and a separate BleIncomingConnection have different lifetime.
 *       The server can run even if no one is connected to it. A connection may be
 *       closed, but the server should continue to operate and accept other users.
 */

@SuppressLint("MissingPermission")
internal class BleServer(
    private val context: Context,

    /**
     * BleServer reports on events as they occur,
     * without knowing exactly who is processing them
     */
    private val listener: ConnectionListener,

    private val bluetoothManager: BluetoothManager
) : BluetoothGattServerCallback() {
    companion object {
        private const val TAG = "BleServer"
    }

    private var gattServer: BluetoothGattServer? = null
    private var gattServiceRegistered = false
    private val isReady: Boolean
        get() = gattServer != null && gattServiceRegistered

    // map of connections: one GATT-server serves multiple connections
    private val connections = mutableMapOf<BluetoothDevice, BleIncomingConnection>()

    private val channel = BluetoothGattCharacteristic(
        AppConstants.GATT.CHARACTERISTIC_UUID,
        BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_INDICATE,
        BluetoothGattCharacteristic.PERMISSION_WRITE
    )

    private val subscription = BluetoothGattDescriptor(
        AppConstants.GATT.DESCRIPTOR_UUID,
        BluetoothGattDescriptor.PERMISSION_WRITE
    )

    fun open() {
        val service = BluetoothGattService(
            AppConstants.GATT.SERVICE_UUID,
            BluetoothGattService.SERVICE_TYPE_PRIMARY
        )

        // service contains a characteristic (channel) and the characteristic has descriptor
        check(channel.addDescriptor(subscription)) { "Failed to add GATT descriptor" }
        check(service.addCharacteristic(channel)) { "Failed to add GATT characteristic" }

        gattServer = checkNotNull(bluetoothManager.openGattServer(context, this)) {
            "Failed to open GATT server"
        }
        // check if request to register service is accepted. onServiceAdded checks if service registered
        check(gattServer?.addService(service) == true) { "Failed to add GATT service" }
    }

    override fun onServiceAdded(status: Int, service: BluetoothGattService) {
        if (status == BluetoothGatt.GATT_SUCCESS && service.uuid == AppConstants.GATT.SERVICE_UUID) {
            gattServiceRegistered = true
        } else {
            // TODO: release server resources
            // TODO: notify about server failure
        }
    }

    override fun onConnectionStateChange(
        device: BluetoothDevice?,
        status: Int,
        newState: Int
    ) {
        Log.d(TAG, "Connection state changed:\n" +
                   "                 device =$device,\n" +
                   "                 status =$status,\n" +
                   "                 state  =$newState")

        if (device == null) {
            Log.w(TAG, "Ignoring callback: device is null")
            return
        }

        if (status != BluetoothGatt.GATT_SUCCESS) {
            Log.e(TAG, "Connection failed")

            val removedConnection = connections.remove(device)

            if (newState != BluetoothGatt.STATE_DISCONNECTED) {
                gattServer?.cancelConnection(device)
            }
            // TODO: Notify listener if connection was registered
            return
        }

        when (newState) {
            BluetoothGatt.STATE_CONNECTED -> {
                if (!isReady) {
                    Log.w(TAG, "Connection rejected, server is not ready")
                    gattServer?.cancelConnection(device)
                    return
                }
                if (connections.containsKey(device)) {
                    Log.d(TAG, "Connection already registered: device=$device")
                    return
                }

                val newConnection = BleIncomingConnection(device)
                connections[device] = newConnection
                Log.i(TAG, "Device connected:\n " +
                           "device=$device,\n" +
                           "activeConnections=${connections.size}")
                // TODO: Notify listener
            }

            BluetoothGatt.STATE_DISCONNECTED -> {
                val disconnectedConnection = connections.remove(device)

                if (disconnectedConnection == null) {
                    Log.d(TAG, "Unregistered device disconnected: device=$device")
                    return
                }
                Log.i(TAG, "Device disconnected: device=$device")
                // TODO: Notify listener
            }

            else -> {
                Log.d(TAG, "Unhandled connection state:\n" +
                           "device=$device,\n" +
                           "state=$newState")
            }
        }
    }

    override fun onDescriptorWriteRequest(
        device: BluetoothDevice?,
        requestId: Int,
        descriptor: BluetoothGattDescriptor,
        preparedWrite: Boolean,
        responseNeeded: Boolean,
        offset: Int,
        value: ByteArray
    ) {

        if (device == null) {
            Log.w(TAG, "Ignoring write request: device is null")
            return
        }

        val connection = connections[device]

        val enableIndications = value.contentEquals(
            BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
        )
        val disableIndications = value.contentEquals(
            BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE
        )

        val responseStatus = when {
            !isReady -> {
                BluetoothGatt.GATT_FAILURE
            }
            connection == null -> {
                BluetoothGatt.GATT_FAILURE
            }
            descriptor.uuid != subscription.uuid -> {
                BluetoothGatt.GATT_REQUEST_NOT_SUPPORTED
            }
            descriptor.characteristic?.uuid != channel.uuid -> {
                    BluetoothGatt.GATT_REQUEST_NOT_SUPPORTED
            }
            // use our own fragmentation
            preparedWrite -> {
                BluetoothGatt.GATT_REQUEST_NOT_SUPPORTED
            }
            // we don't need offset
            offset != 0 -> {
                BluetoothGatt.GATT_INVALID_OFFSET
            }
            value.size != 2 -> {
                BluetoothGatt.GATT_INVALID_ATTRIBUTE_LENGTH
            }
            !enableIndications && !disableIndications -> {
                BluetoothGatt.GATT_REQUEST_NOT_SUPPORTED
            }
            else -> {
                BluetoothGatt.GATT_SUCCESS
            }
        }

        // event if response is invalid, respond since the client might be waiting for a response
        if (!respond(device, requestId, responseStatus, responseNeeded)) {
            // TODO: Handle connection error
            return
        }

        // stop processing if the request was rejected
        if (responseStatus != BluetoothGatt.GATT_SUCCESS) {
            Log.w(TAG, "Descriptor write request rejected")
            return
        }

        // update connection subscription state
        val activeConnection = connection ?: return
        val wasSubscribed = activeConnection.subscribed

        activeConnection.subscribed = enableIndications

        // check whether subscription state has changed
        if (wasSubscribed == activeConnection.subscribed) {
            Log.d(TAG, "Subscription state unchanged: device=$device")
            return
        }

        // notify about subscription state change
        if (activeConnection.subscribed) {
            Log.i(TAG, "Indications enabled: device=$device")
            // TODO: Notify listener about connection readiness
        } else {
            Log.i(TAG, "Indications disabled: device=$device")
            // TODO: Notify listener about subscription removal
        }
    }

    /**
     * Handles incoming data from remote devices.
     *
     * The payload may contain user profiles, message fragments,
     * network packets, or other application-level data.
     *
     * BleServer treats the payload as raw bytes and does not
     * interpret its contents.
     */
    override fun onCharacteristicWriteRequest(
        device: BluetoothDevice?,
        requestId: Int,
        characteristic: BluetoothGattCharacteristic?,
        preparedWrite: Boolean,
        responseNeeded: Boolean,
        offset: Int,
        value: ByteArray?
    ) {
        if (device == null) {
            Log.w(TAG, "Ignoring write request: device is null")
            return
        }

        val connection = connections[device]

        val requestStatus = when {
            !isReady -> {
                BluetoothGatt.GATT_FAILURE
            }
            connection == null -> {
                BluetoothGatt.GATT_FAILURE
            }
            !connection.subscribed -> {
                BluetoothGatt.GATT_FAILURE
            }
            characteristic?.uuid != channel.uuid -> {
                BluetoothGatt.GATT_REQUEST_NOT_SUPPORTED
            }
            characteristic.service?.uuid != AppConstants.GATT.SERVICE_UUID -> {
                BluetoothGatt.GATT_REQUEST_NOT_SUPPORTED
            }
            // use our own fragmentation
            preparedWrite -> {
                BluetoothGatt.GATT_REQUEST_NOT_SUPPORTED
            }
            !responseNeeded -> {
                BluetoothGatt.GATT_REQUEST_NOT_SUPPORTED
            }
            // we don't need offset
            offset != 0 -> {
                BluetoothGatt.GATT_INVALID_OFFSET
            }
            (value == null || value.isEmpty()) -> {
                BluetoothGatt.GATT_INVALID_ATTRIBUTE_LENGTH
            }
            else -> {
                BluetoothGatt.GATT_SUCCESS
            }
        }

        // event if request is invalid, respond since the client might be waiting for a response
        if (!respond(device, requestId, requestStatus, responseNeeded)) {
            // TODO: Handle connection error
            return
        }

        if (requestStatus != BluetoothGatt.GATT_SUCCESS) {
            return
        }

        // TODO: pass the data to listener
    }


    /**
     * Sends a response to an incoming GATT request if required
     *
     * @return true if no response is required or the response
     * was successfully submitted; false otherwise.
     */
    private fun respond(
        device: BluetoothDevice,
        requestId: Int,
        status: Int,
        responseNeeded: Boolean
    ): Boolean {
        if (!responseNeeded) return true

        val responseSent = gattServer?.sendResponse(
            device,
            requestId,
            status,
            0,
            null
        ) == true

        if (!responseSent) {
            Log.e(TAG, "Failed to send GATT response")
        }

        return responseSent
    }

    /**
     * TODO: write() and etc.
     */


}