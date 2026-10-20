package com.example.tfi.features.survey.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.theme.BeigeTostado
import com.example.tfi.core.theme.CremaClaro
import com.example.tfi.core.theme.Dorado
import com.example.tfi.core.theme.ErrorRojo
import com.example.tfi.core.theme.ExitoVerde
import com.example.tfi.core.theme.FondoApp
import com.example.tfi.core.theme.MarronOscuro
import com.example.tfi.core.theme.NaranjaTermacota
import com.example.tfi.core.theme.SuperficieCarta
import com.example.tfi.core.theme.TextoSecundario
import com.example.tfi.features.survey.SurveyViewModel
import com.example.tfi.features.survey.model.ResumenEncuestas
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.CompanySpinner
import com.example.tfi.shared.components.CustomDialog
import com.example.tfi.shared.components.TipoDialogo
import kotlinx.coroutines.launch

private const val TOTAL_GRAFICOS = 4

private val COLOR_MUY_BUENO = Color(0xFF8DA36B)

@Composable
fun SurveyResultsScreen(
    onVolver: () -> Unit,
    viewModel: SurveyViewModel = viewModel()
) {
    val pagerState = rememberPagerState(pageCount = { TOTAL_GRAFICOS })
    val scope = rememberCoroutineScope()
    val resumen by viewModel.resumen.collectAsState()
    val cargando by viewModel.cargandoResultados.collectAsState()
    val errorResultados by viewModel.errorResultados.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.cargarResultados()
    }

    BackHandler { onVolver() }

    CompanySpinner(visible = cargando, mensaje = "Cargando resultados...")

    CustomDialog(
        visible = errorResultados != null,
        tipo = TipoDialogo.ERROR,
        titulo = "Resultados de las encuestas",
        mensaje = errorResultados.orEmpty(),
        textBotonOk = "Reintentar",
        textBotonCancel = "Volver",
        onAceptar = { viewModel.cargarResultados() },
        onCancelar = {
            viewModel.cerrarErrorResultados()
            onVolver()
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = "Resultados de las encuestas",
                    color = MarronOscuro,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Gráfico ${pagerState.currentPage + 1} de $TOTAL_GRAFICOS",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            pageSpacing = 12.dp
        ) { pagina ->
            val datos = resumen
            when {
                datos == null -> Box(modifier = Modifier.fillMaxSize())
                datos.total == 0 -> SinEncuestas()
                else -> when (pagina) {
                    0 -> GraficoTorta(datos)
                    1 -> GraficoBarras(datos)
                    2 -> GraficoLineal(datos)
                    else -> GraficoAspectos(datos)
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = SuperficieCarta,
            border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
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
                        contentDescription = "Gráfico anterior",
                        tint = if (pagerState.currentPage > 0) MarronOscuro else TextoSecundario.copy(alpha = 0.3f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(TOTAL_GRAFICOS) { indice ->
                        val activo = pagerState.currentPage == indice
                        Box(
                            modifier = Modifier
                                .size(if (activo) 11.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (activo) NaranjaTermacota else BeigeTostado.copy(alpha = 0.7f))
                        )
                    }
                }

                IconButton(
                    onClick = {
                        if (pagerState.currentPage < TOTAL_GRAFICOS - 1) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    enabled = pagerState.currentPage < TOTAL_GRAFICOS - 1
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Gráfico siguiente",
                        tint = if (pagerState.currentPage < TOTAL_GRAFICOS - 1) MarronOscuro else TextoSecundario.copy(alpha = 0.3f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SinEncuestas() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(18.dp),
        color = SuperficieCarta,
        border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp)) {
            Text(
                text = "Todavía no hay encuestas para mostrar.",
                color = TextoSecundario,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TarjetaGrafico(
    titulo: String,
    subtitulo: String,
    pie: String,
    contenido: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(18.dp),
        color = SuperficieCarta,
        border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = titulo,
                color = MarronOscuro,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitulo,
                color = TextoSecundario,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                contenido()
            }
            Text(
                text = pie,
                color = TextoSecundario,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GraficoTorta(resumen: ResumenEncuestas) {
    val sectores = listOf(
        Triple(5, ExitoVerde, resumen.distribucionSatisfaccion[5] ?: 0),
        Triple(4, COLOR_MUY_BUENO, resumen.distribucionSatisfaccion[4] ?: 0),
        Triple(3, Dorado, resumen.distribucionSatisfaccion[3] ?: 0),
        Triple(2, NaranjaTermacota, resumen.distribucionSatisfaccion[2] ?: 0),
        Triple(1, ErrorRojo, resumen.distribucionSatisfaccion[1] ?: 0)
    )

    TarjetaGrafico(
        titulo = "Satisfacción general",
        subtitulo = "Cómo calificaron su experiencia los clientes (gráfico de torta)",
        pie = "Encuestas analizadas: ${resumen.total}"
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val lado = minOf(maxWidth, maxHeight)
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(lado)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        var inicio = -90f
                        sectores.forEach { (_, color, cantidad) ->
                            if (cantidad > 0) {
                                val barrido = cantidad * 360f / resumen.total
                                drawArc(
                                    color = color,
                                    startAngle = inicio,
                                    sweepAngle = barrido,
                                    useCenter = true,
                                    size = Size(size.width, size.height)
                                )
                                inicio += barrido
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize(0.42f)
                            .clip(CircleShape)
                            .background(SuperficieCarta)
                            .border(1.dp, BeigeTostado.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${resumen.porcentajePositivo}%\npositivo",
                            color = MarronOscuro,
                            fontSize = (lado.value * 0.075f).coerceIn(12f, 20f).sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                sectores.forEach { (nivel, color, cantidad) ->
                    val porcentaje = if (resumen.total == 0) 0 else Math.round(cantidad * 100f / resumen.total)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(color)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = ResumenEncuestas.etiquetaSatisfaccion(nivel),
                                color = MarronOscuro,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = "$porcentaje%  ($cantidad)",
                            color = MarronOscuro,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GraficoBarras(resumen: ResumenEncuestas) {
    val barras = listOf(
        Triple("Satisfacción general", resumen.promedioSatisfaccion, NaranjaTermacota),
        Triple("Calidad de la comida", resumen.promedioComida, ExitoVerde),
        Triple("Atención del mozo", resumen.promedioAtencion, Dorado)
    )

    TarjetaGrafico(
        titulo = "Calificación promedio",
        subtitulo = "Puntaje promedio sobre 5 en cada área (gráfico de barras)",
        pie = "Encuestas analizadas: ${resumen.total}"
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            barras.forEach { (nombre, valor, color) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = String.format("%.1f", valor),
                        color = MarronOscuro,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .fillMaxHeight(fraction = (valor / 5f).coerceIn(0.02f, 1f))
                                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                                .background(color)
                        )
                    }
                    Text(
                        text = nombre,
                        color = MarronOscuro,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun GraficoLineal(resumen: ResumenEncuestas) {
    val semanas = resumen.evolucionSemanal

    TarjetaGrafico(
        titulo = "Evolución semanal",
        subtitulo = "Satisfacción promedio en las últimas 4 semanas (gráfico lineal)",
        pie = "Escala de 1 a 5. Las semanas sin encuestas quedan sin punto."
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    (5 downTo 1).forEach { nivel ->
                        Text(text = nivel.toString(), color = TextoSecundario, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    val ancho = size.width
                    val alto = size.height
                    val separacion = if (semanas.size > 1) ancho / (semanas.size - 1) else ancho

                    (0..4).forEach { indice ->
                        val y = alto * indice / 4f
                        drawLine(
                            color = BeigeTostado.copy(alpha = 0.5f),
                            start = Offset(0f, y),
                            end = Offset(ancho, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val puntos = semanas.mapIndexed { indice, semana ->
                        semana.promedio?.let { promedio ->
                            Offset(indice * separacion, alto * (1f - (promedio - 1f) / 4f))
                        }
                    }

                    for (i in 0 until puntos.size - 1) {
                        val desde = puntos[i]
                        val hasta = puntos[i + 1]
                        if (desde != null && hasta != null) {
                            drawLine(
                                color = NaranjaTermacota,
                                start = desde,
                                end = hasta,
                                strokeWidth = 4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    puntos.filterNotNull().forEach { punto ->
                        drawCircle(color = MarronOscuro, radius = 8.dp.toPx(), center = punto)
                        drawCircle(color = CremaClaro, radius = 4.5.dp.toPx(), center = punto)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                semanas.forEach { semana ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = semana.etiqueta,
                            color = MarronOscuro,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = semana.promedio?.let { String.format("%.1f", it) } ?: "Sin datos",
                            color = NaranjaTermacota,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (semana.cantidad == 1) "1 encuesta" else "${semana.cantidad} encuestas",
                            color = TextoSecundario,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GraficoAspectos(resumen: ResumenEncuestas) {
    val maximo = (resumen.aspectos.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    TarjetaGrafico(
        titulo = "Aspectos más destacados",
        subtitulo = "Cuántos clientes destacaron cada aspecto (barras horizontales)",
        pie = "${resumen.porcentajeVolveria}% de los clientes volvería a visitarnos"
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            resumen.aspectos.sortedByDescending { it.second }.forEach { (aspecto, cantidad) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(aspecto, color = MarronOscuro, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(cantidad.toString(), color = NaranjaTermacota, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .height(18.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(BeigeTostado.copy(alpha = 0.4f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = cantidad.toFloat() / maximo)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (cantidad == maximo) ExitoVerde else NaranjaTermacota)
                        )
                    }
                }
            }
        }
    }
}
