package com.example.scratched

import android.database.SQLException
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.scratched.demo.DemoAction
import com.example.scratched.demo.DemoDatePicker
import com.example.scratched.demo.DemoEventDate
import com.example.scratched.demo.DemoEventForm
import com.example.scratched.demo.DemoFile
import com.example.scratched.demo.DemoFiles
import com.example.scratched.demo.DemoParticipants
import com.example.scratched.demo.DemoRename
import com.example.scratched.demo.DemoShape
import com.example.scratched.demo.ParticipantMode
import com.example.scratched.demo.demoAccent
import com.example.scratched.demo.demoOnline
import com.example.scratched.feature.chat.ChatFrames
import com.example.scratched.feature.chat.ChatHistory
import com.example.scratched.feature.chat.ChatMessage
import com.example.scratched.feature.chat.ChatPhase
import com.example.scratched.feature.chat.ChatState
import com.example.scratched.ui.phoenix.PhoenixLogo
import com.example.scratched.ui.phoenix.isWideLayout
import kotlinx.coroutines.flow.catch
import java.time.LocalDate

private enum class ChatSheet { FILES, RENAME, EVENT, WALLPAPERS }
private enum class Wallpaper(val title: String, @DrawableRes val asset: Int?) {
    STANDARD("Стандартные", null),
    DOODLES("Dark Doodles", R.drawable.phoenix_chat_doodles),
    CONNECTED("Connected", R.drawable.phoenix_chat_pattern)
}

