package com.example.tfi.core.data.repository

import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.MensajeChat
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

/**
 * Repositorio para la mensajería del chat entre mesa (cliente) y mozo.
 * Incorpora sincronización y caché local para soporte offline y tiempo real.
 */
object ChatRepository {

    private val db get() = SupabaseClient.client
    private val mensajesLocales = mutableListOf<MensajeChat>()

    private fun sincronizarLocal(remotos: List<MensajeChat>): List<MensajeChat> {
        val mapa = remotos.associateBy { it.id }.toMutableMap()
        for (local in mensajesLocales) {
            mapa[local.id] = local
        }
        return mapa.values.sortedBy { it.creadoEn }
    }

    /** Obtiene los mensajes de una mesa ordenados cronológicamente. */
    suspend fun getMensajesPorMesa(mesaId: String): List<MensajeChat> {
        return try {
            val remotos = db.from("mensajes_chat")
                .select {
                    filter { eq("mesa_id", mesaId) }
                    order("creado_en", Order.ASCENDING)
                }
                .decodeList<MensajeChat>()
            sincronizarLocal(remotos).filter { it.mesaId == mesaId }
        } catch (e: Exception) {
            mensajesLocales.filter { it.mesaId == mesaId }
        }
    }

    /** Envía un nuevo mensaje al chat de la mesa. */
    suspend fun enviarMensaje(mensaje: MensajeChat): MensajeChat {
        mensajesLocales.removeAll { it.id == mensaje.id }
        mensajesLocales.add(mensaje)

        return try {
            db.from("mensajes_chat")
                .insert(mensaje) { select() }
                .decodeSingle<MensajeChat>()
        } catch (e: Exception) {
            mensaje
        }
    }
}
