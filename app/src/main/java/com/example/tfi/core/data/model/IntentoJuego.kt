package com.example.tfi.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class IntentoJuego(
    val id: String = java.util.UUID.randomUUID().toString(),
    @SerialName("lista_espera_id") val listaEsperaId: String,
    @SerialName("perfil_id") val perfilId: String? = null,
    val juego: String,
    val gano: Boolean = false,
    val porcentaje: Int = 0,
    @SerialName("creado_en") val creadoEn: String? = null
)
