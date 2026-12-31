package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.maya.MayaViewModel
import com.example.maya.voice.WakeWordService
import com.example.ui.MayaApp
import com.example.ui.theme.MayaAiTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MayaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        handleWakeIntent(intent)

        setContent {
            MayaAiTheme {
                MayaApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWakeIntent(intent)
    }

    private fun handleWakeIntent(intent: Intent?) {
        val wakeText = intent?.getStringExtra(WakeWordService.EXTRA_WAKE_TEXT)
        if (!wakeText.isNullOrBlank()) {
            intent.removeExtra(WakeWordService.EXTRA_WAKE_TEXT)
            viewModel.onWakeIntentReceived(wakeText)
        }
    }
}
