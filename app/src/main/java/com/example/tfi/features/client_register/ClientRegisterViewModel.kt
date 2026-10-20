package com.example.tfi.features.client_register

import android.content.Context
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
import com.example.tfi.shared.services.NotificationService
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.storage.storage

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
 * El cliente queda en estado PENDIENTE hasta ser aprobado por el dueño/supervisor.
 * También maneja la pantalla de aprobación/rechazo de clientes pendientes.
 */
class ClientRegisterViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<ClientRegisterUiState>(ClientRegisterUiState.Idle)
    val uiState: StateFlow<ClientRegisterUiState> = _uiState.asStateFlow()

    private val _clientesPendientes = MutableStateFlow<List<Perfil>>(emptyList())
    val clientesPendientes: StateFlow<List<Perfil>> = _clientesPendientes.asStateFlow()

    private val _cargandoInicial = MutableStateFlow(true)
    val cargandoInicial: StateFlow<Boolean> = _cargandoInicial.asStateFlow()

    /**
     * Registra un nuevo cliente en estado PENDIENTE.
     * Sube su foto de perfil y crea el usuario en Supabase Auth y en la tabla perfiles.
     */
    fun registrarCliente(
        context: Context,
        nombres: String,
        apellidos: String,
        email: String,
        contrasenia: String,
        dni: String? = null,
        fotoBytes: ByteArray? = null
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

                // Subir foto del cliente a Storage si se capturó
                var urlFinalFoto: String? = null
                if (fotoBytes != null && fotoBytes.isNotEmpty()) {
                    val filename = "cliente_${java.util.UUID.randomUUID()}.jpg"
                    urlFinalFoto = subirFotoClienteAStorage(filename, fotoBytes)
                }

                // Crear usuario en Supabase Auth
                var authUserId: String? = null
                try {
                    SupabaseClient.client.auth.signUpWith(Email) {
                        this.email = emailLimpio
                        this.password = contrasenia.trim()
                    }
                    authUserId = SupabaseClient.client.auth.currentUserOrNull()?.id
                    // El cliente queda pendiente de aprobación: no debe quedar logueado en este dispositivo
                    runCatching { SupabaseClient.client.auth.signOut() }
                } catch (e: Exception) {
                    android.util.Log.w("ClientRegister", "Aviso en Supabase Auth: ${e.message}")
                }

                val nuevo = Perfil(
                    id = java.util.UUID.randomUUID().toString(),
                    authUserId = authUserId,
                    nombres = nombres.trim(),
                    apellidos = apellidos.trim(),
                    email = emailLimpio,
                    dni = dni?.trim()?.ifBlank { null },
                    fotoUrl = urlFinalFoto,
                    rol = "cliente_registrado",
                    estado = "pendiente"
                )
                PerfilRepository.insertar(nuevo)
                try {
                    com.example.tfi.services.email.EmailService.enviarMailRegistroRecibido(
                        email = emailLimpio,
                        nombre = "${nuevo.nombres} ${nuevo.apellidos}".trim()
                    )
                } catch (eMail: Exception) {
                    android.util.Log.w("ClientRegister", "Aviso al despachar correo de registro: ${eMail.message}")
                }
                // El aviso al Supervisor/Dueño lo gestiona AppNotificationService en su dispositivo
                _uiState.value = ClientRegisterUiState.Success

            } catch (e: Exception) {
                _uiState.value = ClientRegisterUiState.Error(
                    "Error al registrar cliente: ${e.message}"
                )
            }
        }
    }

    private suspend fun subirFotoClienteAStorage(filename: String, bytes: ByteArray): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        // 1. SDK oficial Supabase
        try {
            val bucket = SupabaseClient.client.storage.from("productos_fotos")
            bucket.upload(filename, bytes) {
                upsert = true
            }
            return@withContext bucket.publicUrl(filename)
        } catch (e: Exception) {
            android.util.Log.w("ClientRegister", "Subida vía SDK falló (${e.message}), intentando con API directa...")
        }

        // 2. Subida directa con clave anónima pública
        try {
            val urlStr = "https://yribuxzgggvnfaeghesv.supabase.co/storage/v1/object/productos_fotos/$filename"
            val conn = (java.net.URL(urlStr).openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("apikey", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InlyaWJ1eHpnZ2d2bmZhZWdoZXN2Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODgyMDQ4NDQsImV4cCI6MjEwMzc4MDg0NH0.MCHc94edANX7rapMhPWdgiTBnQVx1nOFGyEP2Nk1o6M")
                setRequestProperty("Authorization", "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InlyaWJ1eHpnZ2d2bmZhZWdoZXN2Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODgyMDQ4NDQsImV4cCI6MjEwMzc4MDg0NH0.MCHc94edANX7rapMhPWdgiTBnQVx1nOFGyEP2Nk1o6M")
                setRequestProperty("Content-Type", "image/jpeg")
                setFixedLengthStreamingMode(bytes.size)
                connectTimeout = 15000
                readTimeout = 15000
            }
            conn.outputStream.use { it.write(bytes) }
            val code = conn.responseCode
            if (code in 200..299) {
                return@withContext "https://yribuxzgggvnfaeghesv.supabase.co/storage/v1/object/public/productos_fotos/$filename"
            }
        } catch (e: Exception) {
            android.util.Log.w("ClientRegister", "Subida directa falló (${e.message}), usando Data URI...")
        }

        // 3. Resguardo en Base64 Data URI
        val base64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        "data:image/jpeg;base64,$base64"
    }

    /** Carga los clientes en estado PENDIENTE para la pantalla de aprobación. */
    fun cargarClientesPendientes(esCargaInicial: Boolean = false) {
        viewModelScope.launch {
            if (esCargaInicial) _cargandoInicial.value = true
            try {
                val todos = PerfilRepository.getClientes()
                _clientesPendientes.value = todos.filter { it.estado == "pendiente" }
            } catch (e: Exception) {
                _uiState.value = ClientRegisterUiState.Error(
                    "Error al cargar clientes pendientes: ${e.message}"
                )
            } finally {
                if (esCargaInicial) _cargandoInicial.value = false
            }
        }
    }

    /** Aprueba un cliente pendiente y le envía el mail corporativo de bienvenida. */
    fun aprobarCliente(id: String, email: String, nombre: String) {
        viewModelScope.launch {
            _uiState.value = ClientRegisterUiState.Loading
            try {
                PerfilRepository.actualizarEstado(id, "aprobado")
                _clientesPendientes.value = _clientesPendientes.value.filter { it.id != id }
                try {
                    EmailService.enviarMailAprobacion(email, nombre)
                } catch (e: Exception) {
                    android.util.Log.e("ClientRegister", "Error enviando email de aprobación: ${e.message}")
                }
                _uiState.value = ClientRegisterUiState.Success
                cargarClientesPendientes()
            } catch (e: Exception) {
                _uiState.value = ClientRegisterUiState.Error("Error al aprobar cliente: ${e.message}")
            }
        }
    }

    /** Rechaza un cliente pendiente y le envía el mail corporativo de rechazo con el motivo especificado. */
    fun rechazarCliente(id: String, email: String, nombre: String, motivo: String) {
        viewModelScope.launch {
            _uiState.value = ClientRegisterUiState.Loading
            try {
                PerfilRepository.actualizarEstado(id, "rechazado")
                _clientesPendientes.value = _clientesPendientes.value.filter { it.id != id }
                try {
                    EmailService.enviarMailRechazo(email, nombre, motivo)
                } catch (e: Exception) {
                    android.util.Log.e("ClientRegister", "Error enviando email de rechazo: ${e.message}")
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
