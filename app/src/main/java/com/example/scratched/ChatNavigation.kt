package com.example.scratched

import android.database.SQLException
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.scratched.feature.chat.ChatPhase
import com.example.scratched.feature.chat.ChatState
import com.example.scratched.ui.phoenix.PhoenixHome
import com.example.scratched.ui.phoenix.PhoenixTab
import kotlinx.coroutines.flow.catch

@Composable
internal fun ChatNavigation(viewModel: MainViewModel, modifier: Modifier, onToggleTheme: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(PhoenixTab.NETWORK) }
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    val live by viewModel.chat.state.collectAsState()
    val people by viewModel.people.collectAsState()
    val profile by viewModel.profile.collectAsState()
    val scanError by viewModel.scanError.collectAsState()
    val history = viewModel.chat.history
    var readFailed by remember { mutableStateOf(false) }
    val saveFailed by history.writeFailed.collectAsState()
    val threads by remember(history) {
        history.conversations.catch {
            if (it !is SQLException) throw it
            readFailed = true
            emit(emptyList())
        }
    }.collectAsState(initial = emptyList())
    val thread = threads.find { it.peer.id == selected }

    Column(modifier) {
        if (saveFailed) {
            Text("Часть сообщений не удалось сохранить на этом устройстве.",
                Modifier.padding(12.dp), color = MaterialTheme.colorScheme.error)
        }
        Box(Modifier.weight(1f)) {
            when {
                thread != null -> {
                    val nearby = people.find { it.profile.id == thread.peer.id }
                    val connected = live.peer?.id == thread.peer.id
                    val resume: (() -> Unit)? = when {
                        connected -> ({ selected = null })
                        nearby != null && live.peer == null -> ({
                            viewModel.openConversation(nearby)
                            selected = null
                        })
                        else -> null
                    }
                    DirectChatScreen(
                        ChatState(
                            peer = thread.peer,
                            status = if (nearby != null || connected) "Сохранённая переписка · рядом" else "Сохранённая переписка"
                        ),
                        history, {}, { selected = null },
                        Modifier.fillMaxSize(), saved = true, connect = resume
                    )
                }
                live.peer != null -> DirectChatScreen(
                    live, history, viewModel.chat::send, viewModel::returnToPeople, Modifier.fillMaxSize()
                )
                else -> PhoenixHome(
                    tab = tab,
                    onTab = { tab = it },
                    profile = profile,
                    people = people,
                    threads = threads,
                    discoveryIssue = when {
                        scanError != null -> "Не удалось найти людей рядом"
                        live.phase == ChatPhase.ENDED -> "Не удалось принять соединение"
                        else -> null
                    },
                    historyIssue = readFailed,
                    onOpenPerson = viewModel::openConversation,
                    onOpenThread = { selected = it.peer.id },
                    onRetry = viewModel::retryDiscovery,
                    onRename = viewModel::rename,
                    onToggleTheme = onToggleTheme
                )
            }
        }
    }
}
