package com.example.tfi.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class RapidezServicio(val value: String, val etiqueta: String) {
    MUY_RAPIDO("muy_rapido", "Muy rápido"),
    ADECUADO("adecuado", "Adecuado"),
    LENTO("lento", "Lento");

    companion object {
        fun fromValue(value: String): RapidezServicio =
            entries.firstOrNull { it.value == value } ?: ADECUADO
    }
}

@Serializable
data class Encuesta(
    val id: String = java.util.UUID.randomUUID().toString(),
    @SerialName("lista_espera_id") val listaEsperaId: String? = null,
    @SerialName("perfil_id") val perfilId: String? = null,
    @SerialName("nombre_cliente") val nombreCliente: String,
    @SerialName("satisfaccion_general") val satisfaccionGeneral: Int,
    @SerialName("calidad_comida") val calidadComida: Int,
    @SerialName("atencion_mozo") val atencionMozo: Int,
    val rapidez: String,
    val volveria: Boolean = true,
    @SerialName("aspectos_destacados") val aspectosDestacados: List<String> = emptyList(),
    val comentario: String? = null,
    @SerialName("creado_en") val creadoEn: String? = null
)
