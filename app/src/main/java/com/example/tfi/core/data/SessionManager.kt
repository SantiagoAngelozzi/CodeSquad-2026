package com.example.tfi.core.data

import android.content.Context
import android.content.SharedPreferences
import com.example.tfi.core.data.model.Perfil
import kotlinx.serialization.json.Json
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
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
        preferencias?.edit()?.putString(CLAVE_PERFIL, Json.encodeToString(Perfil.serializer(), perfil))?.apply()
    }

    private const val CLAVE_PERFIL = "perfil_en_sesion"
    private var preferencias: SharedPreferences? = null

    fun init(context: Context) {
        if (preferencias == null) {
            preferencias = context.applicationContext.getSharedPreferences("sesion_notificaciones", Context.MODE_PRIVATE)
        }
    }

    /**
     * Perfil para el servicio de notificaciones. Si Android cerró el proceso y reinició el servicio,
     * la sesión en memoria se perdió pero el usuario no cerró sesión: se sigue avisando a ese perfil.
     * Solo se guarda el perfil (sin contraseña) y se borra al cerrar sesión.
     */
    fun perfilParaNotificaciones(): Perfil? = usuario ?: try {
        preferencias?.getString(CLAVE_PERFIL, null)?.let { Json.decodeFromString(Perfil.serializer(), it) }
    } catch (_: Exception) {
        null
    }

    fun guardarMesaAsignada(mesaId: String?, numeroMesa: Int?) {
        mesaAsignadaId = mesaId
        numeroMesaAsignada = numeroMesa
    }

    var estadiaId: String? = null
        private set

    fun guardarEstadia(id: String?) {
        // Cualquier cambio de estadía (también la primera) arranca los juegos de cero: nada ganado antes se arrastra
        if (id != estadiaId) {
            _descuentoGanado.value = null
            _juegosJugados.value = emptySet()
            intentosAbiertos.clear()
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

    /** Intento guardado al empezar cada partida con descuento en juego (juego -> id del intento) */
    private val intentosAbiertos = mutableMapOf<String, String>()

    fun abrirIntento(nombreJuego: String, intentoId: String) {
        _juegosJugados.value = _juegosJugados.value + nombreJuego
        intentosAbiertos[nombreJuego] = intentoId
    }

    fun cerrarIntento(nombreJuego: String): String? = intentosAbiertos.remove(nombreJuego)

    fun intentoAbierto(nombreJuego: String): String? = intentosAbiertos[nombreJuego]

    fun asignarDescuento(nombreJuego: String, porcentaje: Int) {
        if (_descuentoGanado.value == null) {
            _descuentoGanado.value = com.example.tfi.features.games.model.DescuentoJuego(nombreJuego, porcentaje)
        }
    }

    fun hidratarJuegos(intentos: List<com.example.tfi.core.data.model.IntentoJuego>) {
        _juegosJugados.value = _juegosJugados.value + intentos.map { it.juego }
        if (_descuentoGanado.value == null) {
            _descuentoGanado.value = com.example.tfi.features.games.model.ReglasJuegos.primerDescuento(intentos)
        }
    }

    val beneficioObtenido: Boolean get() = _descuentoGanado.value != null

    fun yaJugo(nombreJuego: String): Boolean = _juegosJugados.value.contains(nombreJuego)

    /**
     * Cierra la sesión y limpia el estado.
     */
    fun cerrarSesion() {
        _usuarioActual.value = null
        preferencias?.edit()?.remove(CLAVE_PERFIL)?.apply()
        mesaAsignadaId = null
        numeroMesaAsignada = null
        estadiaId = null
        _descuentoGanado.value = null
        _juegosJugados.value = emptySet()
        intentosAbiertos.clear()
        // Cierra también la sesión de Supabase Auth para que el próximo usuario no herede sus permisos
        CoroutineScope(Dispatchers.IO).launch {
            try {
                SupabaseClient.client.auth.signOut()
            } catch (_: Exception) {
            }
        }
    }
}
