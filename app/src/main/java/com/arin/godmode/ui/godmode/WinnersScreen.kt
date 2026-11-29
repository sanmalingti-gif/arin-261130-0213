package com.arin.godmode.ui.godmode

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arin.godmode.AppContainer
import com.arin.godmode.ui.components.EmptyState
import com.arin.godmode.ui.components.ScreenScaffold
import com.arin.godmode.ui.components.SectionCard
import kotlinx.coroutines.launch

@Composable
fun WinnersScreen(container: AppContainer, onBack: () -> Unit) {
    val records by container.winners.records.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { container.winners.load() }

    ScreenScaffold(title = "Winners hall", onBack = onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Button(
                onClick = { scope.launch { container.winners.clearAll() } },
                modifier = Modifier.fillMaxWidth().padding(12.dp)
            ) { Text("Clear all") }

            if (records.isEmpty()) {
                EmptyState("No wins remembered yet.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(records) { record ->
                        SectionCard(record.topic) {
                            Text("${record.stepName} · ${record.model}", style = MaterialTheme.typography.bodyMedium)
                            Text("${record.wins} wins", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
