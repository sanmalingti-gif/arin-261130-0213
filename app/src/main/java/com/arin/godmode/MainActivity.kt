package com.arin.godmode

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arin.godmode.model.AppSettings
import com.arin.godmode.ui.ArinApp
import com.arin.godmode.ui.theme.ArinTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ArinApplication).container
        val startChat = intent?.getStringExtra(EXTRA_NEW_CHAT) != null

        setContent {
            val settings by container.settings.app.collectAsStateWithLifecycle(initialValue = AppSettings())
            val dark = when (settings.themeMode) {
                "LIGHT" -> false
                "DARK" -> true
                else -> isSystemInDarkTheme()
            }
            ArinTheme(dark = dark) {
                ArinApp(container = container, startWithNewChat = startChat)
            }
        }
    }

    companion object {
        const val EXTRA_NEW_CHAT = "new_chat"
    }
}
