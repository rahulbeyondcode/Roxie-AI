package dev.roxie.chat

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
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
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme()) {
                darkColorScheme(
                    primary = Color(0xFFC7BFFF),
                    onPrimary = Color(0xFF30285D),
                    primaryContainer = Color(0xFF463E74),
                    onPrimaryContainer = Color(0xFFE7DEFF),
                    surface = Color(0xFF17161D),
                    onSurface = Color(0xFFE7E2EE),
                )
            } else {
                lightColorScheme(
                    primary = Color(0xFF565186),
                    primaryContainer = Color(0xFFE7DEFF),
                    onPrimaryContainer = Color(0xFF211B49),
                    surface = Color(0xFFFCF8FF),
                    onSurface = Color(0xFF1C1A23),
                )
            }
            MaterialTheme(colorScheme = colors) {
                RoxieScreen(chat.state.collectAsStateWithLifecycle().value, chat)
            }
        }
    }
}
