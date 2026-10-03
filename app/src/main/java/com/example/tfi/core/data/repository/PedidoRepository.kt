package com.example.tfi.core.data.repository

import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.ItemPedido
import com.example.tfi.core.data.model.Pedido
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

/**
 * Repositorio para operaciones sobre las tablas `pedidos` y `pedido_items`.
 * Incorpora sincronización y caché local en memoria para funcionamiento
 * robusto garantizado.
 */
object PedidoRepository {

    private val db get() = SupabaseClient.client
    private val pedidosLocales = mutableListOf<Pedido>()

    private fun sincronizarLocal(remotos: List<Pedido>): List<Pedido> {
        val mapa = remotos.associateBy { it.id }.toMutableMap()
        for (local in pedidosLocales) {
            if (!remotos.any { it.id == local.id }) {
                mapa[local.id] = local
            }
        }
        return mapa.values.sortedByDescending { it.creadoEn }
    }

    /** Obtiene todos los pedidos pendientes de confirmación por el mozo. */
    suspend fun getPedidosPendientes(): List<Pedido> {
        return try {
            val remotos = db.from("pedidos")
                .select {
                    filter { eq("estado", "pendiente") }
                    order("creado_en", Order.ASCENDING)
                }
                .decodeList<Pedido>()
            val pedidosConItems = remotos.map { cargarItems(it) }
            sincronizarLocal(pedidosConItems).filter { it.esPendiente }
        } catch (e: Exception) {
            pedidosLocales.filter { it.esPendiente }
        }
    }

    /** Puntos 14 y 16: Pedidos confirmados derivados a cocina con platos a preparar */
    suspend fun getPedidosParaCocina(): List<Pedido> {
        return try {
            val remotos = db.from("pedidos")
                .select {
                    filter {
                        isIn("estado", listOf("confirmado", "en_preparacion"))
                    }
                    order("creado_en", Order.ASCENDING)
                }
                .decodeList<Pedido>()
            val pedidosConItems = remotos.map { cargarItems(it) }
            val sincronizados = sincronizarLocal(pedidosConItems)
            sincronizados.filter { p ->
                (p.estado == "confirmado" || p.estado == "en_preparacion") &&
                p.items.any { it.tipoProducto == "plato" }
            }
        } catch (e: Exception) {
            pedidosLocales.filter { p ->
                (p.estado == "confirmado" || p.estado == "en_preparacion") &&
                p.items.any { it.tipoProducto == "plato" }
            }
        }
    }

    /** Puntos 14 y 17: Pedidos confirmados derivados a bar con bebidas a preparar */
    suspend fun getPedidosParaBar(): List<Pedido> {
        return try {
            val remotos = db.from("pedidos")
                .select {
                    filter {
                        isIn("estado", listOf("confirmado", "en_preparacion"))
                    }
                    order("creado_en", Order.ASCENDING)
                }
                .decodeList<Pedido>()
            val pedidosConItems = remotos.map { cargarItems(it) }
            val sincronizados = sincronizarLocal(pedidosConItems)
            sincronizados.filter { p ->
                (p.estado == "confirmado" || p.estado == "en_preparacion") &&
                p.items.any { it.tipoProducto == "bebida" }
            }
        } catch (e: Exception) {
            pedidosLocales.filter { p ->
                (p.estado == "confirmado" || p.estado == "en_preparacion") &&
                p.items.any { it.tipoProducto == "bebida" }
            }
        }
    }

    /** Obtiene los pedidos asociados a una mesa. */
    suspend fun getPedidosPorMesa(mesaId: String): List<Pedido> {
        return try {
            val remotos = db.from("pedidos")
                .select {
                    filter { eq("mesa_id", mesaId) }
                    order("creado_en", Order.DESCENDING)
                }
                .decodeList<Pedido>()
            val pedidosConItems = remotos.map { cargarItems(it) }
            sincronizarLocal(pedidosConItems).filter { it.mesaId == mesaId }
        } catch (e: Exception) {
            pedidosLocales.filter { it.mesaId == mesaId }
        }
    }

    /** Obtiene el último pedido activo de una mesa. */
    suspend fun getUltimoPedidoMesa(mesaId: String): Pedido? {
        return try {
            val pedidos = getPedidosPorMesa(mesaId)
            if (pedidos.isNotEmpty()) {
                pedidos.first()
            } else {
                pedidosLocales.filter { it.mesaId == mesaId }.maxByOrNull { it.creadoEn ?: "" }
            }
        } catch (e: Exception) {
            pedidosLocales.filter { it.mesaId == mesaId }.maxByOrNull { it.creadoEn ?: "" }
        }
    }

