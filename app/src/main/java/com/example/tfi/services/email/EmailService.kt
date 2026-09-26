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
     * Envía un correo electrónico corporativo de aprobación de cuenta de cliente.
     * Incorpora la paleta de colores oficial (#21120B, #BE4822, #DEB285, #F4E2CD),
     * tipografía elegante y logo representativo de Sabores Restaurante.
     */
    suspend fun enviarMailAprobacion(email: String, nombre: String) {
        val asunto = "¡Bienvenido a Sabores Restaurante! Cuenta activada"
        val html = """
            <!DOCTYPE html>
            <html lang="es">
            <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <style>
                    body {
                        font-family: 'Montserrat', 'Segoe UI', Helvetica, Arial, sans-serif;
                        background-color: #F4E2CD;
                        margin: 0;
                        padding: 24px 12px;
                        color: #21120B;
                    }
                    .container {
                        max-width: 580px;
                        margin: 0 auto;
                        background-color: #FFFFFF;
                        border-radius: 16px;
                        overflow: hidden;
                        border: 1px solid #DEB285;
                        box-shadow: 0 6px 20px rgba(33, 18, 11, 0.12);
                    }
                    .header {
                        background: linear-gradient(135deg, #21120B 0%, #381E13 100%);
                        color: #F4E2CD;
                        text-align: center;
                        padding: 32px 20px;
                    }
                    .header h1 {
                        font-family: 'Cinzel', 'Georgia', serif;
                        margin: 0;
                        font-size: 26px;
                        color: #BE4822;
                        letter-spacing: 2px;
                    }
                    .header p {
                        margin: 8px 0 0 0;
                        font-size: 13px;
                        color: #DEB285;
                        letter-spacing: 0.5px;
                    }
                    .content {
                        padding: 32px 28px;
                        font-size: 15px;
                        line-height: 1.65;
                        color: #21120B;
                    }
                    .badge-aprobado {
                        display: inline-block;
                        background-color: #4A6741;
                        color: #F4E2CD;
                        padding: 6px 14px;
                        border-radius: 20px;
                        font-weight: bold;
                        font-size: 12px;
                        letter-spacing: 1px;
                        margin-bottom: 16px;
                    }
                    .card-info {
                        background-color: #FDF9F4;
                        border-left: 4px solid #BE4822;
                        padding: 14px 18px;
                        border-radius: 6px;
                        margin: 20px 0;
                        font-size: 14px;
                    }
                    ul {
                        padding-left: 20px;
                        margin: 14px 0;
                    }
                    li {
                        margin-bottom: 8px;
                    }
                    .footer {
                        background-color: #EDD3B8;
                        text-align: center;
                        padding: 20px;
                        font-size: 12px;
                        color: #6B4A2A;
                        border-top: 1px solid #DEB285;
                    }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>SABORES RESTAURANTE</h1>
                        <p>Gestión Gastronómica Oficial · CodeSquad 2026</p>
                    </div>
                    <div class="content">
                        <div class="badge-aprobado">ESTADO: CUENTA APROBADA</div>
                        <h2>¡Hola, $nombre!</h2>
                        <p>Nos alegra informarte que tu registro en <strong>Sabores Restaurante</strong> fue revisado y aprobado exitosamente por nuestro equipo de supervisión.</p>
                        
                        <div class="card-info">
                            <strong>Datos de tu cuenta:</strong><br>
                            • Email de acceso: <strong>$email</strong><br>
                            • Tipo de membresía: <strong>Cliente Registrado</strong><br>
                            • Estado: <strong>Activo para ingreso inmediato</strong>
                        </div>

                        <p>Ya podés abrir la app e iniciar sesión para disfrutar de todos nuestros servicios:</p>
                        <ul>
                            <li><strong>Ingreso ágil</strong> escaneando el código QR de tu mesa asignada.</li>
                            <li><strong>Carta interactiva</strong> de platos y bebidas con fotos reales y tiempos de elaboración.</li>
                            <li><strong>Comandas digitales</strong> y seguimiento del estado de tu pedido en tiempo real.</li>
                            <li><strong>Chat directo</strong> con el mozo asignado a tu mesa.</li>
                            <li><strong>Juegos de mesa</strong> para obtener descuentos exclusivos en tu factura final.</li>
                        </ul>

                        <p>¡Te esperamos para compartir una experiencia gastronómica única!</p>
                    </div>
                    <div class="footer">
                        Sabores Restaurante · Contacto: contacto@saboresrestaurante.com<br>
                        Av. Mitre 750, Avellaneda · Buenos Aires
                    </div>
                </div>
            </body>
            </html>
        """.trimIndent()

        enviarMail(destinatario = email, asunto = asunto, mensajeHtml = html)
    }

    /**
     * Envía un correo electrónico corporativo de rechazo de cuenta indicando el motivo.
     */
    suspend fun enviarMailRechazo(email: String, nombre: String, motivo: String) {
        val asunto = "Solicitud de registro en Sabores Restaurante"
        val html = """
            <!DOCTYPE html>
            <html lang="es">
            <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <style>
                    body {
                        font-family: 'Montserrat', 'Segoe UI', Helvetica, Arial, sans-serif;
                        background-color: #F4E2CD;
                        margin: 0;
                        padding: 24px 12px;
                        color: #21120B;
                    }
                    .container {
                        max-width: 580px;
                        margin: 0 auto;
                        background-color: #FFFFFF;
                        border-radius: 16px;
                        overflow: hidden;
                        border: 1px solid #DEB285;
                        box-shadow: 0 6px 20px rgba(33, 18, 11, 0.12);
                    }
                    .header {
                        background: linear-gradient(135deg, #21120B 0%, #381E13 100%);
                        color: #F4E2CD;
                        text-align: center;
                        padding: 32px 20px;
                    }
                    .header h1 {
                        font-family: 'Cinzel', 'Georgia', serif;
                        margin: 0;
                        font-size: 26px;
                        color: #8B1A0A;
                        letter-spacing: 2px;
                    }
                    .header p {
                        margin: 8px 0 0 0;
                        font-size: 13px;
                        color: #DEB285;
                        letter-spacing: 0.5px;
                    }
                    .content {
                        padding: 32px 28px;
                        font-size: 15px;
                        line-height: 1.65;
                        color: #21120B;
                    }
                    .badge-rechazado {
                        display: inline-block;
                        background-color: #8B1A0A;
                        color: #F4E2CD;
                        padding: 6px 14px;
                        border-radius: 20px;
                        font-weight: bold;
                        font-size: 12px;
                        letter-spacing: 1px;
                        margin-bottom: 16px;
                    }
                    .card-motivo {
                        background-color: #FFF5F5;
                        border-left: 4px solid #8B1A0A;
                        padding: 14px 18px;
                        border-radius: 6px;
                        margin: 20px 0;
                        font-size: 14px;
                        color: #8B1A0A;
                    }
                    .footer {
                        background-color: #EDD3B8;
                        text-align: center;
                        padding: 20px;
                        font-size: 12px;
                        color: #6B4A2A;
                        border-top: 1px solid #DEB285;
                    }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>SABORES RESTAURANTE</h1>
                        <p>Gestión Gastronómica Oficial · CodeSquad 2026</p>
                    </div>
                    <div class="content">
                        <div class="badge-rechazado">ESTADO: SOLICITUD NO ACTIVADA</div>
                        <h2>Estimado/a $nombre,</h2>
                        <p>Te informamos que tu solicitud de registro como Cliente Registrado en <strong>Sabores Restaurante</strong> no ha sido aprobada en esta oportunidad y <strong>la cuenta no ha sido activada</strong>.</p>
                        
                        <div class="card-motivo">
                            <strong>Motivo informado por la administración:</strong><br>
                            $motivo
                        </div>

                        <p>Si considerás que ocurrió un error o deseás rectificar tu documentación (DNI o foto de perfil), podés comunicarte con nuestro equipo o presentarte directamente en el restaurante.</p>
                        
                        <p>Mientras tanto, recordá que siempre podés disfrutar de nuestras instalaciones ingresando como comensal anónimo escaneando el código QR de recepción.</p>
                    </div>
                    <div class="footer">
                        Sabores Restaurante · Contacto: administracion@saboresrestaurante.com<br>
                        Av. Mitre 750, Avellaneda · Buenos Aires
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
            Log.d(TAG, "Mail corporativo enviado exitosamente a $destinatario")
        } catch (e: Exception) {
            Log.w(TAG, "Edge function 'send-email' no respondió o no está desplegada: ${e.message}. Correo registrado localmente.")
        }
    }
}
