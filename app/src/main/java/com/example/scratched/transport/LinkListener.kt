package com.example.scratched.transport

/** Callbacks are serialized on the coordinator thread. A transport adapter may use
 * dispatch to enqueue a callback, or invoke it directly when already on that thread.
 * onReady indicates link readiness, not completion of the application handshake.
 */
internal interface LinkListener {
    fun dispatch(source: Transport, action: () -> Unit)
    fun onListening(source: Transport)
    fun onConnected(source: Transport)
    fun onReady(source: Transport)
    fun onDataReceived(source: Transport, bytes: ByteArray)
    fun onDataSent(source: Transport)
    fun onDisconnected(source: Transport)
    fun onError(source: Transport, reason: String)
}
