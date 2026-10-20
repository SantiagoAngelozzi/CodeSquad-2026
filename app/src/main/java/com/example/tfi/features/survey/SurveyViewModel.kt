package com.example.tfi.features.survey

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.model.Encuesta
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.data.repository.EncuestaRepository
import com.example.tfi.core.data.repository.WaitlistRepository
import com.example.tfi.features.survey.model.ResumenEncuestas
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class SurveyUiState {
    object Idle : SurveyUiState()
    object Loading : SurveyUiState()
    object YaRespondida : SurveyUiState()
    object Enviada : SurveyUiState()
    data class Error(val mensaje: String) : SurveyUiState()
}

class SurveyViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<SurveyUiState>(SurveyUiState.Idle)
    val uiState: StateFlow<SurveyUiState> = _uiState.asStateFlow()

    private val _resumen = MutableStateFlow<ResumenEncuestas?>(null)
    val resumen: StateFlow<ResumenEncuestas?> = _resumen.asStateFlow()

    private val _errorResultados = MutableStateFlow<String?>(null)
    val errorResultados: StateFlow<String?> = _errorResultados.asStateFlow()

    private val _cargandoResultados = MutableStateFlow(false)
    val cargandoResultados: StateFlow<Boolean> = _cargandoResultados.asStateFlow()

    private var estadiaId: String? = null

    fun verificarEstadia(perfil: Perfil) {
        _uiState.value = SurveyUiState.Loading
        viewModelScope.launch {
            try {
                val id = WaitlistRepository.resolverEstadiaId(perfil)
                estadiaId = id
                _uiState.value = when {
                    id == null -> SurveyUiState.Error("No encontramos tu estadía en el local. Escaneá el QR de tu mesa para continuar.")
                    EncuestaRepository.yaRespondio(id) -> SurveyUiState.YaRespondida
                    else -> SurveyUiState.Idle
                }
            } catch (e: Exception) {
                _uiState.value = SurveyUiState.Error("No pudimos verificar tu encuesta: ${e.message}")
            }
        }
    }

    fun enviar(
        perfil: Perfil,
        satisfaccion: Int,
        comida: Int,
        atencion: Int,
        rapidez: String,
        volveria: Boolean,
        aspectos: List<String>,
        comentario: String
    ) {
        val id = estadiaId
        if (id == null) {
            _uiState.value = SurveyUiState.Error("No encontramos tu estadía en el local. Escaneá el QR de tu mesa para continuar.")
            return
        }
        _uiState.value = SurveyUiState.Loading
        viewModelScope.launch {
            try {
                if (EncuestaRepository.yaRespondio(id)) {
                    _uiState.value = SurveyUiState.YaRespondida
                    return@launch
                }
                EncuestaRepository.guardar(
                    Encuesta(
                        listaEsperaId = id,
                        perfilId = perfil.id.takeIf { perfil.rol == "cliente_registrado" },
                        nombreCliente = perfil.nombreCompleto.trim(),
                        satisfaccionGeneral = satisfaccion,
                        calidadComida = comida,
                        atencionMozo = atencion,
                        rapidez = rapidez,
                        volveria = volveria,
                        aspectosDestacados = aspectos,
                        comentario = comentario.trim().ifBlank { null }
                    )
                )
                _uiState.value = SurveyUiState.Enviada
            } catch (e: Exception) {
                _uiState.value = SurveyUiState.Error("No pudimos enviar tu encuesta: ${e.message}")
            }
        }
    }

    fun cargarResultados() {
        _cargandoResultados.value = true
        _errorResultados.value = null
        viewModelScope.launch {
            try {
                _resumen.value = ResumenEncuestas.calcular(EncuestaRepository.getTodas())
            } catch (e: Exception) {
                _errorResultados.value = "No pudimos cargar los resultados de las encuestas: ${e.message}"
            }
            _cargandoResultados.value = false
        }
    }

    fun cerrarErrorResultados() {
        _errorResultados.value = null
    }

    fun resetearEstado() {
        _uiState.value = SurveyUiState.Idle
    }
}
