package com.example.scratched.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

internal data class DemoFile(val name: String, val extension: String, val label: String, val icon: ImageVector)

private val folders = listOf("Лабораторные" to "52 файла", "Лекции" to "259 файлов", "Учёба" to "78 файлов", "Работа" to "154 файла")
private val files = listOf(
    DemoFile("document", "docx", "DOCX", Icons.Outlined.Description),
    DemoFile("cheat_codez", "txt", "TXT", Icons.Outlined.Code),
    DemoFile("REACT COMPONENT", "tsx", "TSX", Icons.Outlined.Code),
    DemoFile("anime_waifus", "png", "PNG", Icons.Outlined.Image)
)

@Composable
internal fun DemoFiles(
    folder: String?,
    onFolder: (String?) -> Unit,
    onRename: (DemoFile) -> Unit,
    onEvent: () -> Unit,
    noOperation: () -> Unit
) {
    var query by rememberSaveable(folder) { mutableStateOf("") }
    var grid by rememberSaveable { mutableStateOf(true) }
    var menuIndex by rememberSaveable(folder) { mutableStateOf(-1) }
    DemoSection("Файлы") {
        if (folder != null) IconButton(onClick = noOperation) { Icon(Icons.Outlined.Add, "Добавить файл") }
    }
    if (folder != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { onFolder(null) }) {
                Text("Мои файлы", color = demoAccent(), style = MaterialTheme.typography.labelMedium)
            }
            Text("›  $folder", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { grid = !grid }) {
                Icon(if (grid) Icons.Outlined.GridView else Icons.AutoMirrored.Outlined.ViewList, "Переключить вид файлов")
            }
        }
    }
    val currentFile = files.getOrNull(menuIndex)
    if (currentFile != null) {
        FileMenu(currentFile, { menuIndex = -1 }, {
            menuIndex = -1
            onRename(currentFile)
        }, noOperation)
        return
    }
    DemoSearch(query, { query = it }, "Поиск файлов и папок")

    if (folder == null) {
        val filtered = folders.filter { it.first.contains(query.trim(), ignoreCase = true) }
        if (filtered.isEmpty()) FilesEmpty()
        for (row in filtered.chunked(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (name, count) ->
                    DemoCard(Modifier.weight(1f).heightIn(min = 106.dp), onClick = { onFolder(name) }) {
                        DemoIconTile(Icons.Outlined.Folder)
                        Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(count, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    } else {
        val filtered = files.withIndex().filter { (_, file) -> "${file.name}.${file.extension}".contains(query.trim(), ignoreCase = true) }
        if (filtered.isEmpty()) FilesEmpty()
        for (row in filtered.chunked(if (grid) 2 else 1)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (index, file) ->
                    DemoCard(Modifier.weight(1f).heightIn(min = 94.dp), onClick = { menuIndex = index }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DemoIconTile(file.icon)
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.Outlined.MoreHoriz, contentDescription = null)
                        }
                        Text("${file.name}.${file.extension}", style = MaterialTheme.typography.titleSmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(file.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (grid && row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        IconButton(onClick = noOperation) { Icon(Icons.Outlined.Image, "Изображения") }
        IconButton(onClick = onEvent) { Icon(Icons.Outlined.Event, "Создать событие") }
        IconButton(onClick = { onFolder(null) }) { Icon(Icons.Outlined.Description, "Папки", tint = demoAccent()) }
    }
}

@Composable
private fun FilesEmpty() {
    DemoCard(Modifier.fillMaxWidth()) {
        Text("Ничего не найдено", style = MaterialTheme.typography.titleMedium)
        Text("Попробуйте другой запрос.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun FileMenu(file: DemoFile, dismiss: () -> Unit, onRename: () -> Unit, noOperation: () -> Unit) {
    val items = listOf(
        "Отправить" to Icons.AutoMirrored.Outlined.Send,
        "Переименовать" to Icons.Outlined.Edit,
        "Переместить" to Icons.AutoMirrored.Outlined.DriveFileMove,
        "Закрепить" to Icons.Outlined.PushPin,
        "Удалить" to Icons.Outlined.DeleteOutline,
        "Выбрать" to Icons.Outlined.CheckCircleOutline
    )
    DemoCard(Modifier.fillMaxWidth(), selected = true) {
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
            DemoIconTile(file.icon)
            Text("${file.name}.${file.extension}", style = MaterialTheme.typography.titleSmall)
        }
    }
    DemoCard(Modifier.fillMaxWidth()) {
        items.forEach { (label, icon) ->
            val tint = if (label == "Удалить") MaterialTheme.colorScheme.error else demoAccent()
            Surface(
                onClick = {
                    if (label == "Переименовать") onRename()
                    else {
                        dismiss()
                        noOperation()
                    }
                },
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.heightIn(min = 42.dp).padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = null, tint = tint)
                    Text(label, color = if (label == "Удалить") tint else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        DemoAction("Отмена", dismiss, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
internal fun DemoRename(file: DemoFile, folder: String, onClose: () -> Unit, noOperation: () -> Unit) {
    var proposed by rememberSaveable(file.name) { mutableStateOf(file.name) }
    DemoCard(Modifier.fillMaxWidth()) {
        Text("Переименовать файл", style = MaterialTheme.typography.titleLarge)
        Text("Мои файлы / $folder", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            proposed, { proposed = it },
            label = { Text("Название файла") }, suffix = { Text(".${file.extension}") },
            modifier = Modifier.fillMaxWidth(), singleLine = true
        )
        Text("Изменяется только название. Расширение .${file.extension} сохраняется.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DemoAction("Отмена", onClose, modifier = Modifier.weight(1f))
            DemoAction("Сохранить", onClick = {
                onClose()
                noOperation()
            }, primary = true, modifier = Modifier.weight(1f))
        }
    }
}
