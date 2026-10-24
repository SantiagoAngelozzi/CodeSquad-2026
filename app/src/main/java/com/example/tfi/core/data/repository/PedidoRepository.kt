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
        consultarPorEstados(listOf("confirmado", "en_preparacion", "listo")).map { repararSiHaceFalta(it) }

    suspend fun getPedidosListos(): List<Pedido> =
        getPedidosEnCurso().filter { it.esListo }

    /** Un estado general que no coincide con el de los sectores se corrige en la base (ej: cocina y bar marcaron a la vez) */
    private suspend fun repararSiHaceFalta(pedido: Pedido): Pedido {
        val derivado = pedido.estadoGlobalDerivado()
        if (derivado == pedido.estadoEnum) return pedido
        return try {
            db.from("pedidos")
                .update({ set("estado", derivado.value) }) {
                    filter { eq("id", pedido.id) }
                }
            pedido.copy(estado = derivado.value).also { reemplazarLocal(it) }
        } catch (e: Exception) {
            android.util.Log.e("PedidoRepository", "No se pudo corregir el estado del pedido ${pedido.id}: ${e.message}")
            pedido
        }
    }

    private suspend fun obtenerRemoto(id: String): Pedido =
        db.from("pedidos")
            .select { filter { eq("id", id) } }
            .decodeSingleOrNull<Pedido>()
            ?: throw IllegalStateException("El pedido ya no existe.")

    suspend fun confirmarYDerivar(pedido: Pedido) {
        val items = pedido.items.ifEmpty { cargarItems(pedido).items }
        val cocina = if (items.any { it.tipoProducto == "plato" }) EstadoSector.PENDIENTE else EstadoSector.NO_APLICA
        val bar = if (items.any { it.tipoProducto == "bebida" }) EstadoSector.PENDIENTE else EstadoSector.NO_APLICA

        // Primero la base: si falla, el error llega a la pantalla y ningún dispositivo ve un cambio que no existe
        db.from("pedidos")
            .update({
                set("estado", EstadoPedido.CONFIRMADO.value)
                set("estado_cocina", cocina.value)
                set("estado_bar", bar.value)
                set("motivo_rechazo", null as String?)
            }) {
                filter { eq("id", pedido.id) }
            }

        reemplazarLocal(
            pedido.copy(
                estado = EstadoPedido.CONFIRMADO.value,
                estadoCocina = cocina.value,
                estadoBar = bar.value,
                motivoRechazo = null,
                items = items
            )
        )
    }

    suspend fun actualizarEstadoSector(id: String, sector: String, nuevoEstado: EstadoSector) {
        val base = obtenerRemoto(id)
        val actualizado = base.conEstadoSector(sector, nuevoEstado)
        val global = actualizado.estadoGlobalDerivado()

        val columna = if (sector == Sector.COCINA) "estado_cocina" else "estado_bar"
        db.from("pedidos")
            .update({
                set(columna, nuevoEstado.value)
                set("estado", global.value)
            }) {
                filter { eq("id", id) }
            }
        reemplazarLocal(actualizado.copy(estado = global.value))

        // Si el otro sector escribió al mismo tiempo, el estado general pudo calcularse con datos viejos
        repararSiHaceFalta(obtenerRemoto(id))
    }

    suspend fun marcarEntregado(id: String) {
        actualizarEstado(id, EstadoPedido.ENTREGADO.value)
    }

    suspend fun confirmarRecepcion(id: String) {
        db.from("pedidos")
            .update({ set("recepcion_confirmada", true) }) {
                filter { eq("id", id) }
            }
        val idx = pedidosLocales.indexOfFirst { it.id == id }
        if (idx != -1) {
            pedidosLocales[idx] = pedidosLocales[idx].copy(recepcionConfirmada = true)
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

    /** Pedidos de la estadía actual en una mesa, del más nuevo al más viejo. Sin estadía no hay pedidos propios. */
    suspend fun getPedidosEstadia(mesaId: String): List<Pedido> {
        val estadia = SessionManager.estadiaId ?: return emptyList()
        return getPedidosPorMesa(mesaId).filter { it.listaEsperaId == estadia }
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

        // Si Supabase rechaza el pedido NO se devuelve la copia local: el mozo nunca lo vería
        // y el cliente creería que se envió. Se propaga el error para mostrarlo en pantalla.
        val pedidoCreado = try {
            db.from("pedidos")
                .insert(pedidoConFecha.copy(items = emptyList())) { select() }
                .decodeSingle<Pedido>()
        } catch (e: Exception) {
            android.util.Log.e("PedidoRepository", "No se pudo insertar el pedido: ${e.message}", e)
            throw Exception("No pudimos enviar tu pedido al mozo. Revisá tu conexión e intentá de nuevo.", e)
        }

        val creadoCompleto = if (pedidoConFecha.items.isNotEmpty()) {
            val itemsConPedidoId = pedidoConFecha.items.map { it.copy(pedidoId = pedidoCreado.id) }
            try {
                db.from("pedido_items").insert(itemsConPedidoId)
            } catch (e: Exception) {
                android.util.Log.e("PedidoRepository", "No se pudieron insertar los ítems: ${e.message}", e)
                // Evita dejar en la base un pedido sin productos
                try {
                    db.from("pedidos").delete { filter { eq("id", pedidoCreado.id) } }
                } catch (_: Exception) { }
                throw Exception("No pudimos enviar los productos de tu pedido. Intentá de nuevo.", e)
            }
            pedidoCreado.copy(items = itemsConPedidoId)
        } else {
            pedidoCreado
        }

        pedidosLocales.removeAll { it.id == creadoCompleto.id }
        pedidosLocales.add(creadoCompleto)
        return creadoCompleto
    }

    /** Actualiza el estado de un pedido (confirmado, rechazado, etc.) */
    suspend fun actualizarEstado(id: String, nuevoEstado: String, motivoRechazo: String? = null) {
        db.from("pedidos")
            .update({
                set("estado", nuevoEstado)
                set("motivo_rechazo", motivoRechazo)
            }) {
                filter { eq("id", id) }
            }

        val idx = pedidosLocales.indexOfFirst { it.id == id }
        if (idx != -1) {
            pedidosLocales[idx] = pedidosLocales[idx].copy(
                estado = nuevoEstado,
                motivoRechazo = motivoRechazo
            )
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
