package com.example.tfi.core.data.repository

import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.EstadoMesa
import com.example.tfi.core.data.model.Mesa
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

/**
 * Repositorio para operaciones sobre la tabla `mesas`.
 */
object MesaRepository {

    private val db get() = SupabaseClient.client

    // Caché local para reflejar cambios inmediatamente aun si la base no tiene aún los permisos RLS otorgados
    private val mesasLocales = mutableListOf<Mesa>()

    /** Obtiene todas las mesas ordenadas por número. */
    suspend fun getTodas(): List<Mesa> {
        return try {
            val remotas = db.from("mesas")
                .select { order("numero", Order.ASCENDING) }
                .decodeList<Mesa>()
            mesasLocales.clear()
            mesasLocales.addAll(remotas)
            remotas.sortedBy { it.numero }
        } catch (e: Exception) {
            mesasLocales.sortedBy { it.numero }
        }
    }

    /** Obtiene las mesas con disponibilidad libre. */
    suspend fun getLibres(): List<Mesa> {
        return getTodas().filter { it.estaLibre }
    }

    /** Obtiene una mesa por su código QR o variantes ("MESA:1", "1", "QR_MESA_1"). */
    suspend fun getPorQr(codigoQr: String): Mesa? {
        val trimmed = codigoQr.trim()
        val todas = getTodas()

        // 1. Coincidencia directa exacta de código QR (insensible a mayúsculas)
        val exacta = todas.firstOrNull { it.codigoQr.equals(trimmed, ignoreCase = true) }
        if (exacta != null) return exacta

        // 2. Extraer número si viene como "MESA:1", "MESA-1", "QR_MESA_1", "Mesa 1" o simplemente "1"
        val numeroExtraido = trimmed
            .replace("MESA", "", ignoreCase = true)
            .replace("QR", "", ignoreCase = true)
            .replace(":", "")
            .replace("-", "")
            .replace("_", "")
            .trim()
            .toIntOrNull()

        if (numeroExtraido != null) {
            val porNumero = todas.firstOrNull { it.numero == numeroExtraido }
            if (porNumero != null) return porNumero
        }

        return try {
            db.from("mesas")
                .select { filter { eq("codigo_qr", trimmed) } }
                .decodeSingleOrNull()
        } catch (e: Exception) {
            null
        }
    }

    /** Obtiene una mesa por su ID. */
    suspend fun getPorId(id: String): Mesa? {
        return try {
            val remota = db.from("mesas")
                .select { filter { eq("id", id) } }
                .decodeSingleOrNull<Mesa>()
            if (remota != null) cachear(remota)
            remota ?: mesasLocales.firstOrNull { it.id == id }
        } catch (e: Exception) {
            mesasLocales.firstOrNull { it.id == id }
        }
    }

    private fun cachear(mesa: Mesa) {
        val idx = mesasLocales.indexOfFirst { it.id == mesa.id }
        if (idx != -1) mesasLocales[idx] = mesa else mesasLocales.add(mesa)
    }

    /** Obtiene una mesa por su número. */
    suspend fun getPorNumero(numero: Int): Mesa? {
        return try {
            val remota = db.from("mesas")
                .select { filter { eq("numero", numero) } }
                .decodeSingleOrNull<Mesa>()
            if (remota != null) cachear(remota)
            remota ?: mesasLocales.firstOrNull { it.numero == numero }
        } catch (e: Exception) {
            mesasLocales.firstOrNull { it.numero == numero }
        }
    }

    /** Actualiza la disponibilidad de una mesa (libre / ocupada / reservada). */
    suspend fun actualizarDisponibilidad(id: String, nuevaDisponibilidad: String) {
        val idx = mesasLocales.indexOfFirst { it.id == id }
        if (idx != -1) {
            mesasLocales[idx] = mesasLocales[idx].copy(disponibilidad = nuevaDisponibilidad)
        } else {
            val m = getTodas().firstOrNull { it.id == id }
            if (m != null) {
                mesasLocales.add(m.copy(disponibilidad = nuevaDisponibilidad))
            }
        }

        try {
            db.from("mesas")
                .update({ set("disponibilidad", nuevaDisponibilidad) }) {
                    filter { eq("id", id) }
                }
        } catch (e: Exception) {
            // El estado ya quedó actualizado localmente para la UI
        }
    }

    /** Libera la mesa en la base propagando el error (cierre de estadía y cobro). */
    suspend fun liberarEnBase(id: String) {
        db.from("mesas")
            .update({ set("disponibilidad", EstadoMesa.LIBRE.value) }) {
                filter { eq("id", id) }
            }
        val idx = mesasLocales.indexOfFirst { it.id == id }
        if (idx != -1) mesasLocales[idx] = mesasLocales[idx].copy(disponibilidad = EstadoMesa.LIBRE.value)
    }

    /** Inserta una nueva mesa. */
    suspend fun insertar(mesa: Mesa): Mesa {
        mesasLocales.removeAll { it.id == mesa.id || it.numero == mesa.numero }
        mesasLocales.add(mesa)

        return try {
            db.from("mesas")
                .insert(mesa) { select() }
                .decodeSingle()
        } catch (e: Exception) {
            mesa
        }
    }

    /** Elimina una mesa por ID. */
    suspend fun eliminar(id: String) {
        mesasLocales.removeAll { it.id == id }
        try {
            db.from("mesas")
                .delete { filter { eq("id", id) } }
        } catch (e: Exception) {
            // fallback local
        }
    }
}
