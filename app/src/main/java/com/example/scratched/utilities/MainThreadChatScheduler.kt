package com.example.scratched.utilities

import android.os.Handler
import android.os.Looper
import com.example.scratched.feature.chat.ChatScheduler

internal class MainThreadChatScheduler : ChatScheduler {
    private val handler = Handler(Looper.getMainLooper())
    override fun post(action: () -> Unit) { handler.post { action() } }
    override fun after(milliseconds: Long, action: () -> Unit): () -> Unit {
        val task = Runnable { action() }
        handler.postDelayed(task, milliseconds)
        return { handler.removeCallbacks(task) }
    }
}
