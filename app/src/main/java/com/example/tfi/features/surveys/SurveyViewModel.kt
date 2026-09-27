package com.example.tfi.features.surveys

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.model.Encuesta
import com.example.tfi.core.data.repository.EncuestaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class SurveyUiState {
    object Idle : SurveyUiState()
    object Loading : SurveyUiState()
    object Success : SurveyUiState()
    data class Error(val mensaje: String) : SurveyUiState()
}

data class ResultadosEncuestas(
    val distribucionPuntuacion: List<Pair<String, Float>>, // "1" a "5" -> cantidad
    val recomendacion: List<Pair<String, Float>>,           // "Sí" / "No" -> cantidad
    val tendenciaPuntuacion: List<Float>                    // en orden cronológico
)

class SurveyViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<SurveyUiState>(SurveyUiState.Idle)
    val uiState: StateFlow<SurveyUiState> = _uiState.asStateFlow()

    private val _yaRespondida = MutableStateFlow(false)
    val yaRespondida: StateFlow<Boolean> = _yaRespondida.asStateFlow()

    private val _resultados = MutableStateFlow<ResultadosEncuestas?>(null)
    val resultados: StateFlow<ResultadosEncuestas?> = _resultados.asStateFlow()

    fun verificarSiYaRespondio(listaEsperaId: String) {
        viewModelScope.launch {
            try {
                _yaRespondida.value = EncuestaRepository.existeParaEstadia(listaEsperaId)
            } catch (e: Exception) {
                _uiState.value = SurveyUiState.Error("Error al verificar la encuesta: ${e.message}")
            }
        }
    }

    fun enviarEncuesta(
        listaEsperaId: String,
        puntuacion: Int,
        leGustoAmbiente: Boolean,
        recomendaria: Boolean,
        comentario: String?
    ) {
        _uiState.value = SurveyUiState.Loading
        viewModelScope.launch {
            try {
                if (EncuestaRepository.existeParaEstadia(listaEsperaId)) {
                    _uiState.value = SurveyUiState.Error("Ya completaste tu encuesta para esta estadía.")
                    return@launch
                }
                EncuestaRepository.insertar(
                    Encuesta(
                        listaEsperaId = listaEsperaId,
                        puntuacionGeneral = puntuacion,
                        leGustoAmbiente = leGustoAmbiente,
                        recomendaria = recomendaria,
                        comentario = comentario?.trim()?.ifBlank { null }
                    )
                )
                _yaRespondida.value = true
                _uiState.value = SurveyUiState.Success
            } catch (e: Exception) {
                _uiState.value = SurveyUiState.Error("Error al enviar la encuesta: ${e.message}")
            }
        }
    }

    fun cargarResultados() {
        viewModelScope.launch {
            try {
                val todas = EncuestaRepository.getTodas()
                _resultados.value = ResultadosEncuestas(
                    distribucionPuntuacion = (1..5).map { p ->
                        p.toString() to todas.count { it.puntuacionGeneral == p }.toFloat()
                    },
                    recomendacion = listOf(
                        "Sí" to todas.count { it.recomendaria }.toFloat(),
                        "No" to todas.count { !it.recomendaria }.toFloat()
                    ),
                    tendenciaPuntuacion = todas.map { it.puntuacionGeneral.toFloat() }
                )
            } catch (e: Exception) {
                _uiState.value = SurveyUiState.Error("Error al cargar resultados: ${e.message}")
            }
        }
    }

    fun resetearEstado() {
        _uiState.value = SurveyUiState.Idle
    }
}