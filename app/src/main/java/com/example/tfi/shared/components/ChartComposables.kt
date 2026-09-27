package com.example.tfi.shared.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.core.theme.MarronOscuro
import com.example.tfi.core.theme.NaranjaTermacota
import com.example.tfi.core.theme.TextoSecundario
import kotlin.math.roundToInt

private val paletaGraficos = listOf(
    Color(0xFFD97D42), Color(0xFF6B8F71), Color(0xFF4A6FA5),
    Color(0xFFC44E4E), Color(0xFFB8935A)
)

/** Gráfico de torta simple. `datos`: etiqueta a porcentaje/valor (no hace falta que sumen 100). */
@Composable
fun PieChartSimple(titulo: String, datos: List<Pair<String, Float>>, modifier: Modifier = Modifier) {
    val total = datos.sumOf { it.second.toDouble() }.toFloat().takeIf { it > 0f } ?: 1f
    Column(modifier = modifier.fillMaxWidth()) {
        Text(titulo, color = MarronOscuro, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Canvas(modifier = Modifier.fillMaxWidth().height(220.dp).padding(12.dp)) {
            var anguloInicial = -90f
            val diametro = size.minDimension
            val origen = Offset((size.width - diametro) / 2f, (size.height - diametro) / 2f)
            datos.forEachIndexed { i, (_, valor) ->
                val barrido = (valor / total) * 360f
                drawArc(
                    color = paletaGraficos[i % paletaGraficos.size],
                    startAngle = anguloInicial,
                    sweepAngle = barrido,
                    useCenter = true,
                    topLeft = origen,
                    size = Size(diametro, diametro)
                )
                anguloInicial += barrido
            }
        }
        Leyenda(datos)
    }
}

/** Gráfico de barras simple. */
@Composable
fun BarChartSimple(titulo: String, datos: List<Pair<String, Float>>, modifier: Modifier = Modifier) {
    val maximo = datos.maxOfOrNull { it.second }?.takeIf { it > 0f } ?: 1f
    Column(modifier = modifier.fillMaxWidth()) {
        Text(titulo, color = MarronOscuro, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Canvas(modifier = Modifier.fillMaxWidth().height(220.dp).padding(12.dp)) {
            val anchoBarra = size.width / (datos.size * 1.6f)
            val espacio = anchoBarra * 0.6f
            datos.forEachIndexed { i, (_, valor) ->
                val alturaBarra = (valor / maximo) * (size.height - 24.dp.toPx())
                val x = i * (anchoBarra + espacio) + espacio
                drawRect(
                    color = paletaGraficos[i % paletaGraficos.size],
                    topLeft = Offset(x, size.height - alturaBarra),
                    size = Size(anchoBarra, alturaBarra)
                )
            }
        }
        Leyenda(datos)
    }
}

/** Gráfico de línea simple (tendencia). `valores` en orden cronológico. */
@Composable
fun LineChartSimple(titulo: String, valores: List<Float>, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(titulo, color = MarronOscuro, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        if (valores.size < 2) {
            Text("Todavía no hay suficientes datos para esta tendencia.", color = TextoSecundario, fontSize = 13.sp)
            return@Column
        }
        val maximo = valores.max().takeIf { it > 0f } ?: 1f
        val minimo = valores.min()
        val rango = (maximo - minimo).takeIf { it > 0f } ?: 1f

        Canvas(modifier = Modifier.fillMaxWidth().height(220.dp).padding(12.dp)) {
            val pasoX = size.width / (valores.size - 1)
            val puntos = valores.mapIndexed { i, v ->
                Offset(i * pasoX, size.height - ((v - minimo) / rango) * size.height)
            }
            for (i in 0 until puntos.size - 1) {
                drawLine(NaranjaTermacota, puntos[i], puntos[i + 1], strokeWidth = 5f)
            }
            puntos.forEach { drawCircle(MarronOscuro, radius = 8f, center = it) }
        }
    }
}

@Composable
private fun Leyenda(datos: List<Pair<String, Float>>) {
    Column(Modifier.padding(top = 6.dp)) {
        datos.forEachIndexed { i, (etiqueta, valor) ->
            Text(
                "● $etiqueta: ${valor.roundToInt()}",
                color = paletaGraficos[i % paletaGraficos.size],
                fontSize = 13.sp
            )
        }
    }
}