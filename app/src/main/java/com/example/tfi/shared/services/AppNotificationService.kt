package com.example.tfi.shared.services

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.EstadoCuenta
import com.example.tfi.core.data.model.EstadoPedido
import com.example.tfi.core.data.repository.ChatRepository
import com.example.tfi.core.data.repository.CuentaRepository
import com.example.tfi.core.data.repository.MesaRepository
import com.example.tfi.core.data.repository.PedidoRepository
import com.example.tfi.core.data.repository.PerfilRepository
import com.example.tfi.core.data.repository.WaitlistRepository
import com.example.tfi.shared.utils.FormatoMoneda
import kotlinx.coroutines.*

/**
 * Servicio en segundo plano para recepción de notificaciones automáticas (Push).
 * Funciona continuamente con la aplicación en primer plano o en segundo plano / cerrada,
 * observando eventos en Supabase (nuevas solicitudes de clientes, asignaciones de mesa,
 * nuevas comandas, cambios de estado en pedidos y mensajes de chat) y emitiendo
 * alertas con banner emergente (heads-up), sonido y vibración.
 */
class AppNotificationService : Service() {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    private val clientesNotificados = mutableSetOf<String>()
    private val waitlistNotificados = mutableSetOf<String>()
    private val pedidosMozoNotificados = mutableSetOf<String>()
    private val pedidosCocinaNotificados = mutableSetOf<String>()
    private val pedidosBarNotificados = mutableSetOf<String>()
    private val pedidosListosNotificados = mutableSetOf<String>()
    private val cuentasSolicitadasNotificadas = mutableSetOf<String>()
    private val pagosNotificados = mutableSetOf<String>()
    private val pagosConfirmadosNotificados = mutableSetOf<String>()
    private val pedidosClienteEstados = mutableMapOf<String, String>() // pedidoId -> lastEstado
    private val chatNotificados = mutableSetOf<String>()

    companion object {
        private val pedidosRechazadosGlobal = java.util.Collections.synchronizedSet(mutableSetOf<String>())

        fun marcarPedidoRechazado(pedidoId: String) {
            pedidosRechazadosGlobal.add(pedidoId)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        NotificationService.init(this)
        SessionManager.init(this)
        iniciarEnPrimerPlano()
        iniciarObservador()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    private var ultimoUsuarioId: String? = null
    private var lecturaInicial = true

    private inline fun avisar(bloque: () -> Unit) {
        if (!lecturaInicial) bloque()
    }

    private fun iniciarEnPrimerPlano() {
        try {
            val notificacion = NotificationService.crearNotificacionServicio(this)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NotificationService.ID_NOTIFICACION_SERVICIO,
                    notificacion,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NotificationService.ID_NOTIFICACION_SERVICIO, notificacion)
            }
        } catch (e: Exception) {
            android.util.Log.w("AppNotificationService", "No se pudo iniciar en primer plano: ${e.message}")
        }
    }

