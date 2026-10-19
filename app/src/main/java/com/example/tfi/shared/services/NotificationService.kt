package com.example.tfi.shared.services

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.tfi.MainActivity
import com.example.tfi.R
import com.example.tfi.shared.utils.VibrationHelper

/**
 * Servicio centralizado para emisión de Notificaciones Push en la barra de estado superior.
 * Configura notificaciones emergentes (heads-up banner) con sonido, vibración, alta prioridad
 * y PendingIntent para abrir directamente la pantalla correspondiente al tocar la alerta.
 * Textos genuinos con el tono propio de Sabores Restaurante.
 */
object NotificationService {

    const val CHANNEL_ID = "sabores_alertas_canal"
    private const val CHANNEL_NAME = "Alertas Sabores Restaurante"
    private const val CHANNEL_DESC = "Notificaciones de pedidos, mesas, chat y clientes"

    const val CHANNEL_SERVICIO_ID = "sabores_servicio_canal"
    const val ID_NOTIFICACION_SERVICIO = 7001

    private var channelInitialized = false

    fun init(context: Context) {
        if (channelInitialized) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(true)
                enableLights(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)

            val canalServicio = NotificationChannel(
                CHANNEL_SERVICIO_ID,
                "Conexión de Sabores Restaurante",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mantiene la aplicación atenta a nuevos avisos"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(canalServicio)
        }
        channelInitialized = true
    }

    fun crearNotificacionServicio(context: Context): Notification {
        init(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ID_NOTIFICACION_SERVICIO,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_SERVICIO_ID)
            .setSmallIcon(R.drawable.food)
            .setContentTitle("Sabores Restaurante")
            .setContentText("Atento a pedidos, mesas y mensajes")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    fun mostrarNotificacion(
        context: Context,
        id: Int,
        titulo: String,
        mensaje: String,
        pantallaDestino: String? = null,
        extraId: String? = null,
        extraNumero: Int? = null
    ) {
        init(context)

        // Verificación de permiso en Android 13+ (API 33+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                android.util.Log.w("NotificationService", "Permiso POST_NOTIFICATIONS no concedido. Se acompaña con vibración.")
                VibrationHelper.vibrarExito(context)
                return
            }
        }

