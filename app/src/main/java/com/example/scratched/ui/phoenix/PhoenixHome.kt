package com.example.scratched.ui.phoenix

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.scratched.NearbyPerson
import com.example.scratched.ProfileAvatar
import com.example.scratched.R
import com.example.scratched.demo.DemoAction
import com.example.scratched.demo.DemoCalendar
import com.example.scratched.demo.DemoCard
import com.example.scratched.demo.DemoIconTile
import com.example.scratched.demo.DemoPage
import com.example.scratched.demo.DemoPill
import com.example.scratched.demo.DemoSearch
import com.example.scratched.demo.DemoSection
import com.example.scratched.demo.DemoShape
import com.example.scratched.demo.demoAccent
import com.example.scratched.demo.demoOnline
import com.example.scratched.feature.chat.Conversation
import com.example.scratched.ui.theme.LocalPhoenixDarkTheme
import com.example.scratched.user.UserProfile

internal enum class PhoenixTab(val title: String, @DrawableRes val icon: Int) {
    CHATS("Чаты", R.drawable.phoenix_nav_chat),
    CALENDAR("Календарь", R.drawable.phoenix_nav_calendar),
    NETWORK("Сеть", R.drawable.phoenix_nav_network),
    PROFILE("Профиль", R.drawable.phoenix_nav_profile)
}

internal fun isWideLayout(width: Dp, height: Dp) = width >= 600.dp || (width >= 490.dp && width > height)

@Composable
internal fun PhoenixHome(
    tab: PhoenixTab,
    onTab: (PhoenixTab) -> Unit,
    profile: UserProfile,
    people: List<NearbyPerson>,
    threads: List<Conversation>,
    discoveryIssue: String?,
    historyIssue: Boolean,
    onOpenPerson: (NearbyPerson) -> Unit,
    onOpenThread: (Conversation) -> Unit,
    onRetry: () -> Unit,
    onRename: (String) -> Unit,
    onToggleTheme: () -> Unit
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = isWideLayout(maxWidth, maxHeight)
            Row(Modifier.fillMaxSize()) {
                if (wide) {
                    PhoenixNavigationBar(tab, onTab, rail = true)
                }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    HomeHeader(tab, profile, wide, onToggleTheme, onProfile = { onTab(PhoenixTab.PROFILE) })
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (tab) {
                            PhoenixTab.NETWORK -> NetworkTab(
                                wide, people, threads, discoveryIssue, onOpenPerson, onOpenThread, onRetry,
                                onAllChats = { onTab(PhoenixTab.CHATS) }
                            )
                            PhoenixTab.CHATS -> ChatsTab(wide, people, threads, historyIssue, onOpenPerson, onOpenThread)
                            PhoenixTab.CALENDAR -> DemoCalendar(wide = wide)
                            PhoenixTab.PROFILE -> ProfileTab(
                                wide, profile, discoveryIssue == null, onRename, onToggleTheme
                            )
                        }
                    }
                    if (!wide) PhoenixNavigationBar(tab, onTab, rail = false)
                }
            }
        }
    }
}

@Composable
internal fun PhoenixLogo(modifier: Modifier = Modifier) {
    Image(
        painterResource(R.drawable.phoenix_logo),
        "PHOENIX",
        modifier,
        colorFilter = ColorFilter.tint(demoAccent())
    )
}

@Composable
private fun HomeHeader(tab: PhoenixTab, profile: UserProfile, wide: Boolean, onTheme: () -> Unit, onProfile: () -> Unit) {
    val dark = LocalPhoenixDarkTheme.current
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (wide) {
            Row(
                Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PhoenixLogo(Modifier.size(width = 90.dp, height = 34.dp))
                Text(tab.title, style = MaterialTheme.typography.titleLarge)
            }
        } else {
            Column(Modifier.weight(1f)) {
                PhoenixLogo(Modifier.size(width = 85.dp, height = 31.dp))
                Text(tab.title, style = MaterialTheme.typography.headlineMedium)
            }
        }
        IconButton(onClick = onTheme) {
            Icon(if (dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode, if (dark) "Светлая тема" else "Тёмная тема")
        }
        if (tab != PhoenixTab.PROFILE) {
            IconButton(onClick = onProfile, modifier = Modifier.semantics { contentDescription = "Открыть профиль" }) {
                ProfileAvatar(profile, Modifier.size(36.dp))
            }
        }
    }
}

