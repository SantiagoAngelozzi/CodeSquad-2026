package com.example.tfi.core.data.model
 
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
 
/**
 * Mapea la tabla `public.encuestas`. Una por estadía (por lista_espera_id).
 */
@Serializable
data class Encuesta(
    val id: String = java.util.UUID.randomUUID().toString(),
    @SerialName("lista_espera_id") val listaEsperaId: String,
    @SerialName("puntuacion_general") val puntuacionGeneral: Int,
    @SerialName("le_gusto_ambiente") val leGustoAmbiente: Boolean,
    val recomendaria: Boolean,
    val comentario: String? = null,
    @SerialName("creado_en") val creadoEn: String? = null
)