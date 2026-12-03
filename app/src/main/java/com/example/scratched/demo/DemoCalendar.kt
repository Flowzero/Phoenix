package com.example.scratched.demo

import android.content.Context
import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.Button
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Russian = Locale.forLanguageTag("ru-RU")
private val MonthLabel = DateTimeFormatter.ofPattern("LLLL yyyy", Russian)
private val DayLabel = DateTimeFormatter.ofPattern("d MMMM yyyy", Russian)
private val Weekdays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
private val TimeFormat = Regex("(?:[01][0-9]|2[0-3]):[0-5][0-9]")

private data class CalendarEvent(val day: Long, val title: String, val time: String, val place: String)

@Composable
internal fun DemoCalendar(wide: Boolean) {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("demo_calendar", Context.MODE_PRIVATE) }
    var events by remember(preferences) { mutableStateOf(readEvents(preferences)) }
    val today = LocalDate.now()
    var selectedDay by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    var creating by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(selectedDay)
    val month = YearMonth.from(date)
    val eventDays = remember(events) { events.mapTo(mutableSetOf()) { it.day } }
    val eventsForDay = events.filter { it.day == selectedDay }.sortedBy { it.time }

    if (creating) {
        LocalEventEditor(date, onClose = { creating = false }) { event ->
            val updated = readEvents(preferences) + event
            saveEvents(preferences, updated)
            events = updated
            creating = false
        }
        return
    }

    val monthPanel: @Composable () -> Unit = {
        DemoCard(Modifier.fillMaxWidth()) {
            MonthNavigator(month) { newMonth ->
                selectedDay = newMonth.atDay(minOf(date.dayOfMonth, newMonth.lengthOfMonth())).toEpochDay()
            }
            CalendarMonthGrid(month, date, if (wide) 38.dp else 44.dp, eventDays) { selectedDay = it.toEpochDay() }
        }
    }
    val eventsPanel: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SelectedDayEvents(
                date, { selectedDay = today.toEpochDay() }, { creating = true }, eventsForDay
            )
        }
    }
    if (wide) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1.2f)) { DemoPage { monthPanel() } }
            Box(Modifier.weight(1f)) { DemoPage { eventsPanel() } }
        }
    } else {
        DemoPage {
            monthPanel()
            eventsPanel()
        }
    }
}

@Composable
private fun SelectedDayEvents(
    date: LocalDate,
    onToday: () -> Unit,
    onAdd: () -> Unit,
    eventsForDay: List<CalendarEvent>
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(date.format(DayLabel), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = onToday) {
            Text("Сегодня", color = demoAccent())
        }
    }
    Button(
        onClick = onAdd,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp)
    ) {
        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
        Text("Добавить событие")
    }
    if (eventsForDay.isEmpty()) {
        DemoCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DemoIconTile(Icons.Outlined.Event)
                Text("На этот день событий нет", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    eventsForDay.forEach { event ->
        DemoCard(Modifier.fillMaxWidth()) {
            Text(event.title, style = MaterialTheme.typography.titleSmall)
            Text(
                event.time.ifEmpty { "Весь день" },
                style = MaterialTheme.typography.bodySmall,
                color = demoAccent()
            )
            if (event.place.isNotEmpty()) {
                Text(event.place, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun MonthNavigator(month: YearMonth, onMonth: (YearMonth) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            month.format(MonthLabel).replaceFirstChar { it.uppercase() },
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium
        )
        IconButton(onClick = { onMonth(month.minusMonths(1)) }, modifier = Modifier.size(44.dp)) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Предыдущий месяц")
        }
        IconButton(onClick = { onMonth(month.plusMonths(1)) }, modifier = Modifier.size(44.dp)) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Следующий месяц")
        }
    }
}

@Composable
internal fun CalendarMonthGrid(
    month: YearMonth,
    chosen: LocalDate,
    cellHeight: Dp,
    eventDays: Set<Long> = emptySet(),
    onSelect: (LocalDate) -> Unit
) {
    val first = month.atDay(1)
    val startOffset = first.dayOfWeek.value - 1
    val beginning = first.minusDays(startOffset.toLong())
    val weeks = (startOffset + month.lengthOfMonth() + 6) / 7
    val today = LocalDate.now()
    val colors = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Weekdays.forEach { day ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(day, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
        }

        repeat(weeks) { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(7) { day ->
                    val cell = beginning.plusDays((week * 7 + day).toLong())
                    val isChosen = cell == chosen
                    val cellColor = when {
                        isChosen -> colors.onPrimary
                        cell == today -> demoAccent()
                        YearMonth.from(cell) == month -> colors.onSurface
                        else -> colors.onSurfaceVariant
                    }
                    val shape = RoundedCornerShape(10.dp)
                    Surface(
                        modifier = Modifier.weight(1f).heightIn(min = cellHeight)
                            .clip(shape).clickable { onSelect(cell) }.semantics {
                                contentDescription = cell.format(DayLabel)
                                selected = isChosen
                            },
                        color = if (isChosen) colors.primary else colors.surface,
                        shape = shape,
                        border = BorderStroke(1.dp, if (cell == today) colors.primary else colors.outlineVariant)
                    ) {
                        Column(
                            Modifier.padding(vertical = 3.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(cell.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium, color = cellColor)
                            if (cell.toEpochDay() in eventDays) {
                                Box(Modifier.padding(top = 2.dp).size(4.dp).background(
                                    if (isChosen) colors.onPrimary else demoAccent(), CircleShape
                                ))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalEventEditor(date: LocalDate, onClose: () -> Unit, onSave: (CalendarEvent) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var time by rememberSaveable { mutableStateOf("") }
    var place by rememberSaveable { mutableStateOf("") }
    val badTime = time.isNotBlank() && !TimeFormat.matches(time.trim())
    BackHandler(onBack = onClose)

    DemoPage {
        DetailsHeader("Новое событие", onClose)
        DemoCard(Modifier.fillMaxWidth()) {
            Text(date.format(DayLabel), style = MaterialTheme.typography.titleSmall, color = demoAccent())
            OutlinedTextField(
                title, { title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Название") },
                singleLine = true
            )
            OutlinedTextField(
                time, { time = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Время") },
                placeholder = { Text("ЧЧ:ММ") },
                supportingText = { Text(if (badTime) "Введите время ЧЧ:ММ" else "Без времени — весь день") },
                isError = badTime,
                singleLine = true
            )
            OutlinedTextField(
                place, { place = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Место") },
                singleLine = true
            )
            Button(
                onClick = { onSave(CalendarEvent(date.toEpochDay(), title.trim(), time.trim(), place.trim())) },
                enabled = title.isNotBlank() && !badTime,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp)
            ) { Text("Сохранить") }
        }
    }
}

private fun readEvents(preferences: SharedPreferences): List<CalendarEvent> {
    val saved = preferences.getString("events", null) ?: return emptyList()
    val entries = JSONArray(saved)
    return List(entries.length()) { index ->
        val event = entries.getJSONObject(index)
        CalendarEvent(event.getLong("day"), event.getString("title"), event.getString("time"), event.getString("place"))
    }
}

private fun saveEvents(preferences: SharedPreferences, events: List<CalendarEvent>) {
    val entries = JSONArray()
    events.forEach { event ->
        entries.put(JSONObject().apply {
            put("day", event.day)
            put("title", event.title)
            put("time", event.time)
            put("place", event.place)
        })
    }
    preferences.edit().putString("events", entries.toString()).apply()
}
