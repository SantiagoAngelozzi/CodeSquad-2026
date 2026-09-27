package com.example.tfi.features.billing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.model.EstadoPedido
import com.example.tfi.core.data.model.ItemPedido
import com.example.tfi.core.data.model.ListaEspera
import com.example.tfi.core.data.repository.PedidoRepository
import com.example.tfi.core.data.repository.WaitlistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class BillingUiState {
    object Idle : BillingUiState()
    object Loading : BillingUiState()
    object Success : BillingUiState()
    data class Error(val mensaje: String) : BillingUiState()
}

data class DetalleCuenta(
    val items: List<ItemPedido>,
    val subtotal: Double,
    val descuentoJuegoPct: Int,
    val montoDescuento: Double,
    val propinaPct: Int?,
    val montoPropina: Double,
    val total: Double
)

class BillingViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<BillingUiState>(BillingUiState.Idle)
    val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    private val _detalle = MutableStateFlow<DetalleCuenta?>(null)
    val detalle: StateFlow<DetalleCuenta?> = _detalle.asStateFlow()

    /** Arma el detalle de la cuenta con lo pedido en la estadía actual (mesaId). */
    fun cargarCuenta(mesaId: String, entrada: ListaEspera) {
        viewModelScope.launch {
            try {
                val pedidos = PedidoRepository.getPedidosPorMesa(mesaId)
                    .filter { it.estadoEnum != EstadoPedido.RECHAZADO }
                val items = pedidos.flatMap { it.items }
                val subtotal = items.sumOf { it.subtotal }
                val montoDescuento = subtotal * (entrada.descuentoJuegoPct / 100.0)
                val subtotalConDescuento = subtotal - montoDescuento
                val montoPropina = entrada.propinaPct?.let { subtotalConDescuento * (it / 100.0) } ?: 0.0

                _detalle.value = DetalleCuenta(
                    items = items,
                    subtotal = subtotal,
                    descuentoJuegoPct = entrada.descuentoJuegoPct,
                    montoDescuento = montoDescuento,
                    propinaPct = entrada.propinaPct,
                    montoPropina = montoPropina,
                    total = subtotalConDescuento + montoPropina
                )
            } catch (e: Exception) {
                _uiState.value = BillingUiState.Error("Error al armar la cuenta: ${e.message}")
            }
        }
    }

    /** Punto 21: registra la propina elegida (leída del QR) y recalcula el total. */
    fun elegirPropina(entrada: ListaEspera, mesaId: String, propinaPct: Int) {
        _uiState.value = BillingUiState.Loading
        viewModelScope.launch {
            try {
                WaitlistRepository.guardarPropina(entrada.id, propinaPct)
                cargarCuenta(mesaId, entrada.copy(propinaPct = propinaPct))
                _uiState.value = BillingUiState.Success
            } catch (e: Exception) {
                _uiState.value = BillingUiState.Error("Error al guardar la propina: ${e.message}")
            }
        }
    }

    /** Punto 21 (cierre): el cliente confirma el pago simulado. */
    fun realizarPagoSimulado(entrada: ListaEspera) {
        _uiState.value = BillingUiState.Loading
        viewModelScope.launch {
            try {
                WaitlistRepository.marcarPagoSolicitado(entrada.id)
                _uiState.value = BillingUiState.Success
            } catch (e: Exception) {
                _uiState.value = BillingUiState.Error("Error al registrar el pago: ${e.message}")
            }
        }
    }

    fun resetearEstado() {
        _uiState.value = BillingUiState.Idle
    }
}