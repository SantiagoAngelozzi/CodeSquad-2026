package com.example.tfi.shared.utils

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

// =====================================================
// VibrationHelper - CodeSquad TFI 2026
// Vibración ante TODOS los errores (excluyente TFI).
// Compatible con API 24+ (minSdk del proyecto).
// =====================================================

object VibrationHelper {

    /**
     * Vibración corta de error (100ms).
     * Usar en: validación de campo fallida, DNI inválido, etc.
     */
    fun vibrarError(context: Context) {
        vibrar(context, duracionMs = 100L)
    }

    /**
     * Vibración doble de error grave (patrón: vibra-pausa-vibra).
     * Usar en: error de login, acción denegada por perfil, etc.
     */
    fun vibrarErrorGrave(context: Context) {
        vibrarPatron(context, patron = longArrayOf(0L, 150L, 80L, 150L))
    }

    /**
     * Vibración larga de confirmación exitosa (50ms suave).
     * Usar en: guardado exitoso, escaneo QR correcto.
     */
    fun vibrarExito(context: Context) {
        vibrar(context, duracionMs = 50L)
    }

    /**
     * Vibración táctil corta para pulsación de botón (30ms suave).
     */
    fun vibrarBoton(context: Context) {
        vibrar(context, duracionMs = 30L)
    }

    // --- Métodos internos ---

    private fun vibrar(context: Context, duracionMs: Long) {
        val vibrador = obtenerVibrador(context) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrador.vibrate(
                VibrationEffect.createOneShot(duracionMs, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            vibrador.vibrate(duracionMs)
        }
    }

    private fun vibrarPatron(context: Context, patron: LongArray) {
        val vibrador = obtenerVibrador(context) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrador.vibrate(VibrationEffect.createWaveform(patron, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrador.vibrate(patron, -1)
        }
    }

    private fun obtenerVibrador(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
