package com.arin.godmode.ui.tools

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.arin.godmode.AppContainer
import com.arin.godmode.ui.components.ScreenScaffold

@Composable
fun VoiceScreen(container: AppContainer, onBack: () -> Unit) {
    var text by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        container.voice.prepare()
        onDispose { container.voice.stop() }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) text = spoken
        }
    }

    ScreenScaffold(title = "Voice", onBack = onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Text to speak") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { container.voice.speak(text) }, enabled = text.isNotBlank()) { Text("Speak") }
                OutlinedButton(onClick = { container.voice.stop() }) { Text("Stop") }
            }
            OutlinedButton(
                onClick = {
                    permission.launch(android.Manifest.permission.RECORD_AUDIO)
                    runCatching { speech.launch(container.voice.recognitionIntent()) }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Listen") }
            Text("Speech uses the phone's own voice engine.", style = MaterialTheme.typography.labelSmall)
        }
    }
}
