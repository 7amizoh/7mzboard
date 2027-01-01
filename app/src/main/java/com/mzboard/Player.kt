package com.mzboard

import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper

class Player(private val onChange: (String?) -> Unit) {
    private var media: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())

    fun play(s: Sound) {
        stop()
        try {
            val m = MediaPlayer()
            media = m
            m.setDataSource(s.audio)
            m.setOnCompletionListener { stop() }
            m.setOnErrorListener { _, _, _ -> stop(); true }
            fun begin() {
                m.start()
                if (s.end > s.start) handler.postDelayed({ stop() }, s.end - s.start)
            }
            m.setOnPreparedListener {
                if (s.start > 0 && Build.VERSION.SDK_INT >= 26) {
                    m.setOnSeekCompleteListener { begin() }
                    m.seekTo(s.start, MediaPlayer.SEEK_CLOSEST)
                } else {
                    if (s.start > 0) m.seekTo(s.start.toInt())
                    begin()
                }
            }
            m.prepareAsync()
            onChange(s.id)
        } catch (_: Exception) {
            stop()
        }
    }

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        media?.release()
        media = null
        onChange(null)
    }
}
