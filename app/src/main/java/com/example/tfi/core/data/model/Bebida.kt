package com.example.tfi.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Mapea la tabla `public.bebidas` de Supabase.
 */
@Serializable
data class Bebida(
    val id: String = "",
    val nombre: String,
    val descripcion: String,
    @SerialName("tiempo_elaboracion_min") val tiempoElaboracionMin: Int,
    val precio: Double,
    @SerialName("foto1_url") val foto1Url: String? = null,
    @SerialName("foto2_url") val foto2Url: String? = null,
    @SerialName("foto3_url") val foto3Url: String? = null,
    val activo: Boolean = true,
    @SerialName("creado_en") val creadoEn: String? = null
)
