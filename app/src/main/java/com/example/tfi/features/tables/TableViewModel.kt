package com.example.tfi.features.tables

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.model.EstadoMesa
import com.example.tfi.core.data.model.ListaEspera
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.data.repository.MesaRepository
import com.example.tfi.core.data.repository.PedidosSinEntregarException
import com.example.tfi.core.data.repository.WaitlistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Representa una mesa con la información de su comensal ocupante (si existe).
 */
data class MesaConOcupante(
    val mesa: Mesa,
    val ocupante: ListaEspera? = null
)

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
 * Responsable de: listar mesas con comensales, cambiar disponibilidad, desocupar y buscar por QR.
 */
class TableViewModel : ViewModel() {

    private val _mesas = MutableStateFlow<List<Mesa>>(emptyList())
    val mesas: StateFlow<List<Mesa>> = _mesas.asStateFlow()

    private val _mesasConOcupantes = MutableStateFlow<List<MesaConOcupante>>(emptyList())
    val mesasConOcupantes: StateFlow<List<MesaConOcupante>> = _mesasConOcupantes.asStateFlow()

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

    /** Carga todas las mesas y las vincula con sus comensales en lista_espera. */
    fun cargarMesas() {
        _uiState.value = TableUiState.Loading
        viewModelScope.launch {
            try {
                val todas = MesaRepository.getTodas()
                _mesas.value = todas
                val asignaciones = WaitlistRepository.getAsignacionesActivas()
                _mesasConOcupantes.value = todas.map { mesa ->
                    val ocupante = asignaciones.firstOrNull { it.mesaId == mesa.id }
                    MesaConOcupante(mesa = mesa, ocupante = ocupante)
                }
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
                val todas = MesaRepository.getTodas()
                _mesas.value = todas
                val asignaciones = WaitlistRepository.getAsignacionesActivas()
                _mesasConOcupantes.value = todas.map { mesa ->
                    val ocupante = asignaciones.firstOrNull { it.mesaId == mesa.id }
                    MesaConOcupante(mesa = mesa, ocupante = ocupante)
                }
            } catch (e: Exception) {
                // Silenciar error transitorio
            }
        }
    }

    /**
     * Punto 10: Desocupa una mesa y retira al comensal asignado de la lista de espera.
     */
    fun desocuparMesaYQuitarCliente(mesaId: String) {
        _uiState.value = TableUiState.Loading
        viewModelScope.launch {
            try {
                WaitlistRepository.desocuparMesa(mesaId)
                cargarMesas()
                _uiState.value = TableUiState.Success
            } catch (e: PedidosSinEntregarException) {
                _uiState.value = TableUiState.Error(e.message ?: "La mesa tiene pedidos sin entregar.")
            } catch (e: Exception) {
                _uiState.value = TableUiState.Error("Error al desocupar la mesa: ${e.message}")
            }
        }
    }

    /**
     * Cambia la disponibilidad de una mesa a un estado específico.
     */
    fun cambiarDisponibilidad(mesaId: String, nuevoEstado: EstadoMesa) {
        viewModelScope.launch {
            try {
                if (nuevoEstado == EstadoMesa.LIBRE) {
                    WaitlistRepository.desocuparMesa(mesaId)
                } else {
                    MesaRepository.actualizarDisponibilidad(mesaId, nuevoEstado.value)
                }
                cargarMesas()
            } catch (e: PedidosSinEntregarException) {
                _uiState.value = TableUiState.Error(e.message ?: "La mesa tiene pedidos sin entregar.")
            } catch (e: Exception) {
                _uiState.value = TableUiState.Error("Error al actualizar disponibilidad: ${e.message}")
            }
        }
    }

    /**
     * Marca una mesa como ocupada.
     * Llamar cuando el metre/mozo asigna un cliente a una mesa.
     */
    fun ocuparMesa(id: String) {
        viewModelScope.launch {
            try {
                MesaRepository.actualizarDisponibilidad(id, EstadoMesa.OCUPADA.value)
                cargarMesas()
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
        desocuparMesaYQuitarCliente(id)
    }

    /**
     * Elimina permanentemente una mesa del salón.
     */
    fun eliminarMesa(id: String) {
        _uiState.value = TableUiState.Loading
        viewModelScope.launch {
            try {
                WaitlistRepository.desocuparMesa(id)
                MesaRepository.eliminar(id)
                cargarMesas()
                _uiState.value = TableUiState.Success
            } catch (e: PedidosSinEntregarException) {
                _uiState.value = TableUiState.Error(e.message ?: "La mesa tiene pedidos sin entregar.")
            } catch (e: Exception) {
                _uiState.value = TableUiState.Error("Error al eliminar la mesa: ${e.message}")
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
