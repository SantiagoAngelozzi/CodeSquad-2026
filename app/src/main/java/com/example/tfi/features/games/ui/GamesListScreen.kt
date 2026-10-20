package com.example.tfi.features.games.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.R
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.theme.*
import com.example.tfi.features.games.model.GameConfig
import com.example.tfi.features.games.JuegosUiState
import com.example.tfi.features.games.JuegosViewModel
import com.example.tfi.shared.components.CompanySpinner
import com.example.tfi.shared.components.CustomDialog
import com.example.tfi.shared.components.TipoDialogo

private data class JuegoItem(
    val id: String,
    val nombre: String,
    val descripcion: String,
    val descuento: Int,
    val accion: () -> Unit
)

@Composable
fun GamesListScreen(
    perfil: Perfil,
    onVolver: () -> Unit,
    onSeleccionarWordle: () -> Unit,
    onSeleccionarMemoria: () -> Unit,
    onSeleccionarTrivia: () -> Unit,
    viewModel: JuegosViewModel = viewModel()
) {
    var dialogoInfo by remember { mutableStateOf<Pair<String, String>?>(null) }
    var dialogoError by remember { mutableStateOf<String?>(null) }
    val esAnonimo = perfil.rol == "cliente_anonimo"
    val descuentoActual by SessionManager.descuentoGanado.collectAsState()
    val juegosJugados by SessionManager.juegosJugados.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val habilitacion by viewModel.habilitacion.collectAsState()
    val beneficioObtenido = descuentoActual != null
    val juegosHabilitados = habilitacion.tieneEstadia && habilitacion.pedidoConfirmado
    val tarjetasBloqueadas = esAnonimo || !juegosHabilitados

    LaunchedEffect(perfil.id) {
        viewModel.cargarEstado(perfil)
    }

    LaunchedEffect(uiState) {
        val estado = uiState
        when (estado) {
            is JuegosUiState.Error -> {
                dialogoError = estado.mensaje
                viewModel.resetearEstado()
            }
            is JuegosUiState.Bloqueado -> {
                dialogoInfo = estado.titulo to estado.mensaje
                viewModel.resetearEstado()
            }
            else -> Unit
        }
    }

    fun intentarJugar(id: String, abrir: () -> Unit) {
        viewModel.iniciarPartida(perfil, id, abrir)
    }

    val juegos = listOf(
        JuegoItem(
            id = GameConfig.JUEGO_WORDLE,
            nombre = "Wordle del Menú",
            descripcion = "Adiviná la palabra culinaria en ${GameConfig.intentosMaximosWordle} intentos",
            descuento = GameConfig.descuentoWordle,
            accion = { intentarJugar(GameConfig.JUEGO_WORDLE, onSeleccionarWordle) }
        ),
        JuegoItem(
            id = GameConfig.JUEGO_MEMORIA,
            nombre = "Memoria de Sabores",
            descripcion = "Encontrá los pares de platos sin superar ${GameConfig.erroresMaximosMemoria} errores",
            descuento = GameConfig.descuentoMemoria,
            accion = { intentarJugar(GameConfig.JUEGO_MEMORIA, onSeleccionarMemoria) }
        ),
        JuegoItem(
            id = GameConfig.JUEGO_TRIVIA,
            nombre = "Trivia Gastronómica",
            descripcion = "Respondé ${GameConfig.preguntasTrivia} preguntas de cocina sin fallar ninguna",
            descuento = GameConfig.descuentoTrivia,
            accion = { intentarJugar(GameConfig.JUEGO_TRIVIA, onSeleccionarTrivia) }
        )
    )

    CompanySpinner(
        visible = uiState is JuegosUiState.Loading,
        mensaje = "Preparando tus juegos..."
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Volver", tint = MarronOscuro)
            }
            Text("Juegos y Descuentos", color = MarronOscuro, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (esAnonimo) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = BeigeTostado.copy(alpha = 0.35f),
                border = androidx.compose.foundation.BorderStroke(1.dp, NaranjaTermacota.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = NaranjaTermacota, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Exclusivo Clientes Registrados: Los juegos y beneficios no aplican para comensales anónimos.",
                        color = MarronOscuro,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        } else if (!juegosHabilitados && uiState !is JuegosUiState.Loading) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = BeigeTostado.copy(alpha = 0.35f),
                border = androidx.compose.foundation.BorderStroke(1.dp, NaranjaTermacota.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = NaranjaTermacota, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Los juegos se habilitan cuando tenés una mesa asignada y el mozo confirmó tu pedido.",
                        color = MarronOscuro,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        } else if (descuentoActual != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = ExitoVerde.copy(alpha = 0.15f),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, ExitoVerde)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(id = R.drawable.confetti),
                            contentDescription = null,
                            tint = ExitoVerde,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Descuento activo en tu mesa",
                            color = ExitoVerde,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Text(
                        text = "Tenés un ${descuentoActual?.porcentaje}% de descuento ganado en ${descuentoActual?.juego} (no acumulativo). Ya podés jugar todos los juegos las veces que quieras, sin sumar otro descuento.",
                        color = MarronOscuro,
                        fontSize = 13.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = SuperficieCarta
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Reglas de juegos",
                        fontWeight = FontWeight.Bold,
                        color = MarronOscuro,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "• 1 solo intento por juego hasta ganar un descuento.\n• Solo se aplica el primer descuento ganado (no acumulativo).\n• Con el descuento obtenido, jugás libremente las veces que quieras.\n• Se descuenta automáticamente de la cuenta final.",
                        fontSize = 12.sp,
                        color = TextoSecundario,
                        lineHeight = 16.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            juegos.forEach { juego ->
                val yaJugo = juegosJugados.contains(juego.id)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (tarjetasBloqueadas) SuperficieCarta.copy(alpha = 0.6f) else SuperficieCarta,
                    shadowElevation = if (tarjetasBloqueadas) 0.dp else 2.dp,
                    onClick = juego.accion
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    juego.nombre,
                                    color = MarronOscuro,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (beneficioObtenido && !esAnonimo) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = ExitoVerde.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            "Libre",
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            fontSize = 11.sp,
                                            color = ExitoVerde,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else if (yaJugo) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = BeigeTostado.copy(alpha = 0.4f)
                                    ) {
                                        Text(
                                            "Jugado",
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            fontSize = 11.sp,
                                            color = TextoSecundario,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(juego.descripcion, color = TextoSecundario, fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (tarjetasBloqueadas) BeigeTostado.copy(alpha = 0.3f) else ExitoVerde.copy(alpha = 0.15f)
                        ) {
                            Text(
                                "${juego.descuento}%",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                color = if (tarjetasBloqueadas) TextoSecundario else ExitoVerde,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }

    CustomDialog(
        visible = dialogoError != null,
        tipo = TipoDialogo.ERROR,
        titulo = "Juegos",
        mensaje = dialogoError.orEmpty(),
        onAceptar = { dialogoError = null }
    )

    if (dialogoInfo != null) {
        CustomDialog(
            visible = true,
            tipo = TipoDialogo.INFORMACION,
            titulo = dialogoInfo?.first.orEmpty(),
            mensaje = dialogoInfo?.second.orEmpty(),
            onAceptar = { dialogoInfo = null }
        )
    }
}