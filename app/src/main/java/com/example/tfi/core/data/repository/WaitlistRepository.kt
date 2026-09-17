package com.example.tfi.core.data.repository

import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.ListaEspera
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

/**
 * Repositorio para operaciones sobre la tabla `lista_espera`.
 */
object WaitlistRepository {

    private val db get() = SupabaseClient.client

    /** Clientes esperando que se les asigne una mesa, del más viejo al más nuevo. */
    suspend fun getEsperando(): List<ListaEspera> =
        db.from("lista_espera")
            .select {
                filter { eq("estado", "esperando") }
                order("creado_en", Order.ASCENDING)
            }
            .decodeList()

    /** Obtiene una entrada puntual por su ID (para confirmar la mesa asignada). */
    suspend fun getPorId(id: String): ListaEspera? =
        db.from("lista_espera")
            .select { filter { eq("id", id) } }
            .decodeSingleOrNull()

    /** Anuncia a un cliente (anónimo o registrado) en la lista de espera. */
    suspend fun insertar(entrada: ListaEspera): ListaEspera =
        db.from("lista_espera")
            .insert(entrada) { select() }
            .decodeSingle()

    /** El metre asigna una mesa a una entrada de la lista. */
    suspend fun asignarMesa(id: String, mesaId: String) {
        db.from("lista_espera")
            .update({
                set("estado", "asignada")
                set("mesa_id", mesaId)
            }) {
                filter { eq("id", id) }
            }
    }

    /** El cliente confirmó su mesa escaneando el QR correspondiente. */
    suspend fun marcarAtendida(id: String) {
        db.from("lista_espera")
            .update({ set("estado", "atendida") }) {
                filter { eq("id", id) }
            }
    }

    /** Saca a alguien de la lista (se cansó de esperar, se fue, etc.). */
    suspend fun eliminar(id: String) {
        db.from("lista_espera")
            .delete { filter { eq("id", id) } }
    }
}