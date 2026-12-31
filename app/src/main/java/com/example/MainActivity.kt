package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.ui.screens.KotenBrowserScreen
import com.example.ui.theme.KotenBrowserTheme
import com.example.viewmodel.BrowserViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Handle external web link intents
        intent?.data?.toString()?.let { incomingUrl ->
            if (incomingUrl.isNotBlank()) {
                viewModel.openNewTab(url = incomingUrl)
            }
        }

        setContent {
            val darkSetting by viewModel.darkThemeSetting.collectAsState()

            KotenBrowserTheme(darkThemeSetting = darkSetting) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    KotenBrowserScreen(viewModel = viewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.toString()?.let { incomingUrl ->
            if (incomingUrl.isNotBlank()) {
                viewModel.openNewTab(url = incomingUrl)
            }
        }
    }
}
