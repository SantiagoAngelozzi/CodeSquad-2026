package com.example.tfi.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Estados del ciclo de vida de un pedido.
 */
enum class EstadoPedido(val value: String) {
    PENDIENTE("pendiente"),
    CONFIRMADO("confirmado"),
    EN_PREPARACION("en_preparacion"),
    LISTO("listo"),
    ENTREGADO("entregado"),
    RECHAZADO("rechazado"),
    MODIFICADO("modificado"),
    CANCELADO("cancelado");

    companion object {
        fun fromValue(value: String): EstadoPedido =
            entries.firstOrNull { it.value == value } ?: PENDIENTE
    }
}

enum class EstadoSector(val value: String) {
    NO_APLICA("no_aplica"),
    PENDIENTE("pendiente"),
    EN_PREPARACION("en_preparacion"),
    LISTO("listo");

    companion object {
        fun fromValue(value: String): EstadoSector =
            entries.firstOrNull { it.value == value } ?: NO_APLICA
    }
}

object Sector {
    const val COCINA = "cocina"
    const val BAR = "bar"
}

/**
 * Mapea cada ítem individual dentro de un pedido en la tabla `public.pedido_items`.
 */
@Serializable
data class ItemPedido(
    val id: String = java.util.UUID.randomUUID().toString(),
    @SerialName("pedido_id") val pedidoId: String = "",
    @SerialName("producto_id") val productoId: String,
    @SerialName("tipo_producto") val tipoProducto: String, // "plato" o "bebida"
    val nombre: String,
    @SerialName("precio_unitario") val precioUnitario: Double,
    val cantidad: Int,
    val subtotal: Double
)

/**
 * Mapea un pedido completo en la tabla `public.pedidos`.
 */
@Serializable
data class Pedido(
    val id: String = java.util.UUID.randomUUID().toString(),
    @SerialName("mesa_id") val mesaId: String,
    @SerialName("numero_mesa") val numeroMesa: Int,
    @SerialName("cliente_id") val clienteId: String? = null,
    @SerialName("nombre_cliente") val nombreCliente: String,
    val estado: String = EstadoPedido.PENDIENTE.value,
    val total: Double = 0.0,
    @SerialName("tiempo_estimado_min") val tiempoEstimadoMin: Int = 0,
    @SerialName("motivo_rechazo") val motivoRechazo: String? = null,
    @SerialName("creado_en") val creadoEn: String? = null,
    @SerialName("estado_cocina") val estadoCocina: String = EstadoSector.NO_APLICA.value,
    @SerialName("estado_bar") val estadoBar: String = EstadoSector.NO_APLICA.value,
    @SerialName("recepcion_confirmada") val recepcionConfirmada: Boolean = false,
    @SerialName("lista_espera_id") val listaEsperaId: String? = null,
    val items: List<ItemPedido> = emptyList()
) {
    val estadoEnum: EstadoPedido get() = EstadoPedido.fromValue(estado)
    val esPendiente: Boolean get() = estadoEnum == EstadoPedido.PENDIENTE
    val esRechazado: Boolean get() = estadoEnum == EstadoPedido.RECHAZADO
    val esConfirmado: Boolean get() = estadoEnum == EstadoPedido.CONFIRMADO
    val estadoCocinaEnum: EstadoSector get() = EstadoSector.fromValue(estadoCocina)
    val estadoBarEnum: EstadoSector get() = EstadoSector.fromValue(estadoBar)
    val esListo: Boolean get() = estadoEnum == EstadoPedido.LISTO
    val esEntregado: Boolean get() = estadoEnum == EstadoPedido.ENTREGADO

    fun estadoSector(sector: String): EstadoSector =
        if (sector == Sector.COCINA) estadoCocinaEnum else estadoBarEnum

    fun conEstadoSector(sector: String, nuevo: EstadoSector): Pedido =
        if (sector == Sector.COCINA) copy(estadoCocina = nuevo.value) else copy(estadoBar = nuevo.value)

    fun estadoGlobalDerivado(): EstadoPedido {
        val activos = listOf(estadoCocinaEnum, estadoBarEnum).filter { it != EstadoSector.NO_APLICA }
        return when {
            activos.isEmpty() -> estadoEnum
            activos.all { it == EstadoSector.LISTO } -> EstadoPedido.LISTO
            activos.any { it == EstadoSector.EN_PREPARACION || it == EstadoSector.LISTO } -> EstadoPedido.EN_PREPARACION
            else -> EstadoPedido.CONFIRMADO
        }
    }

    /**
     * Formatea la fecha y hora de emisión del pedido en formato 'dd/MM/yyyy HH:mm' (Punto 16).
     */
    val fechaHoraFormateada: String
        get() {
            if (creadoEn.isNullOrBlank()) {
                val sdf = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
                return sdf.format(java.util.Date())
            }
            return try {
                val fecha = try {
                    java.time.Instant.parse(creadoEn).let { java.util.Date.from(it) }
                } catch (_: Exception) {
                    val limpia = creadoEn.replace(" ", "T")
                    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US).apply {
                        timeZone = java.util.TimeZone.getTimeZone("UTC")
                    }
                    sdf.parse(limpia.take(19))
                }
                if (fecha != null) {
                    java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(fecha)
                } else if (creadoEn.contains("T")) {
                    creadoEn.take(16).replace("T", " ")
                } else {
                    creadoEn.take(16)
                }
            } catch (_: Exception) {
                val sdf = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
                sdf.format(java.util.Date())
            }
        }
}
