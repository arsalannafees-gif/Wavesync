package com.example.player

object PlaybackMediaBridge {
    interface TransportListener {
        fun onPlayRequested()
        fun onPauseRequested()
        fun onSkipNextRequested()
        fun onSkipPreviousRequested()
        fun onSeekToRequested(posMs: Long)
    }

    @Volatile
    var listener: TransportListener? = null
}
