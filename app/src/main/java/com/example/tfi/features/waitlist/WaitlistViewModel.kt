package com.example.tfi.features.waitlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.model.EstadoMesa
import com.example.tfi.core.data.model.ListaEspera
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.data.repository.MesaRepository
import com.example.tfi.core.data.repository.WaitlistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class WaitlistUiState {
    object Idle : WaitlistUiState()
    object Loading : WaitlistUiState()
    object Success : WaitlistUiState()
    data class Error(val mensaje: String) : WaitlistUiState()
}

/**
 * Cubre Punto 9 (ingreso a la lista de espera) y Punto 10 (asignación de
 * mesa por el metre + confirmación del cliente escaneando el QR de la mesa).
 */
class WaitlistViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<WaitlistUiState>(WaitlistUiState.Idle)
    val uiState: StateFlow<WaitlistUiState> = _uiState.asStateFlow()

    private val _lista = MutableStateFlow<List<ListaEspera>>(emptyList())
    val lista: StateFlow<List<ListaEspera>> = _lista.asStateFlow()

    /** La entrada del cliente que está usando la app en este dispositivo. */
    private val _miEntrada = MutableStateFlow<ListaEspera?>(null)
    val miEntrada: StateFlow<ListaEspera?> = _miEntrada.asStateFlow()

    /** Punto 9: un cliente (anónimo o registrado) se anuncia. */
    fun anunciarse(nombre: String, esAnonimo: Boolean, perfilId: String? = null, fotoUrl: String? = null) {
        _uiState.value = WaitlistUiState.Loading
        viewModelScope.launch {
            try {
                val nueva = ListaEspera(
                    id = "",
                    nombre = nombre.trim(),
                    fotoUrl = fotoUrl,
                    esAnonimo = esAnonimo,
                    perfilId = perfilId,
                    estado = "esperando"
                )
                val creada = WaitlistRepository.insertar(nueva)
                _miEntrada.value = creada
                _uiState.value = WaitlistUiState.Success
            } catch (e: Exception) {
                _uiState.value = WaitlistUiState.Error("No se pudo unir a la lista de espera: ${e.message}")
            }
        }
    }

    /** Vista del metre: carga quiénes están esperando. */
    fun cargarListaEspera() {
        viewModelScope.launch {
            try {
                _lista.value = WaitlistRepository.getEsperando()
            } catch (e: Exception) {
                _uiState.value = WaitlistUiState.Error("Error al cargar la lista: ${e.message}")
            }
        }
    }

    /** Punto 9: sacar a alguien de la lista (se fue, desistió, etc.). */
    fun eliminarDeLista(id: String) {
        viewModelScope.launch {
            try {
                WaitlistRepository.eliminar(id)
                cargarListaEspera()
            } catch (e: Exception) {
                _uiState.value = WaitlistUiState.Error("Error al eliminar de la lista: ${e.message}")
            }
        }
    }

    /**
     * Punto 10: el metre asigna una mesa libre a alguien de la lista.
     * La mesa pasa a RESERVADA (no LIBRE, no OCUPADA) hasta que el
     * cliente confirme escaneando su QR — así nadie más se la puede
     * llevar mientras tanto.
     */
    fun asignarMesa(entradaId: String, mesa: Mesa) {
        if (!mesa.estaLibre) {
            _uiState.value = WaitlistUiState.Error("Esa mesa ya no está libre.")
            return
        }
        _uiState.value = WaitlistUiState.Loading
        viewModelScope.launch {
            try {
                WaitlistRepository.asignarMesa(entradaId, mesa.id)
                MesaRepository.actualizarDisponibilidad(mesa.id, EstadoMesa.RESERVADA.value)
                cargarListaEspera()
                _uiState.value = WaitlistUiState.Success
            } catch (e: Exception) {
                _uiState.value = WaitlistUiState.Error("Error al asignar la mesa: ${e.message}")
            }
        }
    }

    /**
     * Punto 10: el cliente escaneó el QR de una mesa. Confirma la
     * vinculación SOLO si es exactamente la mesa que le asignaron.
     */
    fun confirmarMesaEscaneada(
        entradaId: String,
        mesaEscaneada: Mesa,
        onConfirmada: () -> Unit,
        onNoCoincide: (numeroCorrecto: Int?) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val entrada = WaitlistRepository.getPorId(entradaId)
                if (entrada?.mesaId != mesaEscaneada.id) {
                    val mesaCorrecta = entrada?.mesaId?.let { MesaRepository.getPorId(it) }
                    onNoCoincide(mesaCorrecta?.numero)
                    return@launch
                }
                WaitlistRepository.marcarAtendida(entradaId)
                MesaRepository.actualizarDisponibilidad(mesaEscaneada.id, EstadoMesa.OCUPADA.value)
                onConfirmada()
            } catch (e: Exception) {
                _uiState.value = WaitlistUiState.Error("Error al confirmar la mesa: ${e.message}")
            }
        }
    }

    fun resetearEstado() {
        _uiState.value = WaitlistUiState.Idle
    }
}