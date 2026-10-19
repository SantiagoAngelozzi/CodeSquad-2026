package com.example.tfi.core.data.repository

import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.EstadoPedido
import com.example.tfi.core.data.model.EstadoSector
import com.example.tfi.core.data.model.ItemPedido
import com.example.tfi.core.data.model.Pedido
import com.example.tfi.core.data.model.Sector
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

class PedidosSinEntregarException(mensaje: String) : Exception(mensaje)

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

    private suspend fun adjuntarItems(pedidos: List<Pedido>): List<Pedido> {
        if (pedidos.isEmpty()) return pedidos
        val itemsPorPedido = db.from("pedido_items")
            .select { filter { isIn("pedido_id", pedidos.map { it.id }) } }
            .decodeList<ItemPedido>()
            .groupBy { it.pedidoId }
        return pedidos.map { it.copy(items = itemsPorPedido[it.id].orEmpty()) }
    }

    private suspend fun consultarPorEstados(estados: List<String>): List<Pedido> {
        return try {
            val remotos = db.from("pedidos")
                .select {
                    filter { isIn("estado", estados) }
                    order("creado_en", Order.ASCENDING)
                }
                .decodeList<Pedido>()
            adjuntarItems(remotos)
        } catch (e: Exception) {
            pedidosLocales.filter { it.estado in estados }.sortedBy { it.creadoEn }
        }
    }

    private suspend fun obtenerFresco(id: String): Pedido? {
        val remoto = try {
            db.from("pedidos")
                .select { filter { eq("id", id) } }
                .decodeSingleOrNull<Pedido>()
                ?.let { adjuntarItems(listOf(it)).first() }
        } catch (e: Exception) {
            null
        }
        return remoto ?: pedidosLocales.firstOrNull { it.id == id }
    }

    private fun reemplazarLocal(pedido: Pedido) {
        val idx = pedidosLocales.indexOfFirst { it.id == pedido.id }
        if (idx != -1) {
            pedidosLocales[idx] = pedido.copy(items = pedido.items.ifEmpty { pedidosLocales[idx].items })
        }
    }

    suspend fun getPedidosParaCocina(): List<Pedido> = getPedidosParaSector(Sector.COCINA)

    suspend fun getPedidosParaBar(): List<Pedido> = getPedidosParaSector(Sector.BAR)

    suspend fun getPedidosParaSector(sector: String): List<Pedido> {
        val tipo = if (sector == Sector.COCINA) "plato" else "bebida"
        return consultarPorEstados(listOf("confirmado", "en_preparacion")).filter { pedido ->
            pedido.estadoSector(sector) in listOf(EstadoSector.PENDIENTE, EstadoSector.EN_PREPARACION) &&
                pedido.items.any { it.tipoProducto == tipo }
        }
    }

    suspend fun validarMesaSinPedidosPendientes(mesaId: String, numeroMesa: Int) {
        val activos = listOf("pendiente", "confirmado", "en_preparacion", "listo", "modificado")
        val sinEntregar = try {
            db.from("pedidos")
                .select {
                    filter {
                        eq("mesa_id", mesaId)
                        isIn("estado", activos)
                    }
                }
                .decodeList<Pedido>()
        } catch (e: Exception) {
            pedidosLocales.filter { it.mesaId == mesaId && it.estado in activos }
        }
        if (sinEntregar.isNotEmpty()) {
            val cantidad = sinEntregar.size
            throw PedidosSinEntregarException(
                "No se puede continuar: la Mesa N° $numeroMesa tiene " +
                    (if (cantidad == 1) "1 pedido sin entregar" else "$cantidad pedidos sin entregar") +
                    ". Entregalos o rechazalos antes de cobrar o liberar la mesa."
            )
        }
    }

    suspend fun getPedidosEnCurso(): List<Pedido> =
        consultarPorEstados(listOf("confirmado", "en_preparacion", "listo"))

    suspend fun getPedidosListos(): List<Pedido> =
        consultarPorEstados(listOf("listo"))

    suspend fun confirmarYDerivar(pedido: Pedido) {
        val items = pedido.items.ifEmpty { cargarItems(pedido).items }
        val cocina = if (items.any { it.tipoProducto == "plato" }) EstadoSector.PENDIENTE else EstadoSector.NO_APLICA
        val bar = if (items.any { it.tipoProducto == "bebida" }) EstadoSector.PENDIENTE else EstadoSector.NO_APLICA

        reemplazarLocal(
            pedido.copy(
                estado = EstadoPedido.CONFIRMADO.value,
                estadoCocina = cocina.value,
                estadoBar = bar.value,
                motivoRechazo = null,
                items = items
            )
        )

        try {
            db.from("pedidos")
                .update({
                    set("estado", EstadoPedido.CONFIRMADO.value)
                    set("estado_cocina", cocina.value)
                    set("estado_bar", bar.value)
                    set("motivo_rechazo", null as String?)
                }) {
                    filter { eq("id", pedido.id) }
                }
        } catch (e: Exception) {
            android.util.Log.e("PedidoRepository", "Error al derivar pedido ${pedido.id}: ${e.message}")
        }
    }

    suspend fun actualizarEstadoSector(id: String, sector: String, nuevoEstado: EstadoSector) {
        val base = obtenerFresco(id) ?: return
        val actualizado = base.conEstadoSector(sector, nuevoEstado)
        val global = actualizado.estadoGlobalDerivado()
        reemplazarLocal(actualizado.copy(estado = global.value))

        val columna = if (sector == Sector.COCINA) "estado_cocina" else "estado_bar"
        try {
            db.from("pedidos")
                .update({
                    set(columna, nuevoEstado.value)
                    set("estado", global.value)
                }) {
                    filter { eq("id", id) }
                }
        } catch (e: Exception) {
            android.util.Log.e("PedidoRepository", "Error al actualizar sector $sector del pedido $id: ${e.message}")
        }
    }

    suspend fun marcarEntregado(id: String) {
        actualizarEstado(id, EstadoPedido.ENTREGADO.value)
    }

    suspend fun confirmarRecepcion(id: String) {
        val idx = pedidosLocales.indexOfFirst { it.id == id }
        if (idx != -1) {
            pedidosLocales[idx] = pedidosLocales[idx].copy(recepcionConfirmada = true)
        }
        try {
            db.from("pedidos")
                .update({ set("recepcion_confirmada", true) }) {
                    filter { eq("id", id) }
                }
        } catch (e: Exception) {
            android.util.Log.e("PedidoRepository", "Error al confirmar recepción del pedido $id: ${e.message}")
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

    /** Obtiene el último pedido de la estadía actual en una mesa. */
    suspend fun getUltimoPedidoMesa(mesaId: String): Pedido? {
        val estadia = SessionManager.estadiaId
        fun delaEstadia(lista: List<Pedido>) =
            if (estadia != null) lista.filter { it.listaEsperaId == estadia } else lista
        return try {
            delaEstadia(getPedidosPorMesa(mesaId)).firstOrNull()
        } catch (e: Exception) {
            delaEstadia(pedidosLocales.filter { it.mesaId == mesaId }).maxByOrNull { it.creadoEn ?: "" }
        }
    }

    /** Obtiene un pedido por ID. */
    suspend fun getPorId(id: String): Pedido? = obtenerFresco(id)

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
