package com.aistudio.wavesync.qrmzkx.service

import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Phase 4: Sleep timer with a 10-second "tape runs out" volume fade and speed wind-down.
 */
class SleepTimerController(
    private val scope: CoroutineScope,
    private val player: Player,
) {
    private val _remainingMs = MutableStateFlow<Long?>(null)
    val remainingMs: StateFlow<Long?> = _remainingMs.asStateFlow()

    private var timerJob: Job? = null

    fun start(durationMinutes: Int) {
        cancel()
        val totalMs = durationMinutes * 60_000L
        timerJob = scope.launch {
            var left = totalMs
            val fadeWindowMs = 10_000L
            val initialVolume = player.volume

            while (left > 0L) {
                _remainingMs.value = left
                if (left <= fadeWindowMs) {
                    val ratio = (left.toFloat() / fadeWindowMs.toFloat()).coerceIn(0f, 1f)
                    player.volume = initialVolume * ratio
                    player.setPlaybackSpeed((0.65f + 0.35f * ratio).coerceIn(0.65f, 1.0f))
                }
                delay(250L)
                left -= 250L
            }

            player.pause()
            player.volume = initialVolume
            player.setPlaybackSpeed(1.0f)
            _remainingMs.value = null
        }
    }

    fun cancel() {
        timerJob?.cancel()
        timerJob = null
        player.volume = 1.0f
        player.setPlaybackSpeed(1.0f)
        _remainingMs.value = null
    }
}
