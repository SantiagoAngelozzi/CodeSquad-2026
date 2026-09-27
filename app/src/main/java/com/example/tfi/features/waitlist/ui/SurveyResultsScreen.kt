package com.example.tfi.features.waitlist.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.theme.*
import com.example.tfi.features.surveys.ResultadosEncuestas
import com.example.tfi.features.surveys.SurveyViewModel
import com.example.tfi.shared.components.BotonVolverAtras
import kotlinx.coroutines.launch

/**
 * Punto 20: visualiza los resultados REALES de las encuestas (reemplaza
 * el placeholder con datos fijos que había antes). Se mantiene el mismo
 * paginador y el mismo estilo visual, solo se conecta a datos de verdad.
 */
@Composable
fun SurveyResultsScreen(
    onVolver: () -> Unit,
    viewModel: SurveyViewModel = viewModel()
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val resultados by viewModel.resultados.collectAsState()

    LaunchedEffect(Unit) { viewModel.cargarResultados() }

    BackHandler { onVolver() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(Modifier.width(8.dp))
            Column {
                Text("Encuestas de Clientes", color = MarronOscuro, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Resultados y estadísticas históricas", color = TextoSecundario, fontSize = 13.sp)
            }
        }

        if (resultados == null) {
            Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                Text("Cargando resultados...", color = TextoSecundario)
            }
        } else {
            val datos = resultados!!
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) { page ->
                when (page) {
                    0 -> GraficoTortaScreen(datos)
                    1 -> GraficoBarrasScreen(datos)
                    2 -> GraficoLinealScreen(datos)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = SuperficieCarta,
                border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { if (pagerState.currentPage > 0) scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                        enabled = pagerState.currentPage > 0
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Anterior", tint = if (pagerState.currentPage > 0) MarronOscuro else TextoSecundario.copy(alpha = 0.3f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { index ->
                            val activo = pagerState.currentPage == index
                            Box(Modifier.size(if (activo) 10.dp else 7.dp).clip(CircleShape).background(if (activo) NaranjaTermacota else BeigeTostado.copy(alpha = 0.7f)))
                        }
                    }
                    IconButton(
                        onClick = { if (pagerState.currentPage < 2) scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                        enabled = pagerState.currentPage < 2
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Siguiente", tint = if (pagerState.currentPage < 2) MarronOscuro else TextoSecundario.copy(alpha = 0.3f))
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// GRÁFICO 1: Torta — ¿Recomendarían el local? (dato real)
// -------------------------------------------------------------
@Composable
private fun GraficoTortaScreen(datos: ResultadosEncuestas) {
    val total = datos.recomendacion.sumOf { it.second.toDouble() }.toFloat()
    val pctSi = if (total > 0) (datos.recomendacion.first { it.first == "Sí" }.second / total) * 100 else 0f

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(16.dp),
        color = SuperficieCarta,
        border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Gráfico 1: ¿Nos recomendarían?", color = MarronOscuro, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Basado en las encuestas cargadas (Gráfico de Torta)", color = TextoSecundario, fontSize = 13.sp, textAlign = TextAlign.Center)
            }

            if (total == 0f) {
                Text("Todavía no hay encuestas cargadas.", color = TextoSecundario, fontSize = 14.sp)
            } else {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(200.dp)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        var startAngle = -90f
                        datos.recomendacion.forEach { (etiqueta, valor) ->
                            val sweep = (valor / total) * 360f
                            drawArc(
                                color = if (etiqueta == "Sí") ExitoVerde else ErrorRojo,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = true,
                                size = Size(size.width, size.height)
                            )
                            startAngle += sweep
                        }
                    }
                    Box(
                        modifier = Modifier.size(80.dp).clip(CircleShape).background(SuperficieCarta)
                            .border(1.dp, BeigeTostado.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${pctSi.toInt()}%\nSí", color = MarronOscuro, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    datos.recomendacion.forEach { (etiqueta, valor) ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(if (etiqueta == "Sí") ExitoVerde else ErrorRojo))
                                Spacer(Modifier.width(8.dp))
                                Text(etiqueta, color = MarronOscuro, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                            Text("${valor.toInt()}", color = MarronOscuro, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// GRÁFICO 2: Barras — Distribución de puntuaciones 1 a 5 (dato real)
// -------------------------------------------------------------
@Composable
private fun GraficoBarrasScreen(datos: ResultadosEncuestas) {
    val maximo = datos.distribucionPuntuacion.maxOfOrNull { it.second }?.takeIf { it > 0f } ?: 1f

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(16.dp),
        color = SuperficieCarta,
        border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("Gráfico 2: Distribución de puntuaciones", color = MarronOscuro, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Cantidad de encuestas por puntaje (Gráfico de Barras)", color = TextoSecundario, fontSize = 13.sp, textAlign = TextAlign.Center)
            }

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                datos.distribucionPuntuacion.forEach { (puntaje, cantidad) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("$puntaje ★", color = MarronOscuro, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("${cantidad.toInt()}", color = NaranjaTermacota, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(8.dp))
                                .background(BeigeTostado.copy(alpha = 0.35f))
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(fraction = cantidad / maximo).fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (puntaje.toInt() >= 4) ExitoVerde else NaranjaTermacota)
                            )
                        }
                    }
                }
            }

            val total = datos.distribucionPuntuacion.sumOf { it.second.toDouble() }.toInt()
            Text(
                "Total de encuestas procesadas: $total",
                color = TextoSecundario, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// -------------------------------------------------------------
// GRÁFICO 3: Lineal — Tendencia de puntuación en el tiempo (dato real)
// -------------------------------------------------------------
@Composable
private fun GraficoLinealScreen(datos: ResultadosEncuestas) {
    val valores = datos.tendenciaPuntuacion

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(16.dp),
        color = SuperficieCarta,
        border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("Gráfico 3: Evolución de la puntuación", color = MarronOscuro, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Tendencia a lo largo de las últimas encuestas (Gráfico Lineal)", color = TextoSecundario, fontSize = 13.sp, textAlign = TextAlign.Center)
            }

            if (valores.size < 2) {
                Text("Todavía no hay suficientes encuestas para mostrar una tendencia.", color = TextoSecundario, fontSize = 14.sp)
            } else {
                Box(modifier = Modifier.fillMaxWidth().height(200.dp).padding(vertical = 12.dp)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val spacing = w / (valores.size - 1)
                        val minimo = valores.min()
                        val maximo = valores.max()
                        val rango = (maximo - minimo).takeIf { it > 0f } ?: 1f

                        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { fraction ->
                            drawLine(
                                color = BeigeTostado.copy(alpha = 0.35f),
                                start = Offset(0f, h * (1f - fraction)),
                                end = Offset(w, h * (1f - fraction)),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val puntos = valores.mapIndexed { i, v ->
                            Offset(x = i * spacing, y = h * (1f - (v - minimo) / rango))
                        }

                        val path = Path().apply {
                            moveTo(puntos.first().x, puntos.first().y)
                            for (i in 1 until puntos.size) lineTo(puntos[i].x, puntos[i].y)
                        }

                        drawPath(path = path, color = NaranjaTermacota, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round))
                        puntos.forEach { punto ->
                            drawCircle(color = MarronOscuro, radius = 6.dp.toPx(), center = punto)
                            drawCircle(color = CremaClaro, radius = 3.5.dp.toPx(), center = punto)
                        }
                    }
                }
                val promedio = valores.average()
                Text(
                    "Promedio general: ${"%.1f".format(promedio)} / 5",
                    color = if (promedio >= 4.0) ExitoVerde else TextoSecundario,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}