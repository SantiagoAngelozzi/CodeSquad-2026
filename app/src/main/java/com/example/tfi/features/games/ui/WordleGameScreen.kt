package com.example.tfi.features.games.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.R
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.theme.AmarilloPresente
import com.example.tfi.core.theme.BeigeTostado
import com.example.tfi.core.theme.CremaClaro
import com.example.tfi.core.theme.ExitoVerde
import com.example.tfi.core.theme.FondoApp
import com.example.tfi.core.theme.GrisAusente
import com.example.tfi.core.theme.MarronOscuro
import com.example.tfi.core.theme.NaranjaTermacota
import com.example.tfi.core.theme.SuperficieCarta
import com.example.tfi.core.theme.SuperficieCartaOscura
import com.example.tfi.core.theme.TextoSecundario
import com.example.tfi.features.games.JuegosViewModel
import com.example.tfi.features.games.model.EstadoLetra
import com.example.tfi.features.games.model.GameConfig
import com.example.tfi.features.games.model.LetraEvaluada
import com.example.tfi.features.games.model.PalabrasWordle
import com.example.tfi.features.games.model.WordleEvaluator
import com.example.tfi.services.audio.SoundPlayer
import com.example.tfi.shared.components.BotonVolverAtras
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

    val palabraElegida = remember { PalabrasWordle.palabraAleatoria() }
    val longitud = palabraElegida.palabra.length

    var intentoActual by remember { mutableStateOf("") }
    var intentosEnviados by remember { mutableStateOf(listOf<List<LetraEvaluada>>()) }
    var estadoLetras by remember { mutableStateOf(mapOf<Char, EstadoLetra>()) }
    var estadoJuego by remember { mutableStateOf(EstadoJuego.JUGANDO) }
    var mostrarResultado by remember { mutableStateOf(false) }

    BackHandler { onVolver() }
    AvisoGuardadoJuego(viewModel)

    fun enviarIntento() {
        if (intentoActual.length != longitud) return

        val evaluacion = WordleEvaluator.evaluarIntento(intentoActual, palabraElegida.palabra)
        intentosEnviados = intentosEnviados + listOf(evaluacion)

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
            WordleEvaluator.huboAlgunAcierto(evaluacion) -> SoundPlayer.playLetraAcertada(context)
            else -> SoundPlayer.playSinAciertos(context)
        }

        if (estadoJuego == EstadoJuego.JUGANDO && intentosEnviados.size >= GameConfig.intentosMaximosWordle) {
            SoundPlayer.playDerrotaWordle(context)
            estadoJuego = EstadoJuego.PERDIDO
            viewModel.registrarResultado(perfil, GameConfig.JUEGO_WORDLE, false, GameConfig.descuentoWordle)
            mostrarResultado = true
        }

        intentoActual = ""
    }

    // Sin intento abierto desde la lista, la partida no puede sumar descuento
    val yaJugadoAntes = remember { !modoLibre && SessionManager.intentoAbierto(GameConfig.JUEGO_WORDLE) == null }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "Wordle del Menú",
                    color = MarronOscuro,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Adiviná la palabra de $longitud letras",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LeyendaWordle()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            if (yaJugadoAntes && estadoJuego == EstadoJuego.JUGANDO && intentosEnviados.isEmpty()) {
                Text(
                    text = "Ya participaste en este juego. Probá con otro.",
                    color = TextoSecundario,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )
            } else {
                TableroWordle(
                    longitud = longitud,
                    intentosEnviados = intentosEnviados,
                    intentoActual = intentoActual,
                    jugando = estadoJuego == EstadoJuego.JUGANDO
                )
            }
        }

        if (estadoJuego == EstadoJuego.JUGANDO && !(yaJugadoAntes && intentosEnviados.isEmpty())) {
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

    if (mostrarResultado) {
        val gano = estadoJuego == EstadoJuego.GANADO
        CustomDialog(
            visible = true,
            tipo = TipoDialogo.INFORMACION,
            titulo = if (gano) {
                if (modoLibre) "¡Ganaste! Estás jugando en modo libre" else "¡Ganaste ${GameConfig.descuentoWordle}% de descuento!"
            } else {
                "La palabra era: ${palabraElegida.palabra}"
            },
            mensaje = palabraElegida.datoCurioso,
            iconoRecurso = if (gano) R.drawable.confetti else null,
            onAceptar = { mostrarResultado = false }
        )
    }
}

