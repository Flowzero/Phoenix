package com.example.scratched.transport.BLE.server

import android.bluetooth.BluetoothDevice

/**
 * One single incoming connection from other device
 */

internal class BleIncomingConnection(
    private val device: BluetoothDevice
) {
    companion object {
        private const val TAG = "BleServerConnection"
    }

    var subscribed: Boolean = false
}