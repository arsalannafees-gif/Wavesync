package com.wavesync.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.wavesync.app.ui.screens.HiFiDeckScreen
import com.wavesync.app.ui.theme.WaveSyncHiFiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WaveSyncHiFiTheme {
                HiFiDeckScreen()
            }
        }
    }
}
