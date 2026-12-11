package com.example.player

import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

object YouTubeAudioResolver {
    private data class CachedStream(
        val url: String,
        val expiresAtMs: Long
    )

    private val streamCache = ConcurrentHashMap<String, CachedStream>()
    private val inFlightMutex = Mutex()
    private val inFlight = mutableMapOf<String, CompletableDeferred<String?>>()

    private val pipedInstances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.tokhmi.xyz",
        "https://pipedapi.moomoo.me",
        "https://pipedapi.syncpundit.io",
        "https://api.piped.private.coffee"
    )

    private val invidiousInstances = listOf(
        "https://inv.nadeko.net",
        "https://invidious.nerdvpn.de",
        "https://yewtu.be",
        "https://invidious.jing.rocks"
    )

    fun getCachedUrl(videoId: String): String? {
        val cleanId = videoId.trim()
        val cached = streamCache[cleanId] ?: return null
        if (System.currentTimeMillis() < cached.expiresAtMs) {
            return cached.url
        }
        streamCache.remove(cleanId)
        return null
    }

    suspend fun resolveAudioStreamUrl(videoId: String): String? {
        val cleanId = videoId.trim()
        if (cleanId.isEmpty()) return null

        getCachedUrl(cleanId)?.let { return it }

        val existingDeferred: CompletableDeferred<String?>?
        val myDeferred: CompletableDeferred<String?>?
        inFlightMutex.withLock {
            val current = inFlight[cleanId]
            if (current != null) {
                existingDeferred = current
                myDeferred = null
            } else {
                val created = CompletableDeferred<String?>()
                inFlight[cleanId] = created
                existingDeferred = null
                myDeferred = created
            }
        }

        if (existingDeferred != null) {
            return existingDeferred.await()
        }

        val resolved = try {
            resolveParallelFast(cleanId)
        } finally {
            inFlightMutex.withLock {
                inFlight.remove(cleanId)
            }
        }

        if (resolved != null) {
            // Cache for 90 minutes (YouTube signed stream URLs stay valid for ~5-6 hours)
            streamCache[cleanId] = CachedStream(
                url = resolved,
                expiresAtMs = System.currentTimeMillis() + 90L * 60L * 1000L
            )
        }
        myDeferred?.complete(resolved)
        return resolved
    }

    private suspend fun resolveParallelFast(videoId: String): String? = withContext(Dispatchers.IO) {
        // Hard 3.2-second cap across ALL parallel resolvers so playback starts almost immediately
        withTimeoutOrNull(3200L) {
            coroutineScope {
                val winner = CompletableDeferred<String?>()
                val tasks = mutableListOf<suspend () -> String?>()

                // Tier 1: Direct YouTube InnerTube Android/iOS client player API (~250-500ms)
                tasks.add { fetchFromInnerTubeAndroid(videoId) }
                tasks.add { fetchFromInnerTubeIos(videoId) }

                // Tier 2: All Piped & Invidious mirrors raced concurrently
                for (base in pipedInstances) {
                    tasks.add { fetchFromPiped(base, videoId) }
                }
                for (base in invidiousInstances) {
                    tasks.add { fetchFromInvidious(base, videoId) }
                }

                val remaining = AtomicInteger(tasks.size)
                val jobs = tasks.map { block ->
                    launch {
                        val url = try {
                            block()
                        } catch (_: Exception) {
                            null
                        }
                        if (!url.isNullOrBlank()) {
                            winner.complete(url)
                        } else if (remaining.decrementAndGet() == 0) {
                            winner.complete(null)
                        }
                    }
                }

                val result = winner.await()
                jobs.forEach { it.cancel() }
                result
            }
        }
    }

    private fun fetchFromInnerTubeAndroid(videoId: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 2200
                readTimeout = 2200
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", "com.google.android.youtube/19.29.37 (Linux; U; Android 14) gzip")
            }
            val payload = JSONObject().apply {
                put("videoId", videoId)
                put("context", JSONObject().apply {
                    put("client", JSONObject().apply {
                        put("clientName", "ANDROID")
                        put("clientVersion", "19.29.37")
                        put("androidSdkVersion", 34)
                        put("hl", "en")
                        put("gl", "US")
                    })
                })
            }.toString()
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            extractAudioUrlFromPlayerJson(JSONObject(body))
        } catch (e: Exception) {
            Log.d("YouTubeAudioResolver", "InnerTube Android failed: ${e.message}")
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchFromInnerTubeIos(videoId: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 2200
                readTimeout = 2200
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", "com.google.ios.youtube/19.29.1 (iPhone16,2; U; CPU iOS 17_5_1 like Mac OS X)")
            }
            val payload = JSONObject().apply {
                put("videoId", videoId)
                put("context", JSONObject().apply {
                    put("client", JSONObject().apply {
                        put("clientName", "IOS")
                        put("clientVersion", "19.29.1")
                        put("deviceMake", "Apple")
                        put("deviceModel", "iPhone16,2")
                        put("osName", "iOS")
                        put("osVersion", "17.5.1.21F90")
                        put("hl", "en")
                        put("gl", "US")
                    })
                })
            }.toString()
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            extractAudioUrlFromPlayerJson(JSONObject(body))
        } catch (e: Exception) {
            Log.d("YouTubeAudioResolver", "InnerTube iOS failed: ${e.message}")
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun extractAudioUrlFromPlayerJson(root: JSONObject): String? {
        val streamingData = root.optJSONObject("streamingData") ?: return null
        val adaptiveFormats: JSONArray = streamingData.optJSONArray("adaptiveFormats") ?: return null
        var bestUrl: String? = null
        var bestBitrate = -1
        for (i in 0 until adaptiveFormats.length()) {
            val fmt = adaptiveFormats.optJSONObject(i) ?: continue
            val mime = fmt.optString("mimeType")
            val streamUrl = fmt.optString("url")
            val bitrate = fmt.optInt("bitrate", 0)
            if (streamUrl.startsWith("http") &&
                (mime.startsWith("audio/mp4") || mime.startsWith("audio/webm")) &&
                bitrate > bestBitrate
            ) {
                bestBitrate = bitrate
                bestUrl = streamUrl
            }
        }
        return bestUrl
    }

    private fun fetchFromPiped(base: String, videoId: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL("$base/streams/$videoId")
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 2200
                readTimeout = 2200
                setRequestProperty("User-Agent", "WaveSync-Android/1.0")
            }
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val audioStreams = json.optJSONArray("audioStreams") ?: return null
            var bestUrl: String? = null
            var bestBitrate = -1
            for (i in 0 until audioStreams.length()) {
                val stream = audioStreams.optJSONObject(i) ?: continue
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
            bestUrl
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchFromInvidious(base: String, videoId: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL("$base/api/v1/videos/$videoId")
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 2200
                readTimeout = 2200
                setRequestProperty("User-Agent", "WaveSync-Android/1.0")
            }
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val formats = json.optJSONArray("adaptiveFormats") ?: return null
            var bestUrl: String? = null
            var bestBitrate = -1
            for (i in 0 until formats.length()) {
                val fmt = formats.optJSONObject(i) ?: continue
                val type = fmt.optString("type")
                val streamUrl = fmt.optString("url")
                val bitrate = fmt.optInt("bitrate", 0)
                if (type.startsWith("audio/") && streamUrl.startsWith("http") && bitrate > bestBitrate) {
                    bestBitrate = bitrate
                    bestUrl = streamUrl
                }
            }
            bestUrl
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
