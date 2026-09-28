package com.example.tfi.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Mapea la tabla `public.mensajes_chat` de Supabase.
 * Permite la comunicación en tiempo real entre el cliente de una mesa y los mozos.
 */
@Serializable
data class MensajeChat(
    val id: String = java.util.UUID.randomUUID().toString(),
    @SerialName("mesa_id") val mesaId: String,
    @SerialName("remitente_id") val remitenteId: String,
    @SerialName("remitente_nombre") val remitenteNombre: String,
    @SerialName("remitente_rol") val remitenteRol: String,
    val mensaje: String,
    @SerialName("creado_en") val creadoEn: String? = null
) {
    val horaFormateada: String
        get() {
            if (creadoEn.isNullOrBlank()) {
                val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
                return sdf.format(Date())
            }
            return try {
                val fecha = try {
                    java.time.Instant.parse(creadoEn).let { Date.from(it) }
                } catch (_: Exception) {
                    val limpia = creadoEn.replace(" ", "T")
                    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                        timeZone = java.util.TimeZone.getTimeZone("UTC")
                    }
                    sdf.parse(limpia.take(19))
                }
                if (fecha != null) {
                    SimpleDateFormat("HH:mm", Locale.getDefault()).format(fecha)
                } else if (creadoEn.contains("T")) {
                    creadoEn.substringAfter("T").take(5)
                } else {
                    creadoEn.take(5)
                }
            } catch (e: Exception) {
                "Ahora"
            }
        }

    val fechaHoraFormateada: String
        get() {
            if (creadoEn.isNullOrBlank()) {
                val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                return sdf.format(Date())
            }
            return try {
                val fecha = try {
                    java.time.Instant.parse(creadoEn).let { Date.from(it) }
                } catch (_: Exception) {
                    val limpia = creadoEn.replace(" ", "T")
                    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                        timeZone = java.util.TimeZone.getTimeZone("UTC")
                    }
                    sdf.parse(limpia.take(19))
                }
                if (fecha != null) {
                    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(fecha)
                } else if (creadoEn.contains("T")) {
                    creadoEn.take(16).replace("T", " ")
                } else {
                    creadoEn.take(16)
                }
            } catch (e: Exception) {
                "Ahora"
            }
        }

    val esMozo: Boolean get() = remitenteRol.equals("mozo", ignoreCase = true)
}
