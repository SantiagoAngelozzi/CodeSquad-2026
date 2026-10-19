package com.example.tfi.features.games.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.features.games.JuegosViewModel
import com.example.tfi.core.theme.*
import com.example.tfi.features.games.model.*
import com.example.tfi.services.audio.SoundPlayer
import com.example.tfi.shared.components.CustomDialog
import com.example.tfi.shared.components.TipoDialogo

private enum class EstadoJuego { JUGANDO, GANADO, PERDIDO }

@Composable
fun WordleGameScreen(
    perfil: Perfil,
    onVolver: () -> Unit,
    viewModel: JuegosViewModel = viewModel()
) {
    val context = LocalContext.current
    val modoLibre = remember { SessionManager.beneficioObtenido }

    // la palabra se elige una sola vez al entrar a la pantalla
    val palabraElegida = remember { PalabrasWordle.palabraAleatoria() }
    val longitud = palabraElegida.palabra.length

    var intentoActual by remember { mutableStateOf("") }
    var intentosEnviados by remember { mutableStateOf(listOf<List<LetraEvaluada>>()) }
    var estadoLetras by remember { mutableStateOf(mapOf<Char, EstadoLetra>()) }
    var estadoJuego by remember { mutableStateOf(EstadoJuego.JUGANDO) }
    var mostrarResultado by remember { mutableStateOf(false) }

    fun enviarIntento() {
        if (intentoActual.length != longitud) return

        val evaluacion = WordleEvaluator.evaluarIntento(intentoActual, palabraElegida.palabra)
        intentosEnviados = intentosEnviados + listOf(evaluacion)

        // actualiza el color acumulado de cada tecla del teclado, sin bajar de categoria una letra que ya sabíamos que era correcta.
        val nuevoEstado = estadoLetras.toMutableMap()
        evaluacion.forEach { le ->
            val actual = nuevoEstado[le.letra]
            val mejora = actual == null ||
                (actual == EstadoLetra.AUSENTE && le.estado != EstadoLetra.AUSENTE) ||
                (actual == EstadoLetra.PRESENTE && le.estado == EstadoLetra.CORRECTA)
            if (mejora) nuevoEstado[le.letra] = le.estado
        }
        estadoLetras = nuevoEstado

        when {
            WordleEvaluator.esVictoria(evaluacion) -> {
                SoundPlayer.playVictoriaWordle(context)
                estadoJuego = EstadoJuego.GANADO
                viewModel.registrarResultado(perfil, GameConfig.JUEGO_WORDLE, true, GameConfig.descuentoWordle)
                mostrarResultado = true
            }
            WordleEvaluator.huboAlgunAcierto(evaluacion) -> {
                SoundPlayer.playLetraAcertada(context)
            }
            else -> {
                SoundPlayer.playSinAciertos(context)
            }
        }

        if (estadoJuego == EstadoJuego.JUGANDO && intentosEnviados.size >= GameConfig.intentosMaximosWordle) {
            SoundPlayer.playDerrotaWordle(context)
            estadoJuego = EstadoJuego.PERDIDO
            viewModel.registrarResultado(perfil, GameConfig.JUEGO_WORDLE, false, GameConfig.descuentoWordle)
            mostrarResultado = true
        }

        intentoActual = ""
    }

    val yaJugadoAntes = remember { !modoLibre && SessionManager.yaJugo(GameConfig.JUEGO_WORDLE) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Volver", tint = MarronOscuro)
            }
            Text(
                text = "Wordle del Menú",
                color = MarronOscuro,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Text(
            text = "Adiviná la palabra relacionada con el restaurante",
            color = TextoSecundario,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (yaJugadoAntes && estadoJuego == EstadoJuego.JUGANDO && intentosEnviados.isEmpty()) {
            Text(
                text = "Ya participaste en este juego. Probá con otro.",
                color = TextoSecundario,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 40.dp)
            )
        } else {
            // grilla de intentos, centrada siempre sin importar la longitud de la palabra
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(GameConfig.intentosMaximosWordle) { fila ->
                    val evaluacionFila = intentosEnviados.getOrNull(fila)
                    val esFilaActual = fila == intentosEnviados.size && estadoJuego == EstadoJuego.JUGANDO

                    Row(
                        modifier = Modifier.wrapContentWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (col in 0 until longitud) {
                            val letraEvaluada = evaluacionFila?.get(col)
                            val letraEscribiendose = if (esFilaActual && col < intentoActual.length) intentoActual[col] else null

                            CasillaLetra(
                                letra = letraEvaluada?.letra ?: letraEscribiendose,
                                estado = letraEvaluada?.estado
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (estadoJuego == EstadoJuego.JUGANDO) {
                TecladoWordle(
                    estadoLetras = estadoLetras,
                    longitudPalabra = longitud,
                    intentoActual = intentoActual,
                    onLetra = { letra ->
                        if (intentoActual.length < longitud) intentoActual += letra
                    },
                    onBorrar = {
                        if (intentoActual.isNotEmpty()) intentoActual = intentoActual.dropLast(1)
                    },
                    onEnviar = { enviarIntento() }
                )
            }
        }
    }

    if (mostrarResultado) {
        CustomDialog(
            visible = true,
            tipo = TipoDialogo.INFORMACION,
            titulo = if (estadoJuego == EstadoJuego.GANADO)
                if (modoLibre) "¡Ganaste! Estás jugando en modo libre" else "¡Ganaste ${GameConfig.descuentoWordle}% de descuento!"
            else
                "La palabra era: ${palabraElegida.palabra}",
            mensaje = palabraElegida.datoCurioso,
            onAceptar = { mostrarResultado = false }
        )
    }
}

@Composable
private fun CasillaLetra(letra: Char?, estado: EstadoLetra?) {
    val colorFondo = when (estado) {
        EstadoLetra.CORRECTA -> ExitoVerde
        EstadoLetra.PRESENTE -> NaranjaTermacota
        EstadoLetra.AUSENTE -> BeigeTostado
        null -> SuperficieCarta
    }
    val colorTexto = if (estado != null) CremaClaro else MarronOscuro

    Surface(
        modifier = Modifier.size(44.dp),
        shape = RoundedCornerShape(8.dp),
        color = colorFondo
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = letra?.toString() ?: "",
                color = colorTexto,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
        }
    }
}

@Composable
private fun TecladoWordle(
    estadoLetras: Map<Char, EstadoLetra>,
    longitudPalabra: Int,
    intentoActual: String,
    onLetra: (Char) -> Unit,
    onBorrar: () -> Unit,
    onEnviar: () -> Unit
) {
    val fila1 = "QWERTYUIOP"
    val fila2 = "ASDFGHJKLÑ"
    val fila3 = "ZXCVBNM"

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FilaTeclado(fila1, estadoLetras, onLetra)
        FilaTeclado(fila2, estadoLetras, onLetra)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TeclaEspecial(texto = "BORRAR", onClick = onBorrar)
            fila3.forEach { letra -> TeclaLetra(letra, estadoLetras[letra], onLetra) }
            TeclaEspecial(
                texto = "OK",
                habilitado = intentoActual.length == longitudPalabra,
                onClick = onEnviar
            )
        }
    }
}

@Composable
private fun FilaTeclado(letras: String, estadoLetras: Map<Char, EstadoLetra>, onLetra: (Char) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        letras.forEach { letra -> TeclaLetra(letra, estadoLetras[letra], onLetra) }
    }
}

@Composable
private fun TeclaLetra(letra: Char, estado: EstadoLetra?, onClick: (Char) -> Unit) {
    val colorFondo = when (estado) {
        EstadoLetra.CORRECTA -> ExitoVerde
        EstadoLetra.PRESENTE -> NaranjaTermacota
        EstadoLetra.AUSENTE -> BeigeTostado.copy(alpha = 0.5f)
        null -> SuperficieCarta
    }
    Surface(
        modifier = Modifier
            .size(30.dp, 42.dp),
        shape = RoundedCornerShape(6.dp),
        color = colorFondo,
        onClick = { onClick(letra) }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = letra.toString(), color = MarronOscuro, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun TeclaEspecial(texto: String, habilitado: Boolean = true, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.size(52.dp, 42.dp),
        shape = RoundedCornerShape(6.dp),
        color = if (habilitado) NaranjaTermacota else BeigeTostado.copy(alpha = 0.4f),
        onClick = { if (habilitado) onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = texto, color = CremaClaro, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}