package com.example.tfi.features.tables

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.model.EstadoMesa
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.data.repository.MesaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Estados posibles de la UI de mesas.
 */
sealed class TableUiState {
    object Idle : TableUiState()
    object Loading : TableUiState()
    object Success : TableUiState()
    data class Error(val mensaje: String) : TableUiState()
}

/**
 * ViewModel para la gestión de mesas.
 * Responsable de: listar mesas, cambiar disponibilidad y buscar por QR.
 */
class TableViewModel : ViewModel() {

    private val _mesas = MutableStateFlow<List<Mesa>>(emptyList())
    val mesas: StateFlow<List<Mesa>> = _mesas.asStateFlow()

    private val _uiState = MutableStateFlow<TableUiState>(TableUiState.Idle)
    val uiState: StateFlow<TableUiState> = _uiState.asStateFlow()

    private val _mesaEscaneada = MutableStateFlow<Mesa?>(null)
    val mesaEscaneada: StateFlow<Mesa?> = _mesaEscaneada.asStateFlow()

    init {
        cargarMesas()
    }

    /**
     * Crea una nueva mesa. Perfil requerido: dueño o supervisor (se valida en la UI).
     * Genera el código QR de forma automática con el número de mesa.
     */
    fun agregarMesa(
        numero: Int,
        cantidadComensales: Int,
        tipo: String
    ) {
        _uiState.value = TableUiState.Loading
        viewModelScope.launch {
            try {
                val existente = MesaRepository.getPorNumero(numero)
                if (existente != null) {
                    _uiState.value = TableUiState.Error(
                        "Ya existe una mesa con el número $numero."
                    )
                    return@launch
                }
 
                val nueva = Mesa(
                    id = java.util.UUID.randomUUID().toString(),
                    numero = numero,
                    cantidadComensales = cantidadComensales,
                    tipo = tipo,
                    disponibilidad = EstadoMesa.LIBRE.value,
                    fotoUrl = null, // TODO: subir a Supabase Storage cuando esté ese flujo listo
                    codigoQr = com.example.tfi.shared.utils.QrGenerator.contenidoMesa(numero)
                )
                MesaRepository.insertar(nueva)
                cargarMesas()
                _uiState.value = TableUiState.Success

            } catch (e: Exception) {
                _uiState.value = TableUiState.Error("Error al agregar la mesa: ${e.message}")
            }
        }
    }

    /** Carga todas las mesas ordenadas por número. */
    fun cargarMesas() {
        _uiState.value = TableUiState.Loading
        viewModelScope.launch {
            try {
                _mesas.value = MesaRepository.getTodas()
                _uiState.value = TableUiState.Idle
            } catch (e: Exception) {
                _uiState.value = TableUiState.Error("Error al cargar mesas: ${e.message}")
            }
        }
    }

    /** Carga silenciosa periódica para sincronización en tiempo real sin spinner intrusivo */
    fun cargarMesasSilencioso() {
        viewModelScope.launch {
            try {
                _mesas.value = MesaRepository.getTodas()
            } catch (e: Exception) {
                // Silenciar error transitorio
            }
        }
    }

    /**
     * Marca una mesa como ocupada.
     * Llamar cuando el metre/mozo asigna un cliente a una mesa.
     */
    fun ocuparMesa(id: String) {
        // Actualización optimista inmediata en UI
        _mesas.value = _mesas.value.map {
            if (it.id == id) it.copy(disponibilidad = EstadoMesa.OCUPADA.value) else it
        }
        viewModelScope.launch {
            try {
                MesaRepository.actualizarDisponibilidad(id, EstadoMesa.OCUPADA.value)
                _mesas.value = MesaRepository.getTodas()
            } catch (e: Exception) {
                _uiState.value = TableUiState.Error("Error al ocupar la mesa: ${e.message}")
            }
        }
    }

    /**
     * Marca una mesa como libre.
     * Llamar cuando se finaliza la estadía.
     */
    fun liberarMesa(id: String) {
        // Actualización optimista inmediata en UI
        _mesas.value = _mesas.value.map {
            if (it.id == id) it.copy(disponibilidad = EstadoMesa.LIBRE.value) else it
        }
        viewModelScope.launch {
            try {
                MesaRepository.actualizarDisponibilidad(id, EstadoMesa.LIBRE.value)
                _mesas.value = MesaRepository.getTodas()
            } catch (e: Exception) {
                _uiState.value = TableUiState.Error("Error al liberar la mesa: ${e.message}")
            }
        }
    }

    /**
     * Busca una mesa por su código QR (escaneado desde la cámara).
     */
    fun buscarPorQr(codigoQr: String) {
        _uiState.value = TableUiState.Loading
        viewModelScope.launch {
            try {
                val mesa = MesaRepository.getPorQr(codigoQr)
                _mesaEscaneada.value = mesa
                if (mesa == null) {
                    _uiState.value = TableUiState.Error("Mesa no encontrada para el QR escaneado.")
                } else {
                    _uiState.value = TableUiState.Success
                }
            } catch (e: Exception) {
                _uiState.value = TableUiState.Error("Error al buscar mesa por QR: ${e.message}")
            }
        }
    }

    fun limpiarMesaEscaneada() {
        _mesaEscaneada.value = null
    }

    fun resetearEstado() {
        _uiState.value = TableUiState.Idle
    }
}
