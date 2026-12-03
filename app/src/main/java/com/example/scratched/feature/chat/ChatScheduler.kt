package com.example.scratched.feature.chat

/** Serial execution context for transport callbacks and independent session deadlines. */
internal interface ChatScheduler {
    fun post(action: () -> Unit)
    fun after(milliseconds: Long, action: () -> Unit): () -> Unit
}

internal fun interface ChatMessageStore {
    fun save(peer: com.example.scratched.user.UserProfile, message: ChatMessage)
}
