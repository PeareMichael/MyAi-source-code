package com.myai.app

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.abs
import kotlin.math.sin
import com.myai.app.feature.memory.MemoryPage
import com.myai.app.core.diagnostics.AppEventLogger
import com.myai.app.core.diagnostics.DiagnosticsReportBuilder
import com.myai.app.core.speech.SpeechController

private val Bg = Color(0xFF10141D)
private val Panel = Color(0xFF202735)
private val Gold = Color(0xFFF4C84A)
private val Muted = Color(0xFF8993A2)
private val questions = listOf(
    "How would you describe yourself?",
    "What matters most to you in life?",
    "What do you enjoy learning or talking about?",
    "How would you like MyAi to communicate with you?",
    "What would you most like MyAi to help you with?"
)

class MainActivity : ComponentActivity() {
    private lateinit var eventLogger: AppEventLogger
    private lateinit var speechController: SpeechController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        eventLogger = AppEventLogger(filesDir)
        installCrashDiagnostics()
        event("app_started")
        speechController = SpeechController(this, ::event)
        setContent {
            MaterialTheme {
                MyAiApp(
                    context = this,
                    isSpeaking = speechController.isSpeaking.value,
                    speechStatus = speechController.status.value,
                    onSpeak = speechController::speak,
                    onReport = ::shareDiagnostics,
                    onEvent = ::event
                )
            }
        }
    }

    private fun event(name: String) {
        eventLogger.record(name)
    }

    private fun shareDiagnostics() {
        event("diagnostics_generated")
        val report = buildReport()
        File(filesDir, "myai-diagnostics-latest.txt").writeText(report)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "MyAi 2.0 diagnostics")
            putExtra(Intent.EXTRA_TEXT, report)
        }
        startActivity(Intent.createChooser(intent, "Share diagnostics report"))
    }

    private fun buildReport(): String =
        DiagnosticsReportBuilder(this, eventLogger).build(speechController.isReady)

    private fun installCrashDiagnostics() {
        val old = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                File(filesDir, "myai-last-crash.txt").writeText(buildString {
                    appendLine("Captured: ${Date()}")
                    appendLine("Thread: ${thread.name}")
                    appendLine("Exception: ${error.javaClass.name}")
                    appendLine("Stack frames (message omitted):")
                    error.stackTrace.take(24).forEach { appendLine("${it.className}.${it.methodName}:${it.lineNumber}") }
                })
            }
            old?.uncaughtException(thread, error)
        }
    }

    override fun onDestroy() {
        if (::speechController.isInitialized) speechController.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun MyAiApp(
    context: Context,
    isSpeaking: Boolean,
    speechStatus: String,
    onSpeak: (String) -> Unit,
    onReport: () -> Unit,
    onEvent: (String) -> Unit
) {
    var page by remember { mutableStateOf("Home") }
    val prefs = remember { context.getSharedPreferences("myai", Context.MODE_PRIVATE) }
    var orientationSaved by remember { mutableStateOf(prefs.getBoolean("orientation_saved", false)) }
    var memoryRefresh by remember { mutableIntStateOf(0) }

    Surface(Modifier.fillMaxSize(), color = Bg) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 18.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("MYAI", color = Color.White, fontSize = 25.sp)
                    Text("2.0 FOUNDATION", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                }
                Text("v0.2.0", color = Muted, fontSize = 12.sp)
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Home", "Orientation", "Memory", "Diagnostics").forEach { item ->
                    TextButton(onClick = { page = item }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 2.dp)) {
                        Text(item, color = if (page == item) Gold else Muted, fontSize = 10.sp)
                    }
                }
            }
            HorizontalDivider(color = Color(0xFF303A4A))
            Spacer(Modifier.height(10.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                when (page) {
                    "Home" -> HomePage(isSpeaking, speechStatus, onSpeak, onReport, orientationSaved, onNavigate = { page = it })
                    "Orientation" -> OrientationPage(prefs, orientationSaved, onSaved = { orientationSaved = true; onEvent("orientation_saved") })
                    "Memory" -> MemoryPage(context, prefs, memoryRefresh, onChanged = { memoryRefresh++; onEvent("memory_record_saved") })
                    else -> DiagnosticsPage(onReport, speechStatus, orientationSaved, prefs, memoryRefresh)
                }
            }
        }
    }
}

