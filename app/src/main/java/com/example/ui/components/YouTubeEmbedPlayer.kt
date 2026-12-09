package com.example.ui.components

import android.annotation.SuppressLint
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private class BackgroundAudioWebView(context: android.content.Context) : WebView(context) {
    override fun onWindowVisibilityChanged(visibility: Int) {
        // Keep WebView active in GONE/INVISIBLE states so audio continues when locked or backgrounded
        if (visibility != View.GONE) {
            super.onWindowVisibilityChanged(View.VISIBLE)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeEmbedPlayer(
    videoId: String,
    isPlaying: Boolean,
    seekTriggerMs: Long?,
    onProgressUpdate: (positionSec: Float, durationSec: Float, playing: Boolean) -> Unit,
    onEnded: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnProgress by rememberUpdatedState(onProgressUpdate)
    val currentOnEnded by rememberUpdatedState(onEnded)
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isPlayerReady by remember { mutableStateOf(false) }

    LaunchedEffect(videoId, isPlayerReady) {
        if (isPlayerReady) {
            val safeId = videoId.replace("'", "")
            webViewRef?.evaluateJavascript(
                "if (window.loadVideoByIdSafe) loadVideoByIdSafe('$safeId');",
                null
            )
        }
    }

    LaunchedEffect(isPlaying, isPlayerReady) {
        if (isPlayerReady) {
            val cmd = if (isPlaying) "playVideoSafe()" else "pauseVideoSafe()"
            webViewRef?.evaluateJavascript("try { $cmd; } catch(e) {}", null)
        }
    }

    LaunchedEffect(seekTriggerMs) {
        if (isPlayerReady && seekTriggerMs != null) {
            val sec = seekTriggerMs / 1000f
            webViewRef?.evaluateJavascript("try { seekToSafe($sec); } catch(e) {}", null)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                loadUrl("about:blank")
                destroy()
            }
            webViewRef = null
        }
    }

    // Hidden 1dp container so WebView audio engine remains initialized without showing video preview
    Box(modifier = modifier.size(1.dp)) {
        AndroidView(
            modifier = Modifier.size(1.dp),
            factory = { ctx ->
                BackgroundAudioWebView(ctx).apply {
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    webChromeClient = WebChromeClient()
                    webViewClient = WebViewClient()

                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onReady() {
                                post { isPlayerReady = true }
                            }

                            @JavascriptInterface
                            fun onProgress(posSec: Float, durSec: Float, stateCode: Int) {
                                post {
                                    currentOnProgress(posSec, durSec, stateCode == 1)
                                }
                            }

                            @JavascriptInterface
                            fun onVideoEnded() {
                                post { currentOnEnded() }
                            }
                        },
                        "WaveSyncBridge"
                    )

                    val html = buildYouTubeIframeHtml(videoId)
                    loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null)
                    webViewRef = this
                }
            }
        )
    }
}

private fun buildYouTubeIframeHtml(initialVideoId: String): String {
    val safeId = initialVideoId.replace("'", "")
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <style>
            html, body, #player { margin: 0; padding: 0; width: 1px; height: 1px; opacity: 0; overflow: hidden; }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script src="https://www.youtube.com/iframe_api"></script>
          <script>
            var player;
            var currentVid = '$safeId';
            function onYouTubeIframeAPIReady() {
              player = new YT.Player('player', {
                height: '1',
                width: '1',
                videoId: currentVid,
                playerVars: {
                  'playsinline': 1,
                  'autoplay': 1,
                  'controls': 0,
                  'rel': 0,
                  'modestbranding': 1
                },
                events: {
                  'onReady': function() {
                    if (window.WaveSyncBridge) WaveSyncBridge.onReady();
                    try { player.playVideo(); } catch(e) {}
                  },
                  'onStateChange': function(event) {
                    if (event.data === YT.PlayerState.ENDED && window.WaveSyncBridge) {
                      WaveSyncBridge.onVideoEnded();
                    }
                  }
                }
              });
              setInterval(function() {
                if (player && player.getCurrentTime && player.getDuration && player.getPlayerState) {
                  var pos = player.getCurrentTime() || 0;
                  var dur = player.getDuration() || 0;
                  var st = player.getPlayerState();
                  if (window.WaveSyncBridge) {
                    WaveSyncBridge.onProgress(pos, dur, st);
                  }
                }
              }, 500);
            }
            function loadVideoByIdSafe(vid) {
              if (player && player.loadVideoById && vid && vid !== currentVid) {
                currentVid = vid;
                player.loadVideoById(vid);
              }
            }
            function playVideoSafe() {
              if (player && player.playVideo) player.playVideo();
            }
            function pauseVideoSafe() {
              if (player && player.pauseVideo) player.pauseVideo();
            }
            function seekToSafe(sec) {
              if (player && player.seekTo) player.seekTo(sec, true);
            }
          </script>
        </body>
        </html>
    """.trimIndent()
}