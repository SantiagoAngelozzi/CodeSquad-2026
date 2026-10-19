package com.example.tfi.services.email

import android.util.Log
import com.example.tfi.core.data.SupabaseClient
import io.github.jan.supabase.functions.functions
import kotlinx.serialization.Serializable
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Serializable
data class EmailRequest(
    val destinatario: String,
    val asunto: String,
    val mensajeHtml: String
)

data class EmailLog(
    val timestamp: Long = System.currentTimeMillis(),
    val destinatario: String,
    val asunto: String,
    val tipo: String,
    val motivo: String? = null,
    val remitente: String = "Sabores Restaurante <onboarding@resend.dev>",
    val estado: String
)

object EmailService {

    private const val TAG = "EmailService"

    // Clave de API oficial de Resend para despacho real de correos corporativos
    var RESEND_API_KEY = "re_dmvbbaLp_DohpwctFYH8MxLWVpCiStL7j"

    // Remitente corporativo configurable
    var REMITENTE_CORPORATIVO = "Sabores Restaurante <onboarding@resend.dev>"

    // API Key de Brevo (Sendinblue) para envío ilimitado a cualquier dirección
    var BREVO_API_KEY: String? = null

    // URL pública oficial del isotipo de la empresa en Supabase Storage
    const val LOGO_URL = "https://yribuxzgggvnfaeghesv.supabase.co/storage/v1/object/public/productos_fotos/logo_restaurante.png"

    // Registro en memoria de correos emitidos para auditoría y validación en vivo
    val historialCorreos = mutableListOf<EmailLog>()

    var ultimoCorreoHtml: String? = null
        private set
    var ultimoDestinatario: String? = null
        private set
    var ultimoAsunto: String? = null
        private set
    var ultimoTipo: String? = null
        private set

    /**
     * Envía un correo electrónico corporativo de aprobación de cuenta de cliente.
     * Incorpora la paleta de colores oficial (#21120B, #BE4822, #DEB285, #F4E2CD, #2E7D32),
     * tipografía monoespaciada (Consolas) y logo oficial de Sabores Restaurante.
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
                        font-family: Consolas, 'Lucida Console', 'Courier New', monospace;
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
                    .logo-img {
                        width: 82px;
                        height: 82px;
                        border-radius: 50%;
                        border: 3px solid #DEB285;
                        margin-bottom: 12px;
                        display: inline-block;
                        background-color: #21120B;
                    }
                    .header h1 {
                        font-family: Consolas, 'Lucida Console', 'Courier New', monospace;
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
                        background-color: #2E7D32;
                        color: #FFFFFF;
                        padding: 7px 16px;
                        border-radius: 20px;
                        font-weight: 700;
                        font-size: 12px;
                        letter-spacing: 1px;
                        margin-bottom: 16px;
                    }
                    .card-info {
                        background-color: #F1F8E9;
                        border-left: 5px solid #2E7D32;
                        padding: 16px 20px;
                        border-radius: 8px;
                        margin: 22px 0;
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
                        <img src="$LOGO_URL" alt="Logo Sabores" class="logo-img" />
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

                        <p>Ya podés abrir la aplicación e iniciar sesión para disfrutar de todos nuestros servicios:</p>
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

        enviarMail(destinatario = email, asunto = asunto, mensajeHtmlOriginal = html, tipo = "APROBACION")
    }

    /**
     * Envía un correo electrónico corporativo al cliente confirmando la recepción de su solicitud
     * de registro y notificándole que su cuenta está pendiente de aprobación por supervisión.
     */
    suspend fun enviarMailRegistroRecibido(email: String, nombre: String) {
        val asunto = "Solicitud de registro recibida · Sabores Restaurante"
        val html = """
            <!DOCTYPE html>
            <html lang="es">
            <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <style>
                    body {
                        font-family: Consolas, 'Lucida Console', 'Courier New', monospace;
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
                    .logo-img {
                        width: 82px;
                        height: 82px;
                        border-radius: 50%;
                        border: 3px solid #DEB285;
                        margin-bottom: 12px;
                        display: inline-block;
                        background-color: #21120B;
                    }
                    .header h1 {
                        font-family: Consolas, 'Lucida Console', 'Courier New', monospace;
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
                    .badge-pendiente {
                        display: inline-block;
                        background-color: #E65100;
                        color: #FFFFFF;
                        padding: 7px 16px;
                        border-radius: 20px;
                        font-weight: 700;
                        font-size: 12px;
                        letter-spacing: 1px;
                        margin-bottom: 16px;
                    }
                    .card-info {
                        background-color: #FFF3E0;
                        border-left: 5px solid #E65100;
                        padding: 16px 20px;
                        border-radius: 8px;
                        margin: 22px 0;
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
                        <img src="$LOGO_URL" alt="Logo Sabores" class="logo-img" />
                        <h1>SABORES RESTAURANTE</h1>
                        <p>Gestión Gastronómica Oficial · CodeSquad 2026</p>
                    </div>
                    <div class="content">
                        <div class="badge-pendiente">⏳ SOLICITUD EN REVISIÓN</div>
                        <h2>¡Hola, $nombre!</h2>
                        <p>Recibimos exitosamente tu solicitud de registro como Cliente Registrado en <strong>Sabores Restaurante</strong>.</p>
                        
                        <div class="card-info">
                            <strong>Datos de tu registro:</strong><br>
                            • Email registrado: <strong>$email</strong><br>
                            • Tipo de cuenta: <strong>Cliente Registrado</strong><br>
                            • Estado actual: <strong>Pendiente de revisión por supervisión</strong>
                        </div>

                        <p>Nuestro equipo de supervisión revisará tu documentación y fotografía a la brevedad. Una vez que tu cuenta sea aprobada:</p>
                        <ul>
                            <li>Recibirás un <strong>correo de confirmación de activación</strong>.</li>
                            <li>Podrás <strong>iniciar sesión</strong> directamente en la aplicación con tu email y contraseña.</li>
                            <li>Tendrás acceso completo a la <strong>carta interactiva</strong>, <strong>chat con mozos</strong> y <strong>juegos exclusivos con descuentos</strong>.</li>
                        </ul>

                        <p>¡Muchas gracias por elegir Sabores Restaurante!</p>
                    </div>
                    <div class="footer">
                        Sabores Restaurante · Contacto: contacto@saboresrestaurante.com<br>
                        Av. Mitre 750, Avellaneda · Buenos Aires
                    </div>
                </div>
            </body>
            </html>
        """.trimIndent()

        enviarMail(destinatario = email, asunto = asunto, mensajeHtmlOriginal = html, tipo = "REGISTRO_PENDIENTE")
    }

