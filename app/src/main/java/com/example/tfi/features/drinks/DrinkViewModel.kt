package com.example.tfi.features.drinks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.model.Bebida
import com.example.tfi.core.data.repository.BebidaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Estados posibles de la UI de bebidas.
 */
sealed class DrinkUiState {
    object Idle : DrinkUiState()
    object Loading : DrinkUiState()
    object Success : DrinkUiState()
    data class Error(val mensaje: String) : DrinkUiState()
}

/**
 * ViewModel para la gestión de bebidas.
 * Responsable de: listar, crear, editar y dar de baja bebidas.
 */
class DrinkViewModel : ViewModel() {

    private val _bebidas = MutableStateFlow<List<Bebida>>(emptyList())
    val bebidas: StateFlow<List<Bebida>> = _bebidas.asStateFlow()

    private val _uiState = MutableStateFlow<DrinkUiState>(DrinkUiState.Idle)
    val uiState: StateFlow<DrinkUiState> = _uiState.asStateFlow()

    init {
        cargarBebidas()
    }

    /** Carga todas las bebidas (activas e inactivas) para la pantalla de administración. */
    fun cargarBebidas(soloActivas: Boolean = false) {
        _uiState.value = DrinkUiState.Loading
        viewModelScope.launch {
            try {
                _bebidas.value = if (soloActivas)
                    BebidaRepository.getActivas()
                else
                    BebidaRepository.getTodas()
                _uiState.value = DrinkUiState.Idle
            } catch (e: Exception) {
                _uiState.value = DrinkUiState.Error("Error al cargar bebidas: ${e.message}")
            }
        }
    }

    /** Crea una nueva bebida verificando que el nombre no esté duplicado. */
    fun crearBebida(
        nombre: String,
        descripcion: String,
        tiempoMin: Int,
        precio: Double,
        foto1Url: String? = null,
        foto2Url: String? = null,
        foto3Url: String? = null
    ) {
        _uiState.value = DrinkUiState.Loading
        viewModelScope.launch {
            try {
                if (BebidaRepository.existePorNombre(nombre)) {
                    _uiState.value = DrinkUiState.Error(
                        "Ya existe una bebida con el nombre \"$nombre\"."
                    )
                    return@launch
                }

                val nueva = Bebida(
                    id = "",
                    nombre = nombre.trim(),
                    descripcion = descripcion.trim(),
                    tiempoElaboracionMin = tiempoMin,
                    precio = precio,
                    foto1Url = foto1Url,
                    foto2Url = foto2Url,
                    foto3Url = foto3Url
                )
                BebidaRepository.insertar(nueva)
                cargarBebidas()
                _uiState.value = DrinkUiState.Success

            } catch (e: Exception) {
                _uiState.value = DrinkUiState.Error("Error al crear la bebida: ${e.message}")
            }
        }
    }

    /** Actualiza una bebida verificando unicidad de nombre. */
    fun actualizarBebida(bebida: Bebida) {
        _uiState.value = DrinkUiState.Loading
        viewModelScope.launch {
            try {
                if (BebidaRepository.existePorNombre(bebida.nombre, excludeId = bebida.id)) {
                    _uiState.value = DrinkUiState.Error(
                        "Ya existe otra bebida con el nombre \"${bebida.nombre}\"."
                    )
                    return@launch
                }
                BebidaRepository.actualizar(bebida)
                cargarBebidas()
                _uiState.value = DrinkUiState.Success

            } catch (e: Exception) {
                _uiState.value = DrinkUiState.Error("Error al actualizar la bebida: ${e.message}")
            }
        }
    }

    /** Realiza la baja lógica de la bebida. */
    fun desactivarBebida(id: String) {
        viewModelScope.launch {
            try {
                BebidaRepository.desactivar(id)
                cargarBebidas()
            } catch (e: Exception) {
                _uiState.value = DrinkUiState.Error("Error al desactivar la bebida: ${e.message}")
            }
        }
    }

    fun resetearEstado() {
        _uiState.value = DrinkUiState.Idle
    }
}
