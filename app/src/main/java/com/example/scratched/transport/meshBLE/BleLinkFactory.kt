package com.example.scratched.transport.meshBLE

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import com.example.scratched.transport.LinkFactory
import com.example.scratched.transport.LinkListener
import com.example.scratched.transport.Transport

/** Composition adapter: only the BLE layer constructs Android GATT implementations. */
@SuppressLint("MissingPermission")
internal class BleLinkFactory(context: Context, private val advertiser: BleAdvertiser) : LinkFactory {
    private val app = context.applicationContext
    private val manager get() = checkNotNull(app.getSystemService(BluetoothManager::class.java))
    private var server: HostLinkManager? = null

    override fun start(listener: LinkListener, onIncoming: (Transport) -> Unit, onFailure: (String) -> Unit) {
        server?.let {
            if (it.isListening) advertiser.startAdvertising()
            return
        }
        lateinit var next: HostLinkManager
        next = HostLinkManager(app, manager, listener, onIncoming, {
            if (server === next) advertiser.startAdvertising()
        }, { reason ->
            if (server === next) {
                server = null
                advertiser.stopAdvertising()
                onFailure(reason)
            }
        })
        server = next
        try { next.open() }
        catch (e: RuntimeException) {
            server = null
            next.close()
            advertiser.stopAdvertising()
            throw e
        }
    }

    override fun createClient(address: String, listener: LinkListener): Transport =
        ClientLinkManager(app, listener, checkNotNull(manager.adapter).getRemoteDevice(address))

    override fun stop() {
        advertiser.stopAdvertising()
        val old = server
        server = null
        old?.close()
    }
}