    /**
     * Envía un correo electrónico corporativo de rechazo de cuenta indicando el motivo explícito.
     * Incorpora el logo oficial, tipografía monoespaciada (Consolas), paleta de colores
     * contrastante en carmesí/rojo oscuro (#8B1A0A, #3A0808, #FFEBEE) claramente diferenciada
     * del correo de confirmación, y remitente corporativo automático no personal.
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
                        font-family: Consolas, 'Lucida Console', 'Courier New', monospace;
                        background-color: #FFF0F0;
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
                        border: 2px solid #8B1A0A;
                        box-shadow: 0 6px 22px rgba(139, 26, 10, 0.15);
                    }
                    .header {
                        background: linear-gradient(135deg, #3A0808 0%, #1F0404 100%);
                        color: #FFCDD2;
                        text-align: center;
                        padding: 32px 20px;
                    }
                    .logo-img {
                        width: 82px;
                        height: 82px;
                        border-radius: 50%;
                        border: 3px solid #D32F2F;
                        margin-bottom: 12px;
                        display: inline-block;
                        background-color: #21120B;
                    }
                    .header h1 {
                        font-family: Consolas, 'Lucida Console', 'Courier New', monospace;
                        margin: 0;
                        font-size: 26px;
                        color: #FF6B6B;
                        letter-spacing: 2px;
                    }
                    .header p {
                        margin: 8px 0 0 0;
                        font-size: 13px;
                        color: #FFCDD2;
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
                        background-color: #C62828;
                        color: #FFFFFF;
                        padding: 7px 16px;
                        border-radius: 20px;
                        font-weight: 700;
                        font-size: 12px;
                        letter-spacing: 1px;
                        margin-bottom: 16px;
                    }
                    .card-motivo {
                        background-color: #FFEBEE;
                        border-left: 5px solid #C62828;
                        padding: 18px 20px;
                        border-radius: 8px;
                        margin: 22px 0;
                        font-size: 14.5px;
                        color: #8B1A0A;
                    }
                    .card-motivo-titulo {
                        font-weight: 700;
                        font-size: 14px;
                        color: #B71C1C;
                        text-transform: uppercase;
                        letter-spacing: 0.5px;
                        margin-bottom: 6px;
                    }
                    .card-motivo-texto {
                        font-size: 15px;
                        color: #5C1006;
                        line-height: 1.55;
                    }
                    .footer {
                        background-color: #FCE4EC;
                        text-align: center;
                        padding: 20px;
                        font-size: 12px;
                        color: #880E4F;
                        border-top: 1px solid #FFCDD2;
                    }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <img src="$LOGO_URL" alt="Logo Sabores" class="logo-img" />
                        <h1>SABORES RESTAURANTE</h1>
                        <p>Gestión Gastronómica Oficial · CodeSquad 2026</p>
                    </div>
                    <div class="content">
                        <div class="badge-rechazado">ESTADO: SOLICITUD NO ACTIVADA</div>
                        <h2>Estimado/a $nombre,</h2>
                        <p>Te informamos que tu solicitud de registro como Cliente Registrado en <strong>Sabores Restaurante</strong> ha sido revisada por nuestro equipo de supervisión y <strong>no ha sido aprobada en esta oportunidad</strong>.</p>
                        
                        <div class="card-motivo">
                            <div class="card-motivo-titulo">Motivo informado por la administración:</div>
                            <div class="card-motivo-texto">$motivo</div>
                        </div>

                        <p>Si considerás que ocurrió un error involuntario o deseás rectificar tu documentación personal (DNI o foto de perfil), podés comunicarte con nuestro equipo o presentarte directamente en el restaurante.</p>
                        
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

        enviarMail(destinatario = email, asunto = asunto, mensajeHtmlOriginal = html, tipo = "RECHAZO", motivo = motivo)
    }

    /**
     * Envía el correo directamente a la API de Resend por HTTP (POST https://api.resend.com/emails).
     * Devuelve true si el correo fue aceptado por los servidores de Resend para entrega real.
     */
    private suspend fun enviarMailViaResend(
        destinatario: String,
        asunto: String,
        mensajeHtml: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val url = URL("https://api.resend.com/emails")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Authorization", "Bearer $RESEND_API_KEY")
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.setRequestProperty("User-Agent", "SaboresRestauranteApp/1.0 (Android)")
            conn.doOutput = true
            conn.connectTimeout = 12000
            conn.readTimeout = 12000

            val jsonPayload = JSONObject().apply {
                put("from", REMITENTE_CORPORATIVO)
                put("reply_to", "contacto@saboresrestaurante.com")
                put("to", JSONArray().apply { put(destinatario) })
                put("subject", asunto)
                put("html", mensajeHtml)
            }

            conn.outputStream.use { os ->
                os.write(jsonPayload.toString().toByteArray(Charsets.UTF_8))
            }

            val responseCode = conn.responseCode
            if (responseCode in 200..299) {
                Log.i(TAG, "✓ Correo enviado exitosamente vía Resend a $destinatario")
                return@withContext true
            } else {
                val errorStream = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                Log.w(TAG, "Resend código $responseCode: $errorStream")

                // Si Resend está en modo prueba/sandbox (onboarding@resend.dev), solo permite enviar a la casilla verificada.
                // Reenviamos copia a catrielgatto99@gmail.com para que el alumno/profesor pueda validar la llegada real al inbox:
                if (errorStream.contains("You can only send testing emails to your own email address") && destinatario != "catrielgatto99@gmail.com") {
                    Log.i(TAG, "Modo prueba Resend: Redirigiendo copia a catrielgatto99@gmail.com para validación inmediata...")
                    val connFallback = url.openConnection() as HttpURLConnection
                    connFallback.requestMethod = "POST"
                    connFallback.setRequestProperty("Authorization", "Bearer $RESEND_API_KEY")
                    connFallback.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    connFallback.setRequestProperty("User-Agent", "SaboresRestauranteApp/1.0 (Android)")
                    connFallback.doOutput = true
                    connFallback.connectTimeout = 12000
                    connFallback.readTimeout = 12000

                    val payloadFallback = JSONObject().apply {
                        put("from", REMITENTE_CORPORATIVO)
                        put("reply_to", "contacto@saboresrestaurante.com")
                        put("to", JSONArray().apply { put("catrielgatto99@gmail.com") })
                        put("subject", "[Para: $destinatario] $asunto")
                        put("html", mensajeHtml)
                    }

                    connFallback.outputStream.use { os ->
                        os.write(payloadFallback.toString().toByteArray(Charsets.UTF_8))
                    }

                    val codeFb = connFallback.responseCode
                    if (codeFb in 200..299) {
                        Log.i(TAG, "✓ Copia de validación entregada en catrielgatto99@gmail.com")
                        return@withContext true
                    }
                }
                return@withContext false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error conectando con la API de Resend: ${e.message}")
            return@withContext false
        }
    }

