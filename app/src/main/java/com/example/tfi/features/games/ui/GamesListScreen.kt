package com.example.tfi.features.games.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.core.theme.*
import com.example.tfi.features.games.model.GameConfig

// lista armada como datos, no como pantallas escritas a mano.
// sumar el proximo juego = una entrada mas en esta lista, nada mas.
private data class JuegoDisponible(val nombre: String, val descripcion: String, val descuento: Int, val onClick: () -> Unit)

@Composable
fun GamesListScreen(onVolver: () -> Unit, onSeleccionarWordle: () -> Unit) {
    val juegos = listOf(
        JuegoDisponible("Wordle del Menú", "Adiviná la palabra en 5 intentos", GameConfig.descuentoWordle, onSeleccionarWordle)
    )

    Column(modifier = Modifier.fillMaxSize().background(FondoApp).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Volver", tint = MarronOscuro)
            }
            Text("Juegos", color = MarronOscuro, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            juegos.forEach { juego ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = SuperficieCarta,
                    shadowElevation = 2.dp,
                    onClick = juego.onClick
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(juego.nombre, color = MarronOscuro, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(juego.descripcion, color = TextoSecundario, fontSize = 13.sp)
                        }
                        Text("${juego.descuento}%", color = ExitoVerde, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}