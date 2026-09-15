package com.example.tfi.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Tipo de mesa.
 * Valores exactos del tipo USER-DEFINED `tipo_mesa` en Supabase.
 */
enum class TipoMesa(val value: String) {
    ESTANDAR("estandar"),
    VIP("vip"),
    MOVILIDAD_REDUCIDA("movilidad_reducida");

    companion object {
        fun fromValue(value: String): TipoMesa =
            entries.firstOrNull { it.value == value } ?: ESTANDAR
    }
}

/**
 * Disponibilidad de la mesa, mapeado al tipo USER-DEFINED `estado_mesa` de Supabase.
 */
enum class EstadoMesa(val value: String) {
    LIBRE("libre"),
    OCUPADA("ocupada"),
    RESERVADA("reservada");

    companion object {
        fun fromValue(value: String): EstadoMesa =
            entries.firstOrNull { it.value == value } ?: LIBRE
    }
}

/**
 * Mapea la tabla `public.mesas` de Supabase.
 */
@Serializable
data class Mesa(
    val id: String = java.util.UUID.randomUUID().toString(),
    val numero: Int,
    @SerialName("cantidad_comensales") val cantidadComensales: Int,
    val tipo: String,
    val disponibilidad: String,
    @SerialName("foto_url") val fotoUrl: String? = null,
    @SerialName("codigo_qr") val codigoQr: String,
    @SerialName("creado_en") val creadoEn: String? = null
) {
    val tipoEnum: TipoMesa get() = TipoMesa.fromValue(tipo)
    val estadoEnum: EstadoMesa get() = EstadoMesa.fromValue(disponibilidad)
    val estaLibre: Boolean get() = estadoEnum == EstadoMesa.LIBRE
}
