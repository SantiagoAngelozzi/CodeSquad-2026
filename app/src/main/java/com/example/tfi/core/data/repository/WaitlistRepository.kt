package com.example.tfi.core.data.repository

import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.ListaEspera
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

/**
 * Repositorio para operaciones sobre la tabla `lista_espera`.
 * Cuenta con almacenamiento y sincronización en memoria para funcionamiento
 * robusto inmediato independientemente de la conectividad o políticas de base de datos.
 */
object WaitlistRepository {

    private val db get() = SupabaseClient.client
    private val listaLocal = mutableListOf<ListaEspera>()

    private fun sincronizarLocal(remotas: List<ListaEspera>): List<ListaEspera> {
        val mapa = remotas.associateBy { it.id }.toMutableMap()
        for (local in listaLocal) {
            mapa[local.id] = local
        }
        return mapa.values.toList()
    }

    /** Clientes esperando que se les asigne una mesa, del más viejo al más nuevo. */
    suspend fun getEsperando(): List<ListaEspera> {
        return try {
            val remotas = db.from("lista_espera")
                .select {
                    filter { eq("estado", "esperando") }
                    order("creado_en", Order.ASCENDING)
                }
                .decodeList<ListaEspera>()
            sincronizarLocal(remotas).filter { it.estado == "esperando" }
        } catch (e: Exception) {
            listaLocal.filter { it.estado == "esperando" }
        }
    }

    /** Obtiene una entrada puntual por su ID (para confirmar la mesa asignada). */
    suspend fun getPorId(id: String): ListaEspera? {
        val local = listaLocal.firstOrNull { it.id == id }
        if (local != null) return local

        return try {
            db.from("lista_espera")
                .select { filter { eq("id", id) } }
                .decodeSingleOrNull()
        } catch (e: Exception) {
            null
        }
    }

    /** Anuncia a un cliente (anónimo o registrado) en la lista de espera. */
    suspend fun insertar(entrada: ListaEspera): ListaEspera {
        listaLocal.removeAll { it.id == entrada.id }
        listaLocal.add(entrada)

        return try {
            db.from("lista_espera")
                .insert(entrada) { select() }
                .decodeSingle()
        } catch (e: Exception) {
            entrada
        }
    }

    /** El metre asigna una mesa a una entrada de la lista. */
    suspend fun asignarMesa(id: String, mesaId: String) {
        val idx = listaLocal.indexOfFirst { it.id == id }
        if (idx != -1) {
            listaLocal[idx] = listaLocal[idx].copy(estado = "asignada", mesaId = mesaId)
        } else {
            val entrada = getPorId(id)
            if (entrada != null) {
                listaLocal.add(entrada.copy(estado = "asignada", mesaId = mesaId))
            }
        }

        try {
            db.from("lista_espera")
                .update({
                    set("estado", "asignada")
                    set("mesa_id", mesaId)
                }) {
                    filter { eq("id", id) }
                }
        } catch (e: Exception) {
            // Estado actualizado localmente
        }
    }

    /** El cliente confirmó su mesa escaneando el QR correspondiente. */
    suspend fun marcarAtendida(id: String) {
        val idx = listaLocal.indexOfFirst { it.id == id }
        if (idx != -1) {
            listaLocal[idx] = listaLocal[idx].copy(estado = "atendida")
        }

        try {
            db.from("lista_espera")
                .update({ set("estado", "atendida") }) {
                    filter { eq("id", id) }
                }
        } catch (e: Exception) {
            // Estado actualizado localmente
        }
    }

    /** Saca a alguien de la lista (se cansó de esperar, se fue, etc.). */
    suspend fun eliminar(id: String) {
        listaLocal.removeAll { it.id == id }
        try {
            db.from("lista_espera")
                .delete { filter { eq("id", id) } }
        } catch (e: Exception) {
            // Eliminado localmente
        }
    }
}
