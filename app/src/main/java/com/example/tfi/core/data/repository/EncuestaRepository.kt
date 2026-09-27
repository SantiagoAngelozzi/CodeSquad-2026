package com.example.tfi.core.data.repository

import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.Encuesta
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

object EncuestaRepository {

    private val db get() = SupabaseClient.client

    /** Punto 20: solo se puede cargar una encuesta por estadía. */
    suspend fun existeParaEstadia(listaEsperaId: String): Boolean =
        db.from("encuestas")
            .select { filter { eq("lista_espera_id", listaEsperaId) } }
            .decodeSingleOrNull<Encuesta>() != null

    suspend fun insertar(encuesta: Encuesta): Encuesta =
        db.from("encuestas")
            .insert(encuesta) { select() }
            .decodeSingle()

    /** Todas las encuestas, de la más vieja a la más nueva (para armar los gráficos). */
    suspend fun getTodas(): List<Encuesta> =
        db.from("encuestas")
            .select { order("creado_en", Order.ASCENDING) }
            .decodeList()
}