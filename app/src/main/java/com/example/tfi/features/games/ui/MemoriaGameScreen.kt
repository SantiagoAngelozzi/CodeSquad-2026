package com.example.tfi.features.games.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.R
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.theme.BeigeTostado
import com.example.tfi.core.theme.CremaClaro
import com.example.tfi.core.theme.ExitoVerde
import com.example.tfi.core.theme.FondoApp
import com.example.tfi.core.theme.MarronOscuro
import com.example.tfi.core.theme.NaranjaTermacota
import com.example.tfi.core.theme.SuperficieCarta
import com.example.tfi.core.theme.TextoSecundario
import com.example.tfi.features.games.JuegosViewModel
import com.example.tfi.features.games.model.CartaMemoria
import com.example.tfi.features.games.model.CartasMemoria
import com.example.tfi.features.games.model.GameConfig
import com.example.tfi.services.audio.SoundPlayer
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.CustomDialog
import com.example.tfi.shared.components.TipoDialogo
import com.example.tfi.shared.utils.VibrationHelper
import kotlinx.coroutines.delay

private enum class EstadoPartidaMemoria { JUGANDO, GANADA, PERDIDA }

@Composable
fun MemoriaGameScreen(
    perfil: Perfil,
    onVolver: () -> Unit,
    viewModel: JuegosViewModel = viewModel()
) {
    val context = LocalContext.current
    val modoLibre = remember { SessionManager.beneficioObtenido }
    val cartas = remember { CartasMemoria.generarMazo() }

    var reveladas by remember { mutableStateOf(listOf<Int>()) }
    var encontradas by remember { mutableStateOf(setOf<Int>()) }
    var errores by remember { mutableIntStateOf(0) }
    var bloqueado by remember { mutableStateOf(false) }
    var estado by remember { mutableStateOf(EstadoPartidaMemoria.JUGANDO) }
    var mostrarResultado by remember { mutableStateOf(false) }

    BackHandler { onVolver() }
    AvisoGuardadoJuego(viewModel)

    fun finalizar(gano: Boolean) {
        estado = if (gano) EstadoPartidaMemoria.GANADA else EstadoPartidaMemoria.PERDIDA
        if (gano) {
            SoundPlayer.playVictoriaWordle(context)
        } else {
            SoundPlayer.playDerrotaWordle(context)
            VibrationHelper.vibrarError(context)
        }
        viewModel.registrarResultado(perfil, GameConfig.JUEGO_MEMORIA, gano, GameConfig.descuentoMemoria)
        mostrarResultado = true
    }

    fun tocar(indice: Int) {
        if (bloqueado || estado != EstadoPartidaMemoria.JUGANDO) return
        if (indice in reveladas || indice in encontradas) return
        reveladas = reveladas + indice
        if (reveladas.size < 2) return
        val primera = cartas[reveladas[0]]
        val segunda = cartas[reveladas[1]]
        if (primera.par == segunda.par) {
            encontradas = encontradas + reveladas
            reveladas = emptyList()
            if (encontradas.size == cartas.size) {
                finalizar(true)
            } else {
                SoundPlayer.playLetraAcertada(context)
            }
        } else {
            errores += 1
            bloqueado = true
            SoundPlayer.playSinAciertos(context)
        }
    }

    LaunchedEffect(bloqueado) {
        if (bloqueado) {
            delay(800)
            reveladas = emptyList()
            bloqueado = false
            if (errores >= GameConfig.erroresMaximosMemoria && estado == EstadoPartidaMemoria.JUGANDO) {
                finalizar(false)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "Memoria de Sabores",
                    color = MarronOscuro,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Encontrá todos los pares de platos",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IndicadorMemoria(
                titulo = "Pares",
                valor = "${encontradas.size / 2} / ${CartasMemoria.cantidadPares}",
                modifier = Modifier.weight(1f)
            )
            IndicadorMemoria(
                titulo = "Errores",
                valor = "$errores / ${GameConfig.erroresMaximosMemoria}",
                modifier = Modifier.weight(1f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            cartas.withIndex().chunked(GameConfig.columnasMemoria).forEach { fila ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    fila.forEach { (indice, carta) ->
                        CartaMemoriaVista(
                            carta = carta,
                            visible = indice in reveladas,
                            encontrada = indice in encontradas,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            onClick = { tocar(indice) }
                        )
                    }
                }
            }
        }
    }

    if (mostrarResultado) {
        val gano = estado == EstadoPartidaMemoria.GANADA
        CustomDialog(
            visible = true,
            tipo = TipoDialogo.INFORMACION,
            titulo = when {
                gano && modoLibre -> "¡Completaste el tablero!"
                gano -> "¡Ganaste ${GameConfig.descuentoMemoria}% de descuento!"
                else -> "Superaste el máximo de errores"
            },
            mensaje = when {
                gano && modoLibre -> "Ya tenés tu descuento, así que esta partida libre no suma otro beneficio."
                gano -> "Encontraste todos los pares. El descuento se aplicará en tu cuenta final."
                modoLibre -> "Seguí practicando las veces que quieras."
                else -> "No conseguiste el descuento en este juego. Podés probar con otro."
            },
            iconoRecurso = if (gano) R.drawable.confetti else null,
            onAceptar = {
                mostrarResultado = false
                onVolver()
            }
        )
    }
}

@Composable
private fun IndicadorMemoria(titulo: String, valor: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SuperficieCarta,
        border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = titulo, color = TextoSecundario, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(text = valor, color = MarronOscuro, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun CartaMemoriaVista(
    carta: CartaMemoria,
    visible: Boolean,
    encontrada: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val mostrarFrente = visible || encontrada
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = when {
            encontrada -> ExitoVerde.copy(alpha = 0.2f)
            visible -> SuperficieCarta
            else -> NaranjaTermacota
        },
        border = if (encontrada) BorderStroke(2.dp, ExitoVerde) else BorderStroke(1.dp, BeigeTostado),
        shadowElevation = 2.dp,
        onClick = onClick
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            if (mostrarFrente) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = carta.emoji, fontSize = 38.sp, textAlign = TextAlign.Center)
                    Text(
                        text = carta.nombre,
                        color = MarronOscuro,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Text(text = "?", color = CremaClaro, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
