package com.example.tfi.core.data.repository

import android.util.Log
import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.MensajeChat
import com.example.tfi.shared.utils.CryptoHelper
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Repositorio para la mensajería del chat entre mesa (cliente) y mozo.
 * Ordena rigurosamente los mensajes de forma cronológica ascendente según `creado_en`.
 * Cifra los mensajes en Supabase para privacidad y auditoría.
 */
object ChatRepository {

    private const val TAG = "ChatRepository"
    private val db get() = SupabaseClient.client
    private val mensajesLocales = mutableListOf<MensajeChat>()

    private fun sincronizarLocal(remotos: List<MensajeChat>): List<MensajeChat> {
        val mapa = LinkedHashMap<String, MensajeChat>()
        // 1. Mensajes locales
        for (local in mensajesLocales) {
            mapa[local.id] = local
        }
        // 2. Mensajes remotos de Supabase (prevalecen porque tienen el creado_en oficial)
        for (remoto in remotos) {
            mapa[remoto.id] = remoto
        }
        // 3. Sincronizamos la cache local
        mensajesLocales.clear()
        mensajesLocales.addAll(mapa.values)

        return ordenarPorCreadoEn(mapa.values.toList())
    }

    fun ordenarPorCreadoEn(lista: List<MensajeChat>): List<MensajeChat> {
        return lista.sortedWith { m1, m2 ->
            val epoch1 = parsearFechaEpoch(m1.creadoEn)
            val epoch2 = parsearFechaEpoch(m2.creadoEn)
            when {
                epoch1 != epoch2 -> epoch1.compareTo(epoch2)
                else -> (m1.creadoEn.orEmpty()).compareTo(m2.creadoEn.orEmpty())
                    .let { if (it != 0) it else m1.id.compareTo(m2.id) }
            }
        }
    }

    private fun parsearFechaEpoch(fechaStr: String?): Long {
        if (fechaStr.isNullOrBlank()) return Long.MAX_VALUE
        return try {
            java.time.Instant.parse(fechaStr).toEpochMilli()
        } catch (_: Exception) {
            try {
                val limpia = fechaStr.replace(" ", "T")
                val formato = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                formato.parse(limpia.take(19))?.time ?: 0L
            } catch (_: Exception) {
                0L
            }
        }
    }

    /** Obtiene los mensajes de una mesa ordenados cronológicamente por creado_en, descifrándolos. */
    suspend fun getMensajesPorMesa(mesaId: String): List<MensajeChat> {
        return try {
            val remotos = db.from("mensajes_chat")
                .select {
                    filter { eq("mesa_id", mesaId) }
                    order("creado_en", Order.ASCENDING)
                }
                .decodeList<MensajeChat>()
                .map { it.copy(mensaje = CryptoHelper.desencriptar(it.mensaje)) }
            sincronizarLocal(remotos).filter { it.mesaId == mesaId }
        } catch (e: Exception) {
            Log.e(TAG, "Error consultando mensajes_chat en Supabase: ${e.message}", e)
            ordenarPorCreadoEn(mensajesLocales.filter { it.mesaId == mesaId })
        }
    }

    /** Envía un nuevo mensaje al chat de la mesa asegurando timestamp ISO UTC y cifrado en Supabase. */
    suspend fun enviarMensaje(mensaje: MensajeChat): MensajeChat {
        val mensajeConFecha = if (mensaje.creadoEn.isNullOrBlank()) {
            val isoFecha = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date())
            mensaje.copy(creadoEn = isoFecha)
        } else {
            mensaje
        }

        mensajesLocales.removeAll { it.id == mensajeConFecha.id }
        mensajesLocales.add(mensajeConFecha)

        return try {
            val mensajeParaSupabase = mensajeConFecha.copy(mensaje = CryptoHelper.encriptar(mensajeConFecha.mensaje))
            val guardado = db.from("mensajes_chat")
                .insert(mensajeParaSupabase) { select() }
                .decodeSingle<MensajeChat>()
            val guardadoDescifrado = guardado.copy(mensaje = mensajeConFecha.mensaje)
            val idx = mensajesLocales.indexOfFirst { it.id == mensajeConFecha.id }
            if (idx != -1) {
                mensajesLocales[idx] = guardadoDescifrado
            } else {
                mensajesLocales.add(guardadoDescifrado)
            }
            guardadoDescifrado
        } catch (e: Exception) {
            Log.e(TAG, "Error enviando mensaje a Supabase: ${e.message}", e)
            mensajeConFecha
        }
    }

    /** Obtiene los mensajes más recientes de cualquier mesa para observadores y notificaciones, descifrándolos. */
    suspend fun getUltimosMensajes(limit: Long = 20): List<MensajeChat> {
        return try {
            val remotos = db.from("mensajes_chat")
                .select {
                    order("creado_en", Order.DESCENDING)
                    limit(limit)
                }
                .decodeList<MensajeChat>()
                .map { it.copy(mensaje = CryptoHelper.desencriptar(it.mensaje)) }
            remotos
        } catch (e: Exception) {
            mensajesLocales.takeLast(limit.toInt())
        }
    }
}
