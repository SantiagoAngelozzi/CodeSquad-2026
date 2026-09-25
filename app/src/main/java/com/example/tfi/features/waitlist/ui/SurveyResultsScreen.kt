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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.core.theme.*
import com.example.tfi.shared.components.BotonVolverAtras
import kotlinx.coroutines.launch

/**
 * Pantalla que visualiza los resultados de las encuestas previas de clientes (Punto 9).
 * Muestra gráficos estadísticos (torta, barra, lineal) distribuidos en una pantalla por gráfico.
 * Es exclusivamente de solo lectura, sin permitir crear una nueva encuesta en esta etapa.
 */
@Composable
fun SurveyResultsScreen(
    onVolver: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()

    BackHandler {
        onVolver()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cabecera
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = "Encuestas de Clientes",
                    color = MarronOscuro,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Resultados y estadísticas históricas",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
            }
        }

        // Paginador de Gráficos (un gráfico por pantalla)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { page ->
            when (page) {
                0 -> GraficoTortaScreen()
                1 -> GraficoBarrasScreen()
                2 -> GraficoLinealScreen()
            }
        }

        // Barra inferior de navegación entre gráficos
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = SuperficieCarta,
            border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    },
                    enabled = pagerState.currentPage > 0
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Anterior",
                        tint = if (pagerState.currentPage > 0) MarronOscuro else TextoSecundario.copy(alpha = 0.3f)
                    )
                }

                // Indicador de puntos
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) { index ->
                        val activo = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .size(if (activo) 10.dp else 7.dp)
                                .clip(CircleShape)
                                .background(if (activo) NaranjaTermacota else BeigeTostado.copy(alpha = 0.7f))
                        )
                    }
                }

                IconButton(
                    onClick = {
                        if (pagerState.currentPage < 2) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    enabled = pagerState.currentPage < 2
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Siguiente",
                        tint = if (pagerState.currentPage < 2) MarronOscuro else TextoSecundario.copy(alpha = 0.3f)
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// PANTALLA 1: Gráfico de Torta (Pie Chart) - Satisfacción General
// -------------------------------------------------------------
@Composable
private fun GraficoTortaScreen() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(16.dp),
        color = SuperficieCarta,
        border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Gráfico 1: Satisfacción General",
                    color = MarronOscuro,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Distribución porcentual de opiniones (Gráfico de Torta)",
                    color = TextoSecundario,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }

            // Canvas del gráfico circular
            val sectores = listOf(
                Triple("Excelente", 65f, ExitoVerde),
                Triple("Muy Bueno", 20f, NaranjaTermacota),
                Triple("Bueno", 10f, Color(0xFFD4A373)),
                Triple("Regular", 5f, ErrorRojo)
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(200.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    var startAngle = -90f
                    sectores.forEach { (_, porcentaje, color) ->
                        val sweep = porcentaje * 3.6f
                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = true,
                            size = Size(size.width, size.height)
                        )
                        startAngle += sweep
                    }
                }
                // Hueco central para efecto donut moderno
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(SuperficieCarta)
                        .border(1.dp, BeigeTostado.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "95%\nPositivo",
                        color = MarronOscuro,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Leyenda de referencias
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sectores.forEach { (nombre, pct, color) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(color)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(nombre, color = MarronOscuro, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                        Text("${pct.toInt()}%", color = MarronOscuro, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// PANTALLA 2: Gráfico de Barras (Bar Chart) - Puntuación por Rubro
// -------------------------------------------------------------
@Composable
private fun GraficoBarrasScreen() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(16.dp),
        color = SuperficieCarta,
        border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Gráfico 2: Calificación por Área",
                    color = MarronOscuro,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Puntaje promedio sobre 5 estrellas (Gráfico de Barras)",
                    color = TextoSecundario,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }

            val barras = listOf(
                "Calidad de Platos" to 4.8f,
                "Calidad de Bebidas" to 4.6f,
                "Atención del Mozo" to 4.9f,
                "Tiempo de Espera" to 4.4f,
                "Limpieza y Ambiente" to 4.9f
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                barras.forEach { (area, nota) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(area, color = MarronOscuro, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("$nota ★", color = NaranjaTermacota, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        // Barra de progreso
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(BeigeTostado.copy(alpha = 0.35f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = nota / 5f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (nota >= 4.7f) ExitoVerde else NaranjaTermacota)
                            )
                        }
                    }
                }
            }

            Text(
                text = "Total de encuestas procesadas: 248",
                color = TextoSecundario,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// -------------------------------------------------------------
// PANTALLA 3: Gráfico Lineal (Line Chart) - Evolución Semanal
// -------------------------------------------------------------
@Composable
private fun GraficoLinealScreen() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(16.dp),
        color = SuperficieCarta,
        border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Gráfico 3: Evolución Semanal",
                    color = MarronOscuro,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tendencia de satisfacción últimas 4 semanas (Gráfico Lineal)",
                    color = TextoSecundario,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }

            // Datos de las 4 semanas
            val semanas = listOf("Sem 1" to 82f, "Sem 2" to 88f, "Sem 3" to 92f, "Sem 4" to 97f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(vertical = 12.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val spacing = w / (semanas.size - 1)

                    // Líneas guía horizontales
                    listOf(0.25f, 0.5f, 0.75f, 1f).forEach { fraction ->
                        drawLine(
                            color = BeigeTostado.copy(alpha = 0.35f),
                            start = Offset(0f, h * (1f - fraction)),
                            end = Offset(w, h * (1f - fraction)),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Trazar línea de tendencia
                    val puntos = semanas.mapIndexed { i, (_, valor) ->
                        // Rango 70% a 100%
                        val norm = (valor - 70f) / 30f
                        Offset(x = i * spacing, y = h * (1f - norm))
                    }

                    val path = Path().apply {
                        moveTo(puntos.first().x, puntos.first().y)
                        for (i in 1 until puntos.size) {
                            lineTo(puntos[i].x, puntos[i].y)
                        }
                    }

                    drawPath(
                        path = path,
                        color = NaranjaTermacota,
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Dibujar nodos y puntos
                    puntos.forEach { punto ->
                        drawCircle(
                            color = MarronOscuro,
                            radius = 6.dp.toPx(),
                            center = punto
                        )
                        drawCircle(
                            color = CremaClaro,
                            radius = 3.5.dp.toPx(),
                            center = punto
                        )
                    }
                }
            }

            // Etiquetas de las semanas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                semanas.forEach { (sem, valPct) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = sem, color = MarronOscuro, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(text = "${valPct.toInt()}%", color = NaranjaTermacota, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Text(
                text = "Evolución positiva constante en los últimos 30 días",
                color = ExitoVerde,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
