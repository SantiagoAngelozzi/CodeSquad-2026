package com.example.tfi.features.waitlist.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.tfi.core.data.model.ListaEspera
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.data.repository.MesaRepository
import com.example.tfi.core.data.repository.WaitlistRepository
import com.example.tfi.core.theme.*
import com.example.tfi.shared.utils.VibrationHelper
import com.example.tfi.features.waitlist.WaitlistUiState
import com.example.tfi.features.waitlist.WaitlistViewModel
import com.example.tfi.shared.components.*
import com.example.tfi.shared.services.NotificationService
import kotlinx.coroutines.launch

/**
 * Pantalla de gestión de lista de espera para el Mètre (Punto 10).
 * Permite visualizar comensales esperando y asignarles mesas disponibles.
 */
@Composable
fun WaitlistManageScreen(
    onVolver: () -> Unit,
    onVerMesas: () -> Unit = {},
    viewModel: WaitlistViewModel = viewModel()
) {
    val context = LocalContext.current
    val lista by viewModel.lista.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    var mesasLibres by remember { mutableStateOf<List<Mesa>>(emptyList()) }
    var entradaParaAsignar by remember { mutableStateOf<ListaEspera?>(null) }
    var clienteParaEliminar by remember { mutableStateOf<ListaEspera?>(null) }
    var dialogo by remember { mutableStateOf<Pair<TipoDialogo, String>?>(null) }
    var fotoSeleccionadaParaAgrandar by remember { mutableStateOf<String?>(null) }

    BackHandler {
        onVolver()
    }

    var clientesNotificados by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(lista) {
        if (lista.isNotEmpty()) {
            val nuevos = lista.filter { it.id !in clientesNotificados }
            if (clientesNotificados.isNotEmpty() && nuevos.isNotEmpty()) {
                nuevos.forEach { nuevo ->
                    NotificationService.notificarClienteEnEspera(context, nuevo.nombre)
                }
            }
            clientesNotificados = lista.map { it.id }.toSet()
        }
    }

    DisposableEffect(Unit) {
        viewModel.iniciarObservacionListaEspera()
        onDispose {
            viewModel.detenerObservacion()
        }
    }

    LaunchedEffect(uiState) {
        when (val estado = uiState) {
            is WaitlistUiState.Error -> {
                dialogo = TipoDialogo.ERROR to estado.mensaje
                viewModel.resetearEstado()
            }
            is WaitlistUiState.Success -> viewModel.resetearEstado()
            else -> Unit
        }
    }

    CompanySpinner(
        visible = uiState is WaitlistUiState.Loading,
        mensaje = "Procesando asignación..."
    )

    ZoomableImageDialog(
        imageUrl = fotoSeleccionadaParaAgrandar,
        onDismiss = { fotoSeleccionadaParaAgrandar = null }
    )

    CustomDialog(
        visible = dialogo != null,
        tipo = dialogo?.first ?: TipoDialogo.INFORMACION,
        titulo = "Lista de espera",
        mensaje = dialogo?.second.orEmpty(),
        onAceptar = { dialogo = null }
    )

    // Diálogo de confirmación para quitar de la lista de espera
    clienteParaEliminar?.let { cliente ->
        CustomDialog(
            visible = true,
            tipo = TipoDialogo.CONFIRMACION,
            titulo = "¿Quitar de la lista?",
            mensaje = "¿Deseás retirar a ${cliente.nombre} de la lista de espera?",
            textBotonOk = "Quitar",
            textBotonCancel = "Cancelar",
            onAceptar = {
                val c = clienteParaEliminar
                clienteParaEliminar = null
                if (c != null) {
                    VibrationHelper.vibrarExito(context)
                    viewModel.eliminarDeLista(c.id)
                }
            },
            onCancelar = { clienteParaEliminar = null }
        )
    }

    // Diálogo modal para seleccionar mesa a asignar
    entradaParaAsignar?.let { entrada ->
        Dialog(onDismissRequest = { entradaParaAsignar = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SuperficieCarta,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Asignar mesa a ${entrada.nombre}",
                        color = MarronOscuro,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )

                    if (mesasLibres.isEmpty()) {
                        Text(
                            text = "No hay mesas libres en este momento.",
                            color = ErrorRojo,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Text(
                            text = "Seleccioná una de las mesas disponibles:",
                            color = TextoSecundario,
                            fontSize = 14.sp
                        )
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(mesasLibres, key = { it.id }) { mesa ->
                            Button(
                                onClick = {
                                    viewModel.asignarMesa(context, entrada.id, mesa)
                                    entradaParaAsignar = null
                                },
                                modifier = Modifier.fillMaxWidth().height(46.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ExitoVerde,
                                    contentColor = CremaClaro
                                )
                            ) {
                                Text(
                                    text = "Mesa ${mesa.numero} (${mesa.cantidadComensales} comensales - ${mesa.tipo.replaceFirstChar { it.uppercase() }})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { entradaParaAsignar = null },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MarronOscuro),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Contorno)
                    ) {
                        Text("Cancelar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Cabecera uniforme
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BotonVolverAtras(onVolver = onVolver)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Lista de espera",
                    color = MarronOscuro,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = onVerMesas,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MarronOscuro),
                border = androidx.compose.foundation.BorderStroke(1.dp, Contorno),
                modifier = Modifier.height(38.dp)
            ) {
                Text("Mesas del Salón", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Text(
            text = "Gestioná los comensales y asignales mesas libres.",
            color = TextoSecundario,
            fontSize = 14.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )

        if (lista.isEmpty() && uiState !is WaitlistUiState.Loading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SuperficieCarta,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        text = "No hay clientes esperando en este momento.",
                        color = TextoSecundario,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(lista, key = { it.id }) { entrada ->
                    TarjetaEspera(
                        entrada = entrada,
                        onFotoClick = { url -> fotoSeleccionadaParaAgrandar = url },
                        onEliminar = { clienteParaEliminar = entrada },
                        onAsignarMesa = {
                            scope.launch {
                                val todasLibres = MesaRepository.getLibres()
                                val ocupadasWaitlist = WaitlistRepository.getAsignacionesActivas().mapNotNull { it.mesaId }.toSet()
                                mesasLibres = todasLibres.filter { it.id !in ocupadasWaitlist }
                                entradaParaAsignar = entrada
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaEspera(
    entrada: ListaEspera,
    onFotoClick: (String) -> Unit = {},
    onEliminar: () -> Unit,
    onAsignarMesa: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = SuperficieCarta,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(BeigeTostado)
                    .border(2.dp, NaranjaTermacota, CircleShape)
                    .then(
                        if (!entrada.fotoUrl.isNullOrBlank()) {
                            Modifier.clickable { onFotoClick(entrada.fotoUrl) }
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!entrada.fotoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = com.example.tfi.shared.utils.obtenerModeloImagen(entrada.fotoUrl),
                        contentDescription = "Foto ${entrada.nombre}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = entrada.nombre.take(1).uppercase(),
                        color = MarronOscuro,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (!entrada.fotoUrl.isNullOrBlank()) {
                            Modifier.clickable { onFotoClick(entrada.fotoUrl) }
                        } else Modifier
                    )
            ) {
                Text(
                    text = entrada.nombre,
                    color = MarronOscuro,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (entrada.esAnonimo) "Cliente anónimo" else "Cliente registrado",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
                if (!entrada.fotoUrl.isNullOrBlank()) {
                    Text(
                        text = "Tocar para agrandar foto",
                        color = NaranjaTermacota,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Botón Quitar con RoundedCornerShape(10.dp) y borde rojo
            OutlinedButton(
                onClick = onEliminar,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRojo),
                border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRojo),
                modifier = Modifier.height(40.dp)
            ) {
                Text("Quitar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            // Botón Asignar mesa con RoundedCornerShape(10.dp)
            Button(
                onClick = onAsignarMesa,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BotonPrimario,
                    contentColor = TextoSobreBoton
                ),
                modifier = Modifier.height(40.dp)
            ) {
                Text("Asignar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}
