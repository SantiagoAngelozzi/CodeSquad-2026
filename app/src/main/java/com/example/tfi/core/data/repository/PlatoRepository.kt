package com.example.tfi.core.data.repository

import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.Plato
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

/**
 * Repositorio para operaciones sobre la tabla `platos`.
 */
object PlatoRepository {

    private val db get() = SupabaseClient.client

    /** Obtiene todos los platos activos, ordenados por nombre. */
    suspend fun getActivos(): List<Plato> =
        db.from("platos")
            .select {
                filter { eq("activo", true) }
                order("nombre", Order.ASCENDING)
            }
            .decodeList()

    /** Obtiene todos los platos (activos e inactivos) para administración. */
    suspend fun getTodos(): List<Plato> =
        db.from("platos")
            .select { order("nombre", Order.ASCENDING) }
            .decodeList()

    /** Obtiene un plato por su ID. */
    suspend fun getPorId(id: String): Plato? =
        db.from("platos")
            .select { filter { eq("id", id) } }
            .decodeSingleOrNull()

    /** Verifica si ya existe un plato con ese nombre (para validar unicidad). */
    suspend fun existePorNombre(nombre: String, excludeId: String? = null): Boolean {
        val resultados = db.from("platos")
            .select { filter { ilike("nombre", nombre) } }
            .decodeList<Plato>()
        return if (excludeId != null)
            resultados.any { it.id != excludeId }
        else
            resultados.isNotEmpty()
    }

    /** Inserta un nuevo plato. */
    suspend fun insertar(plato: Plato): Plato =
        db.from("platos")
            .insert(plato) { select() }
            .decodeSingle()

    /** Actualiza un plato existente. */
    suspend fun actualizar(plato: Plato) {
        db.from("platos")
            .update({
                set("nombre", plato.nombre)
                set("descripcion", plato.descripcion)
                set("tiempo_elaboracion_min", plato.tiempoElaboracionMin)
                set("precio", plato.precio)
                set("foto1_url", plato.foto1Url)
                set("foto2_url", plato.foto2Url)
                set("foto3_url", plato.foto3Url)
                set("activo", plato.activo)
            }) { filter { eq("id", plato.id) } }
    }

    /** Desactiva (baja lógica) un plato. */
    suspend fun desactivar(id: String) {
        db.from("platos")
            .update({ set("activo", false) }) {
                filter { eq("id", id) }
            }
    }

    /** Elimina físicamente un plato. Usar solo si no tiene consumos asociados. */
    suspend fun eliminar(id: String) {
        db.from("platos")
            .delete { filter { eq("id", id) } }
    }
}