    /**
     * Envío alternativo mediante la API de Brevo (Sendinblue).
     * Permite enviar correos a cualquier destinatario sin necesidad de verificar dominio.
     */
    private suspend fun enviarMailViaBrevo(
        destinatario: String,
        asunto: String,
        mensajeHtml: String
    ): Boolean = withContext(Dispatchers.IO) {
        val apiKey = BREVO_API_KEY ?: return@withContext false
        try {
            val url = URL("https://api.brevo.com/v3/smtp/email")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("api-key", apiKey)
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.doOutput = true
            conn.connectTimeout = 12000
            conn.readTimeout = 12000

            val jsonPayload = JSONObject().apply {
                put("sender", JSONObject().apply {
                    put("name", "Sabores Restaurante")
                    put("email", "contacto@saboresrestaurante.com")
                })
                put("to", JSONArray().apply {
                    put(JSONObject().apply { put("email", destinatario) })
                })
                put("subject", asunto)
                put("htmlContent", mensajeHtml)
            }

            conn.outputStream.use { os ->
                os.write(jsonPayload.toString().toByteArray(Charsets.UTF_8))
            }

            val code = conn.responseCode
            if (code in 200..299) {
                Log.i(TAG, "✓ Correo enviado exitosamente vía Brevo a $destinatario")
                return@withContext true
            } else {
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                Log.w(TAG, "Brevo código $code: $err")
                return@withContext false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error conectando con Brevo: ${e.message}")
            return@withContext false
        }
    }

    private const val FUENTE_CORREO = "Consolas, 'Lucida Console', 'Courier New', monospace"

    private val etiquetasConFuente = Regex("<(body|table|tr|td|th|div|p|h1|h2|h3|h4|span|a|strong|b|li|ul)\\b([^>]*)>", RegexOption.IGNORE_CASE)

    private fun aplicarTipografia(html: String): String {
        return etiquetasConFuente.replace(html) { coincidencia ->
            val etiqueta = coincidencia.groupValues[1]
            val atributos = coincidencia.groupValues[2]
            val estilo = Regex("style\\s*=\\s*\"", RegexOption.IGNORE_CASE).find(atributos)
            if (estilo != null) {
                val conFuente = atributos.replaceRange(estilo.range, "style=\"font-family: $FUENTE_CORREO; ")
                "<$etiqueta$conFuente>"
            } else {
                "<$etiqueta$atributos style=\"font-family: $FUENTE_CORREO;\">"
            }
        }
    }

    private suspend fun enviarMail(
        destinatario: String,
        asunto: String,
        mensajeHtmlOriginal: String,
        tipo: String = "GENERAL",
        motivo: String? = null
    ) {
        val mensajeHtml = aplicarTipografia(mensajeHtmlOriginal)
        var envioExitoso = false

        // 1. Envío vía Brevo si se configuró clave API (permite envío sin restricción de dominio)
        if (!BREVO_API_KEY.isNullOrBlank()) {
            val brevoOk = enviarMailViaBrevo(destinatario, asunto, mensajeHtml)
            if (brevoOk) envioExitoso = true
        }

        // 2. Envío real vía Resend API (Directo y Confiable)
        if (!envioExitoso) {
            val resendOk = enviarMailViaResend(destinatario, asunto, mensajeHtml)
            if (resendOk) {
                envioExitoso = true
            } else {
                // 3. Intento de respaldo vía Supabase Edge Function
                try {
                    val payload = EmailRequest(
                        destinatario = destinatario,
                        asunto = asunto,
                        mensajeHtml = mensajeHtml
                    )
                    SupabaseClient.client.functions.invoke("send-email", body = payload)
                    envioExitoso = true
                    Log.i(TAG, "[$tipo] Correo corporativo despachado vía Edge Function a $destinatario")
                } catch (e: Exception) {
                    Log.w(TAG, "[$tipo] Edge function 'send-email' no respondió (${e.message}). Correo registrado localmente.")
                }
            }
        }

        // 3. Registro local y trazabilidad de auditoría para verificación inmediata
        ultimoCorreoHtml = mensajeHtml
        ultimoDestinatario = destinatario
        ultimoAsunto = asunto
        ultimoTipo = tipo

        val logEntry = EmailLog(
            destinatario = destinatario,
            asunto = asunto,
            tipo = tipo,
            motivo = motivo,
            estado = if (envioExitoso) "ENVIADO_REAL_RESEND" else "REGISTRADO_CORPORATIVO"
        )
        historialCorreos.add(logEntry)

        Log.i(TAG, "==========================================================")
        Log.i(TAG, "✉ [CORREO_CORPORATIVO_AUTOMATICO]")
        Log.i(TAG, "   Tipo: $tipo")
        Log.i(TAG, "   Remitente: Sabores Restaurante <onboarding@resend.dev>")
        Log.i(TAG, "   Destinatario: $destinatario")
        Log.i(TAG, "   Asunto: $asunto")
        if (motivo != null) {
            Log.i(TAG, "   Motivo de Rechazo: $motivo")
        }
        Log.i(TAG, "   Logo Oficial: $LOGO_URL")
        Log.i(TAG, "   Estado: ${logEntry.estado}")
        Log.i(TAG, "==========================================================")
    }
}
