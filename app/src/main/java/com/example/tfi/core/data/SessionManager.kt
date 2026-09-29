package com.example.tfi.core.data

import com.example.tfi.core.data.model.Perfil
import com.example.tfi.features.games.model.DescuentoJuego
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Gestiona la sesión del usuario autenticado en memoria y la mesa activa asignada.
 */
object SessionManager {

    private val _usuarioActual = MutableStateFlow<Perfil?>(null)
    val usuarioActual: StateFlow<Perfil?> = _usuarioActual.asStateFlow()
    val usuario: Perfil? get() = _usuarioActual.value
    val estaAutenticado: Boolean get() = _usuarioActual.value != null

    var mesaAsignadaId: String? = null
        private set

    var numeroMesaAsignada: Int? = null
        private set

    private val _descuentoGanado = MutableStateFlow<DescuentoJuego?>(null)
    val descuentoGanado: StateFlow<DescuentoJuego?> = _descuentoGanado.asStateFlow()

    private val _juegosJugados = MutableStateFlow<Set<String>>(emptySet())
    val juegosJugados: StateFlow<Set<String>> = _juegosJugados.asStateFlow()

    fun iniciarSesion(perfil: Perfil) {
        _usuarioActual.value = perfil
    }

    fun guardarMesaAsignada(mesaId: String?, numeroMesa: Int?) {
        mesaAsignadaId = mesaId
        numeroMesaAsignada = numeroMesa
    }

    /** Marca un juego como jugado y, si ganó, guarda el descuento (el más alto entre todos). */
    fun registrarIntentoJuego(nombreJuego: String, gano: Boolean, porcentaje: Int) {
        _juegosJugados.value = _juegosJugados.value + nombreJuego
        if (gano) {
            val actual = _descuentoGanado.value
            if (actual == null || porcentaje > actual.porcentaje) {
                _descuentoGanado.value = DescuentoJuego(nombreJuego, porcentaje)
            }
        }
    }

    fun yaJugo(nombreJuego: String): Boolean = _juegosJugados.value.contains(nombreJuego)

    fun cerrarSesion() {
        _usuarioActual.value = null
        mesaAsignadaId = null
        numeroMesaAsignada = null
        _descuentoGanado.value = null
        _juegosJugados.value = emptySet()
    }
}