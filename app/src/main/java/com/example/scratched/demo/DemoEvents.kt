package com.example.scratched.demo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

internal enum class ParticipantMode { INVITE, ASSIGN, NEW_CHAT }

internal val DemoEventDate: LocalDate = LocalDate.of(2026, 10, 16)
private val ShortDate: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val LongDate: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ru-RU"))

@Composable
internal fun DemoEventForm(
    date: LocalDate,
    participants: List<Int>,
    onDate: () -> Unit,
    onParticipants: (ParticipantMode) -> Unit,
    noOperation: () -> Unit
) {
    var title by rememberSaveable { mutableStateOf("Обсуждение отчёта") }
    var time by rememberSaveable { mutableStateOf("14:00–15:00") }
    var place by rememberSaveable { mutableStateOf("Nebar") }
    DemoSection("Создать событие") { DemoPill("${participants.size + 1} участника") }
    EventField(title, { title = it }, "Название события")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            onClick = onDate,
            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Дата", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(date.format(ShortDate), style = MaterialTheme.typography.bodyMedium)
                }
                Icon(Icons.Outlined.DateRange, "Выбрать дату", Modifier.size(16.dp), tint = demoAccent())
            }
        }
        EventField(time, { time = it }, "Время", Modifier.weight(1f))
    }
    EventField(place, { place = it }, "Место встречи")
    DemoSection("Участники · ${participants.size} + вы") {
        TextButton(onClick = { onParticipants(ParticipantMode.ASSIGN) }) { Text("Изменить →", color = demoAccent()) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        DemoPeople.filter { it.id in participants }.take(5).forEach { Avatar(it, 33.dp) }
        Box(Modifier.size(33.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
            Text("Я", color = demoAccent())
        }
    }
    EventAction("Пригласить участников", "Приглашение через BLE Mesh", Icons.Outlined.Link) { onParticipants(ParticipantMode.INVITE) }
    EventAction("Назначить участников", "Добавьте новых участников в событие", Icons.Outlined.PersonAddAlt) { onParticipants(ParticipantMode.ASSIGN) }
    DemoAction("Создать событие", noOperation, primary = true, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun EventField(value: String, change: (String) -> Unit, label: String, modifier: Modifier = Modifier.fillMaxWidth()) {
    OutlinedTextField(
        value, change, modifier, label = { Text(label) },
        shape = RoundedCornerShape(14.dp), singleLine = true, textStyle = MaterialTheme.typography.bodyMedium
    )
}

@Composable
private fun EventAction(label: String, caption: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp), color = Color.Transparent) {
        Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            DemoIconTile(icon, 36.dp)
        }
    }
}

@Composable
internal fun DemoParticipants(
    mode: ParticipantMode,
    date: LocalDate,
    selected: List<Int>,
    onBack: () -> Unit,
    onConfirm: (List<Int>) -> Unit,
    onOpenChat: (DemoPerson) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    var pending by rememberSaveable(mode) { mutableStateOf(ArrayList(selected)) }
    val title = when (mode) {
        ParticipantMode.INVITE -> "Участники"
        ParticipantMode.ASSIGN -> "Выбор участников"
        ParticipantMode.NEW_CHAT -> "Начать чат"
    }
    val visible = DemoPeople.filter { it.name.contains(query.trim(), ignoreCase = true) }
    Column(modifier.fillMaxHeight().padding(horizontal = 13.dp)) {
        DetailsHeader(title, onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 3.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (mode == ParticipantMode.ASSIGN) {
                Text("Обсуждение отчёта", style = MaterialTheme.typography.titleLarge)
                Text("${date.format(LongDate)} · 14:00–15:00 · Nebar",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (mode == ParticipantMode.INVITE) {
                Text("Выберите пользователей для приглашения", style = MaterialTheme.typography.bodySmall)
            }
            DemoSearch(query, { query = it }, if (mode == ParticipantMode.NEW_CHAT) "Поиск людей" else "Поиск участников")
            if (mode != ParticipantMode.NEW_CHAT) {
                DemoSection("Выбрано ${pending.size}") { DemoPill(pending.size.toString()) }
            }
            if (mode == ParticipantMode.ASSIGN) {
                DemoCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DemoInitial(onClick = {})
                        Column(Modifier.weight(1f)) {
                            Text("Вы", style = MaterialTheme.typography.titleSmall)
                            Text("Организатор · включены автоматически", style = MaterialTheme.typography.labelSmall)
                        }
                        Icon(Icons.Outlined.Lock, "Организатор", Modifier.size(19.dp))
                    }
                }
                Text("Участники BLE Mesh", style = MaterialTheme.typography.titleSmall)
            }
            if (visible.isEmpty()) Text("Ничего не найдено", style = MaterialTheme.typography.bodyMedium)
            visible.forEach { person ->
                val checked = mode != ParticipantMode.NEW_CHAT && person.id in pending
                val waiting = mode == ParticipantMode.ASSIGN && person.id == 5
                val click: () -> Unit = {
                    if (mode == ParticipantMode.NEW_CHAT) {
                        onOpenChat(person)
                    } else if (!waiting) {
                        pending = ArrayList(if (checked) pending - person.id else pending + person.id)
                    }
                }
                DemoCard(Modifier.fillMaxWidth(), selected = checked, onClick = click) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(person, 40.dp)
                        Column(Modifier.weight(1f)) {
                            Text(person.name, style = MaterialTheme.typography.titleSmall)
                            if (mode == ParticipantMode.ASSIGN) {
                                val status = when {
                                    waiting -> "Ждёт маршрута"
                                    person.id < 3 -> "Напрямую"
                                    else -> "Через узлы"
                                }
                                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (mode != ParticipantMode.NEW_CHAT) {
                            Icon(
                                when {
                                    waiting -> Icons.Outlined.Schedule
                                    checked -> Icons.Outlined.Check
                                    else -> Icons.Outlined.RadioButtonUnchecked
                                },
                                contentDescription = if (checked) "Выбран" else if (waiting) "Ждёт маршрута" else "Не выбран",
                                tint = if (checked) demoAccent() else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
        if (mode != ParticipantMode.NEW_CHAT) {
            DemoAction(if (mode == ParticipantMode.INVITE) "Пригласить" else "Сохранить",
                { onConfirm(pending) }, primary = true, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp))
        }
    }
}

@Composable
internal fun DemoDatePicker(date: LocalDate, onClose: () -> Unit, onDate: (LocalDate) -> Unit) {
    var chosen by rememberSaveable { mutableStateOf(date.toEpochDay()) }
    var monthStart by rememberSaveable { mutableStateOf(date.withDayOfMonth(1).toEpochDay()) }
    val month = YearMonth.from(LocalDate.ofEpochDay(monthStart))
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Выбрать дату") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                MonthNavigator(month) { monthStart = it.atDay(1).toEpochDay() }
                CalendarMonthGrid(month, LocalDate.ofEpochDay(chosen), 30.dp) { cell ->
                    chosen = cell.toEpochDay()
                    monthStart = cell.withDayOfMonth(1).toEpochDay()
                }
                TextButton(onClick = {
                    val today = LocalDate.now()
                    chosen = today.toEpochDay()
                    monthStart = today.withDayOfMonth(1).toEpochDay()
                }) { Text("Сегодня") }
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Отмена") } },
        confirmButton = { DemoAction("Готово", { onDate(LocalDate.ofEpochDay(chosen)) }, primary = true) }
    )
}
