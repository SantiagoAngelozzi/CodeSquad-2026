package com.example.tfi.features.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.data.repository.PerfilRepository
import com.example.tfi.features.auth.ui.components.PerfilRapido
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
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
     * Intenta autenticar al usuario validando email y contraseña.
     * Valida contra las credenciales del sistema para los perfiles predefinidos
     * o contra Supabase Auth para usuarios registrados.
     */
    fun login(email: String, clave: String) {
        if (email.isBlank()) {
            _uiState.value = AuthUiState.Error("El email no puede estar vacío.")
            return
        }
        if (clave.isBlank()) {
            _uiState.value = AuthUiState.Error("La contraseña no puede estar vacía.")
            return
        }

        _uiState.value = AuthUiState.Loading

        val emailNorm = email.trim().lowercase()
        val claveTrim = clave.trim()

        viewModelScope.launch {
            try {
                // 1. Validar contraseña
                val perfilMock = PerfilRapido.entries
                    .firstOrNull { it.emailPrueba.equals(emailNorm, ignoreCase = true) }

                if (perfilMock != null) {
                    if (perfilMock.clavePrueba != claveTrim) {
                        _uiState.value = AuthUiState.Error("Contraseña incorrecta. Verificá tus credenciales.")
                        return@launch
                    }
                } else {
                    try {
                        SupabaseClient.client.auth.signInWith(Email) {
                            this.email = emailNorm
                            this.password = claveTrim
                        }
                        // Auth solo valida la contraseña: la app opera con el rol anon, que es el
                        // que tiene permisos sobre perfiles (con sesión authenticated RLS la bloquea)
                        runCatching { SupabaseClient.client.auth.signOut() }
                    } catch (e: Exception) {
                        val mensaje = when {
                            e.message?.contains("email_not_confirmed", ignoreCase = true) == true
                                    || e.message?.contains("Email not confirmed", ignoreCase = true) == true ->
                                "El correo no ha sido confirmado aún. Verificá tu bandeja de entrada o deshabilitá la confirmación en Supabase."
                            else -> "Credenciales inválidas. Verificá tu correo y contraseña."
                        }
                        _uiState.value = AuthUiState.Error(mensaje)
                        return@launch
                    }
                }

                // 2. Obtener perfil
                var perfil = PerfilRepository.getPorEmail(emailNorm)

                if (perfil == null && perfilMock != null) {
                    perfil = Perfil(
                        id = "mock-${perfilMock.name.lowercase()}",
                        nombres = perfilMock.nombreVisible,
                        apellidos = "CodeSquad",
                        email = perfilMock.emailPrueba,
                        rol = when (perfilMock) {
                            PerfilRapido.DUENO -> "dueno"
                            PerfilRapido.SUPERVISOR -> "supervisor"
                            PerfilRapido.METRE -> "metre"
                            PerfilRapido.MOZO -> "mozo"
                            PerfilRapido.COCINERO -> "cocinero"
                            PerfilRapido.CANTINERO -> "cantinero"
                            PerfilRapido.CLIENTE -> "cliente_registrado"
                        },
                        estado = "aprobado"
                    )
                }

                if (perfil == null) {
                    _uiState.value = AuthUiState.Error("No se encontró un usuario con ese email.")
                    return@launch
                }

                // 3. Verificar que el cliente esté aprobado
                if (perfil.rol == "cliente_registrado" || perfil.rol == "cliente_anonimo") {
                    if (perfil.estado == "rechazado") {
                        try {
                            SupabaseClient.client.auth.signOut()
                        } catch (_: Exception) {}
                        SessionManager.cerrarSesion()
                        _uiState.value = AuthUiState.Error(
                            "Tu solicitud de registro ha sido rechazada por la administración. Revisá tu correo electrónico para conocer el motivo informado."
                        )
                        return@launch
                    } else if (perfil.estado != "aprobado") {
                        try {
                            SupabaseClient.client.auth.signOut()
                        } catch (_: Exception) {}
                        SessionManager.cerrarSesion()
                        _uiState.value = AuthUiState.Error(
                            "Tu cuenta está pendiente de aprobación. Contactá al encargado."
                        )
                        return@launch
                    }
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
