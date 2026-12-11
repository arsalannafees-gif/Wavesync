package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import androidx.media.session.MediaButtonReceiver
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var compatSession: MediaSessionCompat? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var artworkJob: Job? = null
    private var cachedArtworkUrl: String? = null
    private var cachedArtworkBitmap: Bitmap? = null

    private var currentTitle: String = "WaveSync"
    private var currentArtist: String = "Playing audio"
    private var currentPlaylist: String = "WaveSync"
    private var currentDurationMs: Long = 0L
    private var currentPositionMs: Long = 0L
    private var currentIsPlaying: Boolean = false

    companion object {
        const val ACTION_START_KEEP_ALIVE = "com.example.player.ACTION_START_KEEP_ALIVE"
        const val ACTION_UPDATE_MEDIA_STATE = "com.example.player.ACTION_UPDATE_MEDIA_STATE"
        const val ACTION_STOP_KEEP_ALIVE = "com.example.player.ACTION_STOP_KEEP_ALIVE"

        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_ARTIST = "extra_artist"
        const val EXTRA_PLAYLIST = "extra_playlist"
        const val EXTRA_ARTWORK_URL = "extra_artwork_url"
        const val EXTRA_IS_PLAYING = "extra_is_playing"
        const val EXTRA_POSITION_MS = "extra_position_ms"
        const val EXTRA_DURATION_MS = "extra_duration_ms"

        private const val CHANNEL_ID = "wavesync_media_playback_v2"
        private const val NOTIFICATION_ID = 4102
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()

        compatSession = MediaSessionCompat(this, "WaveSyncCompatSession").apply {
            setSessionActivity(sessionActivityPendingIntent)
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() {
                    PlaybackMediaBridge.listener?.onPlayRequested()
                }

                override fun onPause() {
                    PlaybackMediaBridge.listener?.onPauseRequested()
                }

                override fun onSkipToNext() {
                    PlaybackMediaBridge.listener?.onSkipNextRequested()
                }

                override fun onSkipToPrevious() {
                    PlaybackMediaBridge.listener?.onSkipPreviousRequested()
                }

                override fun onSeekTo(pos: Long) {
                    PlaybackMediaBridge.listener?.onSeekToRequested(pos)
                }

                override fun onStop() {
                    PlaybackMediaBridge.listener?.onPauseRequested()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        MediaButtonReceiver.handleIntent(compatSession, intent)
        when (intent?.action) {
            ACTION_START_KEEP_ALIVE, ACTION_UPDATE_MEDIA_STATE -> {
                val title = intent.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: currentTitle
                val artist = intent.getStringExtra(EXTRA_ARTIST)?.takeIf { it.isNotBlank() } ?: currentArtist
                val playlist = intent.getStringExtra(EXTRA_PLAYLIST)?.takeIf { it.isNotBlank() } ?: currentPlaylist
                val artworkUrl = intent.getStringExtra(EXTRA_ARTWORK_URL)
                val isPlaying = intent.getBooleanExtra(EXTRA_IS_PLAYING, currentIsPlaying)
                val posMs = intent.getLongExtra(EXTRA_POSITION_MS, currentPositionMs)
                val durMs = intent.getLongExtra(EXTRA_DURATION_MS, currentDurationMs)

                currentTitle = title
                currentArtist = artist
                currentPlaylist = playlist
                currentIsPlaying = isPlaying
                currentPositionMs = posMs
                currentDurationMs = durMs

                updateCompatSessionState()
                promoteToForegroundWithNotification()

                if (!artworkUrl.isNullOrBlank() && artworkUrl != cachedArtworkUrl) {
                    cachedArtworkUrl = artworkUrl
                    artworkJob?.cancel()
                    artworkJob = serviceScope.launch {
                        val bmp = downloadBitmap(artworkUrl)
                        if (bmp != null) {
                            cachedArtworkBitmap = bmp
                            updateCompatSessionState()
                            val manager = getSystemService(NotificationManager::class.java)
                            manager?.notify(NOTIFICATION_ID, buildMediaNotification())
                        }
                    }
                }
            }
            ACTION_STOP_KEEP_ALIVE -> {
                currentIsPlaying = false
                compatSession?.isActive = false
                stopForeground(STOP_FOREGROUND_REMOVE)
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun promoteToForegroundWithNotification() {
        val notification = buildMediaNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateCompatSessionState() {
        val session = compatSession ?: return
        session.isActive = true

        val metadataBuilder = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, currentTitle)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, currentArtist)
            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, currentPlaylist)
            .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, currentDurationMs.coerceAtLeast(0L))

        cachedArtworkBitmap?.let { bmp ->
            metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, bmp)
            metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ART, bmp)
        }
        session.setMetadata(metadataBuilder.build())

        val stateCode = if (currentIsPlaying) {
            PlaybackStateCompat.STATE_PLAYING
        } else {
            PlaybackStateCompat.STATE_PAUSED
        }
        val playbackState = PlaybackStateCompat.Builder()
            .setActions(
                PlaybackStateCompat.ACTION_PLAY or
                    PlaybackStateCompat.ACTION_PAUSE or
                    PlaybackStateCompat.ACTION_PLAY_PAUSE or
                    PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                    PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                    PlaybackStateCompat.ACTION_SEEK_TO or
                    PlaybackStateCompat.ACTION_STOP
            )
            .setState(
                stateCode,
                currentPositionMs.coerceAtLeast(0L),
                if (currentIsPlaying) 1.0f else 0.0f
            )
            .build()
        session.setPlaybackState(playbackState)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            if (manager?.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Now Playing",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Lock screen and notification shade media controls"
                    setShowBadge(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                manager?.createNotificationChannel(channel)
            }
        }
    }

    private fun buildMediaNotification(): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevIntent = MediaButtonReceiver.buildMediaButtonPendingIntent(
            this,
            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS
        )
        val playPauseIntent = MediaButtonReceiver.buildMediaButtonPendingIntent(
            this,
            PlaybackStateCompat.ACTION_PLAY_PAUSE
        )
        val nextIntent = MediaButtonReceiver.buildMediaButtonPendingIntent(
            this,
            PlaybackStateCompat.ACTION_SKIP_TO_NEXT
        )

        val playPauseIcon = if (currentIsPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val playPauseLabel = if (currentIsPlaying) "Pause" else "Play"

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(currentTitle)
            .setContentText(currentArtist)
            .setSubText(currentPlaylist)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setLargeIcon(cachedArtworkBitmap)
            .setContentIntent(contentIntent)
            .setOngoing(currentIsPlaying)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(android.R.drawable.ic_media_previous, "Previous", prevIntent)
            .addAction(playPauseIcon, playPauseLabel, playPauseIntent)
            .addAction(android.R.drawable.ic_media_next, "Next", nextIntent)
            .setStyle(
                MediaStyle()
                    .setMediaSession(compatSession?.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )

        return builder.build()
    }

    private suspend fun downloadBitmap(imageUrl: String): Bitmap? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL(imageUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 3000
                readTimeout = 3000
            }
            if (conn.responseCode == 200) {
                conn.inputStream.use { BitmapFactory.decodeStream(it) }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (!currentIsPlaying && (player == null || !player.playWhenReady || player.mediaItemCount == 0)) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        artworkJob?.cancel()
        serviceScope.cancel()
        compatSession?.release()
        compatSession = null
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
