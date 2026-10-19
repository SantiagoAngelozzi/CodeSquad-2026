package com.example.tfi.features.games.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.theme.BeigeTostado
import com.example.tfi.core.theme.BotonPrimario
import com.example.tfi.core.theme.ErrorRojo
import com.example.tfi.core.theme.ExitoVerde
import com.example.tfi.core.theme.FondoApp
import com.example.tfi.core.theme.MarronOscuro
import com.example.tfi.core.theme.SuperficieCarta
import com.example.tfi.core.theme.TextoSecundario
import com.example.tfi.core.theme.TextoSobreBoton
import com.example.tfi.features.games.JuegosViewModel
import com.example.tfi.features.games.model.GameConfig
import com.example.tfi.features.games.model.PreguntasTrivia
import com.example.tfi.services.audio.SoundPlayer
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.CustomDialog
import com.example.tfi.shared.components.TipoDialogo
import com.example.tfi.shared.utils.VibrationHelper

@Composable
fun TriviaGameScreen(
    perfil: Perfil,
    onVolver: () -> Unit,
    viewModel: JuegosViewModel = viewModel()
) {
    val context = LocalContext.current
    val modoLibre = remember { SessionManager.beneficioObtenido }
    val preguntas = remember { PreguntasTrivia.seleccionar(GameConfig.preguntasTrivia) }

    var indice by remember { mutableIntStateOf(0) }
    var seleccion by remember { mutableStateOf<Int?>(null) }
    var gano by remember { mutableStateOf<Boolean?>(null) }

    BackHandler { onVolver() }

    val pregunta = preguntas[indice]
    val respondida = seleccion != null
    val acerto = seleccion == pregunta.correcta

    fun responder(opcion: Int) {
        if (respondida) return
        seleccion = opcion
        if (opcion == pregunta.correcta) {
            SoundPlayer.playLetraAcertada(context)
        } else {
            SoundPlayer.playSinAciertos(context)
            VibrationHelper.vibrarError(context)
        }
    }

    fun avanzar() {
        val resultado = when {
            !acerto -> false
            indice == preguntas.lastIndex -> true
            else -> null
        }
        if (resultado == null) {
            indice += 1
            seleccion = null
            return
        }
        if (resultado) SoundPlayer.playVictoriaWordle(context) else SoundPlayer.playDerrotaWordle(context)
        viewModel.registrarResultado(perfil, GameConfig.JUEGO_TRIVIA, resultado, GameConfig.descuentoTrivia)
        gano = resultado
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "Trivia Gastronómica",
                    color = MarronOscuro,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Pregunta ${indice + 1} de ${preguntas.size}",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = SuperficieCarta,
            border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.7f)),
            shadowElevation = 2.dp
        ) {
            Text(
                text = pregunta.enunciado,
                color = MarronOscuro,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 26.sp,
                modifier = Modifier.padding(20.dp)
            )
        }

        pregunta.opciones.forEachIndexed { posicion, opcion ->
            val esCorrecta = posicion == pregunta.correcta
            val esElegida = seleccion == posicion
            val colorBorde = when {
                respondida && esCorrecta -> ExitoVerde
                respondida && esElegida -> ErrorRojo
                else -> BeigeTostado
            }
            val colorFondo = when {
                respondida && esCorrecta -> ExitoVerde.copy(alpha = 0.18f)
                respondida && esElegida -> ErrorRojo.copy(alpha = 0.15f)
                else -> SuperficieCarta
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colorFondo,
                border = BorderStroke(if (respondida && (esCorrecta || esElegida)) 2.dp else 1.dp, colorBorde),
                onClick = { responder(posicion) }
            ) {
                Text(
                    text = opcion,
                    color = MarronOscuro,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
                )
            }
        }

        if (respondida) {
            Text(
                text = if (acerto) "¡Respuesta correcta!" else "Respuesta incorrecta. La correcta era: ${pregunta.opciones[pregunta.correcta]}",
                color = if (acerto) ExitoVerde else ErrorRojo,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Button(
                onClick = { avanzar() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BotonPrimario, contentColor = TextoSobreBoton)
            ) {
                Text(
                    text = if (!acerto || indice == preguntas.lastIndex) "Ver resultado" else "Siguiente pregunta",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }

    gano?.let { resultado ->
        CustomDialog(
            visible = true,
            tipo = TipoDialogo.INFORMACION,
            titulo = when {
                resultado && modoLibre -> "¡Respondiste todo bien!"
                resultado -> "¡Ganaste ${GameConfig.descuentoTrivia}% de descuento!"
                else -> "Esta vez no hubo suerte"
            },
            mensaje = when {
                resultado && modoLibre -> "Ya tenés tu descuento, así que esta partida libre no suma otro beneficio."
                resultado -> "Acertaste todas las preguntas. El descuento se aplicará en tu cuenta final."
                modoLibre -> "Seguí practicando las veces que quieras."
                else -> "No conseguiste el descuento en este juego. Podés probar con otro."
            },
            onAceptar = {
                gano = null
                onVolver()
            }
        )
    }
}
