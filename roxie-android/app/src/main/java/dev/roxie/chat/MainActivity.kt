package dev.roxie.chat

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

class MainActivity : ComponentActivity() {
    private val chat by viewModels<ChatViewModel> {
        viewModelFactory {
            initializer {
                ChatViewModel(ChatStore(applicationContext.getSharedPreferences("roxie_preview", MODE_PRIVATE)))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(RoxieNight.toArgb()),
        )
        val voiceServices = previewVoiceServices(applicationContext)
        setContent {
            RoxieTheme {
                RoxieScreen(chat.state.collectAsStateWithLifecycle().value, chat, voiceServices)
            }
        }
    }
}