@Composable
private fun PhoenixNavigationBar(tab: PhoenixTab, onTab: (PhoenixTab) -> Unit, rail: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = if (rail) Modifier.width(99.dp).fillMaxHeight().padding(7.dp) else
            Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 6.dp),
        shape = DemoShape,
        border = BorderStroke(1.dp, colors.outlineVariant),
        color = colors.surface
    ) {
        if (rail) {
            Column(
                Modifier.padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
            ) {
                PhoenixTab.entries.forEach { item -> NavItem(item, tab == item, Modifier.fillMaxWidth()) { onTab(item) } }
            }
        } else {
            Row(Modifier.padding(4.dp)) {
                PhoenixTab.entries.forEach { item -> NavItem(item, tab == item, Modifier.weight(1f)) { onTab(item) } }
            }
        }
    }
}

@Composable
private fun NavItem(tab: PhoenixTab, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val ink = if (active) demoAccent() else colors.onSurfaceVariant
    Surface(
        onClick = onClick,
        modifier = modifier.semantics {
            role = Role.Tab
            selected = active
            contentDescription = "Раздел ${tab.title}"
        },
        shape = DemoShape,
        color = if (active) colors.primaryContainer else colors.surface
    ) {
        Column(Modifier.heightIn(min = 45.dp).padding(horizontal = 2.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(painterResource(tab.icon), null, Modifier.size(20.dp), tint = ink)
            Text(tab.title, color = ink, style = MaterialTheme.typography.labelSmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun NetworkTab(
    wide: Boolean,
    people: List<NearbyPerson>,
    threads: List<Conversation>,
    issue: String?,
    open: (NearbyPerson) -> Unit,
    openThread: (Conversation) -> Unit,
    retry: () -> Unit,
    onAllChats: () -> Unit
) {
    if (wide) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            LazyColumn(Modifier.weight(0.9f), contentPadding = PagePadding,
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { NetworkSummary(people.size, issue, retry) }
                savedPreview(threads, openThread, onAllChats)
            }
            LazyColumn(Modifier.weight(1.1f), contentPadding = PagePadding,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                nearbyRows(people, open)
            }
        }
    } else {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PagePadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { NetworkSummary(people.size, issue, retry) }
            nearbyRows(people, open)
            savedPreview(threads, openThread, onAllChats)
        }
    }
}

private val PagePadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp)

@Composable
private fun NetworkSummary(count: Int, issue: String?, retry: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = LocalPhoenixDarkTheme.current
    DemoCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painterResource(if (dark) R.drawable.phoenix_radar_dark else R.drawable.phoenix_radar_light),
                null, Modifier.size(87.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(count.toString(), color = demoAccent(), style = MaterialTheme.typography.displaySmall)
                Text("Найдено поблизости", style = MaterialTheme.typography.titleSmall)
                Text(if (issue == null) "Поиск по Bluetooth" else "Связь недоступна",
                    color = if (issue == null) demoOnline() else colors.error, style = MaterialTheme.typography.labelMedium)
            }
        }
        if (issue != null) {
            Text(issue, style = MaterialTheme.typography.bodySmall, color = colors.error)
            DemoAction("Попробовать снова", retry)
        }
    }
}

private fun LazyListScope.nearbyRows(people: List<NearbyPerson>, open: (NearbyPerson) -> Unit) {
    item { DemoSection("Люди рядом") }
    if (people.isEmpty()) {
        item { EmptyCard("Пока никого рядом", "Здесь появятся люди, открывшие PHOENIX поблизости.", R.drawable.phoenix_nav_network) }
    }
    items(people, key = { "nearby-${it.profile.id}" }) { person ->
        PersonRow(person.profile, "Рядом · ${person.profile.tag}", onClick = { open(person) })
    }
}

private fun LazyListScope.savedPreview(
    threads: List<Conversation>,
    open: (Conversation) -> Unit,
    onAll: () -> Unit
) {
    item {
        DemoSection("Переписки") {
            TextButton(onClick = onAll) { Text("Все чаты →", color = demoAccent()) }
        }
    }
    if (threads.isEmpty()) {
        item { EmptyCard("Пока нет сообщений", "Начните переписку с человеком рядом.", R.drawable.phoenix_nav_chat) }
    }
    items(threads.take(2), key = { "thread-${it.peer.id}" }) { thread -> ConversationRow(thread) { open(thread) } }
}

