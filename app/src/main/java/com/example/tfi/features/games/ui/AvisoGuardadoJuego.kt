package com.example.tfi.features.games.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.tfi.features.games.JuegosUiState
import com.example.tfi.features.games.JuegosViewModel
import com.example.tfi.shared.components.CompanySpinner
import com.example.tfi.shared.components.CustomDialog
import com.example.tfi.shared.components.TipoDialogo

/** Spinner y aviso de error mientras se guarda el premio de una partida ganada */
@Composable
fun AvisoGuardadoJuego(viewModel: JuegosViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    CompanySpinner(
        visible = uiState is JuegosUiState.Loading,
        mensaje = "Guardando tu descuento..."
    )

    val pendiente = uiState as? JuegosUiState.PremioSinGuardar
    CustomDialog(
        visible = pendiente != null,
        tipo = TipoDialogo.ERROR,
        titulo = "No pudimos guardar tu descuento",
        mensaje = "Ganaste, pero no pudimos registrar el ${pendiente?.porcentaje ?: 0}% de descuento. Revisá tu conexión y tocá Reintentar para no perderlo.",
        textBotonOk = "Reintentar",
        onAceptar = {
            pendiente?.let { viewModel.guardarPremio(it.juego, it.porcentaje) }
        }
    )
}
