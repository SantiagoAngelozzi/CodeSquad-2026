package com.example.tfi.features.survey.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.R
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.data.model.RapidezServicio
import com.example.tfi.core.theme.BeigeTostado
import com.example.tfi.core.theme.BotonPrimario
import com.example.tfi.core.theme.CremaClaro
import com.example.tfi.core.theme.Dorado
import com.example.tfi.core.theme.ErrorRojo
import com.example.tfi.core.theme.ExitoVerde
import com.example.tfi.core.theme.FondoApp
import com.example.tfi.core.theme.MarronOscuro
import com.example.tfi.core.theme.NaranjaTermacota
import com.example.tfi.core.theme.SuperficieCarta
import com.example.tfi.core.theme.SuperficieCartaOscura
import com.example.tfi.core.theme.TextoSecundario
import com.example.tfi.core.theme.TextoSobreBoton
import com.example.tfi.features.survey.SurveyUiState
import com.example.tfi.features.survey.SurveyViewModel
import com.example.tfi.features.survey.model.ResumenEncuestas
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.CompanySpinner
import com.example.tfi.shared.components.ContenidoAdaptable
import com.example.tfi.shared.components.CustomDialog
import com.example.tfi.shared.components.CustomTextField
import com.example.tfi.shared.components.TipoDialogo
import com.example.tfi.shared.utils.VibrationHelper

private const val TOTAL_PASOS = 3
private const val LARGO_MAXIMO_COMENTARIO = 200