@Composable
private fun ChatsTab(
    wide: Boolean,
    people: List<NearbyPerson>,
    threads: List<Conversation>,
    historyIssue: Boolean,
    open: (NearbyPerson) -> Unit,
    openThread: (Conversation) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filter = query.trim()
    val matchingPeople = people.filter { it.profile.name.contains(filter, ignoreCase = true) }
    val matchingThreads = threads.filter { it.peer.name.contains(filter, ignoreCase = true) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            DemoSearch(query, { query = it }, "Поиск диалогов и людей")
        }
        if (filter.isNotEmpty() && matchingPeople.isEmpty() && matchingThreads.isEmpty() && !historyIssue) {
            Box(Modifier.padding(16.dp)) { EmptyCard("Ничего не найдено", "Попробуйте другое имя.", R.drawable.phoenix_nav_chat) }
        } else if (wide) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                LazyColumn(Modifier.weight(1.1f), contentPadding = PagePadding, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    threadRows(matchingThreads, historyIssue, openThread)
                }
                LazyColumn(Modifier.weight(0.9f), contentPadding = PagePadding, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    nearbyRows(matchingPeople, open)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PagePadding, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                nearbyRows(matchingPeople, open)
                threadRows(matchingThreads, historyIssue, openThread)
            }
        }
    }
}

private fun LazyListScope.threadRows(threads: List<Conversation>, issue: Boolean, open: (Conversation) -> Unit) {
    item { DemoSection("Переписки") }
    if (threads.isEmpty()) {
        item {
            EmptyCard(
                if (issue) "Не удалось загрузить переписки" else "Пока нет переписок",
                if (issue) "Попробуйте открыть раздел ещё раз." else "Здесь появятся сохранённые диалоги.",
                R.drawable.phoenix_nav_chat
            )
        }
    }
    items(threads, key = { "thread-${it.peer.id}" }) { thread -> ConversationRow(thread) { open(thread) } }
}

@Composable
private fun ConversationRow(thread: Conversation, onClick: () -> Unit) {
    PersonRow(thread.peer, (if (thread.last.outgoing) "Вы: " else "") + thread.last.text, onClick)
}

@Composable
private fun PersonRow(profile: UserProfile, caption: String, onClick: () -> Unit) {
    DemoCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileAvatar(profile)
            Column(Modifier.weight(1f)) {
                Text(profile.name, style = MaterialTheme.typography.titleSmall)
                Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = demoAccent())
        }
    }
}

@Composable
private fun EmptyCard(title: String, caption: String, @DrawableRes icon: Int) {
    DemoCard(Modifier.fillMaxWidth()) {
        Box(Modifier.size(35.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, Modifier.size(19.dp), tint = demoAccent())
        }
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProfileTab(
    wide: Boolean,
    profile: UserProfile,
    bluetoothReady: Boolean,
    rename: (String) -> Unit,
    onTheme: () -> Unit
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable(profile.id) { mutableStateOf(profile.name) }
    val profileContent: @Composable () -> Unit = {
        DemoCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ProfileAvatar(profile, Modifier.size(60.dp))
                Column(Modifier.weight(1f)) {
                    Text(profile.name, style = MaterialTheme.typography.titleLarge)
                    Text("ID · ${profile.tag}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    DemoPill(if (bluetoothReady) "BLE" else "Соединение недоступно", bluetoothReady)
                }
            }
            if (editing) {
                OutlinedTextField(
                    name, { name = it }, Modifier.fillMaxWidth(),
                    label = { Text("Имя в PHOENIX") },
                    supportingText = { Text("До 8 букв или цифр") }, singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { editing = false }) { Text("Отмена") }
                    TextButton(onClick = {
                        rename(name.trim())
                        editing = false
                    }, enabled = UserProfile.validName(name.trim())) { Text("Сохранить") }
                }
            } else {
                DemoAction("Изменить имя", {
                    name = profile.name
                    editing = true
                }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
    val settings: @Composable () -> Unit = {
        DemoCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                DemoIconTile(Icons.Outlined.PhoneAndroid)
                Column(Modifier.weight(1f)) {
                    Text("Устройство", style = MaterialTheme.typography.titleSmall)
                    Text(Build.MODEL, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            DemoAction(if (LocalPhoenixDarkTheme.current) "Включить светлую тему" else "Включить тёмную тему",
                onTheme, modifier = Modifier.fillMaxWidth())
        }
    }
    DemoPage {
        if (wide) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) { profileContent() }
                Box(Modifier.weight(1f)) { settings() }
            }
        } else {
            profileContent()
            settings()
        }
    }
}
