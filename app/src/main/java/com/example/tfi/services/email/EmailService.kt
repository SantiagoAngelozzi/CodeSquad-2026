package com.example.tfi.services.email

import android.util.Log
import com.example.tfi.core.data.SupabaseClient
import io.github.jan.supabase.functions.functions
import kotlinx.serialization.Serializable

@Serializable
data class EmailRequest(
    val destinatario: String,
    val asunto: String,
    val mensajeHtml: String
)

object EmailService {

    private const val TAG = "EmailService"

    /**
     * Envía un correo electrónico de aprobación de cuenta mediante Supabase Edge Function.
     */
    suspend fun enviarMailAprobacion(email: String, nombre: String) {
        val asunto = "¡Tu cuenta en Sabores fue aprobada!"
        val html = """
            <div style="font-family: Arial, sans-serif; color: #21120B; max-width: 600px; margin: 0 auto; padding: 20px;">
                <h2 style="color: #BE4822;">¡Hola, $nombre!</h2>
                <p>Nos complace informarte que tu solicitud de registro en <strong>Sabores</strong> ha sido aprobada por la administración.</p>
                <p>Ya podés ingresar a la aplicación utilizando tu correo electrónico y tu contraseña.</p>
                <br/>
                <p style="color: #7D6B5D; font-size: 13px;">Equipo de CodeSquad - Sabores Restaurante</p>
            </div>
        """.trimIndent()

        enviarMail(destinatario = email, asunto = asunto, mensajeHtml = html)
    }

    /**
     * Envía un correo electrónico de rechazo de cuenta mediante Supabase Edge Function.
     */
    suspend fun enviarMailRechazo(email: String, nombre: String) {
        val asunto = "Solicitud de registro en Sabores"
        val html = """
            <div style="font-family: Arial, sans-serif; color: #21120B; max-width: 600px; margin: 0 auto; padding: 20px;">
                <h2 style="color: #8B1A0A;">Hola, $nombre</h2>
                <p>Lamentamos informarte que tu solicitud de registro en <strong>Sabores</strong> ha sido rechazada.</p>
                <p>Si considerás que esto es un error, por favor contactate con la administración del restaurante.</p>
                <br/>
                <p style="color: #7D6B5D; font-size: 13px;">Equipo de CodeSquad - Sabores Restaurante</p>
            </div>
        """.trimIndent()

        enviarMail(destinatario = email, asunto = asunto, mensajeHtml = html)
    }

    private suspend fun enviarMail(destinatario: String, asunto: String, mensajeHtml: String) {
        try {
            val payload = EmailRequest(
                destinatario = destinatario,
                asunto = asunto,
                mensajeHtml = mensajeHtml
            )
            SupabaseClient.client.functions.invoke("send-email", body = payload)
            Log.d(TAG, "Mail enviado exitosamente a $destinatario")
        } catch (e: Exception) {
            Log.e(TAG, "Error al enviar mail a $destinatario: ${e.message}", e)
            throw e
        }
    }
}
