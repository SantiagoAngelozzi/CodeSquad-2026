package com.example.tfi.features.employees

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.data.repository.PerfilRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Estados posibles de la UI de empleados.
 */
sealed class EmployeeUiState {
    object Idle : EmployeeUiState()
    object Loading : EmployeeUiState()
    object Success : EmployeeUiState()
    data class Error(val mensaje: String) : EmployeeUiState()
}

/**
 * ViewModel para la gestión de empleados (dueño y supervisor).
 * Responsable de: listar, filtrar por rol, crear y eliminar empleados.
 */
class EmployeeViewModel : ViewModel() {

    private val _empleados = MutableStateFlow<List<Perfil>>(emptyList())
    val empleados: StateFlow<List<Perfil>> = _empleados.asStateFlow()

    private val _uiState = MutableStateFlow<EmployeeUiState>(EmployeeUiState.Idle)
    val uiState: StateFlow<EmployeeUiState> = _uiState.asStateFlow()

    init {
        cargarEmpleados()
    }

    /** Carga todos los empleados (cualquier rol que no sea cliente). */
    fun cargarEmpleados() {
        _uiState.value = EmployeeUiState.Loading
        viewModelScope.launch {
            try {
                _empleados.value = PerfilRepository.getEmpleados()
                _uiState.value = EmployeeUiState.Idle
            } catch (e: Exception) {
                _uiState.value = EmployeeUiState.Error("Error al cargar empleados: ${e.message}")
            }
        }
    }

    /** Filtra empleados por rol específico (ej: solo mozos). */
    fun cargarPorRol(rol: String) {
        _uiState.value = EmployeeUiState.Loading
        viewModelScope.launch {
            try {
                _empleados.value = PerfilRepository.getPorRol(rol)
                _uiState.value = EmployeeUiState.Idle
            } catch (e: Exception) {
                _uiState.value = EmployeeUiState.Error("Error al filtrar por rol: ${e.message}")
            }
        }
    }

    /**
     * Crea un nuevo perfil de empleado.
     * Verifica que el email no esté registrado previamente.
     */
    fun crearEmpleado(
        nombres: String,
        apellidos: String,
        dni: String,
        cuil: String,
        email: String,
        rol: String,
        fotoUrl: String? = null
    ) {
        _uiState.value = EmployeeUiState.Loading
        viewModelScope.launch {
            try {
                val rolNormalizado = when (rol.trim().lowercase()) {
                    "dueño", "dueno" -> "dueno"
                    "supervisor" -> "supervisor"
                    "mètre", "metre" -> "metre"
                    "mozo" -> "mozo"
                    "cocinero" -> "cocinero"
                    "cantinero" -> "cantinero"
                    else -> rol.trim().lowercase()
                }

                val existente = PerfilRepository.getPorEmail(email.trim().lowercase())
                if (existente != null) {
                    _uiState.value = EmployeeUiState.Error(
                        "Ya existe un usuario con el email \"$email\"."
                    )
                    return@launch
                }

                val nuevo = Perfil(
                    id = java.util.UUID.randomUUID().toString(),
                    nombres = nombres.trim(),
                    apellidos = apellidos.trim(),
                    dni = dni.trim().ifBlank { null },
                    cuil = cuil.trim().ifBlank { null },
                    email = email.trim().lowercase(),
                    rol = rolNormalizado,
                    estado = "aprobado",
                    fotoUrl = fotoUrl
                )
                PerfilRepository.insertar(nuevo)
                cargarEmpleados()
                _uiState.value = EmployeeUiState.Success

            } catch (e: Exception) {
                _uiState.value = EmployeeUiState.Error("Error al crear empleado: ${e.message}")
            }
        }
    }

    /** Elimina un empleado por ID. */
    fun eliminarEmpleado(id: String) {
        viewModelScope.launch {
            try {
                PerfilRepository.eliminar(id)
                cargarEmpleados()
            } catch (e: Exception) {
                _uiState.value = EmployeeUiState.Error("Error al eliminar empleado: ${e.message}")
            }
        }
    }

    fun resetearEstado() {
        _uiState.value = EmployeeUiState.Idle
    }
}
