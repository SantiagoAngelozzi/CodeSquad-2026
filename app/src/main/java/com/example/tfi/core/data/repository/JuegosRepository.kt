package com.example.tfi.core.data.repository

import android.util.Log
import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.IntentoJuego
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

object JuegosRepository {

    private const val TAG = "JuegosRepository"
    private val db get() = SupabaseClient.client
    private val intentosLocales = mutableListOf<IntentoJuego>()

    suspend fun getIntentos(estadiaId: String): List<IntentoJuego> {
        return try {
            val remotos = db.from("juegos_intentos")
                .select {
                    filter { eq("lista_espera_id", estadiaId) }
                    order("creado_en", Order.ASCENDING)
                }
                .decodeList<IntentoJuego>()
            intentosLocales.removeAll { it.listaEsperaId == estadiaId }
            intentosLocales.addAll(remotos)
            remotos
        } catch (e: Exception) {
            Log.e(TAG, "Error al consultar intentos de juego: ${e.message}", e)
            intentosLocales.filter { it.listaEsperaId == estadiaId }
        }
    }

    suspend fun registrarIntento(intento: IntentoJuego) {
        intentosLocales.add(intento)
        try {
            db.from("juegos_intentos").insert(intento)
        } catch (e: Exception) {
            Log.e(TAG, "Error al registrar intento de juego: ${e.message}", e)
        }
    }
}
