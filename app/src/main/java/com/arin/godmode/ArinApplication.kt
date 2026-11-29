package com.arin.godmode

import android.app.Application
import android.content.Context
import com.arin.godmode.data.ArtifactRepository
import com.arin.godmode.data.ChatRepository
import com.arin.godmode.data.FighterRepository
import com.arin.godmode.data.FileStore
import com.arin.godmode.data.McpRepository
import com.arin.godmode.data.MemoryRepository
import com.arin.godmode.data.ProjectRepository
import com.arin.godmode.data.SettingsRepository
import com.arin.godmode.data.WinnersHall
import com.arin.godmode.godmode.AgentManager
import com.arin.godmode.godmode.AutoMemory
import com.arin.godmode.godmode.BuildManager
import com.arin.godmode.godmode.GithubTools
import com.arin.godmode.godmode.GodmodeManager
import com.arin.godmode.godmode.LocalModelManager
import com.arin.godmode.net.ModelApi
import com.arin.godmode.net.WebTools
import com.arin.godmode.system.TerminalService
import com.arin.godmode.system.VoiceService
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val app: Context = context.applicationContext

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .callTimeout(240, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    val settings = SettingsRepository(app)
    val chats = ChatRepository(app)
    val memories = MemoryRepository(app)
    val projects = ProjectRepository(app)
    val artifacts = ArtifactRepository(app)
    val mcp = McpRepository(app)
    val fighters = FighterRepository(app)
    val winners = WinnersHall(app)
    val files = FileStore(app)

    val api = ModelApi(http)
    val web = WebTools(http)
    val terminal = TerminalService(app)
    val voice = VoiceService(app)
    val localModels = LocalModelManager(app)
    val github = GithubTools(http)
    val buildManager = BuildManager(app)
    val agents = AgentManager(settings)
    val autoMemory = AutoMemory(memories, settings)

    val godmode = GodmodeManager(
        api = api,
        fighters = fighters,
        settings = settings,
        winners = winners,
        memory = memories,
        agents = agents,
        autoMemory = autoMemory,
        github = github
    )
}

class ArinApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
