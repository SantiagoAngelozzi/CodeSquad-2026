package com.example.tfi.features.chat.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.theme.*
import com.example.tfi.features.chat.ChatViewModel
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.CustomTextField

/**
 * Pantalla de chat en tiempo real entre la mesa y el mozo (Punto 11).
 */
@Composable
fun ChatScreen(
    mesa: Mesa,
    perfil: Perfil,
    onVolver: () -> Unit,
    viewModel: ChatViewModel = viewModel()
) {
    val context = LocalContext.current
    val mensajes by viewModel.mensajes.collectAsState()
    var textoMensaje by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    BackHandler {
        onVolver()
    }

    DisposableEffect(mesa.id) {
        viewModel.iniciarObservacionChat(mesa.id)
        onDispose {
            viewModel.detenerObservacionChat()
        }
    }

    LaunchedEffect(mensajes.size) {
        if (mensajes.isNotEmpty()) {
            listState.scrollToItem(mensajes.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Cabecera
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = SuperficieCartaOscura,
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BotonVolverAtras(onVolver = onVolver)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Consulta a Mozo · Mesa N° ${mesa.numero}",
                        color = MarronOscuro,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Chateando como: ${perfil.nombreCompleto} (${perfil.rolNombreFormateado})",
                        color = TextoSecundario,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Lista de mensajes
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            if (mensajes.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SuperficieCarta.copy(alpha = 0.7f),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "No hay mensajes en esta mesa todavía.\nEscribí una consulta y el mozo te responderá.",
                            color = TextoSecundario,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom)
                ) {
                    items(mensajes, key = { it.id }) { msg ->
                        val esMio = msg.remitenteId == perfil.id || msg.remitenteNombre == perfil.nombreCompleto
                        BurbujaMensaje(msg = msg, esMio = esMio)
                    }
                }
            }
        }

        // Barra inferior para escribir
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = SuperficieCarta,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    CustomTextField(
                        valor = textoMensaje,
                        onValorCambia = { textoMensaje = it },
                        etiqueta = "Escribí tu mensaje...",
                        singleLine = true
                    )
                }

                Button(
                    onClick = {
                        if (textoMensaje.isNotBlank()) {
                            viewModel.enviarMensaje(
                                context = context,
                                mesaId = mesa.id,
                                remitenteId = perfil.id,
                                remitenteNombre = perfil.nombreCompleto,
                                remitenteRol = perfil.rol,
                                texto = textoMensaje
                            )
                            textoMensaje = ""
                        }
                    },
                    modifier = Modifier.height(52.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BotonPrimario,
                        contentColor = TextoSobreBoton
                    )
                ) {
                    Text("Enviar", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun BurbujaMensaje(
    msg: com.example.tfi.core.data.model.MensajeChat,
    esMio: Boolean
) {
    val alineacion = if (esMio) Alignment.End else Alignment.Start
    val colorFondo = if (esMio) SuperficieCartaOscura else CremaClaro
    val colorBorde = if (msg.esMozo) NaranjaTermacota else BeigeTostado

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alineacion
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (esMio) 14.dp else 2.dp,
                bottomEnd = if (esMio) 2.dp else 14.dp
            ),
            color = colorFondo,
            border = androidx.compose.foundation.BorderStroke(1.dp, colorBorde),
            shadowElevation = 1.5.dp,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (msg.esMozo) "Mozo" else if (esMio) "Vos" else msg.remitenteNombre,
                        color = if (msg.esMozo) NaranjaTermacota else MarronOscuro,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = msg.horaFormateada,
                        color = TextoSecundario,
                        fontSize = 10.sp
                    )
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text = msg.mensaje,
                    color = MarronOscuro,
                    fontSize = 14.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}