    private fun iniciarObservador() {
        serviceScope.launch {
            while (isActive) {
                try {
                    val usuario = SessionManager.perfilParaNotificaciones()
                    val rol = usuario?.rol

                    // Al cambiar de usuario o cerrar sesión, reiniciar la memoria de notificados
                    if (usuario?.id != ultimoUsuarioId) {
                        ultimoUsuarioId = usuario?.id
                        lecturaInicial = true
                        clientesNotificados.clear()
                        waitlistNotificados.clear()
                        pedidosMozoNotificados.clear()
                        pedidosCocinaNotificados.clear()
                        pedidosBarNotificados.clear()
                        pedidosListosNotificados.clear()
                        cuentasSolicitadasNotificadas.clear()
                        pagosNotificados.clear()
                        pagosConfirmadosNotificados.clear()
                        pedidosClienteEstados.clear()
                        chatNotificados.clear()
                    }

                    if (usuario == null) {
                        delay(2800)
                        continue
                    }

                    when (rol) {
                        "dueno", "supervisor" -> {
                            // Punto 6: Aviso al Dueño/Supervisor de nuevo cliente pendiente de aprobación
                            val pendientes = PerfilRepository.getClientes().filter { it.estado == "pendiente" }
                            for (c in pendientes) {
                                if (!clientesNotificados.contains(c.id)) {
                                    clientesNotificados.add(c.id)
                                    avisar { NotificationService.notificarNuevoCliente(applicationContext, c.nombreCompleto) }
                                }
                            }
                        }

                        "metre" -> {
                            // Punto 9: Aviso al Mètre de cliente en lista de espera
                            val enEspera = WaitlistRepository.getEsperando()
                            for (item in enEspera) {
                                if (!waitlistNotificados.contains(item.id)) {
                                    waitlistNotificados.add(item.id)
                                    avisar { NotificationService.notificarClienteEnEspera(applicationContext, item.nombre) }
                                }
                            }
                        }

                        "mozo", "dueno", "supervisor" -> {
                            // Puntos 12 y 13: Aviso al Mozo de comanda nueva o comanda modificada reenviada por la mesa
                            if (rol == "mozo") {
                                val comandas = PedidoRepository.getPedidosPendientes()
                                val idsPendientes = comandas.map { it.id }.toSet()

                                // Si una comanda dejó de estar pendiente (ej: fue rechazada o confirmada),
                                // se limpia de los notificados para volver a avisar si se reenvía modificada.
                                pedidosMozoNotificados.retainAll(idsPendientes)

                                for (pedido in comandas) {
                                    if (!pedidosMozoNotificados.contains(pedido.id)) {
                                        pedidosMozoNotificados.add(pedido.id)
                                        if (pedidosRechazadosGlobal.contains(pedido.id)) {
                                            pedidosRechazadosGlobal.remove(pedido.id)
                                            avisar { NotificationService.notificarPedidoModificadoReenviado(applicationContext, pedido.numeroMesa) }
                                        } else {
                                            avisar { NotificationService.notificarNuevoPedido(applicationContext, pedido.numeroMesa) }
                                        }
                                    }
                                }

                                for (pedido in PedidoRepository.getPedidosListos()) {
                                    if (pedidosListosNotificados.add(pedido.id)) {
                                        avisar { NotificationService.notificarPedidoCompleto(applicationContext, pedido.numeroMesa) }
                                    }
                                }
                            }

                            // Punto 11: Aviso a los Mozos de nuevas consultas enviadas por comensales (Dispositivo 1 y 4)
                            val ultimosMensajes = ChatRepository.getUltimosMensajes(limit = 15)
                            for (msg in ultimosMensajes) {
                                if (!msg.esMozo && !chatNotificados.contains(msg.id) && msg.remitenteId != usuario.id) {
                                    chatNotificados.add(msg.id)
                                    val numMesa = MesaRepository.getPorId(msg.mesaId)?.numero
                                    avisar { NotificationService.notificarMensajeChat(
                                        context = applicationContext,
                                        remitente = msg.remitenteNombre,
                                        mensaje = msg.mensaje,
                                        mesaId = msg.mesaId,
                                        numeroMesa = numMesa,
                                        esRespuestaMozo = false
                                    ) }
                                }
                            }
                        }

                        "cocinero" -> {
                            // Punto 16: Notificación push al Cocinero cuando ingresa una comanda con platos confirmados
                            val comandasCocina = PedidoRepository.getPedidosParaCocina()
                            for (pedido in comandasCocina) {
                                if (!pedidosCocinaNotificados.contains(pedido.id)) {
                                    pedidosCocinaNotificados.add(pedido.id)
                                    avisar { NotificationService.notificarNuevaComandaSector(applicationContext, pedido.numeroMesa, "cocina") }
                                }
                            }
                        }

                        "cantinero" -> {
                            // Punto 17: Notificación push al Cantinero cuando ingresa una comanda con bebidas confirmadas
                            val comandasBar = PedidoRepository.getPedidosParaBar()
                            for (pedido in comandasBar) {
                                if (!pedidosBarNotificados.contains(pedido.id)) {
                                    pedidosBarNotificados.add(pedido.id)
                                    avisar { NotificationService.notificarNuevaComandaSector(applicationContext, pedido.numeroMesa, "bar") }
                                }
                            }
                        }

                        "cliente_registrado", "cliente_anonimo" -> {
                            // Punto 10: Notificación push al cliente cuando el Mètre le asigna una mesa
                            val entradaActiva = WaitlistRepository.getEntradaActiva(usuario.id, usuario.nombreCompleto)
                            if (entradaActiva != null && entradaActiva.estado == "asignada" && !waitlistNotificados.contains(entradaActiva.id)) {
                                waitlistNotificados.add(entradaActiva.id)
                                val numMesa = entradaActiva.mesaId?.let { MesaRepository.getPorId(it)?.numero } ?: 1
                                SessionManager.guardarMesaAsignada(entradaActiva.mesaId, numMesa)
                                avisar { NotificationService.notificarMesaAsignada(applicationContext, numMesa) }
                            }

                            // Punto 13: Notificaciones al cliente sobre aprobación o rechazo de su comanda
                            val mesaId = SessionManager.mesaAsignadaId ?: entradaActiva?.mesaId
                            if (!mesaId.isNullOrBlank()) {
                                val ultimoPedido = PedidoRepository.getUltimoPedidoMesa(mesaId)
                                if (ultimoPedido != null) {
                                    val estadoPrevio = pedidosClienteEstados[ultimoPedido.id]
                                    if (estadoPrevio != ultimoPedido.estado) {
                                        pedidosClienteEstados[ultimoPedido.id] = ultimoPedido.estado
                                        if (ultimoPedido.estado == EstadoPedido.CONFIRMADO.value) {
                                            avisar { NotificationService.notificarPedidoAprobado(applicationContext, ultimoPedido.numeroMesa) }
                                        } else if (ultimoPedido.estado == EstadoPedido.RECHAZADO.value) {
                                            avisar { NotificationService.notificarPedidoRechazado(
                                                applicationContext,
                                                ultimoPedido.numeroMesa,
                                                ultimoPedido.motivoRechazo ?: "Por favor revisá los productos seleccionados."
                                            ) }
                                        } else if (ultimoPedido.estado == EstadoPedido.EN_PREPARACION.value) {
                                            avisar { NotificationService.notificarPedidoEnPreparacion(applicationContext, ultimoPedido.numeroMesa) }
                                        } else if (ultimoPedido.estado == EstadoPedido.LISTO.value) {
                                            avisar { NotificationService.notificarPedidoListoCliente(applicationContext, ultimoPedido.numeroMesa) }
                                        } else if (ultimoPedido.estado == EstadoPedido.ENTREGADO.value && estadoPrevio == EstadoPedido.LISTO.value) {
                                            avisar { NotificationService.notificarPedidoEntregado(applicationContext, ultimoPedido.numeroMesa) }
                                        }
                                    }
                                }

                                // Punto 11: Notificación push al cliente de respuesta del mozo (con nombre de mozo y fecha)
                                val mensajes = ChatRepository.getMensajesPorMesa(mesaId)
                                val numMesa = SessionManager.numeroMesaAsignada ?: MesaRepository.getPorId(mesaId)?.numero ?: 1
                                for (msg in mensajes) {
                                    if (msg.esMozo && !chatNotificados.contains(msg.id) && msg.remitenteId != usuario.id) {
                                        chatNotificados.add(msg.id)
                                        avisar { NotificationService.notificarMensajeChat(
                                            context = applicationContext,
                                            remitente = msg.remitenteNombre,
                                            mensaje = msg.mensaje,
                                            mesaId = mesaId,
                                            numeroMesa = numMesa,
                                            esRespuestaMozo = true
                                        ) }
                                    }
                                }
                            }
                        }
                    }
                    if (rol == "mozo") {
                        for (cuenta in CuentaRepository.getPorEstado(EstadoCuenta.SOLICITADA)) {
                            if (cuentasSolicitadasNotificadas.add(cuenta.id)) {
                                avisar { NotificationService.notificarCuentaSolicitada(applicationContext, cuenta.numeroMesa) }
                            }
                        }
                    }

                    if (rol == "mozo" || rol == "dueno" || rol == "supervisor") {
                        for (cuenta in CuentaRepository.getPorEstado(EstadoCuenta.PAGADA_PENDIENTE)) {
                            if (pagosNotificados.add(cuenta.id)) {
                                avisar {
                                    NotificationService.notificarPagoRealizado(
                                        applicationContext,
                                        cuenta.numeroMesa,
                                        FormatoMoneda.formatear(cuenta.total)
                                    )
                                }
                            }
                        }
                    }

                    if (rol == "dueno" || rol == "supervisor") {
                        for (cuenta in CuentaRepository.getUltimasConfirmadas()) {
                            if (pagosConfirmadosNotificados.add(cuenta.id)) {
                                avisar {
                                    NotificationService.notificarPagoConfirmado(
                                        applicationContext,
                                        cuenta.numeroMesa,
                                        FormatoMoneda.formatear(cuenta.total)
                                    )
                                }
                            }
                        }
                    }

                    if (rol == "cliente_registrado" || rol == "cliente_anonimo") {
                        val estadia = SessionManager.estadiaId
                        if (estadia != null) {
                            val cuenta = CuentaRepository.getPorEstadia(estadia)
                            if (cuenta != null && cuenta.estadoEnum == EstadoCuenta.CONFIRMADA) {
                                if (pagosConfirmadosNotificados.add(cuenta.id)) {
                                    avisar { NotificationService.notificarPagoConfirmadoCliente(applicationContext, cuenta.numeroMesa) }
                                }
                                SessionManager.limpiarMesaAsignada()
                            }
                        }
                    }

                    lecturaInicial = false
                } catch (_: Exception) {
                    // Fallos transitorios de conexión se ignoran en el loop de fondo
                }
                delay(2800)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
    }
}
