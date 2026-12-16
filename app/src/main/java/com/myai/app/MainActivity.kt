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
import androidx.compose.foundation.horizontalScroll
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
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin
import com.myai.app.feature.memory.MemoryPage
import com.myai.app.core.diagnostics.AppEventLogger
import com.myai.app.core.diagnostics.AutomatedTestRunStore
import com.myai.app.core.diagnostics.DiagnosticsReportBuilder
import com.myai.app.core.diagnostics.CrashDiagnostics
import com.myai.app.core.diagnostics.memoryRecordCountLabel
import com.myai.app.core.speech.SpeechController
import com.myai.app.core.data.OrientationStore

private val Bg = Color(0xFF101923)
private val Panel = Color(0xFF1B2936)
private val RaisedPanel = Color(0xFF243443)
private val AccentBlue = Color(0xFF2589D8)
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
        runCatching {
            AutomatedTestRunStore(File(filesDir, "myai-test-runs.json")).markAbandonedRunsInterrupted()
        }
        CrashDiagnostics.install(File(filesDir, "myai-last-crash.txt"))
        event("app_started")
        speechController = SpeechController(this, ::event)
        setContent {
            MaterialTheme {
                MyAiApp(
                    context = this,
                    isSpeaking = speechController.isSpeaking.value,
                    speechStatus = speechController.status.value,
                    onSpeak = speechController::speak,
                    onSpeechRateChange = speechController::setSpeechRate,
                    onReport = ::shareDiagnostics,
                    onTest = ::runAutomatedTests,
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

    private fun runAutomatedTests(): String {
        val store = AutomatedTestRunStore(File(filesDir, "myai-test-runs.json"))
        val runId = runCatching { store.beginRun() }.getOrElse {
            return "Test history is unavailable. Existing stored data was left unchanged."
        }
        var passed = 0
        var warnings = 0
        var failed = 0

        fun check(name: String, block: () -> Pair<String, String>) {
            try {
                val (status, detail) = block()
                store.recordCheck(runId, name, status, detail)
                when (status) {
                    AutomatedTestRunStore.PASS -> passed++
                    AutomatedTestRunStore.WARN, AutomatedTestRunStore.NOT_INTEGRATED, AutomatedTestRunStore.BLOCKED -> warnings++
                    else -> failed++
                }
            } catch (error: Exception) {
                runCatching {
                    store.recordCheck(runId, name, AutomatedTestRunStore.FAIL, "Check could not complete")
                }
                failed++
            }
        }
        check("app_private_storage") {
            val ok = filesDir.isDirectory && filesDir.canWrite()
            (if (ok) AutomatedTestRunStore.PASS else AutomatedTestRunStore.FAIL) to
                (if (ok) "App-private storage is writable" else "App-private storage is unavailable")
        }
        check("orientation_data") {
            val prefs = getSharedPreferences("myai", Context.MODE_PRIVATE)
            val saved = prefs.getBoolean("orientation_saved", false)
            val answers = runCatching { org.json.JSONArray(prefs.getString("orientation_answers", "[]")) }.getOrNull()
            val valid = saved && answers != null && answers.length() == 5
            (if (valid) AutomatedTestRunStore.PASS else AutomatedTestRunStore.WARN) to
                (if (valid) "Five orientation answers are stored" else "Orientation is incomplete or its structure is invalid")
        }
        check("memory_store") {
            val raw = getSharedPreferences("myai", Context.MODE_PRIVATE).getString("memories", "[]")
            val records = runCatching { org.json.JSONArray(raw ?: "[]") }.getOrNull()
            val valid = records != null && (0 until records.length()).all { records.optJSONObject(it) != null }
            (if (valid) AutomatedTestRunStore.PASS else AutomatedTestRunStore.FAIL) to
                (if (valid) "${records!!.length()} memory records have readable structure" else "Memory store is unreadable; original data was not changed")
        }
        check("text_to_speech_engine") {
            val ready = speechController.isReady
            (if (ready) AutomatedTestRunStore.PASS else AutomatedTestRunStore.WARN) to
                (if (ready) "TTS engine initialised; audible playback not verified" else "TTS engine is not ready; audible playback not verified")
        }
        check("event_log") {
            val log = File(filesDir, "myai-events.log")
            val ok = !log.exists() || log.canRead()
            (if (ok) AutomatedTestRunStore.PASS else AutomatedTestRunStore.WARN) to
                (if (ok) "Event log is readable or not yet created" else "Event log could not be read")
        }
        check("crash_report") {
            val crash = File(filesDir, "myai-last-crash.txt")
            val ok = !crash.exists() || crash.canRead()
            (if (ok) AutomatedTestRunStore.PASS else AutomatedTestRunStore.WARN) to
                (if (ok) "Crash snapshot is readable or none is recorded" else "Crash snapshot could not be read")
        }
        check("ai_brain") {
            AutomatedTestRunStore.NOT_INTEGRATED to "Genuine AI response engine is not integrated"
        }
        check("speech_recognition") {
            AutomatedTestRunStore.NOT_INTEGRATED to "Speech-to-text input is not integrated"
        }
        check("multi_turn_context") {
            AutomatedTestRunStore.NOT_INTEGRATED to "Conversation context pipeline is not integrated"
        }
        check("personality_engine") {
            AutomatedTestRunStore.NOT_INTEGRATED to "Evolving Personality engine is not integrated"
        }
        check("secure_update") {
            AutomatedTestRunStore.NOT_INTEGRATED to "Secure signed update manager is not integrated"
        }
        val saved = runCatching { store.finishRun(runId) }.isSuccess
        event("automated_test_completed")
        return if (saved) {
            "Test run saved: $passed passed, $warnings warnings, $failed failed. History retained on this device."
        } else {
            "Test run stopped before final save. Any saved checks remain in history as an incomplete run."
        }
    }

    private fun buildReport(): String =
        DiagnosticsReportBuilder(this, eventLogger).build(speechController.isReady)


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
    onSpeechRateChange: (Float) -> Unit,
    onReport: () -> Unit,
    onTest: () -> String,
    onEvent: (String) -> Unit
) {
    var page by remember { mutableStateOf("Home") }
    val prefs = remember { context.getSharedPreferences("myai", Context.MODE_PRIVATE) }
    var orientationSaved by remember { mutableStateOf(prefs.getBoolean("orientation_saved", false)) }
    var memoryRefresh by remember { mutableIntStateOf(0) }
    var speechRate by remember { mutableFloatStateOf(com.myai.app.core.speech.SpeechRatePolicy.normalize(prefs.getFloat("speech_rate", 1f))) }

    Surface(Modifier.fillMaxSize(), color = Bg) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 18.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("MYAI", color = Color.White, fontSize = 25.sp)
                    Text("2.0 FOUNDATION", color = AccentBlue, fontSize = 10.sp, letterSpacing = 2.sp)
                }
                Text("v0.2.0", color = Muted, fontSize = 12.sp)
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Home", "Orientation", "Memory", "Diagnostics", "Settings").forEach { item ->
                    TextButton(onClick = { page = item }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text(item, color = if (page == item) AccentBlue else Muted, fontSize = 11.sp)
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
                    "Diagnostics" -> DiagnosticsPage(onReport, onTest, speechStatus, orientationSaved, prefs, memoryRefresh)
                    else -> SettingsPage(speechRate, onRateChange = { rate ->
                        speechRate = com.myai.app.core.speech.SpeechRatePolicy.normalize(rate)
                        onSpeechRateChange(speechRate)
                        onEvent("speech_rate_changed")
                    })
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
    var chatDraft by remember { mutableStateOf("") }
    val chatItems = remember { mutableStateListOf<Pair<Boolean, String>>() }
    Spacer(Modifier.height(12.dp))
    SpeechWaveform(isSpeaking, AccentBlue)
    Text(if (isSpeaking) "Speaking…" else "MYAI · THE FOUNDATION", color = AccentBlue, fontSize = 12.sp, letterSpacing = 0.6.sp)
    Text(speechStatus, color = Muted, fontSize = 11.sp)
    Spacer(Modifier.height(14.dp))
    Text("Local-only message preview. Messages are not sent to an AI model or saved as Memory.", color = Muted, fontSize = 11.sp)
    if (chatItems.isEmpty()) {
        Text("Message preview is ready. The AI Brain is not connected yet.", color = Muted, fontSize = 15.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp))
    } else {
        chatItems.takeLast(8).forEach { (fromUser, message) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start) {
                Column(
                    Modifier.fillMaxWidth(0.88f).padding(vertical = 4.dp)
                        .background(if (fromUser) Color(0xFF1D3D5B) else RaisedPanel, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Text(if (fromUser) "YOU" else "SYSTEM STATUS — NOT AN AI RESPONSE", color = AccentBlue, fontSize = 10.sp)
                    Text(message, color = Color(0xFFF1F5F9), fontSize = 14.sp)
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            EditBox(chatDraft, { chatDraft = it.take(2000) }, "Write a message…")
        }
        Spacer(Modifier.width(7.dp))
        Button(
            onClick = {
                val message = chatDraft.trim()
                if (message.isNotEmpty()) {
                    chatItems.add(true to message)
                    chatItems.add(false to "Message received locally. The AI Brain is not connected, so no conversational reply was generated.")
                    while (chatItems.size > 20) chatItems.removeAt(0)
                    chatDraft = ""
                }
            },
            enabled = chatDraft.isNotBlank(),
            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 12.dp)
        ) { Text("↑") }
    }
    Spacer(Modifier.height(12.dp))
    Text("Orientation: " + if (orientationSaved) "Complete" else "Not completed", color = Muted, fontSize = 11.sp)
    Text("Memory: local records stored on this device", color = Muted, fontSize = 11.sp)
    Spacer(Modifier.height(14.dp))
    Text("VOICE TEST", color = AccentBlue, fontSize = 11.sp)
    EditBox(draft, { draft = it }, "Text for MyAi to speak")
    Button(onClick = { if (draft.isNotBlank()) onSpeak(draft.trim()) }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = AccentBlue, contentColor = Bg)) { Text("Speak text") }
    Spacer(Modifier.height(10.dp))
    Button(onClick = { onNavigate("Orientation") }, Modifier.fillMaxWidth()) { Text("Open orientation") }
    OutlinedButton(onClick = { onNavigate("Memory") }, Modifier.fillMaxWidth()) { Text("Open memory store") }
    OutlinedButton(onClick = onReport, Modifier.fillMaxWidth()) { Text("DATA REPORT") }
}

@Composable
private fun SettingsPage(speechRate: Float, onRateChange: (Float) -> Unit) {
    Text("SETTINGS", color = AccentBlue, fontSize = 13.sp)
    Spacer(Modifier.height(8.dp))
    Text("Speech output", color = Color.White, fontSize = 16.sp)
    Text("Speech rate", color = Muted, fontSize = 12.sp)
    Text(String.format(Locale.UK, "%.1fx", speechRate), color = AccentBlue, fontSize = 20.sp)
    Slider(
        value = speechRate,
        onValueChange = onRateChange,
        valueRange = 0.5f..2f,
        steps = 14
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Slower", color = Muted, fontSize = 11.sp)
        Text("Faster", color = Muted, fontSize = 11.sp)
    }
    OutlinedButton(onClick = { onRateChange(1f) }, Modifier.fillMaxWidth()) {
        Text("Reset speech rate")
    }
    Spacer(Modifier.height(12.dp))
    Text("The selected rate is saved on this device and applied to future speech. Actual voice availability and audible quality depend on the Android text-to-speech engine.", color = Muted, fontSize = 12.sp)
}

@Composable
private fun StatusPanel(title: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp).background(RaisedPanel, RoundedCornerShape(10.dp)).padding(12.dp)) {
        Text(title, color = AccentBlue, fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 12.sp)
    }
}

