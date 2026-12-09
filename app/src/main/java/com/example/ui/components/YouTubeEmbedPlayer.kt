package com.example.ui.components

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private class BackgroundAudioWebView(context: android.content.Context) : WebView(context) {
    override fun onWindowVisibilityChanged(visibility: Int) {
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
    onProgressUpdate: (positionSec: Float, durationSec: Float, stateCode: Int) -> Unit,
    onEnded: () -> Unit,
    onError: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentOnProgress by rememberUpdatedState(onProgressUpdate)
    val currentOnEnded by rememberUpdatedState(onEnded)
    val currentOnError by rememberUpdatedState(onError)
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
                stopLoading()
                removeJavascriptInterface("WaveSyncBridge")
                loadUrl("about:blank")
                clearHistory()
                removeAllViews()
                (parent as? ViewGroup)?.removeView(this)
                destroy()
            }
            webViewRef = null
        }
    }

    Box(
        modifier = modifier
            .size(220.dp)
            .alpha(0.01f)
    ) {
        AndroidView(
            modifier = Modifier.size(220.dp),
            factory = { ctx ->
                val packageReferrer = "https://${ctx.packageName}"
                BackgroundAudioWebView(ctx).apply {
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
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
                                    currentOnProgress(posSec, durSec, stateCode)
                                }
                            }

                            @JavascriptInterface
                            fun onVideoEnded() {
                                post { currentOnEnded() }
                            }

                            @JavascriptInterface
                            fun onPlayerError(code: Int) {
                                post { currentOnError(code) }
                            }
                        },
                        "WaveSyncBridge"
                    )

                    val html = buildYouTubeIframeHtml(videoId, packageReferrer)
                    loadDataWithBaseURL(packageReferrer, html, "text/html", "UTF-8", null)
                    webViewRef = this
                }
            }
        )
    }
}

private fun buildYouTubeIframeHtml(initialVideoId: String, originUrl: String): String {
    val safeId = initialVideoId.replace("'", "")
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <meta name="referrer" content="strict-origin-when-cross-origin">
          <style>
            html, body, #player { margin: 0; padding: 0; width: 220px; height: 220px; overflow: hidden; background: transparent; }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script src="https://www.youtube.com/iframe_api"></script>
          <script>
            var player;
            var currentVid = '$safeId';
            var desiredPlaying = true;
            var progressTimer = null;
            function onYouTubeIframeAPIReady() {
              player = new YT.Player('player', {
                height: '220',
                width: '220',
                videoId: currentVid,
                playerVars: {
                  'playsinline': 1,
                  'autoplay': 1,
                  'controls': 0,
                  'rel': 0,
                  'origin': '$originUrl'
                },
                events: {
                  'onReady': function() {
                    if (window.WaveSyncBridge) WaveSyncBridge.onReady();
                    if (desiredPlaying) {
                      try { player.playVideo(); } catch(e) {}
                    }
                  },
                  'onError': function(event) {
                    if (window.WaveSyncBridge) WaveSyncBridge.onPlayerError(event.data || 0);
                  },
                  'onStateChange': function(event) {
                    if (event.data === YT.PlayerState.ENDED && window.WaveSyncBridge) {
                      WaveSyncBridge.onVideoEnded();
                    }
                    if ((event.data === YT.PlayerState.CUED || event.data === -1) && desiredPlaying) {
                      try { player.playVideo(); } catch(e) {}
                    }
                  }
                }
              });
              if (progressTimer) clearInterval(progressTimer);
              progressTimer = setInterval(function() {
                if (player && player.getCurrentTime && player.getDuration && player.getPlayerState) {
                  var pos = player.getCurrentTime() || 0;
                  var dur = player.getDuration() || 0;
                  var st = player.getPlayerState();
                  if (window.WaveSyncBridge) {
                    WaveSyncBridge.onProgress(pos, dur, st);
                  }
                }
              }, 750);
            }
            function loadVideoByIdSafe(vid) {
              desiredPlaying = true;
              if (player && player.loadVideoById && vid) {
                if (vid !== currentVid) {
                  currentVid = vid;
                  player.loadVideoById(vid);
                } else {
                  player.playVideo();
                }
              }
            }
            function playVideoSafe() {
              desiredPlaying = true;
              if (player && player.playVideo) player.playVideo();
            }
            function pauseVideoSafe() {
              desiredPlaying = false;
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