@Composable
fun SurveyFormScreen(
    perfil: Perfil,
    onVolver: () -> Unit,
    onEnviada: () -> Unit,
    onYaRespondida: () -> Unit,
    viewModel: SurveyViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var paso by remember { mutableIntStateOf(0) }
    var satisfaccion by remember { mutableStateOf<Int?>(null) }
    var comida by remember { mutableIntStateOf(0) }
    var atencion by remember { mutableIntStateOf(0) }
    var rapidez by remember { mutableStateOf<RapidezServicio?>(null) }
    var volveria by remember { mutableStateOf(true) }
    var aspectos by remember { mutableStateOf(setOf<String>()) }
    var comentario by remember { mutableStateOf("") }

    var errorSatisfaccion by remember { mutableStateOf<String?>(null) }
    var errorComida by remember { mutableStateOf<String?>(null) }
    var errorAtencion by remember { mutableStateOf<String?>(null) }
    var errorRapidez by remember { mutableStateOf<String?>(null) }
    var errorAspectos by remember { mutableStateOf<String?>(null) }
    var errorComentario by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(perfil.id) {
        viewModel.verificarEstadia(perfil)
    }

    fun retroceder() {
        if (paso > 0) paso -= 1 else onVolver()
    }

    BackHandler { retroceder() }

    fun validarPaso(actual: Int): Boolean {
        var valido = true
        when (actual) {
            0 -> {
                errorSatisfaccion = if (satisfaccion == null) "Deslizá el control para calificar tu experiencia." else null
                errorComida = if (comida == 0) "Elegí de 1 a 5 estrellas para la comida." else null
                valido = errorSatisfaccion == null && errorComida == null
            }
            1 -> {
                errorAtencion = if (atencion == 0) "Elegí una nota para la atención del mozo." else null
                errorRapidez = if (rapidez == null) "Elegí una opción para la rapidez del servicio." else null
                valido = errorAtencion == null && errorRapidez == null
            }
            else -> {
                errorAspectos = if (aspectos.isEmpty()) "Elegí al menos un aspecto que quieras destacar." else null
                errorComentario = if (comentario.trim().length > LARGO_MAXIMO_COMENTARIO) {
                    "El comentario no puede superar los $LARGO_MAXIMO_COMENTARIO caracteres."
                } else {
                    null
                }
                valido = errorAspectos == null && errorComentario == null
            }
        }
        if (!valido) VibrationHelper.vibrarError(context)
        return valido
    }

    fun avanzar() {
        if (!validarPaso(paso)) return
        if (paso < TOTAL_PASOS - 1) {
            paso += 1
            return
        }
        viewModel.enviar(
            perfil = perfil,
            satisfaccion = satisfaccion ?: 1,
            comida = comida,
            atencion = atencion,
            rapidez = (rapidez ?: RapidezServicio.ADECUADO).value,
            volveria = volveria,
            aspectos = aspectos.toList(),
            comentario = comentario
        )
    }

    CompanySpinner(
        visible = uiState is SurveyUiState.Loading,
        mensaje = "Procesando tu encuesta..."
    )

    CustomDialog(
        visible = uiState is SurveyUiState.Error,
        tipo = TipoDialogo.ERROR,
        titulo = "Encuesta",
        mensaje = (uiState as? SurveyUiState.Error)?.mensaje.orEmpty(),
        onAceptar = {
            viewModel.resetearEstado()
        }
    )

    CustomDialog(
        visible = uiState is SurveyUiState.YaRespondida,
        tipo = TipoDialogo.INFORMACION,
        titulo = "Encuesta ya completada",
        mensaje = "Solo se permite una encuesta por estadía y ya enviaste la tuya. Podés ver los resultados de todas las encuestas.",
        textBotonOk = "Ver resultados",
        onAceptar = {
            viewModel.resetearEstado()
            onYaRespondida()
        }
    )

    CustomDialog(
        visible = uiState is SurveyUiState.Enviada,
        tipo = TipoDialogo.EXITO,
        titulo = "¡Gracias por tu opinión!",
        mensaje = "Tu encuesta fue enviada. Ahora podés ver cómo calificaron su experiencia los demás clientes.",
        textBotonOk = "Ver resultados",
        iconoRecurso = R.drawable.confetti,
        onAceptar = {
            viewModel.resetearEstado()
            onEnviada()
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BotonVolverAtras(onVolver = { retroceder() })
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "Encuesta de satisfacción",
                    color = MarronOscuro,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Paso ${paso + 1} de $TOTAL_PASOS",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(TOTAL_PASOS) { indice ->
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp),
                    shape = RoundedCornerShape(4.dp),
                    color = when {
                        indice < paso -> ExitoVerde
                        indice == paso -> NaranjaTermacota
                        else -> BeigeTostado.copy(alpha = 0.6f)
                    }
                ) {}
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(18.dp),
            color = SuperficieCarta,
            border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.7f)),
            shadowElevation = 2.dp
        ) {
            ContenidoAdaptable(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                when (paso) {
                    0 -> {
                        PreguntaSatisfaccion(
                            valor = satisfaccion,
                            error = errorSatisfaccion,
                            onCambio = {
                                satisfaccion = it
                                errorSatisfaccion = null
                            }
                        )
                        PreguntaEstrellas(
                            valor = comida,
                            error = errorComida,
                            onCambio = {
                                comida = it
                                errorComida = null
                            }
                        )
                    }
                    1 -> {
                        PreguntaAtencion(
                            valor = atencion,
                            error = errorAtencion,
                            onCambio = {
                                atencion = it
                                errorAtencion = null
                            }
                        )
                        PreguntaRapidez(
                            valor = rapidez,
                            error = errorRapidez,
                            onCambio = {
                                rapidez = it
                                errorRapidez = null
                            }
                        )
                        PreguntaVolveria(
                            valor = volveria,
                            onCambio = { volveria = it }
                        )
                    }
                    else -> {
                        PreguntaAspectos(
                            seleccion = aspectos,
                            error = errorAspectos,
                            onCambio = {
                                aspectos = it
                                errorAspectos = null
                            }
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TituloPregunta("¿Querés dejarnos un comentario? (opcional)")
                            CustomTextField(
                                valor = comentario,
                                onValorCambia = {
                                    comentario = it
                                    errorComentario = null
                                },
                                etiqueta = "Tu comentario",
                                mensajeError = errorComentario,
                                longitudMaxima = LARGO_MAXIMO_COMENTARIO,
                                singleLine = false,
                                minLines = 3,
                                maxLines = 5
                            )
                            Text(
                                text = "${comentario.trim().length} / $LARGO_MAXIMO_COMENTARIO",
                                color = TextoSecundario,
                                fontSize = 12.sp,
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (paso > 0) {
                OutlinedButton(
                    onClick = { paso -= 1 },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MarronOscuro),
                    border = BorderStroke(1.dp, BeigeTostado)
                ) {
                    Text("Anterior", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
            Button(
                onClick = { avanzar() },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BotonPrimario, contentColor = TextoSobreBoton)
            ) {
                Text(
                    text = if (paso == TOTAL_PASOS - 1) "Enviar encuesta" else "Siguiente",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
private fun TituloPregunta(texto: String) {
    Text(
        text = texto,
        color = MarronOscuro,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        lineHeight = 24.sp,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun MensajeError(error: String?) {
    if (error != null) {
        Text(
            text = error,
            color = ErrorRojo,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PreguntaSatisfaccion(valor: Int?, error: String?, onCambio: (Int) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TituloPregunta("¿Qué tan satisfecho estás con tu experiencia?")
        Text(
            text = valor?.let { ResumenEncuestas.etiquetaSatisfaccion(it) } ?: "Sin calificar",
            color = if (valor == null) TextoSecundario else NaranjaTermacota,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Slider(
            value = (valor ?: 3).toFloat(),
            onValueChange = { onCambio(it.toInt().coerceIn(1, 5)) },
            valueRange = 1f..5f,
            steps = 3,
            colors = SliderDefaults.colors(
                thumbColor = NaranjaTermacota,
                activeTrackColor = NaranjaTermacota,
                inactiveTrackColor = BeigeTostado,
                activeTickColor = CremaClaro,
                inactiveTickColor = NaranjaTermacota
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Malo", color = TextoSecundario, fontSize = 12.sp)
            Text("Excelente", color = TextoSecundario, fontSize = 12.sp)
        }
        MensajeError(error)
    }
}

@Composable
private fun PreguntaEstrellas(valor: Int, error: String?, onCambio: (Int) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TituloPregunta("¿Cómo calificás la comida?")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            (1..5).forEach { estrella ->
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "$estrella de 5",
                    tint = if (estrella <= valor) Dorado else SuperficieCartaOscura,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .clickable { onCambio(estrella) }
                )
            }
        }
        MensajeError(error)
    }
}

@Composable
private fun PreguntaAtencion(valor: Int, error: String?, onCambio: (Int) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TituloPregunta("¿Cómo fue la atención de tu mozo?")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            (1..5).forEach { nota ->
                val elegido = nota == valor
                Surface(
                    modifier = Modifier.size(52.dp),
                    shape = CircleShape,
                    color = if (elegido) NaranjaTermacota else SuperficieCartaOscura.copy(alpha = 0.5f),
                    border = BorderStroke(2.dp, if (elegido) NaranjaTermacota else BeigeTostado),
                    onClick = { onCambio(nota) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = nota.toString(),
                            color = if (elegido) CremaClaro else MarronOscuro,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("1 = Muy mala", color = TextoSecundario, fontSize = 12.sp)
            Text("5 = Excelente", color = TextoSecundario, fontSize = 12.sp)
        }
        MensajeError(error)
    }
}

@Composable
private fun PreguntaRapidez(valor: RapidezServicio?, error: String?, onCambio: (RapidezServicio) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TituloPregunta("¿Qué te pareció la rapidez del servicio?")
        RapidezServicio.entries.forEach { opcion ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onCambio(opcion) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = valor == opcion,
                    onClick = { onCambio(opcion) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = NaranjaTermacota,
                        unselectedColor = MarronOscuro
                    )
                )
                Text(
                    text = opcion.etiqueta,
                    color = MarronOscuro,
                    fontSize = 17.sp,
                    fontWeight = if (valor == opcion) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
        MensajeError(error)
    }
}

@Composable
private fun PreguntaVolveria(valor: Boolean, onCambio: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "¿Volverías a visitarnos?",
                color = MarronOscuro,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (valor) "Sí, volvería" else "No, no volvería",
                color = if (valor) ExitoVerde else ErrorRojo,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Switch(
            checked = valor,
            onCheckedChange = onCambio,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CremaClaro,
                checkedTrackColor = ExitoVerde,
                uncheckedThumbColor = CremaClaro,
                uncheckedTrackColor = ErrorRojo.copy(alpha = 0.7f)
            )
        )
    }
}

@Composable
private fun PreguntaAspectos(seleccion: Set<String>, error: String?, onCambio: (Set<String>) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TituloPregunta("¿Qué aspectos destacarías?")
        ResumenEncuestas.ASPECTOS_DISPONIBLES.chunked(3).forEach { fila ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                fila.forEach { aspecto ->
                    val elegido = aspecto in seleccion
                    FilterChip(
                        selected = elegido,
                        onClick = { onCambio(if (elegido) seleccion - aspecto else seleccion + aspecto) },
                        label = {
                            Text(
                                text = aspecto,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SuperficieCartaOscura.copy(alpha = 0.4f),
                            labelColor = MarronOscuro,
                            selectedContainerColor = NaranjaTermacota,
                            selectedLabelColor = CremaClaro
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = elegido,
                            borderColor = BeigeTostado,
                            selectedBorderColor = NaranjaTermacota
                        )
                    )
                }
            }
        }
        MensajeError(error)
    }
}
