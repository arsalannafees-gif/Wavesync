package com.aistudio.wavesync.qrmzkx

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.aistudio.wavesync.qrmzkx.ui.screens.WaveSyncMainScreen
import com.example.ui.theme.WaveSyncTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WaveSyncTheme {
                WaveSyncMainScreen()
            }
        }
    }
}
