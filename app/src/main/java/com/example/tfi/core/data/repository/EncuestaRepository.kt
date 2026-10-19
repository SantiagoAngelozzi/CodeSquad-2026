package com.example.tfi.core.data.repository

import android.util.Log
import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.Encuesta
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

object EncuestaRepository {

    private const val TAG = "EncuestaRepository"
    private val db get() = SupabaseClient.client
    private val encuestasLocales = mutableListOf<Encuesta>()

    suspend fun yaRespondio(estadiaId: String): Boolean {
        return try {
            db.from("encuestas")
                .select { filter { eq("lista_espera_id", estadiaId) } }
                .decodeList<Encuesta>()
                .isNotEmpty()
        } catch (e: Exception) {
            Log.e(TAG, "Error al verificar encuesta previa: ${e.message}", e)
            encuestasLocales.any { it.listaEsperaId == estadiaId }
        }
    }

    suspend fun guardar(encuesta: Encuesta): Encuesta {
        val guardada = db.from("encuestas")
            .insert(encuesta) { select() }
            .decodeSingle<Encuesta>()
        encuestasLocales.add(guardada)
        return guardada
    }

    suspend fun getTodas(): List<Encuesta> {
        return try {
            val remotas = db.from("encuestas")
                .select { order("creado_en", Order.ASCENDING) }
                .decodeList<Encuesta>()
            encuestasLocales.clear()
            encuestasLocales.addAll(remotas)
            remotas
        } catch (e: Exception) {
            Log.e(TAG, "Error al consultar encuestas: ${e.message}", e)
            encuestasLocales.toList()
        }
    }
}
