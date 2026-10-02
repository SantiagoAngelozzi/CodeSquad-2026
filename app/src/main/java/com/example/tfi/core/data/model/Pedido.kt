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
    val items: List<ItemPedido> = emptyList()
) {
    val estadoEnum: EstadoPedido get() = EstadoPedido.fromValue(estado)
    val esPendiente: Boolean get() = estadoEnum == EstadoPedido.PENDIENTE
    val esRechazado: Boolean get() = estadoEnum == EstadoPedido.RECHAZADO
    val esConfirmado: Boolean get() = estadoEnum == EstadoPedido.CONFIRMADO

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
