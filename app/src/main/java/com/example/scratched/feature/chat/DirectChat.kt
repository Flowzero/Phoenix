package com.example.scratched.feature.chat

import com.example.scratched.transport.LinkFactory
import com.example.scratched.transport.LinkListener
import com.example.scratched.transport.Transport
import com.example.scratched.user.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.ArrayDeque

enum class ChatPhase { CLOSED, SETUP, WAITING, READY, ENDED }
data class ChatMessage(val text: String, val outgoing: Boolean)
data class ChatState(
    val phase: ChatPhase = ChatPhase.CLOSED,
    val peer: UserProfile? = null,
    val status: String = "",
    val sending: Boolean = false
)

/** Main-thread coordinator. UI selection never owns or closes a physical link. */
class DirectChat internal constructor(
    private val factory: LinkFactory,
    private val profile: () -> UserProfile,
    private val store: ChatMessageStore,
    private val scheduler: ChatScheduler
) {
    companion object {
        internal const val MAX_LINKS = 8
        private const val TIMEOUT_MS = 20_000L
    }

    private class Session(val link: Transport, val initiator: Boolean, peer: UserProfile?) {
        var state = ChatState(ChatPhase.SETUP, peer, "Подключение…")
        var identityWritten = false
        var identityReceived = false
        val incoming = ChatFrames()
        val frames = ArrayDeque<ByteArray>()
        var outgoing = ""
        var cancelTimeout: (() -> Unit)? = null
    }

    private val links = mutableMapOf<Transport, Session>()
    private val peers = mutableMapOf<Int, Session>()
    private var running = false
    private var generation = 0L
    private var selected: Int? = null
    private val mutable = MutableStateFlow(ChatState())
    val state = mutable.asStateFlow()
    private val mutableStates = MutableStateFlow<Map<Int, ChatState>>(emptyMap())
    val states = mutableStates.asStateFlow()
    private val mutableListenerError = MutableStateFlow<String?>(null)
    val listenerError = mutableListenerError.asStateFlow()

    fun host() {
        if (!running) { running = true; generation++ }
        val current = generation
        mutableListenerError.value = null
        try {
            factory.start(listener, { link ->
                if (!running || generation != current || links.size >= MAX_LINKS) {
                    link.close()
                } else {
                    val session = Session(link, false, null)
                    links[link] = session
                    arm(session)
                }
            }, { reason ->
                if (running && generation == current) mutableListenerError.value = reason
            })
        } catch (e: RuntimeException) {
            mutableListenerError.value = e.message ?: "Не удалось открыть транспорт"
        }
    }

    fun advertisingFailed(reason: String) {
        if (running) mutableListenerError.value = reason
    }

    fun selectConnected(peerId: Int): Boolean {
        if (peers[peerId] == null) return false
        selected = peerId
        refreshSelection()
        return true
    }

    fun connect(address: String, peer: UserProfile) {
        if (!running || peer.id == profile().id) return
        if (selectConnected(peer.id)) return
        selected = peer.id
        if (links.size >= MAX_LINKS) {
            remember(ChatState(ChatPhase.ENDED, peer, "Достигнут лимит соединений"))
            return
        }
        try {
            val link = factory.createClient(address, listener)
            val session = Session(link, true, peer)
            links[link] = session
            peers[peer.id] = session
            publish(session)
            arm(session)
            guarded(session) { link.open() }
        } catch (e: RuntimeException) {
            remember(ChatState(ChatPhase.ENDED, peer, e.message ?: "Не удалось подключиться"))
        }
    }

    fun deselect() {
        selected = null
        refreshSelection()
    }

    private val listener = object : LinkListener {
        override fun dispatch(source: Transport, action: () -> Unit) {
            scheduler.post { links[source]?.let { guarded(it, action) } }
        }
        override fun onListening(source: Transport) = Unit
        override fun onConnected(source: Transport) = Unit

        override fun onReady(source: Transport) = withSession(source) { session ->
            if (session.initiator) check(source.write(profile().encode()))
        }

        override fun onDataReceived(source: Transport, bytes: ByteArray) = withSession(source) { session ->
            if (!session.identityReceived) {
                val peer = requireNotNull(UserProfile.decode(bytes))
                check(peer.id != profile().id && (session.state.peer?.id?.let { it == peer.id } ?: true))
                if (!bind(session, peer)) return@withSession
                session.identityReceived = true
                if (!session.initiator) check(source.write(profile().encode()))
                finishHandshake(session)
            } else {
                session.incoming.accept(bytes)?.let { store.save(checkNotNull(session.state.peer), ChatMessage(it, false)) }
            }
        }

        override fun onDataSent(source: Transport) = withSession(source) { session ->
            if (!session.identityWritten) {
                session.identityWritten = true
                finishHandshake(session)
            } else if (session.state.sending) {
                if (session.frames.isNotEmpty()) writeNext(session)
                else {
                    disarm(session)
                    store.save(checkNotNull(session.state.peer), ChatMessage(session.outgoing, true))
                    session.state = session.state.copy(sending = false)
                    publish(session)
                }
            }
        }

        override fun onDisconnected(source: Transport) = withSession(source) { end(it, "Соединение завершено") }
        override fun onError(source: Transport, reason: String) = withSession(source) { end(it, reason) }
    }

    /** Simultaneous dial: smaller profile ID is the initiator. An established link wins. */
    private fun bind(session: Session, peer: UserProfile): Boolean {
        val previous = peers[peer.id]
        if (previous != null && previous !== session) {
            val preferOutgoing = profile().id < peer.id
            if (previous.state.phase == ChatPhase.READY || previous.initiator == session.initiator ||
                session.initiator != preferOutgoing) {
                release(session)
                return false
            }
            // Remove the losing link without publishing a transient ENDED state.
            release(previous)
        }
        session.state = session.state.copy(peer = peer)
        peers[peer.id] = session
        publish(session)
        return true
    }

    private fun finishHandshake(session: Session) {
        if (session.identityWritten && session.identityReceived && session.state.phase == ChatPhase.SETUP) {
            disarm(session)
            session.state = session.state.copy(phase = ChatPhase.READY, status = "Соединение установлено")
            publish(session)
        }
    }

    /** The caller supplies the displayed recipient, never an implicit current connection. */
    fun send(peerId: Int, text: String): Boolean {
        val session = peers[peerId] ?: return false
        if (session.state.phase != ChatPhase.READY || session.state.sending || text.isBlank() ||
            text.toByteArray().size > ChatFrames.MAX_BYTES) return false
        session.outgoing = text
        session.frames.addAll(ChatFrames.encode(text))
        session.state = session.state.copy(sending = true)
        publish(session)
        guarded(session) { writeNext(session) }
        return links[session.link] === session
    }

    private fun writeNext(session: Session) {
        arm(session)
        check(session.link.write(session.frames.removeFirst())) { "Не удалось отправить сообщение" }
    }

    private fun arm(session: Session) {
        disarm(session)
        session.cancelTimeout = scheduler.after(TIMEOUT_MS) {
            if (links[session.link] === session) end(session, "Телефон не ответил вовремя")
        }
    }
    private fun disarm(session: Session) {
        session.cancelTimeout?.invoke()
        session.cancelTimeout = null
    }

    private fun publish(session: Session) {
        val peer = session.state.peer ?: return
        if (peers[peer.id] === session) remember(session.state)
    }

    private fun remember(value: ChatState) {
        val id = value.peer?.id ?: return
        mutableStates.value = mutableStates.value + (id to value)
        refreshSelection()
    }

    private fun refreshSelection() {
        mutable.value = selected?.let { mutableStates.value[it] } ?: ChatState()
    }

    private fun end(session: Session, reason: String) {
        val id = session.state.peer?.id
        val ownsPeer = id != null && peers[id] === session
        release(session)
        if (ownsPeer) remember(session.state.copy(phase = ChatPhase.ENDED, status = reason, sending = false))
    }

    private fun release(session: Session) {
        disarm(session)
        links.remove(session.link)
        session.state.peer?.id?.let { if (peers[it] === session) peers.remove(it) }
        runCatching { session.link.close() }
    }

    fun close() {
        running = false
        generation++
        links.values.toList().forEach { release(it) }
        runCatching { factory.stop() }
        selected = null
        mutableStates.value = emptyMap()
        mutableListenerError.value = null
        refreshSelection()
    }

    private fun withSession(source: Transport, action: (Session) -> Unit) {
        links[source]?.let { session -> guarded(session) { action(session) } }
    }

    private inline fun guarded(session: Session, action: () -> Unit) {
        try { action() }
        catch (e: RuntimeException) {
            if (links[session.link] === session) end(session, e.message ?: "Ошибка обмена данными")
        }
    }
}
