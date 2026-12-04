package com.example.scratched.feature.chat

import com.example.scratched.transport.LinkFactory
import com.example.scratched.transport.LinkListener
import com.example.scratched.transport.Transport
import com.example.scratched.user.UserProfile
import org.junit.Assert.*
import org.junit.Test

/**
 * Real DirectChat + UserProfile + ChatFrames; only platform transport,
 * scheduler and persistence are replaced at their interfaces.
 */
class DirectChatLab1IntegrationTest {
    private class Clock : ChatScheduler {
        private val timers = mutableSetOf<() -> Unit>()
        override fun post(action: () -> Unit) = action()
        override fun after(milliseconds: Long, action: () -> Unit): () -> Unit {
            timers.add(action)
            return { timers.remove(action); Unit }
        }
    }

    private class Wire(private val listener: LinkListener) : Transport {
        val writes = mutableListOf<ByteArray>()
        var closed = false
        override fun open() = Unit
        override fun write(bytes: ByteArray): Boolean {
            if (closed) return false
            writes.add(bytes.copyOf())
            return true
        }
        override fun close() { closed = true }
        fun receive(bytes: ByteArray) = listener.dispatch(this) {
            listener.onDataReceived(this, bytes)
        }
        fun ack() = listener.dispatch(this) { listener.onDataSent(this) }
        fun receiveText(text: String) = ChatFrames.encode(text).forEach { receive(it) }
    }

    private class Factory : LinkFactory {
        private lateinit var listener: LinkListener
        private lateinit var incoming: (Transport) -> Unit
        override fun start(listener: LinkListener, onIncoming: (Transport) -> Unit,
                           onFailure: (String) -> Unit) {
            this.listener = listener
            incoming = onIncoming
        }
        override fun createClient(address: String, listener: LinkListener): Transport =
            Wire(listener)
        override fun stop() = Unit
        fun accept(): Wire = Wire(listener).also { incoming(it) }
    }

    private class Fixture {
        val local = UserProfile(1, "Local")
        val remote = UserProfile(2, "Анна")
        val saved = mutableListOf<Pair<Int, ChatMessage>>()
        val factory = Factory()
        val chat = DirectChat(factory, { local },
            { peer, message -> saved.add(peer.id to message) }, Clock())

        init { chat.host() }
        fun begin(): Wire = factory.accept().also { it.receive(remote.encode()) }
        fun ready(): Wire = begin().also { it.ack() }
    }

    @Test fun profileHandshakeThenFragmentedMessageReachesCorrectStore() {
        val f = Fixture()
        try {
            val wire = f.begin()
            assertEquals(f.local, UserProfile.decode(wire.writes.single()))
            assertEquals(ChatPhase.SETUP, f.chat.states.value[f.remote.id]?.phase)
            wire.ack()
            assertEquals(ChatPhase.READY, f.chat.states.value[f.remote.id]?.phase)
            val text = "Привет 🙂".repeat(12)
            val frames = ChatFrames.encode(text)
            frames.dropLast(1).forEach { wire.receive(it) }
            assertTrue(f.saved.isEmpty())
            wire.receive(frames.last())
            assertEquals(listOf(f.remote.id to ChatMessage(text, false)), f.saved)
        } finally { f.chat.close() }
    }

    // LAB1-I02: local identity acknowledgement is a handshake boundary.
    // Buffer an early valid message (the peer may already be ready).
    @Test fun earlyMessageIsNotCommittedBeforeHandshakeCompletes() {
        val f = Fixture()
        try {
            val wire = f.begin()
            assertEquals(ChatPhase.SETUP, f.chat.states.value[f.remote.id]?.phase)
            wire.receiveText("early")
            assertTrue("Message persisted while handshake is still in SETUP", f.saved.isEmpty())
            wire.ack()
            assertEquals(ChatPhase.READY, f.chat.states.value[f.remote.id]?.phase)
            assertEquals(listOf(f.remote.id to ChatMessage("early", false)), f.saved)
        } finally { f.chat.close() }
    }

    // LAB1-I03: incoming messages should obey the same non-blank rule as send().
    @Test fun whitespaceOnlyMessageIsNotPersisted() {
        val f = Fixture()
        try {
            val wire = f.ready()
            assertFalse(f.chat.send(f.remote.id, "   "))
            wire.receiveText("   ")
            assertTrue("Blank incoming message was persisted", f.saved.isEmpty())
        } finally { f.chat.close() }
    }

    @Test fun outgoingMessageIsStoredOnlyAfterAllFrameAcknowledgements() {
        val f = Fixture()
        try {
            val wire = f.ready()
            val text = "a".repeat(40)
            assertTrue(f.chat.send(f.remote.id, text))
            val count = ChatFrames.encode(text).size
            repeat(count - 1) {
                wire.ack()
                assertTrue(f.saved.isEmpty())
            }
            wire.ack()
            assertEquals(listOf(f.remote.id to ChatMessage(text, true)), f.saved)
            assertFalse(f.chat.states.value[f.remote.id]!!.sending)
        } finally { f.chat.close() }
    }
}
