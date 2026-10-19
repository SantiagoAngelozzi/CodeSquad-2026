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

    var estadiaId: String? = null
        private set

    fun guardarEstadia(id: String?) {
        if (estadiaId != null && id != estadiaId) {
            _descuentoGanado.value = null
            _juegosJugados.value = emptySet()
        }
        estadiaId = id
    }

    fun limpiarMesaAsignada() {
        mesaAsignadaId = null
        numeroMesaAsignada = null
        guardarEstadia(null)
    }

    private val _descuentoGanado = MutableStateFlow<com.example.tfi.features.games.model.DescuentoJuego?>(null)
    val descuentoGanado: StateFlow<com.example.tfi.features.games.model.DescuentoJuego?> = _descuentoGanado.asStateFlow()

    private val _juegosJugados = MutableStateFlow<Set<String>>(emptySet())
    val juegosJugados: StateFlow<Set<String>> = _juegosJugados.asStateFlow()

    fun registrarIntentoJuego(nombreJuego: String, gano: Boolean, porcentaje: Int) {
        _juegosJugados.value = _juegosJugados.value + nombreJuego
        if (gano && _descuentoGanado.value == null) {
            _descuentoGanado.value = com.example.tfi.features.games.model.DescuentoJuego(nombreJuego, porcentaje)
        }
    }

    fun hidratarJuegos(intentos: List<com.example.tfi.core.data.model.IntentoJuego>) {
        _juegosJugados.value = _juegosJugados.value + intentos.map { it.juego }
        if (_descuentoGanado.value == null) {
            intentos.firstOrNull { it.gano }?.let {
                _descuentoGanado.value = com.example.tfi.features.games.model.DescuentoJuego(it.juego, it.porcentaje)
            }
        }
    }

    val beneficioObtenido: Boolean get() = _descuentoGanado.value != null

    fun yaJugo(nombreJuego: String): Boolean = _juegosJugados.value.contains(nombreJuego)

    /**
     * Cierra la sesión y limpia el estado.
     */
    fun cerrarSesion() {
        _usuarioActual.value = null
        mesaAsignadaId = null
        numeroMesaAsignada = null
        estadiaId = null
        _descuentoGanado.value = null
        _juegosJugados.value = emptySet()
    }
}
