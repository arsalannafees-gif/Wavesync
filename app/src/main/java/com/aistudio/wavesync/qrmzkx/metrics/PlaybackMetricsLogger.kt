package com.aistudio.wavesync.qrmzkx.metrics

import android.os.SystemClock
import android.util.Log
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil

/**
 * Phase 0: Latency instrumentation for playback start events.
 * Logs tap -> source_resolved -> player_ready -> first_audio and computes median & p95.
 */
object PlaybackMetricsLogger {
    private const val TAG = "WaveSyncMetrics"

    data class Trace(
        val trackId: String,
        val tapMs: Long,
        var sourceResolvedMs: Long? = null,
        var playerReadyMs: Long? = null,
        var firstAudioMs: Long? = null,
    )

    private val activeTraces = ConcurrentHashMap<String, Trace>()
    private val resolveDurations = mutableListOf<Long>()
    private val readyDurations = mutableListOf<Long>()
    private val totalColdStartDurations = mutableListOf<Long>()

    fun onTap(trackId: String) {
        val now = SystemClock.elapsedRealtime()
        activeTraces[trackId] = Trace(trackId = trackId, tapMs = now)
        Log.d(TAG, "[$trackId] tap @ $now")
    }

    fun onSourceResolved(trackId: String) {
        val now = SystemClock.elapsedRealtime()
        activeTraces[trackId]?.let { trace ->
            trace.sourceResolvedMs = now
            val delta = now - trace.tapMs
            synchronized(resolveDurations) { resolveDurations.add(delta) }
            Log.d(TAG, "[$trackId] source_resolved (+${delta}ms)")
        }
    }

    fun onPlayerReady(trackId: String) {
        val now = SystemClock.elapsedRealtime()
        activeTraces[trackId]?.let { trace ->
            trace.playerReadyMs = now
            val delta = now - trace.tapMs
            synchronized(readyDurations) { readyDurations.add(delta) }
            Log.d(TAG, "[$trackId] player_ready (+${delta}ms)")
        }
    }

    fun onFirstAudio(trackId: String) {
        val now = SystemClock.elapsedRealtime()
        activeTraces.remove(trackId)?.let { trace ->
            trace.firstAudioMs = now
            val total = now - trace.tapMs
            synchronized(totalColdStartDurations) { totalColdStartDurations.add(total) }
            Log.i(
                TAG,
                "[$trackId] first_audio total=${total}ms | " +
                    "resolve=${(trace.sourceResolvedMs ?: now) - trace.tapMs}ms | " +
                    "summary=${reportSummary()}"
            )
        }
    }

    fun reportSummary(): String {
        val (medResolve, p95Resolve) = stats(resolveDurations)
        val (medReady, p95Ready) = stats(readyDurations)
        val (medTotal, p95Total) = stats(totalColdStartDurations)
        return "resolve(med=${medResolve}ms,p95=${p95Resolve}ms) " +
            "ready(med=${medReady}ms,p95=${p95Ready}ms) " +
            "firstAudio(med=${medTotal}ms,p95=${p95Total}ms)"
    }

    private fun stats(values: List<Long>): Pair<Long, Long> {
        val sorted = synchronized(values) { values.sorted() }
        if (sorted.isEmpty()) return 0L to 0L
        val median = sorted[sorted.size / 2]
        val p95Index = (ceil(sorted.size * 0.95).toInt() - 1).coerceIn(0, sorted.lastIndex)
        return median to sorted[p95Index]
    }
}
