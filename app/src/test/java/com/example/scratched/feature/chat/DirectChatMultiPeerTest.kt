package com.example.scratched.feature.chat

import com.example.scratched.transport.LinkFactory
import com.example.scratched.transport.LinkListener
import com.example.scratched.transport.Transport
import com.example.scratched.user.UserProfile
import org.junit.Assert.*
import org.junit.Test

class DirectChatMultiPeerTest {
    private class Clock : ChatScheduler {
        private val timers = mutableSetOf<() -> Unit>()
        override fun post(action: () -> Unit) = action()
        override fun after(milliseconds: Long, action: () -> Unit): () -> Unit {
            timers.add(action)
            return { timers.remove(action); Unit }
        }
        fun expire() {
            timers.toList().forEach { if (timers.remove(it)) it() }
        }
    }

    private class FakeLink(private val listener: LinkListener) : Transport {
        var opened = false
        var closed = false
        val writes = mutableListOf<ByteArray>()
        override fun open() { opened = true }
        override fun write(bytes: ByteArray): Boolean {
            if (closed) return false
            writes.add(bytes.copyOf())
            return true
        }
        override fun close() { closed = true }
        fun ready() = listener.dispatch(this) { listener.onReady(this) }
        fun receive(bytes: ByteArray) = listener.dispatch(this) { listener.onDataReceived(this, bytes) }
        fun ack() = listener.dispatch(this) { listener.onDataSent(this) }
        fun disconnect() = listener.dispatch(this) { listener.onDisconnected(this) }
    }

    private class Factory : LinkFactory {
        private lateinit var listener: LinkListener
        private lateinit var incoming: (Transport) -> Unit
        var stopped = false
        val clients = mutableListOf<FakeLink>()
        override fun start(listener: LinkListener, onIncoming: (Transport) -> Unit, onFailure: (String) -> Unit) {
            this.listener = listener
            incoming = onIncoming
            stopped = false
        }
        override fun createClient(address: String, listener: LinkListener): Transport =
            FakeLink(listener).also { clients.add(it) }
        override fun stop() { stopped = true }
        fun accept(): FakeLink = FakeLink(listener).also { incoming(it); it.ready() }
    }

    private class Fixture(id: Int = 1) {
        val factory = Factory()
        val clock = Clock()
        val saved = mutableListOf<Pair<Int, ChatMessage>>()
        val chat = DirectChat(factory, { UserProfile(id, "Local") },
            { peer, message -> saved.add(peer.id to message) }, clock)
        init { chat.host() }
        fun inbound(peer: UserProfile): FakeLink = factory.accept().also {
            it.receive(peer.encode())
            it.ack()
        }
        fun outbound(peer: UserProfile): FakeLink {
            chat.connect("fake-" + peer.id, peer)
            return factory.clients.last().also {
                it.ready()
                it.ack()
                it.receive(peer.encode())
            }
        }
    }

    private val alice = UserProfile(2, "Alice")
    private val bob = UserProfile(3, "Bob")

    @Test fun incomingMessagesAreIndependentOfSelectionAndEachOther() {
        val f = Fixture()
        val a = f.inbound(alice)
        val b = f.inbound(bob)
        assertNull(f.chat.state.value.peer)
        val af = ChatFrames.encode("A".repeat(40))
        val bf = ChatFrames.encode("B".repeat(40))
        af.indices.forEach { index -> a.receive(af[index]); b.receive(bf[index]) }
        assertEquals(listOf(2 to ChatMessage("A".repeat(40), false), 3 to ChatMessage("B".repeat(40), false)), f.saved)
        assertTrue(f.chat.selectConnected(2))
        f.chat.deselect()
        assertFalse(a.closed)
        assertFalse(b.closed)
        assertNull(f.chat.state.value.peer)
    }

    @Test fun concurrentSendsAreAddressedAndDisconnectIsIsolated() {
        val f = Fixture()
        val a = f.outbound(alice)
        val b = f.inbound(bob)
        assertTrue(f.chat.send(2, "first"))
        assertTrue(f.chat.send(3, "second"))
        assertFalse(f.chat.send(2, "busy"))
        b.ack()
        a.ack()
        assertEquals(listOf(3 to ChatMessage("second", true), 2 to ChatMessage("first", true)), f.saved)
        a.disconnect()
        assertEquals(ChatPhase.ENDED, f.chat.states.value[2]?.phase)
        assertEquals(ChatPhase.READY, f.chat.states.value[3]?.phase)
        assertFalse(b.closed)
        assertFalse(f.factory.stopped)
        assertTrue(f.chat.send(3, "still online"))
    }

    @Test fun smallerIdKeepsOutgoingDuringSimultaneousDial() {
        val f = Fixture()
        f.chat.connect("alice", alice)
        val outgoing = f.factory.clients.single()
        val incoming = f.factory.accept()
        incoming.receive(alice.encode())
        assertTrue(incoming.closed)
        outgoing.ready()
        outgoing.ack()
        outgoing.receive(alice.encode())
        assertEquals(ChatPhase.READY, f.chat.states.value[2]?.phase)
        incoming.disconnect()
        assertEquals(ChatPhase.READY, f.chat.states.value[2]?.phase)
    }

    @Test fun largerIdKeepsIncomingDuringSimultaneousDial() {
        val f = Fixture(3)
        f.chat.connect("alice", alice)
        val outgoing = f.factory.clients.single()
        val incoming = f.inbound(alice)
        assertTrue(outgoing.closed)
        assertFalse(incoming.closed)
        assertEquals(ChatPhase.READY, f.chat.state.value.phase)
        outgoing.disconnect()
        assertEquals(ChatPhase.READY, f.chat.state.value.phase)
    }

    @Test fun timeoutAndMalformedProfileDoNotCloseOtherLinks() {
        val f = Fixture()
        val a = f.inbound(alice)
        f.chat.connect("bob", bob)
        val b = f.factory.clients.single()
        val invalid = f.factory.accept()
        invalid.receive(byteArrayOf(99))
        assertTrue(invalid.closed)
        f.clock.expire()
        assertTrue(b.closed)
        assertFalse(a.closed)
        assertEquals(ChatPhase.READY, f.chat.states.value[2]?.phase)
        assertEquals(ChatPhase.ENDED, f.chat.states.value[3]?.phase)
        f.chat.close()
        assertTrue(a.closed)
        assertTrue(f.factory.stopped)
        assertTrue(f.chat.states.value.isEmpty())
    }

    @Test fun limitsPendingAndEstablishedLinksTogether() {
        val f = Fixture()
        repeat(DirectChat.MAX_LINKS) { f.factory.accept() }
        val overflow = f.factory.accept()
        assertTrue(overflow.closed)
        f.chat.connect("alice", alice)
        assertTrue(f.factory.clients.isEmpty())
        assertEquals(ChatPhase.ENDED, f.chat.state.value.phase)
    }
}
