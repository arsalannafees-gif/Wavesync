package com.wavesync.app

import android.app.Application
import com.wavesync.app.audio.HybridAudioResolver

class WaveSyncApplication : Application() {
    lateinit var audioResolver: HybridAudioResolver
        private set

    override fun onCreate() {
        super.onCreate()
        audioResolver = HybridAudioResolver(this)
    }
}
