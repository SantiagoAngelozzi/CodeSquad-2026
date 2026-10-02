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

    fun playVictoriaWordle(context: Context) {
        play(context, R.raw.sound_wordle_victoria)
    }

    fun playLetraAcertada(context: Context) {
        play(context, R.raw.sound_wordle_letra_acertada)
    }

    fun playSinAciertos(context: Context) {
        play(context, R.raw.sound_wordle_sin_aciertos)
    }

    fun playDerrotaWordle(context: Context) {
        play(context, R.raw.sound_wordle_derrota)
    }

    private fun play(context: Context, resId: Int) {
        try {
            player?.let {
                try {
                    if (it.isPlaying) it.stop()
                    it.release()
                } catch (_: Exception) {}
            }
            player = null

            val mp = MediaPlayer.create(context, resId) ?: return
            player = mp
            mp.setOnCompletionListener {
                try {
                    it.release()
                } catch (_: Exception) {}
                if (player == it) {
                    player = null
                }
            }
            mp.start()
        } catch (_: Exception) {
            player = null
        }
    }

    fun release() {
        try {
            player?.release()
        } catch (_: Exception) {}
        player = null
    }
}
