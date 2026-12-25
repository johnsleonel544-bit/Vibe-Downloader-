package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.mutableStateOf
import com.example.ui.VybeApp
import com.example.ui.VybeViewModel
import com.example.ui.theme.VybeTheme

class MainActivity : ComponentActivity() {

    private val viewModel: VybeViewModel by viewModels {
        val container = (application as VybeApplication).container
        VybeViewModel.Factory(
            repository = container.repository,
            clipboardMonitor = container.clipboardMonitor,
            playerController = container.playerController,
        )
    }

    private val sharedTextState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        handleIncomingIntent(intent)

        setContent {
            VybeTheme {
                VybeApp(
                    viewModel = viewModel,
                    incomingSharedText = sharedTextState.value,
                    onSharedTextConsumed = { sharedTextState.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            viewModel.checkClipboardOnForeground()
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.let { text ->
                sharedTextState.value = text
            }
        }
    }
}
