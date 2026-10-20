package com.example.tfi.features.orders

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.EstadoPedido
import com.example.tfi.core.data.model.EstadoSector
import com.example.tfi.core.data.model.ItemPedido
import com.example.tfi.core.data.model.Pedido
import com.example.tfi.core.data.repository.CuentaRepository
import com.example.tfi.core.data.repository.PedidoRepository
import com.example.tfi.core.data.repository.WaitlistRepository
import com.example.tfi.shared.services.NotificationService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Mientras el último pedido de la estadía no esté entregado (o cancelado) no se puede hacer otro: se pisaría el anterior.
 * Una vez entregado, el cliente puede pedir de nuevo (ej: postres) y la cuenta suma todos los pedidos.
 */
fun pedidoBloqueaNuevo(pedido: Pedido?): Boolean =
    pedido != null && pedido.estadoEnum !in listOf(EstadoPedido.CANCELADO, EstadoPedido.ENTREGADO)

sealed class OrdersUiState {
    object Idle : OrdersUiState()
    object Loading : OrdersUiState()
    data class Success(val pedido: Pedido? = null) : OrdersUiState()
    data class Error(val mensaje: String) : OrdersUiState()
}

class OrdersViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<OrdersUiState>(OrdersUiState.Idle)
    val uiState: StateFlow<OrdersUiState> = _uiState.asStateFlow()

    private val _pedidosPendientes = MutableStateFlow<List<Pedido>>(emptyList())
    val pedidosPendientes: StateFlow<List<Pedido>> = _pedidosPendientes.asStateFlow()

    private val _pedidosEnCurso = MutableStateFlow<List<Pedido>>(emptyList())
    val pedidosEnCurso: StateFlow<List<Pedido>> = _pedidosEnCurso.asStateFlow()

    private val _pedidosSector = MutableStateFlow<List<Pedido>>(emptyList())
    val pedidosSector: StateFlow<List<Pedido>> = _pedidosSector.asStateFlow()

    private val _pedidoActualMesa = MutableStateFlow<Pedido?>(null)
    val pedidoActualMesa: StateFlow<Pedido?> = _pedidoActualMesa.asStateFlow()

    /** Algún pedido de la estadía ya fue confirmado por el mozo: habilita los juegos aunque haya otro pedido nuevo pendiente */
    private val _estadiaConPedidoConfirmado = MutableStateFlow(false)
    val estadiaConPedidoConfirmado: StateFlow<Boolean> = _estadiaConPedidoConfirmado.asStateFlow()

    /** Punto 12: El cliente realiza el pedido con los productos y cantidades elegidas */
    fun realizarPedido(
        context: Context,
        mesaId: String,
        numeroMesa: Int,
        clienteId: String?,
        nombreCliente: String,
        items: List<ItemPedido>,
        tiempoEstimado: Int
    ) {
        if (items.isEmpty()) {
            _uiState.value = OrdersUiState.Error("Debés seleccionar al menos un producto para realizar el pedido.")
            return
        }

        _uiState.value = OrdersUiState.Loading
        viewModelScope.launch {
            try {
                val pedidoPrevio = PedidoRepository.getUltimoPedidoMesa(mesaId)
                if (pedidoBloqueaNuevo(pedidoPrevio)) {
                    _pedidoActualMesa.value = pedidoPrevio
                    _uiState.value = OrdersUiState.Error(
                        if (pedidoPrevio?.estado == EstadoPedido.RECHAZADO.value)
                            "Tu pedido anterior fue rechazado. Modificalo o cancelalo desde \"Estado de tu pedido\" antes de hacer uno nuevo."
                        else
                            "Ya hay un pedido en curso para la Mesa N° $numeroMesa. Podés seguirlo desde \"Estado de tu pedido\"."
                    )
                    return@launch
                }
                val total = items.sumOf { it.subtotal }
                val estadiaId = SessionManager.usuario?.let { perfil ->
                    try {
                        WaitlistRepository.resolverEstadiaId(perfil)
                    } catch (_: Exception) {
                        SessionManager.estadiaId
                    }
                }
                // Sin estadía el pedido no se podría cobrar en la cuenta
                if (estadiaId == null) {
                    _uiState.value = OrdersUiState.Error("No encontramos tu estadía en el local. Escaneá el QR de tu mesa e intentá de nuevo.")
                    return@launch
                }
                if (CuentaRepository.getPorEstadia(estadiaId) != null) {
                    _uiState.value = OrdersUiState.Error("Ya pediste la cuenta de la Mesa N° $numeroMesa, así que no se pueden agregar pedidos nuevos.")
                    return@launch
                }
                val nuevoPedido = Pedido(
                    id = java.util.UUID.randomUUID().toString(),
                    mesaId = mesaId,
                    numeroMesa = numeroMesa,
                    clienteId = clienteId,
                    nombreCliente = nombreCliente,
                    estado = EstadoPedido.PENDIENTE.value,
                    total = total,
                    tiempoEstimadoMin = tiempoEstimado,
                    listaEsperaId = estadiaId,
                    items = items
                )
                val creado = PedidoRepository.crearPedido(nuevoPedido)
                _pedidoActualMesa.value = creado
                // El aviso al Mozo lo gestiona AppNotificationService en el dispositivo destinatario
                _uiState.value = OrdersUiState.Success(creado)
            } catch (e: Exception) {
                _uiState.value = OrdersUiState.Error("Error al registrar el pedido: ${e.message}")
            }
        }
    }

    private var jobPedidosPendientes: Job? = null

    /** Punto 13 (Mozo): Observación periódica de comandas pendientes para sync multi-dispositivo */
    fun iniciarObservacionPedidosPendientes() {
        jobPedidosPendientes?.cancel()
        jobPedidosPendientes = viewModelScope.launch {
            while (isActive) {
                try {
                    _pedidosPendientes.value = PedidoRepository.getPedidosPendientes()
                } catch (e: Exception) {
                    // Silenciar fallos transitorios de conexión
                }
                try {
                    _pedidosEnCurso.value = PedidoRepository.getPedidosEnCurso()
                } catch (_: Exception) {
                }
                delay(2500)
            }
        }
    }

    fun detenerObservacionPedidosPendientes() {
        jobPedidosPendientes?.cancel()
        jobPedidosPendientes = null
    }

    /** Punto 13 (Mozo): Carga todos los pedidos pendientes */
    fun cargarPedidosPendientes() {
        viewModelScope.launch {
            try {
                _pedidosPendientes.value = PedidoRepository.getPedidosPendientes()
            } catch (e: Exception) {
                _uiState.value = OrdersUiState.Error("Error al cargar pedidos: ${e.message}")
            }
        }
    }

    private var jobPedidoMesa: Job? = null

    /** Observación periódica del pedido de una mesa */
    fun iniciarObservacionPedidoMesa(mesaId: String) {
        jobPedidoMesa?.cancel()
        jobPedidoMesa = viewModelScope.launch {
            while (isActive) {
                try {
                    asegurarEstadia()
                    _pedidoActualMesa.value = PedidoRepository.getUltimoPedidoMesa(mesaId)
                    _estadiaConPedidoConfirmado.value = PedidoRepository.getPedidosEstadia(mesaId).any {
                        it.estadoEnum in listOf(EstadoPedido.CONFIRMADO, EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO, EstadoPedido.ENTREGADO)
                    }
                } catch (e: Exception) {
                    // Silenciar
                }
                delay(2500)
            }
        }
    }

    private suspend fun asegurarEstadia() {
        val perfil = SessionManager.usuario ?: return
        val esCliente = perfil.rol == "cliente_registrado" || perfil.rol == "cliente_anonimo"
        if (esCliente && SessionManager.estadiaId == null) {
            WaitlistRepository.resolverEstadiaId(perfil)
        }
    }

    fun detenerObservacionPedidoMesa() {
        jobPedidoMesa?.cancel()
        jobPedidoMesa = null
    }

    /** Carga el pedido activo de una mesa puntual */
    fun cargarPedidoMesa(mesaId: String) {
        viewModelScope.launch {
            try {
                asegurarEstadia()
                _pedidoActualMesa.value = PedidoRepository.getUltimoPedidoMesa(mesaId)
            } catch (e: Exception) {
                _pedidoActualMesa.value = null
            }
        }
    }

    /** Punto 13 (Mozo): Aprueba el pedido */
    fun confirmarPedido(context: Context, pedido: Pedido) {
        _uiState.value = OrdersUiState.Loading
        viewModelScope.launch {
            try {
                PedidoRepository.confirmarYDerivar(pedido)
                // El aviso al comensal lo gestiona AppNotificationService en su dispositivo
                cargarPedidosPendientes()
                _pedidosEnCurso.value = PedidoRepository.getPedidosEnCurso()
                _uiState.value = OrdersUiState.Success()
            } catch (e: Exception) {
                _uiState.value = OrdersUiState.Error("Error al confirmar pedido: ${e.message}")
            }
        }
    }

    /** Punto 13 (Mozo): Rechaza el pedido con motivo */
    fun rechazarPedido(context: Context, pedido: Pedido, motivo: String) {
        _uiState.value = OrdersUiState.Loading
        viewModelScope.launch {
            try {
                PedidoRepository.actualizarEstado(
                    id = pedido.id,
                    nuevoEstado = EstadoPedido.RECHAZADO.value,
                    motivoRechazo = motivo
                )
                com.example.tfi.shared.services.AppNotificationService.marcarPedidoRechazado(pedido.id)
                // El aviso de rechazo al comensal lo gestiona AppNotificationService en su dispositivo
                cargarPedidosPendientes()
                _uiState.value = OrdersUiState.Success()
            } catch (e: Exception) {
                _uiState.value = OrdersUiState.Error("Error al rechazar pedido: ${e.message}")
            }
        }
    }

    /** Punto 13 (Cliente): Reenvía el pedido modificado tras haber sido rechazado */
    fun reenviarPedidoModificado(
        context: Context,
        pedidoOriginal: Pedido,
        itemsModificados: List<ItemPedido>,
        tiempoEstimadoMin: Int = pedidoOriginal.tiempoEstimadoMin
    ) {
        _uiState.value = OrdersUiState.Loading
        viewModelScope.launch {
            try {
                val totalNuevo = itemsModificados.sumOf { it.subtotal }
                val pedidoActualizado = pedidoOriginal.copy(
                    estado = EstadoPedido.PENDIENTE.value,
                    total = totalNuevo,
                    tiempoEstimadoMin = tiempoEstimadoMin,
                    motivoRechazo = null,
                    items = itemsModificados
                )
                val guardado = PedidoRepository.actualizarPedido(pedidoActualizado)
                _pedidoActualMesa.value = guardado
                // El aviso de reenviado al mozo lo gestiona AppNotificationService
                _uiState.value = OrdersUiState.Success(guardado)
            } catch (e: Exception) {
                _uiState.value = OrdersUiState.Error("Error al reenviar comanda: ${e.message}")
            }
        }
    }

    /** Permite al cliente cancelar definitivamente una comanda rechazada */
    fun cancelarPedido(pedidoId: String) {
        _uiState.value = OrdersUiState.Loading
        viewModelScope.launch {
            try {
                PedidoRepository.actualizarEstado(pedidoId, EstadoPedido.CANCELADO.value)
                _pedidoActualMesa.value = null
                _uiState.value = OrdersUiState.Success(null)
            } catch (e: Exception) {
                _uiState.value = OrdersUiState.Error("Error al cancelar la comanda: ${e.message}")
            }
        }
    }

    private var jobSector: Job? = null

    /** Puntos 16 y 17 (Cocina y Bar): Observación continua de pedidos derivados */
    fun iniciarObservacionSector(sector: String) {
        jobSector?.cancel()
        jobSector = viewModelScope.launch {
            while (isActive) {
                try {
                    _pedidosSector.value = PedidoRepository.getPedidosParaSector(sector)
                } catch (e: Exception) {
                    // Silenciar
                }
                delay(2500)
            }
        }
    }

    fun detenerObservacionSector() {
        jobSector?.cancel()
        jobSector = null
    }

    /** Punto 16: Marca el pedido en preparación / cocción */
    fun marcarPedidoEnPreparacion(pedido: Pedido, sector: String) {
        _uiState.value = OrdersUiState.Loading
        viewModelScope.launch {
            try {
                PedidoRepository.actualizarEstadoSector(pedido.id, sector, EstadoSector.EN_PREPARACION)
                _pedidosSector.value = PedidoRepository.getPedidosParaSector(sector)
                _uiState.value = OrdersUiState.Success()
            } catch (e: Exception) {
                _uiState.value = OrdersUiState.Error("No pudimos marcar el pedido en preparación: ${e.message}")
            }
        }
    }

    /** Marca el pedido como listo para que el mozo lo retire */
    fun marcarPedidoListo(pedido: Pedido, sector: String) {
        _uiState.value = OrdersUiState.Loading
        viewModelScope.launch {
            try {
                PedidoRepository.actualizarEstadoSector(pedido.id, sector, EstadoSector.LISTO)
                _pedidosSector.value = PedidoRepository.getPedidosParaSector(sector)
                _uiState.value = OrdersUiState.Success()
            } catch (e: Exception) {
                _uiState.value = OrdersUiState.Error("No pudimos marcar el pedido como listo: ${e.message}")
            }
        }
    }

    fun entregarPedido(pedido: Pedido) {
        if (!pedido.esListo) {
            _uiState.value = OrdersUiState.Error("El pedido de la Mesa N° ${pedido.numeroMesa} todavía no está completo en todos los sectores.")
            return
        }
        _uiState.value = OrdersUiState.Loading
        viewModelScope.launch {
            try {
                PedidoRepository.marcarEntregado(pedido.id)
                _pedidosEnCurso.value = PedidoRepository.getPedidosEnCurso()
                _uiState.value = OrdersUiState.Success()
            } catch (e: Exception) {
                _uiState.value = OrdersUiState.Error("Error al registrar la entrega: ${e.message}")
            }
        }
    }

    fun confirmarRecepcion(pedido: Pedido) {
        if (!pedido.esEntregado) return
        _uiState.value = OrdersUiState.Loading
        viewModelScope.launch {
            try {
                PedidoRepository.confirmarRecepcion(pedido.id)
                _pedidoActualMesa.value = PedidoRepository.getUltimoPedidoMesa(pedido.mesaId)
                _uiState.value = OrdersUiState.Success(_pedidoActualMesa.value)
            } catch (e: Exception) {
                _uiState.value = OrdersUiState.Error("Error al confirmar la recepción: ${e.message}")
            }
        }
    }

    fun resetearEstado() {
        _uiState.value = OrdersUiState.Idle
    }
}
