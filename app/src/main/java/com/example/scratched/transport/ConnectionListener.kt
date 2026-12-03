package com.example.scratched.transport

/**
 * ConnectionListener is an interface through which the transport connection notifies other
 * application components if events as they occur.
 *
 * For example, when data is received via BLE, the BleClient must notify the DirectChat component.
 * However, it does not need to be aware of DirectChat's existence to do so.
 */

internal interface ConnectionListener {
    fun dispatch(source: Transport, action: () -> Unit)
    fun onListening(source: Transport)
    fun onConnected(source: Transport)
    fun onReady(source: Transport)
    fun onDataReceived(source: Transport, bytes: ByteArray)
    fun onDataSent(source: Transport)
    fun onDisconnected(source: Transport)
    fun onError(source: Transport, reason: String)
}