@Composable
fun DirectChatScreen(
    state: ChatState,
    history: ChatHistory,
    send: (String) -> Unit,
    close: () -> Unit,
    modifier: Modifier = Modifier,
    saved: Boolean = false,
    connect: (() -> Unit)? = null
) {
    val peer = state.peer ?: return
    var count by rememberSaveable(peer.id) { mutableIntStateOf(100) }
    var readFailed by remember(peer.id) { mutableStateOf(false) }
    val messages by key(peer.id) {
        remember(history, peer.id, count) {
            history.messages(peer.id, count + 1).catch {
                if (it !is SQLException) throw it
                readFailed = true
                emit(emptyList())
            }
        }.collectAsState(initial = emptyList())
    }

    PhoenixConversation(
        state = state,
        messages = messages.take(count),
        readFailed = readFailed,
        onLoadOlder = if (messages.size > count) ({ count += 100 }) else null,
        send = send, close = close, modifier = modifier, saved = saved, connect = connect
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhoenixConversation(
    state: ChatState,
    messages: List<ChatMessage>,
    readFailed: Boolean,
    onLoadOlder: (() -> Unit)?,
    send: (String) -> Unit,
    close: () -> Unit,
    modifier: Modifier = Modifier,
    saved: Boolean = false,
    connect: (() -> Unit)? = null
) {
    val peer = state.peer ?: return
    val context = LocalContext.current
    val attachmentNotice = { Toast.makeText(context, "Вложения пока в разработке", Toast.LENGTH_SHORT).show() }
    var draft by rememberSaveable(peer.id) { mutableStateOf("") }
    var sheet by remember { mutableStateOf<ChatSheet?>(null) }
    var wallpaper by rememberSaveable(peer.id) { mutableStateOf(Wallpaper.CONNECTED) }
    var folder by rememberSaveable { mutableStateOf<String?>(null) }
    var rename by remember { mutableStateOf<DemoFile?>(null) }
    var eventDay by rememberSaveable { mutableStateOf(DemoEventDate.toEpochDay()) }
    var participants by rememberSaveable { mutableStateOf(arrayListOf(1, 2, 3)) }
    var participantMode by remember { mutableStateOf<ParticipantMode?>(null) }
    var pickDate by remember { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(eventDay)
    val returnToEvent = {
        participantMode = null
        pickDate = false
        sheet = ChatSheet.EVENT
    }
    BackHandler(onBack = if (participantMode != null) returnToEvent else close)

    if (participantMode != null) {
        DemoParticipants(
            checkNotNull(participantMode), date, participants, returnToEvent,
            onConfirm = {
                participants = ArrayList(it)
                returnToEvent()
            },
            onOpenChat = {},
            modifier = modifier
        )
        return
    }

    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        val wide = isWideLayout(maxWidth, maxHeight)
        val header: @Composable (Modifier) -> Unit = {
            ConversationHeader(state, wide, close, onWallpaper = { sheet = ChatSheet.WALLPAPERS }, modifier = it)
        }
        val onAttach = {
            folder = null
            sheet = ChatSheet.FILES
        }
        val body: @Composable (Modifier) -> Unit = { bodyModifier ->
            ConversationBody(
                state, messages, readFailed, onLoadOlder, wallpaper, draft, { draft = it },
                onSend = {
                    send(draft)
                    draft = ""
                },
                onAttach = onAttach, close = close, saved = saved, connect = connect,
                wide = wide, modifier = bodyModifier
            )
        }
        if (wide) {
            Row(Modifier.fillMaxSize().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                header(Modifier.width(172.dp).fillMaxHeight())
                body(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                header(Modifier.fillMaxWidth())
                body(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }

    sheet?.let { current ->
        ModalBottomSheet(
            onDismissRequest = {
                rename = null
                sheet = null
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = 540.dp).fillMaxWidth().heightIn(max = 590.dp)
                        .verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    when (current) {
                        ChatSheet.FILES -> {
                            Text("Предпросмотр вложений", style = MaterialTheme.typography.labelMedium, color = demoAccent())
                            DemoFiles(folder, { folder = it }, {
                                rename = it
                                sheet = ChatSheet.RENAME
                            }, { sheet = ChatSheet.EVENT }, attachmentNotice)
                        }
                        ChatSheet.RENAME -> rename?.let { file ->
                            DemoRename(file, folder ?: "Работа", {
                                rename = null
                                sheet = ChatSheet.FILES
                            }, attachmentNotice)
                        }
                        ChatSheet.EVENT -> {
                            Text("Предпросмотр вложений", style = MaterialTheme.typography.labelMedium, color = demoAccent())
                            DemoEventForm(date, participants, {
                                sheet = null
                                pickDate = true
                            }, { mode ->
                                sheet = null
                                participantMode = mode
                            }, attachmentNotice)
                        }
                        ChatSheet.WALLPAPERS -> WallpaperPicker(wallpaper) {
                            wallpaper = it
                            sheet = null
                        }
                    }
                }
            }
        }
    }
    if (pickDate) {
        DemoDatePicker(date, returnToEvent) {
            eventDay = it.toEpochDay()
            returnToEvent()
        }
    }
}

@Composable
private fun ConversationHeader(
    state: ChatState,
    wide: Boolean,
    close: () -> Unit,
    onWallpaper: () -> Unit,
    modifier: Modifier
) {
    val peer = checkNotNull(state.peer)
    val status = if (state.phase == ChatPhase.READY) "Рядом · ${peer.tag}" else state.status
    val color = if (state.phase == ChatPhase.READY) demoOnline() else MaterialTheme.colorScheme.onSurfaceVariant
    val wallpaperButton: @Composable () -> Unit = {
        IconButton(onClick = onWallpaper) {
            Icon(painterResource(R.drawable.phoenix_ui_wallpaper), "Обои чата", Modifier.size(22.dp))
        }
    }
    Surface(modifier, color = MaterialTheme.colorScheme.surface, shape = if (wide) DemoShape else RoundedCornerShape(0.dp)) {
        if (wide) {
            Column(Modifier.padding(10.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = close) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Назад") }
                PhoenixLogo(Modifier.size(100.dp, 38.dp))
                ProfileAvatar(peer)
                Text(peer.name, style = MaterialTheme.typography.titleLarge)
                Text(status, style = MaterialTheme.typography.bodySmall, color = color)
                wallpaperButton()
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(end = 8.dp, top = 2.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = close) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Назад") }
                ProfileAvatar(peer)
                Column(Modifier.weight(1f)) {
                    Text(peer.name, style = MaterialTheme.typography.titleMedium)
                    Text(status, style = MaterialTheme.typography.bodySmall, color = color)
                }
                wallpaperButton()
            }
        }
    }
}

@Composable
private fun ConversationBody(
    state: ChatState,
    messages: List<ChatMessage>,
    readFailed: Boolean,
    onLoadOlder: (() -> Unit)?,
    wallpaper: Wallpaper,
    draft: String,
    onDraft: (String) -> Unit,
    onSend: () -> Unit,
    onAttach: () -> Unit,
    close: () -> Unit,
    saved: Boolean,
    connect: (() -> Unit)?,
    wide: Boolean,
    modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.padding(horizontal = 8.dp).clip(DemoShape)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            WallpaperTiles(wallpaper, Modifier.matchParentSize())
            if (messages.isEmpty()) {
                val label = when {
                    readFailed -> "Не удалось прочитать переписку"
                    state.phase == ChatPhase.READY -> "Начните разговор"
                    else -> ""
                }
                if (label.isNotBlank()) {
                    Surface(Modifier.align(Alignment.Center).padding(10.dp), shape = DemoShape, color = colors.surface) {
                        Text(label, Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(), reverseLayout = true,
                    contentPadding = PaddingValues(horizontal = 5.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom)
                ) {
                    items(messages) { message -> MessageBubble(message, wide) }
                    if (onLoadOlder != null) item { TextButton(onClick = onLoadOlder) { Text("Более ранние сообщения") } }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 6.dp)) {
            when {
                saved -> if (connect != null) DemoAction("Продолжить чат", connect, primary = true, modifier = Modifier.fillMaxWidth())
                state.phase == ChatPhase.ENDED -> DemoAction("Вернуться к людям рядом", close, modifier = Modifier.fillMaxWidth())
                else -> {
                    val tooLong = draft.toByteArray().size > ChatFrames.MAX_BYTES
                    Row(
                        Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            draft, onDraft, Modifier.weight(1f), placeholder = { Text("Сообщение") },
                            shape = RoundedCornerShape(16.dp), maxLines = if (wide) 2 else 4, isError = tooLong,
                            trailingIcon = {
                                IconButton(onClick = onAttach) {
                                    Icon(painterResource(R.drawable.phoenix_ui_attachment), "Вложения", Modifier.size(21.dp))
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.surface,
                                unfocusedContainerColor = colors.surface,
                                unfocusedBorderColor = colors.outlineVariant
                            )
                        )
                        FilledIconButton(
                            onClick = onSend,
                            modifier = Modifier.size(47.dp),
                            shape = RoundedCornerShape(14.dp),
                            enabled = state.phase == ChatPhase.READY && !state.sending && draft.isNotBlank() && !tooLong
                        ) {
                            Icon(painterResource(R.drawable.phoenix_ui_send), "Отправить", Modifier.size(20.dp))
                        }
                    }
                    if (tooLong) {
                        Text("Сократите сообщение до ${ChatFrames.MAX_BYTES} байт",
                            color = colors.error, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, wide: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.outgoing) Arrangement.End else Arrangement.Start) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(max = if (wide) 450.dp else 305.dp),
            color = if (message.outgoing) colors.primary else colors.surface,
            contentColor = if (message.outgoing) colors.onPrimary else colors.onSurface
        ) {
            Text(message.text, Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun WallpaperPicker(selected: Wallpaper, onApply: (Wallpaper) -> Unit) {
    var pending by rememberSaveable(selected) { mutableStateOf(selected) }
    Text("Обои чата", style = MaterialTheme.typography.titleLarge)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Wallpaper.entries.forEach { option ->
            Column(Modifier.weight(1f).semantics { this.selected = option == pending }.clickable { pending = option },
                horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height(62.dp).clip(DemoShape)
                    .border(1.dp, if (option == pending) demoAccent() else MaterialTheme.colorScheme.outlineVariant, DemoShape)) {
                    WallpaperTiles(option, Modifier.matchParentSize())
                }
                Text(option.title, Modifier.padding(vertical = 5.dp), style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center)
            }
        }
    }
    DemoAction("Применить обои", { onApply(pending) }, primary = true, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun WallpaperTiles(wallpaper: Wallpaper, modifier: Modifier) {
    val background = MaterialTheme.colorScheme.background
    val asset = wallpaper.asset
    if (asset == null) {
        Box(modifier.background(background))
        return
    }
    val painter = painterResource(asset)
    val filter = ColorFilter.tint(demoAccent().copy(alpha = 0.16f))
    Canvas(modifier.background(background).clipToBounds()) {
        val tile = 156.dp.toPx()
        val columns = (size.width / tile).toInt() + 1
        val rows = (size.height / tile).toInt() + 1
        repeat(rows) { row ->
            repeat(columns) { column ->
                translate(column * tile, row * tile) {
                    with(painter) { draw(Size(tile, tile), colorFilter = filter) }
                }
            }
        }
    }
}
