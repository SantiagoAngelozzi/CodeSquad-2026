package com.example.tfi.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class EstadoEspera(val value: String) {
    ESPERANDO("esperando"),
    ASIGNADA("asignada"),
    ATENDIDA("atendida"),
    CANCELADA("cancelada");

    companion object {
        fun fromValue(value: String): EstadoEspera =
            entries.firstOrNull { it.value == value } ?: ESPERANDO
    }
}

/**
 * Mapea la tabla `public.lista_espera`. Representa una estadía completa
 * del cliente: desde que se anuncia hasta que paga la cuenta.
 */
@Serializable
data class ListaEspera(
    val id: String = java.util.UUID.randomUUID().toString(),
    val nombre: String,
    @SerialName("foto_url") val fotoUrl: String? = null,
    @SerialName("es_anonimo") val esAnonimo: Boolean = true,
    @SerialName("perfil_id") val perfilId: String? = null,
    val estado: String = "esperando",
    @SerialName("mesa_id") val mesaId: String? = null,
    @SerialName("propina_pct") val propinaPct: Int? = null,
    @SerialName("descuento_juego_pct") val descuentoJuegoPct: Int = 0,
    @SerialName("pago_solicitado") val pagoSolicitado: Boolean = false,
    @SerialName("creado_en") val creadoEn: String? = null
) {
    val estadoEnum: EstadoEspera get() = EstadoEspera.fromValue(estado)
}