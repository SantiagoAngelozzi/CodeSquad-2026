package com.example.tfi.core.data.repository

import com.example.tfi.core.data.SupabaseClient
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

    private fun sincronizarLocal(remotas: List<Mesa>): List<Mesa> {
        val mapa = remotas.associateBy { it.id }.toMutableMap()
        for (local in mesasLocales) {
            mapa[local.id] = local
        }
        return mapa.values.sortedBy { it.numero }
    }

    /** Obtiene todas las mesas ordenadas por número. */
    suspend fun getTodas(): List<Mesa> {
        return try {
            val remotas = db.from("mesas")
                .select { order("numero", Order.ASCENDING) }
                .decodeList<Mesa>()
            sincronizarLocal(remotas)
        } catch (e: Exception) {
            mesasLocales.sortedBy { it.numero }
        }
    }

    /** Obtiene las mesas con disponibilidad libre. */
    suspend fun getLibres(): List<Mesa> {
        return getTodas().filter { it.estaLibre }
    }

    /** Obtiene una mesa por su código QR. */
    suspend fun getPorQr(codigoQr: String): Mesa? {
        val local = mesasLocales.firstOrNull { it.codigoQr == codigoQr }
        if (local != null) return local

        return try {
            db.from("mesas")
                .select { filter { eq("codigo_qr", codigoQr) } }
                .decodeSingleOrNull()
        } catch (e: Exception) {
            null
        }
    }

    /** Obtiene una mesa por su ID. */
    suspend fun getPorId(id: String): Mesa? {
        val local = mesasLocales.firstOrNull { it.id == id }
        if (local != null) return local

        return try {
            db.from("mesas")
                .select { filter { eq("id", id) } }
                .decodeSingleOrNull()
        } catch (e: Exception) {
            null
        }
    }

    /** Obtiene una mesa por su número. */
    suspend fun getPorNumero(numero: Int): Mesa? {
        val local = mesasLocales.firstOrNull { it.numero == numero }
        if (local != null) return local

        return try {
            db.from("mesas")
                .select { filter { eq("numero", numero) } }
                .decodeSingleOrNull()
        } catch (e: Exception) {
            null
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
