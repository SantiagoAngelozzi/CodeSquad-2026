package com.example.tfi.features.chat.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.res.painterResource
import com.example.tfi.R
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.data.repository.MesaRepository
import com.example.tfi.core.theme.*
import com.example.tfi.features.chat.ChatViewModel
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.CustomTextField
import com.example.tfi.shared.utils.VibrationHelper
import kotlinx.coroutines.launch

/**
 * Pantalla de chat en tiempo real estilo WhatsApp entre clientes y mozos (Punto 11).
 * - Permite consultas rápidas con número de mesa y fecha completa (hora y minutos).
 * - Notificaciones automáticas a todos los mozos (Dispositivo 1 y 4).
 * - Respuestas de mozos identificadas con nombre y fecha.
 * - Sala de conversación accesible y compartida.
 */
@Composable
fun ChatScreen(
    mesa: Mesa,
    perfil: Perfil,
    onVolver: () -> Unit,
    viewModel: ChatViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mesaSeleccionada by remember { mutableStateOf(mesa) }
    var listaMesas by remember { mutableStateOf<List<Mesa>>(listOf(mesa)) }

    val mensajes by viewModel.mensajes.collectAsState()
    var textoMensaje by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val esMozo = perfil.rol.equals("mozo", ignoreCase = true) ||
            perfil.rol.equals("dueno", ignoreCase = true) ||
            perfil.rol.equals("supervisor", ignoreCase = true)

    // Cargar mesas registradas si el usuario es mozo para alternar conversaciones
    LaunchedEffect(esMozo) {
        if (esMozo) {
            val remotas = MesaRepository.getTodas()
            if (remotas.isNotEmpty()) {
                listaMesas = remotas.sortedBy { it.numero }
            }
        }
    }

    BackHandler {
        onVolver()
    }

    DisposableEffect(mesaSeleccionada.id) {
        viewModel.iniciarObservacionChat(mesaSeleccionada.id)
        onDispose {
            viewModel.detenerObservacionChat()
        }
    }

    LaunchedEffect(mensajes.size) {
        if (mensajes.isNotEmpty()) {
            listState.animateScrollToItem(mensajes.size - 1)
        }
    }

    val consultasRapidas = listOf(
        "¿Cuánto demora el pedido?",
        "Por favor acercarse a la mesa",
        "La cuenta por favor",
        "Necesitamos condimentos o pan",
        "Hielo adicional por favor"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // --- Encabezado estilo WhatsApp ---
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF1E382B), // Verde oscuro WhatsApp Sabores
            shadowElevation = 4.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BotonVolverAtras(onVolver = onVolver)
                    Spacer(Modifier.width(8.dp))

                    // Avatar de sala
                    Surface(
                        shape = CircleShape,
                        color = SuperficieCartaOscura,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(id = if (esMozo) R.drawable.cliente else R.drawable.mozo),
                                contentDescription = null,
                                tint = MarronOscuro,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (esMozo) "Sala Mozos · Mesa N° ${mesaSeleccionada.numero}" else "Consulta a Mozos · Mesa N° ${mesaSeleccionada.numero}",
                            color = CremaClaro,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "En línea · ${perfil.nombreCompleto} (${perfil.rolNombreFormateado})",
                            color = CremaClaro.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                }

                // Selector de mesas exclusivo para mozos (permite atender múltiples mesas con un tap)
                if (esMozo && listaMesas.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listaMesas.forEach { m ->
                            val seleccionada = m.id == mesaSeleccionada.id
                            FilterChip(
                                selected = seleccionada,
                                onClick = { mesaSeleccionada = m },
                                label = {
                                    Text(
                                        text = "Mesa ${m.numero}",
                                        fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 12.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NaranjaTermacota,
                                    selectedLabelColor = CremaClaro,
                                    containerColor = Color(0xFF284838),
                                    labelColor = CremaClaro.copy(alpha = 0.8f)
                                ),
                                border = null
                            )
                        }
                    }
                }
            }
        }

        // --- Cuerpo del Chat: Fondo estilo WhatsApp con burbujas ---
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFFEFE7DE)) // Tono pergamino clásico de chat
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            if (mensajes.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CremaClaro.copy(alpha = 0.95f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
                        modifier = Modifier.padding(24.dp),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Sala de consulta",
                                color = MarronOscuro,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (esMozo) {
                                    "No hay consultas pendientes en la Mesa N° ${mesaSeleccionada.numero}.\nLos mensajes de los comensales aparecerán acá."
                                } else {
                                    "Consultá a los mozos sobre tu pedido, la cuenta o cualquier inquietud para la Mesa N° ${mesaSeleccionada.numero}."
                                },
                                color = TextoSecundario,
                                fontSize = 13.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom)
                ) {
                    items(mensajes, key = { it.id }) { msg ->
                        val esMio = msg.remitenteId == perfil.id || msg.remitenteNombre == perfil.nombreCompleto
                        BurbujaWhatsapp(
                            msg = msg,
                            esMio = esMio,
                            numeroMesa = mesaSeleccionada.numero
                        )
                    }
                }
            }
        }

        // --- Chips de consulta rápida para comensales (Punto 11) ---
        if (!esMozo) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SuperficieCartaOscura
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    consultasRapidas.forEach { chipText ->
                        Surface(
                            onClick = {
                                textoMensaje = chipText.substringAfter(" ")
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = CremaClaro,
                            border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.7f)),
                            shadowElevation = 1.dp
                        ) {
                            Text(
                                text = chipText,
                                color = MarronOscuro,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // --- Barra inferior de entrada de texto estilo WhatsApp ---
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = SuperficieCarta,
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    CustomTextField(
                        valor = textoMensaje,
                        onValorCambia = { textoMensaje = it },
                        etiqueta = if (esMozo) "Responder a Mesa N° ${mesaSeleccionada.numero}..." else "Escribí tu consulta al mozo...",
                        singleLine = true
                    )
                }

                // Botón circular estilo WhatsApp
                Surface(
                    onClick = {
                        if (textoMensaje.isNotBlank()) {
                            VibrationHelper.vibrarBoton(context)
                            viewModel.enviarMensaje(
                                context = context,
                                mesaId = mesaSeleccionada.id,
                                remitenteId = perfil.id,
                                remitenteNombre = perfil.nombreCompleto,
                                remitenteRol = perfil.rol,
                                texto = textoMensaje
                            )
                            textoMensaje = ""
                        }
                    },
                    shape = CircleShape,
                    color = if (textoMensaje.isNotBlank()) Color(0xFF1E382B) else BeigeTostado.copy(alpha = 0.5f),
                    shadowElevation = 3.dp,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "➤",
                            color = if (textoMensaje.isNotBlank()) CremaClaro else TextoSecundario,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Burbuja de mensaje estilo WhatsApp:
 * - Emisor (esMio): a la derecha, verde suave, fecha y doble tilde azul.
 * - Receptor (!esMio): a la izquierda, blanco/crema, cabecera con rol y nombre, fecha.
 */
@Composable
private fun BurbujaWhatsapp(
    msg: com.example.tfi.core.data.model.MensajeChat,
    esMio: Boolean,
    numeroMesa: Int
) {
    val alineacion = if (esMio) Alignment.End else Alignment.Start
    val colorFondo = if (esMio) Color(0xFFDCF8C6) else Color(0xFFFFFFFF)
    val colorBorde = if (esMio) Color(0xFFC7E7B0) else BeigeTostado.copy(alpha = 0.5f)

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
            modifier = Modifier.widthIn(min = 120.dp, max = 290.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)) {
                // Cabecera de la burbuja: Nombre, Rol y Mesa
                val tituloCabecera = when {
                    esMio && msg.esMozo -> "Vos (Mozo)"
                    esMio -> "Vos (Mesa N° $numeroMesa)"
                    msg.esMozo -> "Mozo: ${msg.remitenteNombre}"
                    else -> "Mesa N° $numeroMesa · ${msg.remitenteNombre}"
                }

                val colorTitulo = when {
                    msg.esMozo -> Color(0xFFB45309) // Terracota cálido
                    esMio -> Color(0xFF0F5132)     // Verde pino
                    else -> Color(0xFF1E40AF)     // Azul comensal
                }

                Text(
                    text = tituloCabecera,
                    color = colorTitulo,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(3.dp))

                // Texto del mensaje
                Text(
                    text = msg.mensaje,
                    color = MarronOscuro,
                    fontSize = 14.sp,
                    lineHeight = 18.sp
                )

                Spacer(Modifier.height(4.dp))

                // Pie de burbuja: Fecha y hora completas (Punto 11: fecha con hora y minutos) + doble tilde
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = msg.fechaHoraFormateada,
                        color = TextoSecundario.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Normal
                    )

                    if (esMio) {
                        Text(
                            text = "✓✓",
                            color = Color(0xFF34B7F1), // Doble tilde azul WhatsApp
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
