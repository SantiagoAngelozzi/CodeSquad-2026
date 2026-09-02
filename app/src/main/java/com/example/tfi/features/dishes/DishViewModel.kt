package com.example.tfi.features.dishes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.model.Plato
import com.example.tfi.core.data.repository.PlatoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Estados posibles de la UI de platos.
 */
sealed class DishUiState {
    object Idle : DishUiState()
    object Loading : DishUiState()
    object Success : DishUiState()
    data class Error(val mensaje: String) : DishUiState()
}

/**
 * ViewModel para la gestión de platos.
 * Responsable de: listar, crear, editar y dar de baja platos.
 */
class DishViewModel : ViewModel() {

    private val _platos = MutableStateFlow<List<Plato>>(emptyList())
    val platos: StateFlow<List<Plato>> = _platos.asStateFlow()

    private val _uiState = MutableStateFlow<DishUiState>(DishUiState.Idle)
    val uiState: StateFlow<DishUiState> = _uiState.asStateFlow()

    init {
        cargarPlatos()
    }

    /** Carga todos los platos (activos e inactivos) para la pantalla de administración. */
    fun cargarPlatos(soloActivos: Boolean = false) {
        _uiState.value = DishUiState.Loading
        viewModelScope.launch {
            try {
                _platos.value = if (soloActivos)
                    PlatoRepository.getActivos()
                else
                    PlatoRepository.getTodos()
                _uiState.value = DishUiState.Idle
            } catch (e: Exception) {
                _uiState.value = DishUiState.Error("Error al cargar platos: ${e.message}")
            }
        }
    }

    /**
     * Crea un nuevo plato verificando que el nombre no esté duplicado.
     */
    fun crearPlato(
        nombre: String,
        descripcion: String,
        tiempoMin: Int,
        precio: Double,
        foto1Url: String? = null,
        foto2Url: String? = null,
        foto3Url: String? = null
    ) {
        _uiState.value = DishUiState.Loading
        viewModelScope.launch {
            try {
                if (PlatoRepository.existePorNombre(nombre)) {
                    _uiState.value = DishUiState.Error("Ya existe un plato con el nombre \"$nombre\".")
                    return@launch
                }

                val nuevo = Plato(
                    id = "",  // Supabase genera el UUID
                    nombre = nombre.trim(),
                    descripcion = descripcion.trim(),
                    tiempoElaboracionMin = tiempoMin,
                    precio = precio,
                    foto1Url = foto1Url,
                    foto2Url = foto2Url,
                    foto3Url = foto3Url
                )
                PlatoRepository.insertar(nuevo)
                cargarPlatos()
                _uiState.value = DishUiState.Success

            } catch (e: Exception) {
                _uiState.value = DishUiState.Error("Error al crear el plato: ${e.message}")
            }
        }
    }

    /**
     * Actualiza un plato verificando que el nombre no choque con otro existente.
     */
    fun actualizarPlato(plato: Plato) {
        _uiState.value = DishUiState.Loading
        viewModelScope.launch {
            try {
                if (PlatoRepository.existePorNombre(plato.nombre, excludeId = plato.id)) {
                    _uiState.value = DishUiState.Error(
                        "Ya existe otro plato con el nombre \"${plato.nombre}\"."
                    )
                    return@launch
                }
                PlatoRepository.actualizar(plato)
                cargarPlatos()
                _uiState.value = DishUiState.Success

            } catch (e: Exception) {
                _uiState.value = DishUiState.Error("Error al actualizar el plato: ${e.message}")
            }
        }
    }

    /** Realiza la baja lógica del plato (lo marca como inactivo). */
    fun desactivarPlato(id: String) {
        viewModelScope.launch {
            try {
                PlatoRepository.desactivar(id)
                cargarPlatos()
            } catch (e: Exception) {
                _uiState.value = DishUiState.Error("Error al desactivar el plato: ${e.message}")
            }
        }
    }

    fun resetearEstado() {
        _uiState.value = DishUiState.Idle
    }
}