        try {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("NOTIF_PANTALLA", pantallaDestino)
                putExtra("NOTIF_EXTRA_ID", extraId)
                extraNumero?.let { putExtra("NOTIF_EXTRA_NUMERO", it) }
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Ícono grande lateral con el logo del restaurante
            val largeIconBitmap = try {
                BitmapFactory.decodeResource(context.resources, R.drawable.logo)
            } catch (_: Exception) {
                null
            }

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.food)
                .setLargeIcon(largeIconBitmap)
                .setContentTitle(titulo)
                .setContentText(mensaje)
                .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)

            val manager = NotificationManagerCompat.from(context)
            manager.notify(id, builder.build())
            android.util.Log.d("NotificationService", "Notificación #$id emitida en la barra superior: $titulo")
        } catch (e: Exception) {
            android.util.Log.e("NotificationService", "Error al mostrar notificación en la barra: ${e.message}", e)
        }
    }

    /** Notificación de bienvenida y confirmación de que las alertas en la barra están activas */
    fun notificarPrueba(context: Context) {
        mostrarNotificacion(
            context = context,
            id = 9999,
            titulo = "Sabores Restaurante",
            mensaje = "¡Notificaciones activadas! Te avisaremos de mesas, comandas y mensajes."
        )
    }

    /** Punto 6: Aviso al Dueño/Supervisor de nuevo cliente pendiente de aprobación */
    fun notificarNuevoCliente(context: Context, nombreCliente: String) {
        mostrarNotificacion(
            context = context,
            id = 1100 + (nombreCliente.hashCode() and 0xFF),
            titulo = "Nuevo cliente por revisar",
            mensaje = "$nombreCliente se acaba de registrar. Tocá acá para ver su foto y habilitarlo.",
            pantallaDestino = "APROBACION_CLIENTES"
        )
    }

    /** Punto 10: Notificación al cliente de que el Mètre le asignó una mesa */
    fun notificarMesaAsignada(context: Context, numeroMesa: Int) {
        mostrarNotificacion(
            context = context,
            id = 2001,
            titulo = "¡Mesa $numeroMesa lista!",
            mensaje = "El maître ya te reservó la mesa $numeroMesa. Acercate y escaneá el QR para sentarte.",
            pantallaDestino = "MESA_ASIGNADA",
            extraNumero = numeroMesa
        )
    }

    /** Punto 9: Aviso al Mètre de un nuevo comensal en lista de espera */
    fun notificarClienteEnEspera(context: Context, nombreCliente: String) {
        mostrarNotificacion(
            context = context,
            id = 2002,
            titulo = "Nuevo cliente en lista de espera",
            mensaje = "$nombreCliente se sumó a la fila esperando una mesa en el salón.",
            pantallaDestino = "LISTA_ESPERA"
        )
    }

    /** Punto 12: Aviso al Mozo de nuevo pedido realizado por un cliente */
    fun notificarNuevoPedido(context: Context, numeroMesa: Int) {
        mostrarNotificacion(
            context = context,
            id = 3010 + numeroMesa,
            titulo = "Comanda nueva · Mesa $numeroMesa",
            mensaje = "Los comensales acaban de mandar su pedido. Tocá para revisarlo y mandarlo a cocina.",
            pantallaDestino = "COMANDAS_MOZO",
            extraNumero = numeroMesa
        )
    }

    /** Punto 13: Aviso al Mozo de comanda modificada y reenviada por el cliente */
    fun notificarPedidoModificadoReenviado(context: Context, numeroMesa: Int) {
        mostrarNotificacion(
            context = context,
            id = 3020 + numeroMesa,
            titulo = "Comanda modificada · Mesa $numeroMesa",
            mensaje = "El cliente ajustó y reenvió su pedido. Tocá para revisarlo y confirmarlo.",
            pantallaDestino = "COMANDAS_MOZO",
            extraNumero = numeroMesa
        )
    }

    /** Puntos 16 y 17: Aviso al Cocinero o Bartender de comanda derivada a su sector */
    fun notificarNuevaComandaSector(context: Context, numeroMesa: Int, sector: String) {
        val sectorNombre = if (sector == "cocina") "Cocina" else "Bar"
        val idNotif = (if (sector == "cocina") 3110 else 3150) + numeroMesa
        mostrarNotificacion(
            context = context,
            id = idNotif,
            titulo = "Nueva comanda para $sectorNombre · Mesa $numeroMesa",
            mensaje = "Hay nuevos productos confirmados para preparar en $sectorNombre.",
            pantallaDestino = "COMANDAS_SECTOR",
            extraNumero = numeroMesa
        )
    }

    /** Punto 13: Notificación al cliente de que su pedido fue aprobado */
    fun notificarPedidoAprobado(context: Context, numeroMesa: Int) {
        mostrarNotificacion(
            context = context,
            id = 4001,
            titulo = "¡Tu pedido está en marcha!",
            mensaje = "El mozo confirmó tu pedido de la mesa $numeroMesa. Ya lo están preparando en cocina y barra.",
            pantallaDestino = "ESTADO_PEDIDO",
            extraNumero = numeroMesa
        )
    }

    /** Punto 13: Notificación al cliente de que su pedido fue rechazado con motivo */
    fun notificarPedidoRechazado(context: Context, numeroMesa: Int, motivo: String) {
        mostrarNotificacion(
            context = context,
            id = 4002,
            titulo = "Aviso sobre tu comanda · Mesa $numeroMesa",
            mensaje = "El mozo no pudo confirmar tu comanda ($motivo). Tocá acá para modificarla.",
            pantallaDestino = "EDITAR_PEDIDO",
            extraNumero = numeroMesa
        )
    }

    /** Punto 11: Notificación de nuevo mensaje en el chat Mozo-Cliente */
    fun notificarMensajeChat(
        context: Context,
        remitente: String,
        mensaje: String,
        mesaId: String? = null,
        numeroMesa: Int? = null,
        esRespuestaMozo: Boolean = false
    ) {
        val titulo = when {
            esRespuestaMozo -> {
                val nombre = if (remitente.isNotBlank() && !remitente.equals("mozo", ignoreCase = true)) "Mozo $remitente" else "El mozo"
                val mesaTxt = if (numeroMesa != null && numeroMesa > 0) " · Mesa $numeroMesa" else ""
                "$nombre respondió$mesaTxt"
            }
            remitente.equals("mozo", ignoreCase = true) -> {
                val mesaTxt = if (numeroMesa != null && numeroMesa > 0) " · Mesa $numeroMesa" else ""
                "Respuesta del Mozo$mesaTxt"
            }
            numeroMesa != null && numeroMesa > 0 -> "Consulta Mesa N° $numeroMesa ($remitente)"
            else -> "Consulta de $remitente"
        }

        val notifId = 5000 + ((numeroMesa ?: 1) * 100) + ((System.currentTimeMillis() / 1000) % 90).toInt()

        mostrarNotificacion(
            context = context,
            id = notifId,
            titulo = titulo,
            mensaje = mensaje,
            pantallaDestino = "CHAT",
            extraId = mesaId,
            extraNumero = numeroMesa
        )
    }

    fun notificarPedidoCompleto(context: Context, numeroMesa: Int) {
        mostrarNotificacion(
            context = context,
            id = 3200 + numeroMesa,
            titulo = "Pedido completo · Mesa $numeroMesa",
            mensaje = "Cocina y bar terminaron su parte. Tocá para llevarlo a la mesa.",
            pantallaDestino = "COMANDAS_MOZO",
            extraNumero = numeroMesa
        )
    }

    fun notificarPedidoEnPreparacion(context: Context, numeroMesa: Int) {
        mostrarNotificacion(
            context = context,
            id = 4003,
            titulo = "Tu pedido se está preparando",
            mensaje = "Ya empezaron a elaborar lo que pediste en la mesa $numeroMesa. Podés seguir el avance desde la app.",
            pantallaDestino = "ESTADO_PEDIDO",
            extraNumero = numeroMesa
        )
    }

    fun notificarPedidoListoCliente(context: Context, numeroMesa: Int) {
        mostrarNotificacion(
            context = context,
            id = 4004,
            titulo = "¡Tu pedido está listo!",
            mensaje = "Cocina y bar terminaron tu pedido de la mesa $numeroMesa. El mozo ya lo lleva a la mesa.",
            pantallaDestino = "ESTADO_PEDIDO",
            extraNumero = numeroMesa
        )
    }

    fun notificarPedidoEntregado(context: Context, numeroMesa: Int) {
        mostrarNotificacion(
            context = context,
            id = 4005,
            titulo = "El mozo entregó tu pedido",
            mensaje = "Mesa $numeroMesa: confirmá la recepción para habilitar la encuesta y pedir la cuenta.",
            pantallaDestino = "ESTADO_PEDIDO",
            extraNumero = numeroMesa
        )
    }

    fun notificarCuentaSolicitada(context: Context, numeroMesa: Int) {
        mostrarNotificacion(
            context = context,
            id = 3300 + numeroMesa,
            titulo = "Cuenta solicitada · Mesa $numeroMesa",
            mensaje = "Los comensales pidieron la cuenta. Acercate a la mesa con los QR de propina.",
            pantallaDestino = "CUENTAS_MOZO",
            extraNumero = numeroMesa
        )
    }

    fun notificarPagoRealizado(context: Context, numeroMesa: Int, total: String) {
        mostrarNotificacion(
            context = context,
            id = 3400 + numeroMesa,
            titulo = "Pago realizado · Mesa $numeroMesa",
            mensaje = "El cliente pagó $total y espera la confirmación del mozo.",
            pantallaDestino = "CUENTAS_MOZO",
            extraNumero = numeroMesa
        )
    }

    fun notificarPagoConfirmado(context: Context, numeroMesa: Int, total: String) {
        mostrarNotificacion(
            context = context,
            id = 3500 + numeroMesa,
            titulo = "Pago confirmado · Mesa $numeroMesa",
            mensaje = "El mozo confirmó el cobro de $total y la mesa quedó libre.",
            extraNumero = numeroMesa
        )
    }

    fun notificarPagoConfirmadoCliente(context: Context, numeroMesa: Int) {
        mostrarNotificacion(
            context = context,
            id = 4006,
            titulo = "¡Pago confirmado!",
            mensaje = "El mozo confirmó tu pago de la mesa $numeroMesa. ¡Gracias por visitarnos!",
            extraNumero = numeroMesa
        )
    }
}
