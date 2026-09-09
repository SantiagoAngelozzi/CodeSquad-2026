package com.example.tfi.features.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.data.repository.PerfilRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Estado de la pantalla de autenticación.
 */
sealed class AuthUiState {
    object Idle : AuthUiState()
    object Loading : AuthUiState()
    data class Success(val perfil: Perfil) : AuthUiState()
    data class Error(val mensaje: String) : AuthUiState()
}

/**
 * ViewModel para el flujo de login.
 *
 * Estrategia: dado que los usuarios mock NO tienen contraseña en Auth de Supabase,
 * el login se resuelve buscando el perfil por email en la tabla `perfiles`.
 * Cuando se integre Supabase Auth, se reemplazará con signInWithPassword().
 */
class AuthViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    /** Perfil del usuario logueado, expuesto desde SessionManager. */
    val usuarioActual: StateFlow<Perfil?> = SessionManager.usuarioActual

    /**
     * Intenta autenticar al usuario buscando su email en la tabla `perfiles`.
     * Versión mock: valida existencia y rol, sin contraseña real.
     */
    fun login(email: String) {
        if (email.isBlank()) {
            _uiState.value = AuthUiState.Error("El email no puede estar vacío.")
            return
        }

        _uiState.value = AuthUiState.Loading

        viewModelScope.launch {
            try {
                val perfil = PerfilRepository.getPorEmail(email.trim().lowercase())

                if (perfil == null) {
                    _uiState.value = AuthUiState.Error("No se encontró un usuario con ese email.")
                    return@launch
                }

                // Verificar que el cliente esté aprobado
                if ((perfil.rol == "cliente_registrado" || perfil.rol == "cliente_anonimo")
                    && perfil.estado != "aprobado") {
                    _uiState.value = AuthUiState.Error(
                        "Tu cuenta está pendiente de aprobación. Contactá al encargado."
                    )
                    return@launch
                }

                SessionManager.iniciarSesion(perfil)
                _uiState.value = AuthUiState.Success(perfil)

            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(
                    "Error al conectar con el servidor: ${e.message}"
                )
            }
        }
    }

    /**
     * Login rápido por perfil (para la grilla de acceso rápido del LoginScreen).
     * Recibe un perfil ya conocido y lo establece directamente en sesión.
     */
    fun loginRapido(perfil: Perfil) {
        SessionManager.iniciarSesion(perfil)
        _uiState.value = AuthUiState.Success(perfil)
    }

    /** Carga la lista de perfiles para la grilla de acceso rápido. */
    fun cargarPerfilesRapidos(onResult: (List<Perfil>) -> Unit) {
        viewModelScope.launch {
            try {
                // Carga empleados + clientes para la pantalla de selección
                val empleados = PerfilRepository.getEmpleados()
                val clientes = PerfilRepository.getClientes()
                onResult(empleados + clientes)
            } catch (e: Exception) {
                onResult(emptyList())
            }
        }
    }

    fun cerrarSesion() {
        SessionManager.cerrarSesion()
        _uiState.value = AuthUiState.Idle
    }

    fun resetearEstado() {
        _uiState.value = AuthUiState.Idle
    }
}
