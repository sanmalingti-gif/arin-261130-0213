package com.arin.godmode.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.arin.godmode.AppContainer
import com.arin.godmode.model.GodmodeSettings
import com.arin.godmode.ui.Routes

private data class Tile(val title: String, val route: String)

private val tiles = listOf(
    Tile("Chats", Routes.CHATS),
    Tile("New chat", Routes.CHATS),
    Tile("God Mode", Routes.GODMODE),
    Tile("Winners", Routes.WINNERS),
    Tile("Agents", Routes.AGENTS),
    Tile("Build mode", Routes.BUILD),
    Tile("REA", Routes.REA),
    Tile("Analyst", Routes.ANALYST),
    Tile("Claude Code", Routes.CLAUDE_CODE),
    Tile("Terminal", Routes.TERMINAL),
    Tile("Linux", Routes.LINUX),
    Tile("Voice", Routes.VOICE),
    Tile("Movie Maker", Routes.MOVIE),
    Tile("Projects", Routes.PROJECTS),
    Tile("Artifacts", Routes.ARTIFACTS),
    Tile("MCP", Routes.MCP),
    Tile("Memory", Routes.MEMORY),
    Tile("Recall", Routes.RECALL),
    Tile("Web search", Routes.SEARCH),
    Tile("Fetch", Routes.FETCH),
    Tile("Images", Routes.IMAGES),
    Tile("Downloads", Routes.DOWNLOADS),
    Tile("Attachments", Routes.ATTACHMENTS),
    Tile("Export", Routes.EXPORT),
    Tile("Settings", Routes.SETTINGS)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(container: AppContainer, onOpen: (String) -> Unit) {
    val godmode by remember { container.settings.godmode }.collectAsState(initial = GodmodeSettings())

    Scaffold(
        topBar = { TopAppBar(title = { Text("Arin") }) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Text(
                text = if (godmode.enabled) "God Mode is ON" else "God Mode is off",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                color = if (godmode.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(tiles) { tile ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpen(tile.route) }
                    ) {
                        Row(Modifier.padding(18.dp)) {
                            Text(
                                text = tile.title,
                                style = MaterialTheme.typography.titleSmall,
                                textAlign = TextAlign.Start
                            )
                        }
                    }
                }
            }
        }
    }
}
