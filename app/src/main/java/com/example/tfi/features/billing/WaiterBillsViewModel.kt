package com.example.tfi.features.billing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.model.Cuenta
import com.example.tfi.core.data.model.EstadoCuenta
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.data.repository.CuentaRepository
import com.example.tfi.core.data.repository.PedidoRepository
import com.example.tfi.core.data.repository.WaitlistRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed class WaiterBillsUiState {
    object Idle : WaiterBillsUiState()
    object Loading : WaiterBillsUiState()
    data class Success(val mensaje: String) : WaiterBillsUiState()
    data class Error(val mensaje: String) : WaiterBillsUiState()
}

class WaiterBillsViewModel : ViewModel() {

    private val _cuentas = MutableStateFlow<List<Cuenta>>(emptyList())
    val cuentas: StateFlow<List<Cuenta>> = _cuentas.asStateFlow()

    private val _uiState = MutableStateFlow<WaiterBillsUiState>(WaiterBillsUiState.Idle)
    val uiState: StateFlow<WaiterBillsUiState> = _uiState.asStateFlow()

    private var jobObservacion: Job? = null

    // Una sola consulta: con dos, una cuenta que cambiaba de estado entre ambas desaparecía un ciclo
    private suspend fun consultar(): List<Cuenta> =
        CuentaRepository.getPorEstados(listOf(EstadoCuenta.PAGADA_PENDIENTE, EstadoCuenta.SOLICITADA))
            .sortedByDescending { it.estadoEnum == EstadoCuenta.PAGADA_PENDIENTE }

    fun iniciarObservacion() {
        jobObservacion?.cancel()
        jobObservacion = viewModelScope.launch {
            while (isActive) {
                try {
                    _cuentas.value = consultar()
                } catch (_: Exception) {
                    // Ante un error de red se conserva la última lista en vez de vaciarla
                }
                delay(2500)
            }
        }
    }

    fun detenerObservacion() {
        jobObservacion?.cancel()
        jobObservacion = null
    }

    fun confirmarPago(cuenta: Cuenta, mozo: Perfil?) {
        _uiState.value = WaiterBillsUiState.Loading
        viewModelScope.launch {
            try {
                val fresca = CuentaRepository.getPorId(cuenta.id)
                    ?: throw IllegalStateException("No encontramos la cuenta de la Mesa N° ${cuenta.numeroMesa}.")

                when (fresca.estadoEnum) {
                    EstadoCuenta.CONFIRMADA -> {
                        _cuentas.value = consultar()
                        _uiState.value = WaiterBillsUiState.Success("El pago de la Mesa N° ${fresca.numeroMesa} ya había sido confirmado.")
                        return@launch
                    }
                    EstadoCuenta.SOLICITADA -> throw IllegalStateException("El cliente de la Mesa N° ${fresca.numeroMesa} todavía no realizó el pago.")
                    EstadoCuenta.PAGADA_PENDIENTE -> Unit
                }

                PedidoRepository.validarMesaSinPedidosPendientes(fresca.mesaId, fresca.numeroMesa)
                CuentaRepository.confirmarPago(fresca.id, mozo?.id ?: "")
                val mesaLiberada = liberarMesaConReintentos(fresca.mesaId)
                _cuentas.value = consultar()
                _uiState.value = if (mesaLiberada) {
                    WaiterBillsUiState.Success("Pago confirmado. La Mesa N° ${fresca.numeroMesa} quedó libre.")
                } else {
                    WaiterBillsUiState.Error("El pago quedó confirmado, pero no pudimos liberar la Mesa N° ${fresca.numeroMesa}. Liberala desde \"Mesas\" con la opción de desocupar.")
                }
            } catch (e: Exception) {
                _uiState.value = WaiterBillsUiState.Error(e.message ?: "No pudimos confirmar el pago.")
            }
        }
    }

    private suspend fun liberarMesaConReintentos(mesaId: String): Boolean {
        repeat(3) { vuelta ->
            try {
                WaitlistRepository.desocuparMesa(mesaId)
                return true
            } catch (e: Exception) {
                android.util.Log.e("WaiterBillsViewModel", "Intento ${vuelta + 1} de liberar la mesa falló: ${e.message}")
                if (vuelta < 2) delay(1000)
            }
        }
        return false
    }

    fun resetearEstado() {
        _uiState.value = WaiterBillsUiState.Idle
    }

    override fun onCleared() {
        detenerObservacion()
        super.onCleared()
    }
}