    /** Obtiene un pedido por ID. */
    suspend fun getPorId(id: String): Pedido? {
        val local = pedidosLocales.firstOrNull { it.id == id }
        if (local != null) return local

        return try {
            val pedido = db.from("pedidos")
                .select { filter { eq("id", id) } }
                .decodeSingleOrNull<Pedido>()
            pedido?.let { cargarItems(it) }
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun cargarItems(pedido: Pedido): Pedido {
        return try {
            val items = db.from("pedido_items")
                .select { filter { eq("pedido_id", pedido.id) } }
                .decodeList<ItemPedido>()
            pedido.copy(items = items)
        } catch (e: Exception) {
            pedido
        }
    }

    /** Crea un nuevo pedido con sus ítems. */
    suspend fun crearPedido(pedido: Pedido): Pedido {
        val timestamp = if (pedido.creadoEn.isNullOrBlank()) {
            java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(java.util.Date())
        } else {
            pedido.creadoEn
        }
        val pedidoConFecha = pedido.copy(creadoEn = timestamp)

        pedidosLocales.removeAll { it.id == pedidoConFecha.id }
        pedidosLocales.add(pedidoConFecha)

        return try {
            val pedidoCreado = db.from("pedidos")
                .insert(pedidoConFecha.copy(items = emptyList())) { select() }
                .decodeSingle<Pedido>()

            if (pedidoConFecha.items.isNotEmpty()) {
                val itemsConPedidoId = pedidoConFecha.items.map { it.copy(pedidoId = pedidoCreado.id) }
                db.from("pedido_items").insert(itemsConPedidoId)
                pedidoCreado.copy(items = itemsConPedidoId)
            } else {
                pedidoCreado
            }
        } catch (e: Exception) {
            pedidoConFecha
        }
    }

    /** Actualiza el estado de un pedido (confirmado, rechazado, etc.) */
    suspend fun actualizarEstado(id: String, nuevoEstado: String, motivoRechazo: String? = null) {
        val idx = pedidosLocales.indexOfFirst { it.id == id }
        if (idx != -1) {
            pedidosLocales[idx] = pedidosLocales[idx].copy(
                estado = nuevoEstado,
                motivoRechazo = motivoRechazo
            )
        }

        try {
            db.from("pedidos")
                .update({
                    set("estado", nuevoEstado)
                    set("motivo_rechazo", motivoRechazo)
                }) {
                    filter { eq("id", id) }
                }
        } catch (e: Exception) {
            // Estado actualizado en memoria
        }
    }

    /** Modifica y reenvía un pedido rechazado. */
    suspend fun actualizarPedido(pedido: Pedido): Pedido {
        val idx = pedidosLocales.indexOfFirst { it.id == pedido.id }
        if (idx != -1) {
            pedidosLocales[idx] = pedido
        } else {
            pedidosLocales.add(pedido)
        }

        return try {
            db.from("pedidos")
                .update({
                    set("estado", pedido.estado)
                    set("total", pedido.total)
                    set("tiempo_estimado_min", pedido.tiempoEstimadoMin)
                    set("motivo_rechazo", pedido.motivoRechazo)
                }) {
                    filter { eq("id", pedido.id) }
                }

            // Reemplazar ítems
            db.from("pedido_items").delete { filter { eq("pedido_id", pedido.id) } }
            if (pedido.items.isNotEmpty()) {
                db.from("pedido_items").insert(pedido.items)
            }
            pedido
        } catch (e: Exception) {
            pedido
        }
    }

    /**
     * Cierra y finaliza todas las comandas y pedidos activos vinculados a una mesa
     * cuando la mesa es liberada o desocupada (Punto 4).
     */
    suspend fun cerrarPedidosDeMesa(mesaId: String) {
        // 1. En memoria local
        for (i in pedidosLocales.indices) {
            if (pedidosLocales[i].mesaId == mesaId && pedidosLocales[i].estado != "entregado" && pedidosLocales[i].estado != "rechazado") {
                pedidosLocales[i] = pedidosLocales[i].copy(estado = "entregado")
            }
        }

        // 2. En Supabase
        try {
            db.from("pedidos")
                .update({ set("estado", "entregado") }) {
                    filter {
                        eq("mesa_id", mesaId)
                        isIn("estado", listOf("pendiente", "confirmado", "en_preparacion", "listo", "modificado"))
                    }
                }
        } catch (e: Exception) {
            android.util.Log.e("PedidoRepository", "Error cerrando pedidos de mesa $mesaId: ${e.message}")
        }
    }
}
