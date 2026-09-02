package com.example.tfi.core.data.repository

import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.Perfil
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

/**
 * Repositorio para operaciones sobre la tabla `perfiles`.
 * Maneja empleados y clientes.
 */
object PerfilRepository {

    private val db get() = SupabaseClient.client

    /** Obtiene todos los perfiles con el rol especificado. */
    suspend fun getPorRol(rol: String): List<Perfil> =
        db.from("perfiles")
            .select {
                filter { eq("rol", rol) }
                order("apellidos", Order.ASCENDING)
            }
            .decodeList()

    /** Obtiene todos los empleados (cualquier rol que no sea cliente). */
    suspend fun getEmpleados(): List<Perfil> {
        // Excluye los dos roles de cliente
        val todos = db.from("perfiles")
            .select { order("apellidos", Order.ASCENDING) }
            .decodeList<Perfil>()
        return todos.filter { it.esEmpleado }
    }

    /** Obtiene todos los clientes registrados. */
    suspend fun getClientes(): List<Perfil> {
        val todos = db.from("perfiles")
            .select { order("apellidos", Order.ASCENDING) }
            .decodeList<Perfil>()
        return todos.filter { it.esCliente }
    }

    /** Obtiene un perfil por su email (para login sin auth). */
    suspend fun getPorEmail(email: String): Perfil? =
        db.from("perfiles")
            .select { filter { eq("email", email) } }
            .decodeSingleOrNull()

    /** Obtiene un perfil por su ID. */
    suspend fun getPorId(id: String): Perfil? =
        db.from("perfiles")
            .select { filter { eq("id", id) } }
            .decodeSingleOrNull()

    /** Inserta un nuevo perfil (registro de cliente). */
    suspend fun insertar(perfil: Perfil): Perfil =
        db.from("perfiles")
            .insert(perfil) { select() }
            .decodeSingle()

    /** Actualiza el estado de un cliente (aprobado / rechazado). */
    suspend fun actualizarEstado(id: String, nuevoEstado: String) {
        db.from("perfiles")
            .update({ set("estado", nuevoEstado) }) {
                filter { eq("id", id) }
            }
    }

    /** Elimina un perfil por ID. */
    suspend fun eliminar(id: String) {
        db.from("perfiles")
            .delete { filter { eq("id", id) } }
    }
}
