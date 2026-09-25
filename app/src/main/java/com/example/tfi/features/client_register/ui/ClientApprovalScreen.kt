package com.example.tfi.features.client_register.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.theme.*
import com.example.tfi.features.client_register.ClientRegisterUiState
import com.example.tfi.features.client_register.ClientRegisterViewModel
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.CompanySpinner
import com.example.tfi.shared.components.CustomButton
import com.example.tfi.shared.components.CustomDialog
import com.example.tfi.shared.components.TipoDialogo

@Composable
fun ClientApprovalScreen(
    onVolver: () -> Unit,
    viewModel: ClientRegisterViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val clientesPendientes by viewModel.clientesPendientes.collectAsState()

    var clienteSeleccionadoParaAprobar by remember { mutableStateOf<Perfil?>(null) }
    var clienteSeleccionadoParaRechazar by remember { mutableStateOf<Perfil?>(null) }
    var dialogoError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.cargarClientesPendientes()
    }

    LaunchedEffect(uiState) {
        if (uiState is ClientRegisterUiState.Error) {
            dialogoError = (uiState as ClientRegisterUiState.Error).mensaje
        }
    }

    // Spinner mientras se ejecuta una operación
    CompanySpinner(
        visible = uiState is ClientRegisterUiState.Loading,
        mensaje = "Procesando solicitud...",
        onDismissRequest = {}
    )

    // Diálogo de confirmación para Aprobar
    clienteSeleccionadoParaAprobar?.let { cliente ->
        CustomDialog(
            visible = true,
            tipo = TipoDialogo.CONFIRMACION,
            titulo = "¿Aprobar cliente?",
            mensaje = "¿Deseás aprobar a ${cliente.nombreCompleto}? Se le enviará un correo de notificación.",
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

    // Diálogo de confirmación para Rechazar
    clienteSeleccionadoParaRechazar?.let { cliente ->
        CustomDialog(
            visible = true,
            tipo = TipoDialogo.CONFIRMACION,
            titulo = "¿Rechazar cliente?",
            mensaje = "¿Deseás rechazar la solicitud de ${cliente.nombreCompleto}? Se le enviará un correo informativo.",
            textBotonOk = "Rechazar",
            textBotonCancel = "Cancelar",
            onAceptar = {
                val c = clienteSeleccionadoParaRechazar
                clienteSeleccionadoParaRechazar = null
                if (c != null) {
                    viewModel.rechazarCliente(c.id, c.email, c.nombreCompleto)
                }
            },
            onCancelar = { clienteSeleccionadoParaRechazar = null }
        )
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        // Cabecera
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Aprobación de clientes",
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

        if (clientesPendientes.isEmpty() && uiState !is ClientRegisterUiState.Loading) {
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
                    CardClientePendiente(
                        cliente = cliente,
                        onAprobar = { clienteSeleccionadoParaAprobar = cliente },
                        onRechazar = { clienteSeleccionadoParaRechazar = cliente }
                    )
                }
            }
        }
    }
}

@Composable
private fun CardClientePendiente(
    cliente: Perfil,
    onAprobar: () -> Unit,
    onRechazar: () -> Unit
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
                // Foto personal del cliente o inicial
                if (!cliente.fotoUrl.isNullOrBlank()) {
                    coil.compose.AsyncImage(
                        model = cliente.fotoUrl,
                        contentDescription = "Foto de ${cliente.nombreCompleto}",
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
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
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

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
