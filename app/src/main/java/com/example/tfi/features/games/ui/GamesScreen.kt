package com.example.tfi.features.games.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.R
import com.example.tfi.core.theme.*
import com.example.tfi.shared.components.BotonVolverAtras

/**
 * Pantalla de Juegos (Punto 13/14 — Acceso).
 *
 * El cliente registrado puede acceder a esta sección una vez que el mozo confirma
 * su pedido. Muestra tres juegos simples con los descuentos disponibles:
 *  - 10 %: Juego de Memoria
 *  - 15 %: Pregunta Rápida
 *  - 20 %: Ruleta de la Suerte
 *
 * El descuento es no acumulativo y solo se obtiene si se gana en el primer intento.
 * Por ahora se muestra la pantalla de acceso; la lógica de cada juego se implementa
 * en una etapa posterior.
 */
@Composable
fun GamesScreen(
    onVolver: () -> Unit,
    onJugarMemoria: () -> Unit = {},
    onJugarPregunta: () -> Unit = {},
    onJugarRuleta: () -> Unit = {}
) {
    BackHandler { onVolver() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // — Cabecera —
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            BotonVolverAtras(onVolver = onVolver)
            Text(
                text = "Juegos y Descuentos",
                color = MarronOscuro,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // — Descripción —
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = SuperficieCarta,
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "¡Jugá y ganá descuentos!",
                    color = NaranjaTermacota,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Elegí uno de los tres juegos. Si ganás en el primer intento, se aplica el descuento correspondiente a tu cuenta final. Los descuentos no son acumulativos.",
                    color = MarronOscuro,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }

        // — Tarjetas de Juego —
        TarjetaJuego(
            numero = 1,
            nombre = "Juego de Memoria",
            descripcion = "Encontrá los pares de cartas antes de que se acabe el tiempo.",
            descuento = "10 %",
            iconoRes = R.drawable.state,
            onClick = onJugarMemoria
        )

        TarjetaJuego(
            numero = 2,
            nombre = "Pregunta Rápida",
            descripcion = "Respondé correctamente una pregunta de cultura gastronómica.",
            descuento = "15 %",
            iconoRes = R.drawable.food,
            onClick = onJugarPregunta
        )

        TarjetaJuego(
            numero = 3,
            nombre = "Ruleta de la Suerte",
            descripcion = "Girá la ruleta y esperá que caiga en el sector ganador.",
            descuento = "20 %",
            iconoRes = R.drawable.rapido,
            onClick = onJugarRuleta
        )

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun TarjetaJuego(
    numero: Int,
    nombre: String,
    descripcion: String,
    descuento: String,
    iconoRes: Int,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SuperficieCarta,
        shadowElevation = 3.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Badge de número
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = NaranjaTermacota,
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = "$numero",
                        color = CremaClaro,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = nombre,
                    color = MarronOscuro,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = descripcion,
                    color = TextoSecundario,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }

            // Badge de descuento
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ExitoVerde
            ) {
                Text(
                    text = "-$descuento",
                    color = CremaClaro,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