@Composable
private fun LeyendaWordle() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ItemLeyenda(color = ExitoVerde, textoLetra = CremaClaro, descripcion = "Bien ubicada", modifier = Modifier.weight(1f))
        ItemLeyenda(color = AmarilloPresente, textoLetra = MarronOscuro, descripcion = "Otro lugar", modifier = Modifier.weight(1f))
        ItemLeyenda(color = GrisAusente, textoLetra = CremaClaro, descripcion = "No está", modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ItemLeyenda(color: Color, textoLetra: Color, descripcion: String, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = SuperficieCarta,
        border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(18.dp),
                shape = RoundedCornerShape(4.dp),
                color = color
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = "A", color = textoLetra, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = descripcion,
                color = MarronOscuro,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun TableroWordle(
    longitud: Int,
    intentosEnviados: List<List<LetraEvaluada>>,
    intentoActual: String,
    jugando: Boolean
) {
    val filas = GameConfig.intentosMaximosWordle
    val espacio = 8.dp
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val porAncho = (maxWidth - espacio * (longitud - 1)) / longitud
        val porAlto = (maxHeight - espacio * (filas - 1)) / filas
        val lado = minOf(porAncho, porAlto, 72.dp)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(espacio)
        ) {
            repeat(filas) { fila ->
                val evaluacionFila = intentosEnviados.getOrNull(fila)
                val esFilaActual = fila == intentosEnviados.size && jugando

                Row(horizontalArrangement = Arrangement.spacedBy(espacio)) {
                    for (col in 0 until longitud) {
                        val letraEvaluada = evaluacionFila?.get(col)
                        val letraEscribiendose = if (esFilaActual && col < intentoActual.length) intentoActual[col] else null

                        CasillaLetra(
                            letra = letraEvaluada?.letra ?: letraEscribiendose,
                            estado = letraEvaluada?.estado,
                            lado = lado,
                            activa = esFilaActual && col == intentoActual.length
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CasillaLetra(letra: Char?, estado: EstadoLetra?, lado: Dp, activa: Boolean) {
    val colorFondo = when (estado) {
        EstadoLetra.CORRECTA -> ExitoVerde
        EstadoLetra.PRESENTE -> AmarilloPresente
        EstadoLetra.AUSENTE -> GrisAusente
        null -> SuperficieCarta
    }
    val colorTexto = when (estado) {
        EstadoLetra.CORRECTA, EstadoLetra.AUSENTE -> CremaClaro
        else -> MarronOscuro
    }
    val borde = when {
        estado != null -> null
        letra != null -> BorderStroke(2.dp, MarronOscuro)
        activa -> BorderStroke(2.dp, NaranjaTermacota)
        else -> BorderStroke(2.dp, BeigeTostado)
    }

    Surface(
        modifier = Modifier.size(lado),
        shape = RoundedCornerShape(8.dp),
        color = colorFondo,
        border = borde
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = letra?.toString() ?: "",
                color = colorTexto,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (lado.value * 0.5f).sp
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
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            fila1.forEach { letra -> TeclaLetra(letra, estadoLetras[letra], onLetra) }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            fila2.forEach { letra -> TeclaLetra(letra, estadoLetras[letra], onLetra) }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            TeclaEspecial(texto = "BORRAR", onClick = onBorrar)
            fila3.forEach { letra -> TeclaLetra(letra, estadoLetras[letra], onLetra) }
            TeclaEspecial(
                texto = "ENVIAR",
                habilitado = intentoActual.length == longitudPalabra,
                onClick = onEnviar
            )
        }
    }
}

@Composable
private fun RowScope.TeclaLetra(letra: Char, estado: EstadoLetra?, onClick: (Char) -> Unit) {
    val colorFondo = when (estado) {
        EstadoLetra.CORRECTA -> ExitoVerde
        EstadoLetra.PRESENTE -> AmarilloPresente
        EstadoLetra.AUSENTE -> GrisAusente
        null -> SuperficieCartaOscura
    }
    val colorTexto = when (estado) {
        EstadoLetra.CORRECTA, EstadoLetra.AUSENTE -> CremaClaro
        else -> MarronOscuro
    }
    Surface(
        modifier = Modifier
            .weight(1f)
            .height(54.dp),
        shape = RoundedCornerShape(6.dp),
        color = colorFondo,
        onClick = { onClick(letra) }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = letra.toString(),
                color = colorTexto,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun RowScope.TeclaEspecial(texto: String, habilitado: Boolean = true, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .weight(1.7f)
            .height(54.dp),
        shape = RoundedCornerShape(6.dp),
        color = if (habilitado) NaranjaTermacota else BeigeTostado.copy(alpha = 0.5f),
        onClick = { if (habilitado) onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = texto,
                color = CremaClaro,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
