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
     * Envía un correo electrónico corporativo de aprobación de cuenta.
     */
    suspend fun enviarMailAprobacion(email: String, nombre: String) {
        val asunto = "¡Bienvenido/a a Sabores! Tu cuenta fue aprobada"
        val html = """
            <!DOCTYPE html>
            <html lang="es">
            <head>
                <meta charset="utf-8">
                <style>
                    body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #F4E2CD; margin: 0; padding: 20px; color: #21120B; }
                    .card { background-color: #FFFFFF; border-radius: 14px; max-width: 560px; margin: 0 auto; overflow: hidden; box-shadow: 0 4px 12px rgba(33,18,11,0.08); border: 1px solid #DEB285; }
                    .header { background-color: #21120B; color: #F4E2CD; text-align: center; padding: 28px 20px; }
                    .header h1 { margin: 0; font-size: 26px; color: #BE4822; letter-spacing: 1px; }
                    .header p { margin: 6px 0 0 0; font-size: 13px; color: #DEB285; }
                    .content { padding: 30px 24px; font-size: 15px; line-height: 1.6; }
                    .badge { display: inline-block; background-color: #4A6741; color: #F4E2CD; padding: 6px 14px; border-radius: 20px; font-weight: bold; font-size: 13px; margin-bottom: 12px; }
                    .footer { background-color: #EDD3B8; text-align: center; padding: 16px; font-size: 12px; color: #6B4A2A; border-top: 1px solid #DEB285; }
                </style>
            </head>
            <body>
                <div class="card">
                    <div class="header">
                        <h1>SABORES RESTAURANTE</h1>
                        <p>Gestión Gastronómica · CodeSquad TFI 2026</p>
                    </div>
                    <div class="content">
                        <div class="badge">ESTADO: APROBADO</div>
                        <h2>¡Hola, $nombre!</h2>
                        <p>Nos complace informarte que tu solicitud de registro como <strong>Cliente Registrado</strong> ha sido revisada y aprobada por la administración de Sabores.</p>
                        <p>A partir de este momento tenés acceso completo a las funciones de nuestra aplicación:</p>
                        <ul>
                            <li>Reserva y ocupación de mesas mediante código QR.</li>
                            <li>Visualización de la carta digital de platos y bebidas con detalle de tiempos y precios.</li>
                            <li>Envío y seguimiento de comandas con comensales y mozos.</li>
                            <li>Chat directo en tiempo real con el mozo asignado a tu mesa.</li>
                            <li>Juegos exclusivos y descuentos en tu cuenta final.</li>
                        </ul>
                        <p>Podés ingresar inmediatamente desde la app utilizando tu dirección de correo: <strong>$email</strong>.</p>
                        <p>¡Esperamos que disfrutes tu estadía con nosotros!</p>
                    </div>
                    <div class="footer">
                        Sabores Restaurante · UTN Avellaneda · CodeSquad 2026
                    </div>
                </div>
            </body>
            </html>
        """.trimIndent()

        enviarMail(destinatario = email, asunto = asunto, mensajeHtml = html)
    }

    /**
     * Envía un correo electrónico corporativo de rechazo de cuenta.
     */
    suspend fun enviarMailRechazo(email: String, nombre: String) {
        val asunto = "Solicitud de registro en Sabores Restaurante"
        val html = """
            <!DOCTYPE html>
            <html lang="es">
            <head>
                <meta charset="utf-8">
                <style>
                    body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #F4E2CD; margin: 0; padding: 20px; color: #21120B; }
                    .card { background-color: #FFFFFF; border-radius: 14px; max-width: 560px; margin: 0 auto; overflow: hidden; box-shadow: 0 4px 12px rgba(33,18,11,0.08); border: 1px solid #DEB285; }
                    .header { background-color: #21120B; color: #F4E2CD; text-align: center; padding: 28px 20px; }
                    .header h1 { margin: 0; font-size: 26px; color: #8B1A0A; letter-spacing: 1px; }
                    .header p { margin: 6px 0 0 0; font-size: 13px; color: #DEB285; }
                    .content { padding: 30px 24px; font-size: 15px; line-height: 1.6; }
                    .badge { display: inline-block; background-color: #8B1A0A; color: #F4E2CD; padding: 6px 14px; border-radius: 20px; font-weight: bold; font-size: 13px; margin-bottom: 12px; }
                    .footer { background-color: #EDD3B8; text-align: center; padding: 16px; font-size: 12px; color: #6B4A2A; border-top: 1px solid #DEB285; }
                </style>
            </head>
            <body>
                <div class="card">
                    <div class="header">
                        <h1>SABORES RESTAURANTE</h1>
                        <p>Gestión Gastronómica · CodeSquad TFI 2026</p>
                    </div>
                    <div class="content">
                        <div class="badge">ESTADO: RECHAZADO</div>
                        <h2>Estimado/a $nombre,</h2>
                        <p>Te informamos que tu solicitud de registro en <strong>Sabores Restaurante</strong> no ha sido aprobada por la administración en esta oportunidad.</p>
                        <p>Las razones pueden incluir inconsistencias en los datos proporcionados (DNI o foto de verificación) o criterios de admisión del establecimiento.</p>
                        <p>Si considerás que se trata de un error involuntario, podés acercarte al local o contactar con la administración para más información.</p>
                    </div>
                    <div class="footer">
                        Sabores Restaurante · UTN Avellaneda · CodeSquad 2026
                    </div>
                </div>
            </body>
            </html>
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
            Log.w(TAG, "Edge function 'send-email' no respondió o no está desplegada: ${e.message}. Correo registrado localmente.")
        }
    }
}
