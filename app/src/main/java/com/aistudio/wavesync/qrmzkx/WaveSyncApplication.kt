package com.aistudio.wavesync.qrmzkx

import android.app.Application
import com.example.player.HybridAudioResolver

class WaveSyncApplication : Application() {
    lateinit var audioResolver: HybridAudioResolver
        private set

    override fun onCreate() {
        super.onCreate()
        audioResolver = HybridAudioResolver(this)
    }
}
