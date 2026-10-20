package com.example.tfi.features.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.EstadoPedido
import com.example.tfi.core.data.model.IntentoJuego
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.data.repository.CuentaRepository
import com.example.tfi.core.data.repository.JuegosRepository
import com.example.tfi.core.data.repository.PedidoRepository
import com.example.tfi.core.data.repository.WaitlistRepository
import com.example.tfi.features.games.model.AccesoJuego
import com.example.tfi.features.games.model.HabilitacionJuegos
import com.example.tfi.features.games.model.ReglasJuegos
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class JuegosUiState {
    object Idle : JuegosUiState()
    object Loading : JuegosUiState()
    data class Error(val mensaje: String) : JuegosUiState()
    data class Bloqueado(val titulo: String, val mensaje: String) : JuegosUiState()
    data class PremioSinGuardar(val juego: String, val porcentaje: Int) : JuegosUiState()
}

class JuegosViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<JuegosUiState>(JuegosUiState.Idle)
    val uiState: StateFlow<JuegosUiState> = _uiState.asStateFlow()

    private val _habilitacion = MutableStateFlow(HabilitacionJuegos())
    val habilitacion: StateFlow<HabilitacionJuegos> = _habilitacion.asStateFlow()

    private val estadosConPedidoConfirmado = listOf(
        EstadoPedido.CONFIRMADO,
        EstadoPedido.EN_PREPARACION,
        EstadoPedido.LISTO,
        EstadoPedido.ENTREGADO
    )

    private suspend fun consultarHabilitacion(perfil: Perfil): HabilitacionJuegos {
        val entrada = WaitlistRepository.getEntradaActiva(perfil.id, perfil.nombreCompleto)
        val estadiaId = WaitlistRepository.resolverEstadiaId(perfil) ?: return HabilitacionJuegos()
        SessionManager.hidratarJuegos(JuegosRepository.getIntentos(estadiaId))
        val mesaId = SessionManager.mesaAsignadaId ?: entrada?.mesaId
        val pedidoConfirmado = !mesaId.isNullOrBlank() &&
            PedidoRepository.getPedidosEstadia(mesaId).any { it.estadoEnum in estadosConPedidoConfirmado }
        return HabilitacionJuegos(
            tieneEstadia = true,
            pedidoConfirmado = pedidoConfirmado,
            cuentaPedida = CuentaRepository.getPorEstadia(estadiaId) != null
        ).also { _habilitacion.value = it }
    }

    fun cargarEstado(perfil: Perfil) {
        if (perfil.rol != "cliente_registrado") return
        _uiState.value = JuegosUiState.Loading
        viewModelScope.launch {
            try {
                consultarHabilitacion(perfil)
                _uiState.value = JuegosUiState.Idle
            } catch (e: Exception) {
                _uiState.value = JuegosUiState.Error("No pudimos cargar el estado de tus juegos: ${e.message}")
            }
        }
    }

    /**
     * Valida el acceso con datos frescos y, si la partida suma descuento, guarda el intento antes de abrir el juego.
     * Si el intento no se puede guardar, el juego no se abre.
     */
    fun iniciarPartida(perfil: Perfil, juego: String, abrir: () -> Unit) {
        _uiState.value = JuegosUiState.Loading
        viewModelScope.launch {
            try {
                val habilitacion = if (perfil.rol == "cliente_registrado") consultarHabilitacion(perfil) else HabilitacionJuegos()
                val acceso = ReglasJuegos.evaluarAcceso(
                    esAnonimo = perfil.rol != "cliente_registrado",
                    habilitacion = habilitacion,
                    beneficioObtenido = SessionManager.beneficioObtenido,
                    yaJugo = SessionManager.yaJugo(juego)
                )
                when (acceso) {
                    is AccesoJuego.Bloqueado -> {
                        _uiState.value = JuegosUiState.Bloqueado(acceso.titulo, acceso.mensaje)
                        return@launch
                    }
                    is AccesoJuego.Permitido -> if (!acceso.libre) {
                        val estadiaId = SessionManager.estadiaId
                            ?: throw IllegalStateException("No encontramos tu estadía en el local.")
                        val intento = IntentoJuego(listaEsperaId = estadiaId, perfilId = perfil.id, juego = juego)
                        JuegosRepository.abrirIntento(intento)
                        SessionManager.abrirIntento(juego, intento.id)
                    }
                }
                _uiState.value = JuegosUiState.Idle
                abrir()
            } catch (e: Exception) {
                _uiState.value = JuegosUiState.Error("No pudimos iniciar la partida: ${e.message}")
            }
        }
    }

    /** Solo una partida abierta con intento guardado puede convertir una victoria en descuento */
    fun registrarResultado(perfil: Perfil, juego: String, gano: Boolean, porcentaje: Int) {
        if (perfil.rol != "cliente_registrado" || SessionManager.beneficioObtenido) return
        if (!gano) {
            SessionManager.cerrarIntento(juego)
            return
        }
        guardarPremio(juego, porcentaje)
    }

    fun guardarPremio(juego: String, porcentaje: Int) {
        val intentoId = SessionManager.intentoAbierto(juego) ?: return
        _uiState.value = JuegosUiState.Loading
        viewModelScope.launch {
            var ultimoError: Exception? = null
            repeat(3) { vuelta ->
                try {
                    JuegosRepository.marcarGanado(intentoId, porcentaje)
                    SessionManager.cerrarIntento(juego)
                    SessionManager.asignarDescuento(juego, porcentaje)
                    _uiState.value = JuegosUiState.Idle
                    return@launch
                } catch (e: Exception) {
                    ultimoError = e
                    if (vuelta < 2) delay(800)
                }
            }
            android.util.Log.e("JuegosViewModel", "No se pudo guardar el premio: ${ultimoError?.message}")
            _uiState.value = JuegosUiState.PremioSinGuardar(juego, porcentaje)
        }
    }

    fun resetearEstado() {
        _uiState.value = JuegosUiState.Idle
    }
}
