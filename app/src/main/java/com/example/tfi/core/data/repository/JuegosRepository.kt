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

    /** Lectura sin caché: para el descuento de la cuenta no se puede suponer "sin premio" ante un error de red */
    suspend fun getIntentosRemotos(estadiaId: String): List<IntentoJuego> =
        db.from("juegos_intentos")
            .select {
                filter { eq("lista_espera_id", estadiaId) }
                order("creado_en", Order.ASCENDING)
            }
            .decodeList<IntentoJuego>()

    /** Guarda el intento como perdido al empezar la partida: abandonarla a la mitad también lo consume */
    suspend fun abrirIntento(intento: IntentoJuego) {
        db.from("juegos_intentos").insert(intento.copy(gano = false, porcentaje = 0))
        intentosLocales.add(intento.copy(gano = false, porcentaje = 0))
    }

    suspend fun marcarGanado(intentoId: String, porcentaje: Int) {
        db.from("juegos_intentos")
            .update({
                set("gano", true)
                set("porcentaje", porcentaje)
            }) {
                filter { eq("id", intentoId) }
            }
        val idx = intentosLocales.indexOfFirst { it.id == intentoId }
        if (idx != -1) intentosLocales[idx] = intentosLocales[idx].copy(gano = true, porcentaje = porcentaje)
    }
}