@Composable
private fun HomePage(
    isSpeaking: Boolean, speechStatus: String, onSpeak: (String) -> Unit, onReport: () -> Unit,
    orientationSaved: Boolean, onNavigate: (String) -> Unit
) {
    var draft by remember { mutableStateOf("Hello, MyAi.") }
    Spacer(Modifier.height(10.dp))
    Text(if (isSpeaking) "Speaking" else "Ready", color = if (isSpeaking) Gold else Color.White, fontSize = 16.sp)
    SpeechWaveform(isSpeaking, Gold)
    Text(speechStatus, color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(18.dp))
    StatusPanel("AI Brain", "Not connected yet — offline inference is a future milestone")
    StatusPanel("Orientation", if (orientationSaved) "Five answers saved on this device" else "Not completed")
    StatusPanel("Memory", "Local factual, experience and imagination records")
    Spacer(Modifier.height(16.dp))
    Text("VOICE TEST", color = Gold, fontSize = 11.sp)
    Spacer(Modifier.height(7.dp))
    EditBox(draft, { draft = it }, "Type text for MyAi to speak")
    Button(onClick = { if (draft.isNotBlank()) onSpeak(draft.trim()) }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Bg)) { Text("Speak text") }
    Spacer(Modifier.height(10.dp))
    Button(onClick = { onNavigate("Orientation") }, Modifier.fillMaxWidth()) { Text("Open orientation") }
    OutlinedButton(onClick = { onNavigate("Memory") }, Modifier.fillMaxWidth()) { Text("Open memory store") }
    OutlinedButton(onClick = onReport, Modifier.fillMaxWidth()) { Text("Generate diagnostics report") }
}

@Composable
private fun StatusPanel(title: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp).background(Panel, RoundedCornerShape(10.dp)).padding(12.dp)) {
        Text(title, color = Gold, fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 12.sp)
    }
}

@Composable
private fun OrientationPage(prefs: android.content.SharedPreferences, saved: Boolean, onSaved: () -> Unit) {
    val answers = remember { mutableStateListOf<String>().apply {
        val stored = prefs.getString("orientation_answers", null)
        if (stored != null) runCatching {
            val a = JSONArray(stored)
            for (i in 0 until a.length()) add(a.optString(i))
        }
        while (size < 5) add("")
    } }
    Text("FIRST-LAUNCH ORIENTATION", color = Gold, fontSize = 13.sp)
    Spacer(Modifier.height(6.dp))
    Text("Five open questions. Your original answers are saved locally and are not overwritten.", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(12.dp))
    questions.forEachIndexed { index, question ->
        Text("${index + 1}. $question", color = Color.White, fontSize = 14.sp)
        Spacer(Modifier.height(5.dp))
        if (saved) {
            Text(answers[index], color = Color.White, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(10.dp)).padding(12.dp))
        } else {
            EditBox(answers[index], { answers[index] = it.take(2000) }, "Your answer")
        }
        Spacer(Modifier.height(12.dp))
    }
    if (saved) {
        Text("Orientation saved. Original answers are locked in this prototype.", color = Gold, fontSize = 13.sp)
    } else {
        Button(
            onClick = {
                val json = JSONArray()
                answers.forEach { json.put(it.trim()) }
                prefs.edit().putString("orientation_answers", json.toString()).putBoolean("orientation_saved", true).apply()
                onSaved()
            },
            enabled = answers.all { it.isNotBlank() },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save original answers") }
    }
}


@Composable
private fun DiagnosticsPage(onReport: () -> Unit, speechStatus: String, orientationSaved: Boolean, prefs: android.content.SharedPreferences, refresh: Int) {
    val count = remember(refresh) { runCatching { JSONArray(prefs.getString("memories", "[]")).length() }.getOrDefault(0) }
    Text("SYSTEM CHECK", color = Gold, fontSize = 13.sp)
    StatusPanel("Interface", "Available")
    StatusPanel("Text-to-speech", speechStatus)
    StatusPanel("Orientation", if (orientationSaved) "Saved" else "Incomplete")
    StatusPanel("Memory store", "$count local records")
    StatusPanel("Offline AI", "Not integrated")
    StatusPanel("Signed file patching", "Not integrated")
    Spacer(Modifier.height(14.dp))
    Text("The report includes app/device health, module readiness, recent event names and the last captured crash. It does not include saved memory text.", color = Muted, fontSize = 12.sp)
    Button(onClick = onReport, Modifier.fillMaxWidth()) { Text("Generate diagnostics report") }
}

@Composable
private fun EditBox(value: String, onValueChange: (String) -> Unit, hint: String) {
    BasicTextField(
        value = value, onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).background(Panel, RoundedCornerShape(10.dp)).padding(12.dp),
        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(hint, color = Muted, fontSize = 13.sp)
                inner()
            }
        }
    )
}

@Composable
private fun SpeechWaveform(isSpeaking: Boolean, color: Color) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(0f, 6.28318f, infiniteRepeatable(tween(if (isSpeaking) 650 else 2400, easing = LinearEasing)), label = "phase")
    Canvas(Modifier.fillMaxWidth().height(100.dp)) {
        val count = 36
        val gap = 5.dp.toPx()
        val width = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
        for (i in 0 until count) {
            val wave = if (isSpeaking) abs(sin(i * 0.52f + phase)).toFloat() else 0.16f + abs(sin(i * 0.42f)).toFloat() * 0.16f
            val h = size.height * (0.14f + wave * if (isSpeaking) 0.78f else 0.34f)
            drawRoundRect(color.copy(alpha = if (isSpeaking) 0.95f else 0.62f), Offset(i * (width + gap), (size.height - h) / 2), Size(width, h), CornerRadius(width, width))
        }
    }
}
