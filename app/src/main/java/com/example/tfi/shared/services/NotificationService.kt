package com.example.tfi.shared.services

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.tfi.R
import com.example.tfi.shared.utils.VibrationHelper

/**
 * Servicio centralizado para emisión de Notificaciones Push y del sistema.
 * Cumple con la pauta de emitir notificaciones con banner emergente (heads-up),
 * sonido, vibración y alta prioridad (IMPORTANCE_HIGH).
 */
object NotificationService {

    const val CHANNEL_ID = "sabores_alertas_canal"
    private const val CHANNEL_NAME = "Alertas Sabores Restaurante"
    private const val CHANNEL_DESC = "Notificaciones de pedidos, mesas, chat y clientes"

    private var channelInitialized = false

    fun init(context: Context) {
        if (channelInitialized) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 150, 250)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
        channelInitialized = true
    }

    private fun mostrarNotificacion(
        context: Context,
        id: Int,
        titulo: String,
        mensaje: String
    ) {
        init(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                // Si aún no se aceptó el permiso en Android 13+, acompañamos con vibración
                VibrationHelper.vibrarExito(context)
                return
            }
        }

        try {
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.logo)
                .setContentTitle(titulo)
                .setContentText(mensaje)
                .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)

            with(NotificationManagerCompat.from(context)) {
                notify(id, builder.build())
            }
        } catch (e: Exception) {
            android.util.Log.e("NotificationService", "Error al mostrar notificación: ${e.message}")
        }
    }

    /** Punto 6: Aviso al Dueño/Supervisor de nuevo cliente pendiente de aprobación */
    fun notificarNuevoCliente(context: Context, nombreCliente: String) {
        mostrarNotificacion(
            context = context,
            id = 1001,
            titulo = "Nueva solicitud de cliente",
            mensaje = "$nombreCliente se ha registrado y espera tu aprobación."
        )
    }

    /** Punto 10: Notificación al cliente de que el Mètre le asignó una mesa */
    fun notificarMesaAsignada(context: Context, numeroMesa: Int) {
        mostrarNotificacion(
            context = context,
            id = 2001,
            titulo = "¡Tu mesa está lista!",
            mensaje = "El Mètre te asignó la Mesa N° $numeroMesa. Escaneá su QR para sentarte."
        )
    }

    /** Punto 9: Aviso al Mètre de un nuevo comensal en lista de espera */
    fun notificarClienteEnEspera(context: Context, nombreCliente: String) {
        mostrarNotificacion(
            context = context,
            id = 2002,
            titulo = "Cliente en lista de espera",
            mensaje = "$nombreCliente se anotó en la lista de espera solicitando mesa."
        )
    }

    /** Punto 12: Aviso al Mozo de nuevo pedido realizado por un cliente */
    fun notificarNuevoPedido(context: Context, numeroMesa: Int) {
        mostrarNotificacion(
            context = context,
            id = 3001,
            titulo = "Nuevo pedido recibido",
            mensaje = "La Mesa N° $numeroMesa realizó un pedido. Ingresá para confirmarlo."
        )
    }

    /** Punto 13: Notificación al cliente de que su pedido fue aprobado */
    fun notificarPedidoAprobado(context: Context, numeroMesa: Int) {
        mostrarNotificacion(
            context = context,
            id = 4001,
            titulo = "¡Pedido confirmado!",
            mensaje = "El mozo confirmó tu pedido para la Mesa N° $numeroMesa. Ya está en marcha."
        )
    }

    /** Punto 13: Notificación al cliente de que su pedido fue rechazado con motivo */
    fun notificarPedidoRechazado(context: Context, numeroMesa: Int, motivo: String) {
        mostrarNotificacion(
            context = context,
            id = 4002,
            titulo = "Pedido rechazado - Mesa N° $numeroMesa",
            mensaje = "Motivo: $motivo. Por favor revisá tu comanda y modificala."
        )
    }

    /** Punto 11: Notificación de nuevo mensaje en el chat Mozo-Cliente */
    fun notificarMensajeChat(context: Context, remitente: String, mensaje: String) {
        mostrarNotificacion(
            context = context,
            id = 5001,
            titulo = "Mensaje de $remitente",
            mensaje = mensaje
        )
    }
}
