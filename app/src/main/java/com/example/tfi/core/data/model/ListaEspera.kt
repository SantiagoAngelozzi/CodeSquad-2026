package com.example.tfi.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Estado de una entrada en la lista de espera.
 */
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
 * Mapea la tabla `public.lista_espera` de Supabase.
 * Un cliente (anónimo o registrado) que escanea el QR de ingreso
 * queda acá hasta que el metre le asigna una mesa.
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
    @SerialName("creado_en") val creadoEn: String? = null
) {
    val estadoEnum: EstadoEspera get() = EstadoEspera.fromValue(estado)
}
