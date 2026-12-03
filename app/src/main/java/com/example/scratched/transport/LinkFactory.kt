package com.example.scratched.transport

/** A listener accepts independent links; closing one link must not stop listening. */
internal interface LinkFactory {
    fun start(listener: LinkListener, onIncoming: (Transport) -> Unit, onFailure: (String) -> Unit)
    fun createClient(address: String, listener: LinkListener): Transport
    fun stop()
}
