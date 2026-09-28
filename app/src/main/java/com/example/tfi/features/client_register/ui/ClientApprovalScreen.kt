package com.example.tfi.features.client_register.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.theme.*
import com.example.tfi.features.client_register.ClientRegisterUiState
import com.example.tfi.features.client_register.ClientRegisterViewModel
import com.example.tfi.shared.components.*
import com.example.tfi.shared.utils.VibrationHelper
import com.example.tfi.shared.utils.obtenerModeloImagen
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Pantalla para Dueño / Supervisor: Aprobación y Rechazo de Clientes Registrados.
 * Permite visualizar la foto en alta nitidez con zoom al tocar, emitir correos corporativos
 * y definir el motivo explícito al rechazar una solicitud.
 */
@Composable
fun ClientApprovalScreen(
    onVolver: () -> Unit,
    viewModel: ClientRegisterViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val clientesPendientes by viewModel.clientesPendientes.collectAsState()
    val cargandoInicial by viewModel.cargandoInicial.collectAsState()

    var clienteSeleccionadoParaAprobar by remember { mutableStateOf<Perfil?>(null) }
    var clienteSeleccionadoParaRechazar by remember { mutableStateOf<Perfil?>(null) }
    var motivoRechazoTexto by remember { mutableStateOf("") }
    var errorMotivo by remember { mutableStateOf<String?>(null) }

    var fotoParaAmpliar by remember { mutableStateOf<String?>(null) }
    var dialogoError by remember { mutableStateOf<String?>(null) }
    var dialogoExito by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    // Polling en tiempo real para reflejar nuevas solicitudes al instante
    DisposableEffect(Unit) {
        viewModel.cargarClientesPendientes(esCargaInicial = true)
        val job = scope.launch {
            while (isActive) {
                delay(3000)
                viewModel.cargarClientesPendientes(esCargaInicial = false)
            }
        }
        onDispose {
            job.cancel()
        }
    }

    LaunchedEffect(uiState) {
        when (val estado = uiState) {
            is ClientRegisterUiState.Error -> {
                VibrationHelper.vibrarError(context)
                dialogoError = estado.mensaje
            }
            is ClientRegisterUiState.Success -> {
                VibrationHelper.vibrarExito(context)
                dialogoExito = "La solicitud fue procesada correctamente y se notificó al cliente."
                viewModel.resetearEstado()
            }
            else -> Unit
        }
    }

    // Spinner durante la carga inicial o mientras se ejecuta una operación
    CompanySpinner(
        visible = cargandoInicial || uiState is ClientRegisterUiState.Loading,
        mensaje = if (cargandoInicial) "Cargando clientes pendientes..." else "Procesando solicitud...",
        onDismissRequest = {}
    )

    // Modal para ampliar y validar nitidez de la foto del cliente
    ZoomableImageDialog(
        imageUrl = fotoParaAmpliar,
        onDismiss = { fotoParaAmpliar = null }
    )

    // Diálogo de confirmación para Aprobar
    clienteSeleccionadoParaAprobar?.let { cliente ->
        CustomDialog(
            visible = true,
            tipo = TipoDialogo.CONFIRMACION,
            titulo = "¿Aprobar cliente?",
            mensaje = "¿Deseás aprobar la cuenta de ${cliente.nombreCompleto}? Se le enviará el correo corporativo de bienvenida.",
            textBotonOk = "Aprobar",
            textBotonCancel = "Cancelar",
            onAceptar = {
                val c = clienteSeleccionadoParaAprobar
                clienteSeleccionadoParaAprobar = null
                if (c != null) {
                    viewModel.aprobarCliente(c.id, c.email, c.nombreCompleto)
                }
            },
            onCancelar = { clienteSeleccionadoParaAprobar = null }
        )
    }

    // Modal con motivo obligatorio para Rechazar cliente
    clienteSeleccionadoParaRechazar?.let { cliente ->
        Dialog(onDismissRequest = { clienteSeleccionadoParaRechazar = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SuperficieCarta,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Rechazar solicitud",
                        color = ErrorRojo,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Especificá el motivo por el cual no se activa la cuenta de ${cliente.nombreCompleto}. Este texto se incluirá en el correo institucional que recibirá el cliente.",
                        color = MarronOscuro,
                        fontSize = 14.sp,
                        lineHeight = 19.sp
                    )

                    CustomTextField(
                        valor = motivoRechazoTexto,
                        onValorCambia = {
                            motivoRechazoTexto = it
                            errorMotivo = null
                        },
                        etiqueta = "Motivo de rechazo *",
                        mensajeError = errorMotivo,
                        singleLine = false
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clienteSeleccionadoParaRechazar = null
                                motivoRechazoTexto = ""
                                errorMotivo = null
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MarronOscuro)
                        ) {
                            Text("Cancelar")
                        }

                        Button(
                            onClick = {
                                if (motivoRechazoTexto.trim().isBlank()) {
                                    VibrationHelper.vibrarError(context)
                                    errorMotivo = "Debés ingresar el motivo del rechazo."
                                    return@Button
                                }
                                val c = clienteSeleccionadoParaRechazar
                                val mot = motivoRechazoTexto.trim()
                                clienteSeleccionadoParaRechazar = null
                                motivoRechazoTexto = ""
                                errorMotivo = null
                                if (c != null) {
                                    viewModel.rechazarCliente(c.id, c.email, c.nombreCompleto, mot)
                                }
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ErrorRojo,
                                contentColor = CremaClaro
                            )
                        ) {
                            Text("Confirmar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Diálogo de error
    dialogoError?.let { mensaje ->
        CustomDialog(
            visible = true,
            tipo = TipoDialogo.ERROR,
            titulo = "Ocurrió un error",
            mensaje = mensaje,
            onAceptar = {
                dialogoError = null
                viewModel.resetearEstado()
            }
        )
    }

    // Diálogo de éxito
    dialogoExito?.let { mensaje ->
        CustomDialog(
            visible = true,
            tipo = TipoDialogo.EXITO,
            titulo = "Operación exitosa",
            mensaje = mensaje,
            onAceptar = {
                dialogoExito = null
            }
        )
    }

    BackHandler {
        onVolver()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Clientes pendientes",
                color = MarronOscuro,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = "Gestioná las solicitudes de registro de nuevos clientes.",
            color = TextoSecundario,
            fontSize = 14.sp,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 12.dp)
        )

        if (!cargandoInicial && clientesPendientes.isEmpty() && uiState !is ClientRegisterUiState.Loading) {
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
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "No hay clientes pendientes de aprobación en este momento.",
                            color = TextoSecundario,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                        CustomButton(
                            texto = "+ Generar solicitud de prueba",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            onClick = { viewModel.generarClientePrueba() }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(clientesPendientes, key = { it.id }) { cliente ->
                    TarjetaClientePendiente(
                        cliente = cliente,
                        onAprobar = { clienteSeleccionadoParaAprobar = cliente },
                        onRechazar = {
                            motivoRechazoTexto = "Documentación o foto ilegible"
                            clienteSeleccionadoParaRechazar = cliente
                        },
                        onAmpliarFoto = { url -> fotoParaAmpliar = url }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun TarjetaClientePendiente(
    cliente: Perfil,
    onAprobar: () -> Unit,
    onRechazar: () -> Unit,
    onAmpliarFoto: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = SuperficieCarta,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Foto personal del cliente o inicial con soporte para zoom
                if (!cliente.fotoUrl.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onAmpliarFoto(cliente.fotoUrl) }
                    ) {
                        AsyncImage(
                            model = obtenerModeloImagen(cliente.fotoUrl),
                            contentDescription = "Foto de ${cliente.nombreCompleto}",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(),
                            color = MarronOscuro.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "Ver",
                                color = CremaClaro,
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 1.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BeigeTostado),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cliente.nombres.take(1).uppercase(),
                            color = MarronOscuro,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cliente.nombreCompleto,
                            color = MarronOscuro,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BeigeTostado.copy(alpha = 0.3f)
                        ) {
                            Text(
                                text = "Pendiente",
                                color = NaranjaTermacota,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Email: ${cliente.email}",
                        color = TextoSecundario,
                        fontSize = 13.sp
                    )

                    if (!cliente.dni.isNullOrBlank()) {
                        Text(
                            text = "DNI: ${cliente.dni}",
                            color = TextoSecundario,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRechazar,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRojo),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRojo),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Rechazar", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Button(
                    onClick = onAprobar,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExitoVerde,
                        contentColor = CremaClaro
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Aprobar", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}
