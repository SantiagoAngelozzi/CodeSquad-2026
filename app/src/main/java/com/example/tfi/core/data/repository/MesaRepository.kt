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

    /** Obtiene todas las mesas ordenadas por número. */
    suspend fun getTodas(): List<Mesa> =
        db.from("mesas")
            .select { order("numero", Order.ASCENDING) }
            .decodeList()

    /** Obtiene las mesas con disponibilidad libre. */
    suspend fun getLibres(): List<Mesa> =
        db.from("mesas")
            .select {
                filter { eq("disponibilidad", "libre") }
                order("numero", Order.ASCENDING)
            }
            .decodeList()

    /** Obtiene una mesa por su ID. */
    suspend fun getPorId(id: String): Mesa? =
        db.from("mesas")
            .select { filter { eq("id", id) } }
            .decodeSingleOrNull()

    /** Obtiene una mesa por su código QR. */
    suspend fun getPorQr(codigoQr: String): Mesa? =
        db.from("mesas")
            .select { filter { eq("codigo_qr", codigoQr) } }
            .decodeSingleOrNull()

    /** Obtiene una mesa por su número. */
    suspend fun getPorNumero(numero: Int): Mesa? =
        db.from("mesas")
            .select { filter { eq("numero", numero) } }
            .decodeSingleOrNull()

    /** Actualiza la disponibilidad de una mesa (libre / ocupada / reservada). */
    suspend fun actualizarDisponibilidad(id: String, nuevaDisponibilidad: String) {
        db.from("mesas")
            .update({ set("disponibilidad", nuevaDisponibilidad) }) {
                filter { eq("id", id) }
            }
    }

    /** Inserta una nueva mesa. */
    suspend fun insertar(mesa: Mesa): Mesa =
        db.from("mesas")
            .insert(mesa) { select() }
            .decodeSingle()

    /** Elimina una mesa por ID. */
    suspend fun eliminar(id: String) {
        db.from("mesas")
            .delete { filter { eq("id", id) } }
    }
}