@Composable
private fun OrientationPage(prefs: android.content.SharedPreferences, saved: Boolean, onSaved: () -> Unit) {
    val orientationStore = remember(prefs) { OrientationStore(prefs) }
    val answers = remember { mutableStateListOf<String>().apply {
        addAll(orientationStore.loadAnswers())
    } }
    Text("FIRST-LAUNCH ORIENTATION", color = AccentBlue, fontSize = 13.sp)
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
        Text("Orientation saved. Original answers are locked in this prototype.", color = AccentBlue, fontSize = 13.sp)
    } else {
        Button(
            onClick = {
                orientationStore.saveOriginalAnswers(answers)
                onSaved()
            },
            enabled = answers.all { it.isNotBlank() },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save original answers") }
    }
}


@Composable
private fun DiagnosticsPage(onReport: () -> Unit, onTest: () -> String, speechStatus: String, orientationSaved: Boolean, prefs: android.content.SharedPreferences, refresh: Int) {
    var testResult by remember { mutableStateOf("No test run this session") }
    val memoryStatus = remember(refresh) { memoryRecordCountLabel(prefs.getString("memories", "[]")) }
    Text("SYSTEM CHECK", color = AccentBlue, fontSize = 13.sp)
    StatusPanel("Interface", "Available")
    StatusPanel("Text-to-speech", speechStatus)
    StatusPanel("Orientation", if (orientationSaved) "Saved" else "Incomplete")
    StatusPanel("Memory store", memoryStatus)
    StatusPanel("Offline AI", "Not integrated")
    StatusPanel("Signed file patching", "Not integrated")
    Spacer(Modifier.height(14.dp))
    Text("TEST runs automated local checks and saves each result to on-device history. It does not create a report.", color = Muted, fontSize = 12.sp)
    Button(onClick = { testResult = onTest() }, Modifier.fillMaxWidth()) { Text("TEST") }
    Text(testResult, color = Color.White, fontSize = 12.sp)
    Spacer(Modifier.height(8.dp))
    Text("DATA REPORT creates and shares one consolidated device report, including stored test history. It does not rerun tests or clear history.", color = Muted, fontSize = 12.sp)
    Button(onClick = onReport, Modifier.fillMaxWidth()) { Text("DATA REPORT") }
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
