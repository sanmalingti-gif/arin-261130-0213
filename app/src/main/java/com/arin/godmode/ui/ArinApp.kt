package com.arin.godmode.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.arin.godmode.AppContainer
import com.arin.godmode.ui.artifacts.ArtifactsScreen
import com.arin.godmode.ui.build.BuildScreen
import com.arin.godmode.ui.chat.ChatScreen
import com.arin.godmode.ui.chats.ChatListScreen
import com.arin.godmode.ui.godmode.AgentManagerScreen
import com.arin.godmode.ui.godmode.GodmodeScreen
import com.arin.godmode.ui.godmode.WinnersScreen
import com.arin.godmode.ui.home.HomeScreen
import com.arin.godmode.ui.memory.MemoryScreen
import com.arin.godmode.ui.memory.RecallScreen
import com.arin.godmode.ui.movie.MovieScreen
import com.arin.godmode.ui.projects.ProjectsScreen
import com.arin.godmode.ui.settings.SettingsScreen
import com.arin.godmode.ui.tools.AnalystScreen
import com.arin.godmode.ui.tools.AttachmentsScreen
import com.arin.godmode.ui.tools.ClaudeCodeScreen
import com.arin.godmode.ui.tools.DownloadsScreen
import com.arin.godmode.ui.tools.ExportScreen
import com.arin.godmode.ui.tools.FetchScreen
import com.arin.godmode.ui.tools.ImagesScreen
import com.arin.godmode.ui.tools.LinuxScreen
import com.arin.godmode.ui.tools.McpScreen
import com.arin.godmode.ui.tools.ReaScreen
import com.arin.godmode.ui.tools.SearchScreen
import com.arin.godmode.ui.tools.TerminalScreen
import com.arin.godmode.ui.tools.VoiceScreen

object Routes {
    const val HOME = "home"
    const val CHATS = "chats"
    const val SETTINGS = "settings"
    const val GODMODE = "godmode"
    const val AGENTS = "agents"
    const val WINNERS = "winners"
    const val BUILD = "build"
    const val REA = "rea"
    const val ANALYST = "analyst"
    const val CLAUDE_CODE = "claude_code"
    const val TERMINAL = "terminal"
    const val LINUX = "linux"
    const val VOICE = "voice"
    const val SEARCH = "search"
    const val FETCH = "fetch"
    const val IMAGES = "images"
    const val DOWNLOADS = "downloads"
    const val EXPORT = "export"
    const val ATTACHMENTS = "attachments"
    const val MCP = "mcp"
    const val MEMORY = "memory"
    const val RECALL = "recall"
    const val PROJECTS = "projects"
    const val ARTIFACTS = "artifacts"
    const val MOVIE = "movie"
    const val CHAT = "chat"

    fun chat(id: String) = "$CHAT/$id"
}

@Composable
fun ArinApp(container: AppContainer, startWithNewChat: Boolean = false) {
    val nav: NavHostController = rememberNavController()

    LaunchedEffect(startWithNewChat) {
        if (startWithNewChat) {
            val conversation = container.chats.create()
            nav.navigate(Routes.chat(conversation.id))
        }
    }

    NavHost(navHostController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(container) { route -> nav.navigate(route) }
        }
        composable(Routes.CHATS) {
            ChatListScreen(
                container = container,
                onOpen = { id -> nav.navigate(Routes.chat(id)) },
                onBack = { nav.popBackStack() }
            )
        }
        composable("${Routes.CHAT}/{id}") { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            ChatScreen(
                container = container,
                chatId = id,
                onBack = { nav.popBackStack() },
                onSettings = { nav.navigate(Routes.SETTINGS) },
                onGodmode = { nav.navigate(Routes.GODMODE) },
                onAttachments = { nav.navigate(Routes.ATTACHMENTS) }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                container = container,
                onBack = { nav.popBackStack() },
                onGodmode = { nav.navigate(Routes.GODMODE) }
            )
        }
        composable(Routes.GODMODE) {
            GodmodeScreen(
                container = container,
                onBack = { nav.popBackStack() },
                onAgents = { nav.navigate(Routes.AGENTS) },
                onWinners = { nav.navigate(Routes.WINNERS) }
            )
        }
        composable(Routes.AGENTS) {
            AgentManagerScreen(container, onBack = { nav.popBackStack() })
        }
        composable(Routes.WINNERS) {
            WinnersScreen(container, onBack = { nav.popBackStack() })
        }
        composable(Routes.BUILD) { BuildScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.REA) { ReaScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.ANALYST) { AnalystScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.CLAUDE_CODE) { ClaudeCodeScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.TERMINAL) { TerminalScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.LINUX) { LinuxScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.VOICE) { VoiceScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.SEARCH) { SearchScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.FETCH) { FetchScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.IMAGES) { ImagesScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.DOWNLOADS) { DownloadsScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.EXPORT) { ExportScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.ATTACHMENTS) { AttachmentsScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.MCP) { McpScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.MEMORY) { MemoryScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.RECALL) { RecallScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.PROJECTS) { ProjectsScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.ARTIFACTS) { ArtifactsScreen(container, onBack = { nav.popBackStack() }) }
        composable(Routes.MOVIE) { MovieScreen(container, onBack = { nav.popBackStack() }) }
    }
}
