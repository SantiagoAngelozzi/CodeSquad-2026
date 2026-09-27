package com.example.tfi.features.surveys.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.theme.*
import com.example.tfi.features.surveys.SurveyUiState
import com.example.tfi.features.surveys.SurveyViewModel
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.CustomButton
import com.example.tfi.shared.components.CustomDialog
import com.example.tfi.shared.components.CustomTextField
import com.example.tfi.shared.components.TipoDialogo

/**
 * Punto 20: encuesta de satisfacción, una por estadía.
 * Usa controles variados a propósito (slider, switches, radio buttons,
 * texto libre) para cumplir el requisito de no repetir siempre el mismo tipo.
 */
@Composable
fun SurveyScreen(
    listaEsperaId: String,
    onVolver: () -> Unit,
    viewModel: SurveyViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val yaRespondida by viewModel.yaRespondida.collectAsState()

    var puntuacion by remember { mutableStateOf(3f) }
    var leGustoAmbiente by remember { mutableStateOf(true) }
    var recomendaria by remember { mutableStateOf(true) }
    var comentario by remember { mutableStateOf("") }
    var dialogo by remember { mutableStateOf<Pair<TipoDialogo, String>?>(null) }

    LaunchedEffect(listaEsperaId) { viewModel.verificarSiYaRespondio(listaEsperaId) }

    LaunchedEffect(uiState) {
        when (val estado = uiState) {
            is SurveyUiState.Success -> {
                dialogo = TipoDialogo.EXITO to "¡Gracias por tu opinión!"
                viewModel.resetearEstado()
            }
            is SurveyUiState.Error -> {
                dialogo = TipoDialogo.ERROR to estado.mensaje
                viewModel.resetearEstado()
            }
            else -> Unit
        }
    }

    CustomDialog(
        visible = dialogo != null,
        tipo = dialogo?.first ?: TipoDialogo.INFORMACION,
        titulo = if (dialogo?.first == TipoDialogo.EXITO) "¡Listo!" else "Revisá los datos",
        mensaje = dialogo?.second.orEmpty(),
        onAceptar = {
            val fueExito = dialogo?.first == TipoDialogo.EXITO
            dialogo = null
            if (fueExito) onVolver()
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(Modifier.width(8.dp))
            Text("Encuesta de satisfacción", color = MarronOscuro, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }

        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = SuperficieCarta,
            shadowElevation = 2.dp
        ) {
            if (yaRespondida) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Ya completaste tu encuesta en esta visita. ¡Gracias!", color = MarronOscuro, fontSize = 15.sp)
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Control 1: slider
                    Column {
                        Text("¿Cómo calificarías tu experiencia?", color = MarronOscuro, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Slider(
                            value = puntuacion,
                            onValueChange = { puntuacion = it },
                            valueRange = 1f..5f,
                            steps = 3,
                            colors = SliderDefaults.colors(thumbColor = NaranjaTermacota, activeTrackColor = NaranjaTermacota)
                        )
                        Text("${puntuacion.toInt()} / 5", color = TextoSecundario, fontSize = 13.sp)
                    }

                    // Control 2: switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("¿Te gustó el ambiente del local?", color = MarronOscuro, fontSize = 14.sp)
                        Switch(
                            checked = leGustoAmbiente,
                            onCheckedChange = { leGustoAmbiente = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = NaranjaTermacota)
                        )
                    }

                    // Control 3: radio buttons
                    Column {
                        Text("¿Nos recomendarías?", color = MarronOscuro, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = recomendaria, onClick = { recomendaria = true }, colors = RadioButtonDefaults.colors(selectedColor = NaranjaTermacota))
                            Text("Sí", color = MarronOscuro, modifier = Modifier.padding(end = 16.dp))
                            RadioButton(selected = !recomendaria, onClick = { recomendaria = false }, colors = RadioButtonDefaults.colors(selectedColor = NaranjaTermacota))
                            Text("No", color = MarronOscuro)
                        }
                    }

                    // Control 4: texto libre
                    CustomTextField(
                        valor = comentario,
                        onValorCambia = { comentario = it },
                        etiqueta = "Comentario (opcional)",
                        mensajeError = null,
                        longitudMaxima = 300,
                        modifier = Modifier.fillMaxWidth().height(90.dp)
                    )

                    CustomButton(
                        texto = "Enviar encuesta",
                        modifier = Modifier.height(44.dp),
                        habilitado = uiState !is SurveyUiState.Loading,
                        onClick = {
                            viewModel.enviarEncuesta(
                                listaEsperaId = listaEsperaId,
                                puntuacion = puntuacion.toInt(),
                                leGustoAmbiente = leGustoAmbiente,
                                recomendaria = recomendaria,
                                comentario = comentario
                            )
                        }
                    )
                }
            }
        }
    }
}