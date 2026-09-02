package com.example.tfi.core.data.repository

import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.Bebida
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

/**
 * Repositorio para operaciones sobre la tabla `bebidas`.
 */
object BebidaRepository {

    private val db get() = SupabaseClient.client

    /** Obtiene todas las bebidas activas, ordenadas por nombre. */
    suspend fun getActivas(): List<Bebida> =
        db.from("bebidas")
            .select {
                filter { eq("activo", true) }
                order("nombre", Order.ASCENDING)
            }
            .decodeList()

    /** Obtiene todas las bebidas (activas e inactivas) para administración. */
    suspend fun getTodas(): List<Bebida> =
        db.from("bebidas")
            .select { order("nombre", Order.ASCENDING) }
            .decodeList()

    /** Verifica si ya existe una bebida con ese nombre. */
    suspend fun existePorNombre(nombre: String, excludeId: String? = null): Boolean {
        val resultados = db.from("bebidas")
            .select { filter { ilike("nombre", nombre) } }
            .decodeList<Bebida>()
        return if (excludeId != null)
            resultados.any { it.id != excludeId }
        else
            resultados.isNotEmpty()
    }

    /** Inserta una nueva bebida. */
    suspend fun insertar(bebida: Bebida): Bebida =
        db.from("bebidas")
            .insert(bebida) { select() }
            .decodeSingle()

    /** Actualiza una bebida existente. */
    suspend fun actualizar(bebida: Bebida) {
        db.from("bebidas")
            .update({
                set("nombre", bebida.nombre)
                set("descripcion", bebida.descripcion)
                set("tiempo_elaboracion_min", bebida.tiempoElaboracionMin)
                set("precio", bebida.precio)
                set("foto1_url", bebida.foto1Url)
                set("foto2_url", bebida.foto2Url)
                set("foto3_url", bebida.foto3Url)
                set("activo", bebida.activo)
            }) { filter { eq("id", bebida.id) } }
    }

    /** Desactiva (baja lógica) una bebida. */
    suspend fun desactivar(id: String) {
        db.from("bebidas")
            .update({ set("activo", false) }) {
                filter { eq("id", id) }
            }
    }

    /** Elimina físicamente una bebida. */
    suspend fun eliminar(id: String) {
        db.from("bebidas")
            .delete { filter { eq("id", id) } }
    }
}
