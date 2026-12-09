package com.example.player

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object YouTubeAudioResolver {
    private val pipedInstances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.tokhmi.xyz",
        "https://pipedapi.moomoo.me",
        "https://pipedapi.syncpundit.io"
    )

    private val invidiousInstances = listOf(
        "https://inv.nadeko.net",
        "https://invidious.nerdvpn.de",
        "https://yewtu.be"
    )

    suspend fun resolveAudioStreamUrl(videoId: String): String? = withContext(Dispatchers.IO) {
        val cleanId = videoId.trim()
        if (cleanId.isEmpty()) return@withContext null

        for (base in pipedInstances) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL("$base/streams/$cleanId")
                conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4000
                    readTimeout = 4000
                    setRequestProperty("User-Agent", "WaveSync-Android/1.0")
                }
                if (conn.responseCode == 200) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val audioStreams = json.optJSONArray("audioStreams")
                    if (audioStreams != null && audioStreams.length() > 0) {
                        var bestUrl: String? = null
                        var bestBitrate = -1
                        for (i in 0 until audioStreams.length()) {
                            val stream = audioStreams.getJSONObject(i)
                            val streamUrl = stream.optString("url")
                            val bitrate = stream.optInt("bitrate", 0)
                            val mime = stream.optString("mimeType")
                            if (streamUrl.startsWith("http") &&
                                (mime.contains("mp4") || mime.contains("m4a") || mime.contains("webm")) &&
                                bitrate > bestBitrate
                            ) {
                                bestBitrate = bitrate
                                bestUrl = streamUrl
                            }
                        }
                        if (bestUrl != null) return@withContext bestUrl
                    }
                }
            } catch (e: Exception) {
                Log.w("YouTubeAudioResolver", "Piped $base failed: ${e.message}")
            } finally {
                conn?.disconnect()
            }
        }

        for (base in invidiousInstances) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL("$base/api/v1/videos/$cleanId")
                conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4000
                    readTimeout = 4000
                    setRequestProperty("User-Agent", "WaveSync-Android/1.0")
                }
                if (conn.responseCode == 200) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val formats = json.optJSONArray("adaptiveFormats")
                    if (formats != null) {
                        for (i in 0 until formats.length()) {
                            val fmt = formats.getJSONObject(i)
                            val type = fmt.optString("type")
                            val streamUrl = fmt.optString("url")
                            if (type.startsWith("audio/") && streamUrl.startsWith("http")) {
                                return@withContext streamUrl
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("YouTubeAudioResolver", "Invidious $base failed: ${e.message}")
            } finally {
                conn?.disconnect()
            }
        }

        null
    }
}
