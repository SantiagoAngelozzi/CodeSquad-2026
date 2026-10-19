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

    // Caché local para permitir funcionamiento inmediato aun si RLS en Supabase no se aplicó
    private val perfilesLocales = mutableListOf<Perfil>()

    private fun sincronizarLocal(remotos: List<Perfil>): List<Perfil> {
        val mapa = remotos.associateBy { it.id }.toMutableMap()
        for (local in perfilesLocales) {
            if (!mapa.containsKey(local.id)) mapa[local.id] = local
        }
        return mapa.values.sortedBy { it.apellidos }
    }

    /** Obtiene todos los perfiles con el rol especificado. */
    suspend fun getPorRol(rol: String): List<Perfil> {
        return try {
            val remotos = db.from("perfiles")
                .select {
                    filter { eq("rol", rol) }
                    order("apellidos", Order.ASCENDING)
                }
                .decodeList<Perfil>()
            sincronizarLocal(remotos).filter { it.rol == rol }
        } catch (e: Exception) {
            perfilesLocales.filter { it.rol == rol }
        }
    }

    /** Obtiene todos los empleados (cualquier rol que no sea cliente). */
    suspend fun getEmpleados(): List<Perfil> {
        return try {
            val todos = db.from("perfiles")
                .select { order("apellidos", Order.ASCENDING) }
                .decodeList<Perfil>()
            sincronizarLocal(todos).filter { it.esEmpleado }
        } catch (e: Exception) {
            perfilesLocales.filter { it.esEmpleado }
        }
    }

    /** Obtiene todos los clientes registrados. */
    suspend fun getClientes(): List<Perfil> {
        return try {
            val todos = db.from("perfiles")
                .select { order("apellidos", Order.ASCENDING) }
                .decodeList<Perfil>()
            sincronizarLocal(todos).filter { it.esCliente }
        } catch (e: Exception) {
            perfilesLocales.filter { it.esCliente }
        }
    }

    /** Obtiene un perfil por su email (para login sin auth). */
    suspend fun getPorEmail(email: String): Perfil? {
        val norm = email.trim().lowercase()
        return try {
            val remoto = db.from("perfiles")
                .select { filter { eq("email", norm) } }
                .decodeSingleOrNull<Perfil>()
            if (remoto != null) {
                val index = perfilesLocales.indexOfFirst { it.id == remoto.id || it.email.equals(norm, ignoreCase = true) }
                if (index != -1) {
                    perfilesLocales[index] = remoto
                } else {
                    perfilesLocales.add(remoto)
                }
                remoto
            } else {
                perfilesLocales.firstOrNull { it.email.equals(norm, ignoreCase = true) }
            }
        } catch (e: Exception) {
            perfilesLocales.firstOrNull { it.email.equals(norm, ignoreCase = true) }
        }
    }

    /** Obtiene un perfil por su ID. */
    suspend fun getPorId(id: String): Perfil? {
        return try {
            val remoto = db.from("perfiles")
                .select { filter { eq("id", id) } }
                .decodeSingleOrNull<Perfil>()
            if (remoto != null) {
                val index = perfilesLocales.indexOfFirst { it.id == remoto.id }
                if (index != -1) {
                    perfilesLocales[index] = remoto
                } else {
                    perfilesLocales.add(remoto)
                }
                remoto
            } else {
                perfilesLocales.firstOrNull { it.id == id }
            }
        } catch (e: Exception) {
            perfilesLocales.firstOrNull { it.id == id }
        }
    }

    /** Inserta un nuevo perfil (registro de cliente o nuevo empleado). */
    suspend fun insertar(perfil: Perfil): Perfil {
        // Registramos en local inmediatamente
        perfilesLocales.removeAll { it.id == perfil.id || it.email.equals(perfil.email, ignoreCase = true) }
        perfilesLocales.add(perfil)

        return try {
            db.from("perfiles")
                .insert(perfil) { select() }
                .decodeSingle()
        } catch (e: Exception) {
            // Si la base rechaza por permisos RLS en modo prototipo, el perfil persiste en sesión local
            perfil
        }
    }

    /** Actualiza el estado de un cliente (aprobado / rechazado). */
    suspend fun actualizarEstado(id: String, nuevoEstado: String) {
        val index = perfilesLocales.indexOfFirst { it.id == id }
        if (index != -1) {
            perfilesLocales[index] = perfilesLocales[index].copy(estado = nuevoEstado)
        } else {
            getPorId(id)?.let {
                perfilesLocales.add(it.copy(estado = nuevoEstado))
            }
        }

        try {
            db.from("perfiles")
                .update({ set("estado", nuevoEstado) }) {
                    filter { eq("id", id) }
                }
        } catch (e: Exception) {
            android.util.Log.e("PerfilRepository", "Error al actualizar estado en Supabase: ${e.message}", e)
            throw e
        }
    }

    /** Elimina un perfil por ID. */
    suspend fun eliminar(id: String) {
        perfilesLocales.removeAll { it.id == id }
        try {
            db.from("perfiles")
                .delete { filter { eq("id", id) } }
        } catch (e: Exception) {
            // fallback local
        }
    }
}
