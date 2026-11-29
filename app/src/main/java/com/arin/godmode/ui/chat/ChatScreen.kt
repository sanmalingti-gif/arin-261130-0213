package com.arin.godmode.ui.chat

import android.Manifest
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arin.godmode.AppContainer
import com.arin.godmode.model.Attachment
import com.arin.godmode.model.ChatMessage
import com.arin.godmode.model.FightLog
import com.arin.godmode.ui.components.buildViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    container: AppContainer,
    chatId: String,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onGodmode: () -> Unit,
    onAttachments: () -> Unit
) {
    val vm = buildViewModel { ChatViewModel(container, chatId) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf(emptyList<Attachment>()) }
    val listState = rememberLazyListState()

    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
                val saved = container.files.saveUri(uri, name).getOrNull()
                if (saved != null) {
                    val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                    pending = pending + Attachment(name, mime, saved.absolutePath)
                }
            }
        }
    }

    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) input = (input + " " + spoken).trim()
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) runCatching { speech.launch(container.voice.recognitionIntent()) }
    }

    fun startVoice() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) runCatching { speech.launch(container.voice.recognitionIntent()) }
        else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    LaunchedEffect(ui.messages.size, ui.draftAnswer) {
        val count = ui.messages.size + if (ui.draftAnswer.isNotBlank()) 1 else 0
        if (count > 0) runCatching { listState.animateScrollToItem(count - 1) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(ui.title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onGodmode) {
                        Icon(Icons.Filled.Shield, contentDescription = "God Mode")
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(8.dp)) {
                    if (ui.fightLine != null) {
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(Modifier.height(14.dp).widthIn(min = 14.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.padding(4.dp))
                            Text(ui.fightLine.orEmpty(), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (pending.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                            pending.forEach { item ->
                                AssistChip(
                                    onClick = { pending = pending - item },
                                    label = { Text(item.name, maxLines = 1) },
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { pickFile.launch(arrayOf("*/*")) }) {
                            Icon(Icons.Filled.AttachFile, contentDescription = "Attach")
                        }
                        IconButton(onClick = { startVoice() }) {
                            Icon(Icons.Filled.Mic, contentDescription = "Speak")
                        }
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Message Arin") },
                            maxLines = 5
                        )
                        Spacer(Modifier.padding(4.dp))
                        if (ui.busy) {
                            IconButton(onClick = { vm.stop() }) {
                                Icon(Icons.Filled.Stop, contentDescription = "Stop")
                            }
                        } else {
                            FilledIconButton(onClick = {
                                vm.send(input, pending)
                                input = ""
                                pending = emptyList()
                            }) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ui.messages, key = { it.id }) { message ->
                MessageBubble(message)
            }
            if (ui.draftAnswer.isNotBlank()) {
                item { MessageBubble(ChatMessage("draft", "assistant", ui.draftAnswer)) }
            }
            if (ui.error != null) {
                item {
                    Text(
                        text = ui.error.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val mine = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
    ) {
        Card(
            modifier = Modifier.widthIn(max = 340.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (mine) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(Modifier.padding(12.dp)) {
                if (message.role == "assistant" && message.text.isNotBlank()) {
                    SelectionContainer {
                        Text(message.text, style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    SelectionContainer {
                        Text(message.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (message.attachments.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    message.attachments.forEach { attachment ->
                        Text(
                            "📎 ${attachment.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (message.fight != null) {
                    FightPanel(message.fight)
                }
            }
        }
    }
}

@Composable
private fun FightPanel(log: FightLog) {
    var open by remember(log) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { open = !open }) {
                Icon(
                    if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (open) "Fold" else "Open"
                )
                Spacer(Modifier.padding(2.dp))
                Text("how it fought", style = MaterialTheme.typography.labelMedium)
            }
        }
        if (open) {
            Text(
                "${log.mode} · winner: ${log.winnerModel.ifBlank { "none" }} · ${log.elapsedMs / 1000}s · ~${"%.1f".format(log.estimatedCents)}c",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            log.attempts.forEach { attempt ->
                Text(
                    "${attempt.step + 1}. ${attempt.stepName} · ${attempt.model} · ${attempt.outcome}" +
                        if (attempt.note.isBlank()) "" else " · ${attempt.note}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (attempt.outcome == "won") FontWeight.Bold else FontWeight.Normal
                )
            }
            if (log.attempts.isEmpty()) {
                Text("No attempts recorded", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
