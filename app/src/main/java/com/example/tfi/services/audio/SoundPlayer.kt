package com.example.tfi.services.audio

import android.content.Context
import android.media.MediaPlayer
import com.example.tfi.R

/**
 * Reproducción de sonidos al iniciar y cerrar sesión.
 * Usa los archivos res/raw/sound_login.mp3 y sound_logout.mp3.
 * Requerimiento excluyente: sonidos distintos al iniciar y cerrar la aplicación.
 */
object SoundPlayer {

    private var player: MediaPlayer? = null

    fun playLoginSound(context: Context) {
        play(context, R.raw.sound_login)
    }

    fun playLogoutSound(context: Context) {
        play(context, R.raw.sound_logout)
    }

    /** Feedback sonoro de error (reutiliza sound_logout.mp3 como tono negativo). */
    fun playErrorSound(context: Context) {
        play(context, R.raw.sound_logout)
    }

    private fun play(context: Context, resId: Int) {
        try {
            player?.release()
            player = MediaPlayer.create(context, resId)?.also {
                it.setOnCompletionListener { mp -> mp.release() }
                it.start()
            }
        } catch (e: Exception) {
            // No bloquear la UI si hay un problema con el audio
        }
    }

    fun release() {
        player?.release()
        player = null
    }
}
