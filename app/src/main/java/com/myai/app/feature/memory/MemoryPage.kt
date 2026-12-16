package com.myai.app.feature.memory

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myai.app.core.data.MemoryRecord
import com.myai.app.core.data.MemoryRepository

private val Panel = Color(0xFF1B2936)
private val RaisedPanel = Color(0xFF243443)
private val AccentBlue = Color(0xFF2589D8)
private val Muted = Color(0xFFB0BEC8)
private val Ink = Color(0xFFF1F5F9)

@Composable
fun MemoryPage(context: Context, prefs: android.content.SharedPreferences, refresh: Int, onChanged: () -> Unit) {
    var category by remember { mutableStateOf("Experience") }
    var note by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var deleteIndex by remember { mutableStateOf<Int?>(null) }
    val repository = remember(prefs) { MemoryRepository(prefs) }
    val memoryLoad = remember(refresh) { runCatching { repository.load() } }
    val memories = memoryLoad.getOrElse { emptyList() }
    val visibleMemoryIndices = remember(memories, search) {
        MemoryRules.matchingRecordIndices(memories, search)
    }
    Text("LOCAL MEMORY STORE", color = AccentBlue, fontSize = 13.sp)
    Text("Three separate types. Fiction is never silently treated as fact.", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(12.dp))
    Text("Record type", color = Ink, fontSize = 13.sp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        MemoryRules.categories.forEach { item ->
            FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item, fontSize = 10.sp) })
        }
    }
    MemoryEditBox(note, { note = it.take(MemoryRules.MAX_NOTE_LENGTH) }, "Write a memory to save on this device")
    Button(
        onClick = {
            repository.add(MemoryRecord(category, note.trim(), System.currentTimeMillis()))
            note = ""
            onChanged()
        },
        enabled = memoryLoad.isSuccess && MemoryRules.canSave(note, memories.size),
        modifier = Modifier.fillMaxWidth()
    ) { Text("Save memory") }
    if (memoryLoad.isFailure) {
        Text(
            "Memory data could not be read. Your existing stored data has not been changed. Saving and deletion are disabled to protect it.",
            color = Color(0xFFFF8A80),
            fontSize = 12.sp
        )
    } else {
        Text(if (memories.size >= MemoryRules.MAX_RECORDS) "Memory limit reached (250 records). Export your records before adding more." else "${note.length}/${MemoryRules.MAX_NOTE_LENGTH} characters", color = Muted, fontSize = 10.sp)
    }
    Spacer(Modifier.height(16.dp))
    Text("SAVED RECORDS (${memories.size})", color = AccentBlue, fontSize = 12.sp)
    if (memories.isNotEmpty()) {
        MemoryEditBox(search, { search = it.take(MemoryRules.MAX_SEARCH_LENGTH) }, "Search saved memories")
        OutlinedButton(
            onClick = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_SUBJECT, "MyAi local memory export")
                    putExtra(Intent.EXTRA_TEXT, repository.toJson(memories, indentSpaces = 2))
                }
                context.startActivity(Intent.createChooser(send, "Export local memories"))
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Export memories (JSON)") }
    }
    if (memoryLoad.isSuccess && memories.isEmpty()) Text("No memories saved yet.", color = Muted, fontSize = 12.sp)
    else if (visibleMemoryIndices.isEmpty()) Text("No matching memories.", color = Muted, fontSize = 12.sp)
    visibleMemoryIndices.asReversed().forEach { recordIndex ->
        val item = memories[recordIndex]
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).background(RaisedPanel, RoundedCornerShape(9.dp)).padding(10.dp)) {
            Text(item.type, color = AccentBlue, fontSize = 11.sp)
            Text(item.text, color = Ink, fontSize = 13.sp)
            TextButton(onClick = { deleteIndex = recordIndex }) {
                Text("Delete record", color = Color(0xFFFF8A80), fontSize = 11.sp)
            }
        }
    }
    val selectedDelete = deleteIndex
    if (selectedDelete != null && selectedDelete in memories.indices) {
        AlertDialog(
            onDismissRequest = { deleteIndex = null },
            title = { Text("Delete this memory?") },
            text = { Text("This permanently removes the selected record from this device. Export it first if you may need it later.") },
            confirmButton = {
                TextButton(onClick = {
                    repository.deleteAt(memories, selectedDelete)
                    deleteIndex = null
                    onChanged()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteIndex = null }) { Text("Cancel") } }
        )
    }
    Text("Records remain on this device. JSON export creates a shareable copy; exported files are outside MyAi’s local storage controls.", color = Muted, fontSize = 11.sp)
}

@Composable
private fun MemoryEditBox(value: String, onValueChange: (String) -> Unit, hint: String) {
    androidx.compose.foundation.text.BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).background(Panel, RoundedCornerShape(10.dp)).padding(12.dp),
        textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 14.sp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(hint, color = Muted, fontSize = 13.sp)
                inner()
            }
        }
    )
}
