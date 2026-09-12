package com.example.tfi.core.data.repository

import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.Bebida
import com.example.tfi.core.data.model.Plato
import io.github.jan.supabase.postgrest.from

object ProductRepository {
    private val db get() = SupabaseClient.client

    // ==========================================
    // PLATOS
    // ==========================================

    suspend fun existePlatoPorNombre(nombre: String): Boolean {
        val result = db.from("platos")
            .select { filter { eq("nombre", nombre) } }
            .decodeList<Plato>()
        return result.isNotEmpty()
    }

    suspend fun insertarPlato(plato: Plato): Plato {
        return db.from("platos")
            .insert(plato) { select() }
            .decodeSingle()
    }

    // ==========================================
    // BEBIDAS
    // ==========================================

    suspend fun existeBebidaPorNombre(nombre: String): Boolean {
        val result = db.from("bebidas")
            .select { filter { eq("nombre", nombre) } }
            .decodeList<Bebida>()
        return result.isNotEmpty()
    }

    suspend fun insertarBebida(bebida: Bebida): Bebida {
        return db.from("bebidas")
            .insert(bebida) { select() }
            .decodeSingle()
    }
}
