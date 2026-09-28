package com.example.tfi.core.data

import com.example.tfi.core.data.model.Perfil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Gestiona la sesión del usuario autenticado en memoria y la mesa activa asignada.
 */
object SessionManager {

    private val _usuarioActual = MutableStateFlow<Perfil?>(null)

    /** Estado reactivo del usuario en sesión. Observar desde los ViewModels. */
    val usuarioActual: StateFlow<Perfil?> = _usuarioActual.asStateFlow()

    /** Usuario actual accedido de forma síncrona. */
    val usuario: Perfil? get() = _usuarioActual.value

    /** Indica si hay una sesión activa. */
    val estaAutenticado: Boolean get() = _usuarioActual.value != null

    var mesaAsignadaId: String? = null
        private set

    var numeroMesaAsignada: Int? = null
        private set

    /**
     * Inicia la sesión guardando el perfil del usuario.
     * Llamar luego de validar las credenciales contra Supabase.
     */
    fun iniciarSesion(perfil: Perfil) {
        _usuarioActual.value = perfil
    }

    fun guardarMesaAsignada(mesaId: String?, numeroMesa: Int?) {
        mesaAsignadaId = mesaId
        numeroMesaAsignada = numeroMesa
    }

    fun limpiarMesaAsignada() {
        mesaAsignadaId = null
        numeroMesaAsignada = null
    }

    /**
     * Cierra la sesión y limpia el estado.
     */
    fun cerrarSesion() {
        _usuarioActual.value = null
        mesaAsignadaId = null
        numeroMesaAsignada = null
    }
}
