package com.example.tfi.features.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.IntentoJuego
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.data.repository.JuegosRepository
import com.example.tfi.core.data.repository.WaitlistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class JuegosUiState {
    object Idle : JuegosUiState()
    object Loading : JuegosUiState()
    data class Error(val mensaje: String) : JuegosUiState()
}

class JuegosViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<JuegosUiState>(JuegosUiState.Idle)
    val uiState: StateFlow<JuegosUiState> = _uiState.asStateFlow()

    fun cargarEstado(perfil: Perfil) {
        if (perfil.rol != "cliente_registrado") return
        _uiState.value = JuegosUiState.Loading
        viewModelScope.launch {
            try {
                val estadiaId = WaitlistRepository.resolverEstadiaId(perfil)
                if (estadiaId != null) {
                    SessionManager.hidratarJuegos(JuegosRepository.getIntentos(estadiaId))
                }
                _uiState.value = JuegosUiState.Idle
            } catch (e: Exception) {
                _uiState.value = JuegosUiState.Error("No pudimos cargar el estado de tus juegos: ${e.message}")
            }
        }
    }

    fun registrarResultado(perfil: Perfil, juego: String, gano: Boolean, porcentaje: Int) {
        if (perfil.rol != "cliente_registrado" || SessionManager.beneficioObtenido) return
        SessionManager.registrarIntentoJuego(juego, gano, porcentaje)
        viewModelScope.launch {
            val estadiaId = try {
                WaitlistRepository.resolverEstadiaId(perfil)
            } catch (_: Exception) {
                SessionManager.estadiaId
            }
            if (estadiaId != null) {
                JuegosRepository.registrarIntento(
                    IntentoJuego(
                        listaEsperaId = estadiaId,
                        perfilId = perfil.id,
                        juego = juego,
                        gano = gano,
                        porcentaje = if (gano) porcentaje else 0
                    )
                )
            }
        }
    }

    fun resetearEstado() {
        _uiState.value = JuegosUiState.Idle
    }
}
