package com.example.tfi.features.client_register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.data.repository.PerfilRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.tfi.core.data.SupabaseClient
import com.example.tfi.services.email.EmailService
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email

/**
 * Estados posibles de la UI de registro de cliente.
 */
sealed class ClientRegisterUiState {
    object Idle : ClientRegisterUiState()
    object Loading : ClientRegisterUiState()
    object Success : ClientRegisterUiState()
    data class Error(val mensaje: String) : ClientRegisterUiState()
}

/**
 * ViewModel para el registro de nuevos clientes.
 * El cliente queda en estado PENDIENTE hasta ser aprobado por el metre/supervisor.
 *
 * También maneja la pantalla de aprobación/rechazo de clientes pendientes.
 */
class ClientRegisterViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<ClientRegisterUiState>(ClientRegisterUiState.Idle)
    val uiState: StateFlow<ClientRegisterUiState> = _uiState.asStateFlow()

    private val _clientesPendientes = MutableStateFlow<List<Perfil>>(emptyList())
    val clientesPendientes: StateFlow<List<Perfil>> = _clientesPendientes.asStateFlow()

    /**
     * Registra un nuevo cliente en estado PENDIENTE.
     * Crea el usuario en Supabase Auth con su contraseña e inserta el perfil correspondiente.
     */
    fun registrarCliente(
        nombres: String,
        apellidos: String,
        email: String,
        contrasenia: String,
        dni: String? = null,
        fotoUrl: String? = null
    ) {
        _uiState.value = ClientRegisterUiState.Loading
        viewModelScope.launch {
            try {
                val emailLimpio = email.trim().lowercase()
                val existente = PerfilRepository.getPorEmail(emailLimpio)
                if (existente != null) {
                    _uiState.value = ClientRegisterUiState.Error(
                        "Ya existe una cuenta con el email \"$email\"."
                    )
                    return@launch
                }

                // Crear usuario en Supabase Auth
                var authUserId: String? = null
                try {
                    SupabaseClient.client.auth.signUpWith(Email) {
                        this.email = emailLimpio
                        this.password = contrasenia.trim()
                    }
                    authUserId = SupabaseClient.client.auth.currentUserOrNull()?.id
                } catch (e: Exception) {
                    // Si ya existía en auth o no se pudo crear en auth pero sí en perfiles, logueamos
                    android.util.Log.w("ClientRegister", "Aviso en Supabase Auth: ${e.message}")
                }

                val nuevo = Perfil(
                    id = java.util.UUID.randomUUID().toString(),
                    authUserId = authUserId,
                    nombres = nombres.trim(),
                    apellidos = apellidos.trim(),
                    email = emailLimpio,
                    dni = dni?.trim()?.ifBlank { null },
                    fotoUrl = fotoUrl,
                    rol = "cliente_registrado",
                    estado = "pendiente"
                )
                PerfilRepository.insertar(nuevo)
                _uiState.value = ClientRegisterUiState.Success

            } catch (e: Exception) {
                _uiState.value = ClientRegisterUiState.Error(
                    "Error al registrar cliente: ${e.message}"
                )
            }
        }
    }

    /** Carga los clientes en estado PENDIENTE para la pantalla de aprobación. */
    fun cargarClientesPendientes() {
        viewModelScope.launch {
            try {
                val todos = PerfilRepository.getClientes()
                _clientesPendientes.value = todos.filter { it.estado == "pendiente" }
            } catch (e: Exception) {
                _uiState.value = ClientRegisterUiState.Error(
                    "Error al cargar clientes pendientes: ${e.message}"
                )
            }
        }
    }

    /** Aprueba un cliente pendiente y le envía el mail de aprobación. */
    fun aprobarCliente(id: String, email: String, nombre: String) {
        viewModelScope.launch {
            _uiState.value = ClientRegisterUiState.Loading
            try {
                PerfilRepository.actualizarEstado(id, "aprobado")
                _clientesPendientes.value = _clientesPendientes.value.filter { it.id != id }
                try {
                    EmailService.enviarMailAprobacion(email, nombre)
                } catch (e: Exception) {
                    // El cliente ya quedó aprobado en la base; si falla sólo el mail,
                    // no revertimos la aprobación (son dos cosas independientes).
                }
                _uiState.value = ClientRegisterUiState.Success
                cargarClientesPendientes()
            } catch (e: Exception) {
                _uiState.value = ClientRegisterUiState.Error("Error al aprobar cliente: ${e.message}")
            }
        }
    }

    /** Rechaza un cliente pendiente y le envía el mail de rechazo. */
    fun rechazarCliente(id: String, email: String, nombre: String) {
        viewModelScope.launch {
            _uiState.value = ClientRegisterUiState.Loading
            try {
                PerfilRepository.actualizarEstado(id, "rechazado")
                _clientesPendientes.value = _clientesPendientes.value.filter { it.id != id }
                try {
                    EmailService.enviarMailRechazo(email, nombre)
                } catch (e: Exception) {
                    // Idem aprobación: no revertimos por un fallo del mail.
                }
                _uiState.value = ClientRegisterUiState.Success
                cargarClientesPendientes()
            } catch (e: Exception) {
                _uiState.value = ClientRegisterUiState.Error("Error al rechazar cliente: ${e.message}")
            }
        }
    }

    /** Genera una solicitud de cliente pendiente para pruebas inmediatas en UI */
    fun generarClientePrueba() {
        val count = (1..99).random()
        val demo = Perfil(
            id = java.util.UUID.randomUUID().toString(),
            nombres = "Cliente Prueba",
            apellidos = "Solicitante $count",
            email = "solicitud$count@tfi.com",
            dni = "38123$count",
            cuil = "2038123${count}2",
            rol = "cliente_registrado",
            estado = "pendiente"
        )
        viewModelScope.launch {
            PerfilRepository.insertar(demo)
            cargarClientesPendientes()
        }
    }

    fun resetearEstado() {
        _uiState.value = ClientRegisterUiState.Idle
    }
}
