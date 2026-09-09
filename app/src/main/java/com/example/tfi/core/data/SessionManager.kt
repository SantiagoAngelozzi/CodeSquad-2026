package com.example.tfi.core.data

import com.example.tfi.core.data.model.Perfil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Gestiona la sesión del usuario autenticado en memoria durante el ciclo de vida de la app.
 * No usa SharedPreferences por ahora (mock login sin Auth de Supabase).
 * Al relanzar la app, el usuario deberá iniciar sesión nuevamente.
 */
object SessionManager {

    private val _usuarioActual = MutableStateFlow<Perfil?>(null)

    /** Estado reactivo del usuario en sesión. Observar desde los ViewModels. */
    val usuarioActual: StateFlow<Perfil?> = _usuarioActual.asStateFlow()

    /** Usuario actual accedido de forma síncrona. */
    val usuario: Perfil? get() = _usuarioActual.value

    /** Indica si hay una sesión activa. */
    val estaAutenticado: Boolean get() = _usuarioActual.value != null

    /**
     * Inicia la sesión guardando el perfil del usuario.
     * Llamar luego de validar las credenciales contra Supabase.
     */
    fun iniciarSesion(perfil: Perfil) {
        _usuarioActual.value = perfil
    }

    /**
     * Cierra la sesión y limpia el estado.
     */
    fun cerrarSesion() {
        _usuarioActual.value = null
    }
}
