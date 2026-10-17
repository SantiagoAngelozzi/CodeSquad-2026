package com.example.tfi.features.games.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.theme.*
import com.example.tfi.features.games.model.GameConfig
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
    onSeleccionarWordle: () -> Unit
) {
    var dialogoInfo by remember { mutableStateOf<Pair<String, String>?>(null) }
    val esAnonimo = perfil.rol == "cliente_anonimo"
    val descuentoActual by SessionManager.descuentoGanado.collectAsState()
    val juegosJugados by SessionManager.juegosJugados.collectAsState()

    val juegos = listOf(
        JuegoItem(
            id = GameConfig.JUEGO_WORDLE,
            nombre = "Wordle del Menú",
            descripcion = "Adiviná la palabra culinaria en 5 intentos",
            descuento = 10,
            accion = {
                if (esAnonimo) {
                    dialogoInfo = "Acceso restringido" to "Los juegos con descuento son exclusivos para clientes registrados. Los clientes anónimos no pueden participar."
                } else if (SessionManager.yaJugo(GameConfig.JUEGO_WORDLE)) {
                    dialogoInfo = "Ya participaste" to "Solo se permite un intento por juego durante tu estadía. Los descuentos no son acumulativos."
                } else {
                    onSeleccionarWordle()
                }
            }
        ),
        JuegoItem(
            id = "Memoria",
            nombre = "Memoria de Sabores",
            descripcion = "Encontrá los pares de platos en el menor tiempo",
            descuento = 15,
            accion = {
                if (esAnonimo) {
                    dialogoInfo = "Acceso restringido" to "Los juegos con descuento son exclusivos para clientes registrados. Los clientes anónimos no pueden participar."
                } else if (SessionManager.yaJugo("Memoria")) {
                    dialogoInfo = "Ya participaste" to "Solo se permite un intento por juego durante tu estadía."
                } else {
                    SessionManager.registrarIntentoJuego("Memoria", true, 15)
                    dialogoInfo = "¡Felicidades!" to "¡Completaste el juego de Memoria con éxito! Obtuviste un 15% de descuento no acumulativo para tu cuenta final."
                }
            }
        ),
        JuegoItem(
            id = "Trivia",
            nombre = "Trivia Gastronómica",
            descripcion = "Respondé correctamente preguntas de la cocina del chef",
            descuento = 20,
            accion = {
                if (esAnonimo) {
                    dialogoInfo = "Acceso restringido" to "Los juegos con descuento son exclusivos para clientes registrados. Los clientes anónimos no pueden participar."
                } else if (SessionManager.yaJugo("Trivia")) {
                    dialogoInfo = "Ya participaste" to "Solo se permite un intento por juego durante tu estadía."
                } else {
                    SessionManager.registrarIntentoJuego("Trivia", true, 20)
                    dialogoInfo = "¡Felicidades!" to "¡Acertaste la Trivia Gastronómica! Obtuviste un 20% de descuento no acumulativo para tu cuenta final."
                }
            }
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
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
        } else if (descuentoActual != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = ExitoVerde.copy(alpha = 0.15f),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, ExitoVerde)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "🎉 Descuento Activo en tu Mesa",
                        color = ExitoVerde,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Tenés un ${descuentoActual?.porcentaje}% de descuento ganado en ${descuentoActual?.juego} (no acumulativo).",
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
                        text = "ℹ️ Reglas de Juegos",
                        fontWeight = FontWeight.Bold,
                        color = MarronOscuro,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "• 1 solo intento por juego.\n• Descuentos no acumulativos (se aplica el mayor ganado).\n• Se descuenta automáticamente de la cuenta final.",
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
                    color = if (esAnonimo) SuperficieCarta.copy(alpha = 0.6f) else SuperficieCarta,
                    shadowElevation = if (esAnonimo) 0.dp else 2.dp,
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
                                if (yaJugo) {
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
                            color = if (esAnonimo) BeigeTostado.copy(alpha = 0.3f) else ExitoVerde.copy(alpha = 0.15f)
                        ) {
                            Text(
                                "${juego.descuento}%",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                color = if (esAnonimo) TextoSecundario else ExitoVerde,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }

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