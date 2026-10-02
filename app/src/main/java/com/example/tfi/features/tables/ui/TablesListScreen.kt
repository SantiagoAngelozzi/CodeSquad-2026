package com.example.tfi.features.tables.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import com.example.tfi.R
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.tfi.core.data.model.EstadoMesa
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.theme.*
import com.example.tfi.features.tables.MesaConOcupante
import com.example.tfi.features.tables.TableUiState
import com.example.tfi.features.tables.TableViewModel
import com.example.tfi.shared.components.*
import com.example.tfi.shared.utils.QrGenerator
import com.example.tfi.shared.utils.VibrationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Pantalla de gestión completa de mesas del salón (Punto 10).
 * Permite visualizar el estado de cada mesa, identificar qué comensal está sentado
 * o asignado (foto, nombre y estado), retirar comensales, liberar mesas y visualizar su código QR.
 */
@Composable
fun TablesListScreen(
    onVolver: () -> Unit,
    onDarDeAltaMesa: () -> Unit = {},
    viewModel: TableViewModel = viewModel()
) {
    val context = LocalContext.current
    val mesasConOcupantes by viewModel.mesasConOcupantes.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    var filtroSeleccionado by remember { mutableStateOf("TODAS") } // "TODAS", "LIBRES", "OCUPADAS"
    var mesaParaDesocupar by remember { mutableStateOf<MesaConOcupante?>(null) }
    var mesaParaEliminar by remember { mutableStateOf<MesaConOcupante?>(null) }
    var qrMesaParaMostrar by remember { mutableStateOf<Mesa?>(null) }
    var dialogoError by remember { mutableStateOf<String?>(null) }

    // Sincronización continua en tiempo real (cada 2.5s)
    DisposableEffect(Unit) {
        val job = scope.launch {
            while (isActive) {
                delay(2500)
                viewModel.cargarMesasSilencioso()
            }
        }
        onDispose { job.cancel() }
    }

    LaunchedEffect(uiState) {
        if (uiState is TableUiState.Error) {
            dialogoError = (uiState as TableUiState.Error).mensaje
            VibrationHelper.vibrarError(context)
            viewModel.resetearEstado()
        }
    }

    val totalMesas = mesasConOcupantes.size
    val totalLibres = mesasConOcupantes.count { it.mesa.estaLibre }
    val totalOcupadas = totalMesas - totalLibres

    val mesasFiltradas = remember(mesasConOcupantes, filtroSeleccionado) {
        when (filtroSeleccionado) {
            "LIBRES" -> mesasConOcupantes.filter { it.mesa.estaLibre }
            "OCUPADAS" -> mesasConOcupantes.filter { !it.mesa.estaLibre }
            else -> mesasConOcupantes
        }
    }

    CustomDialog(
        visible = dialogoError != null,
        tipo = TipoDialogo.ERROR,
        titulo = "Gestión de mesas",
        mensaje = dialogoError.orEmpty(),
        onAceptar = { dialogoError = null }
    )

    // Modal de confirmación para desocupar la mesa / quitar al comensal
    mesaParaDesocupar?.let { item ->
        val nombreComensal = item.ocupante?.nombre ?: "el comensal actual"
        CustomDialog(
            visible = true,
            tipo = TipoDialogo.CONFIRMACION,
            titulo = "¿Desocupar Mesa N° ${item.mesa.numero}?",
            mensaje = "¿Deseás retirar a $nombreComensal de la Mesa N° ${item.mesa.numero} y dejarla libre para nuevos clientes?",
            textBotonOk = "Liberar",
            textBotonCancel = "Cancelar",
            onAceptar = {
                val mesaId = item.mesa.id
                mesaParaDesocupar = null
                VibrationHelper.vibrarExito(context)
                viewModel.desocuparMesaYQuitarCliente(mesaId)
            },
            onCancelar = { mesaParaDesocupar = null }
        )
    }

    // Modal de confirmación para eliminar mesa permanentemente
    mesaParaEliminar?.let { item ->
        CustomDialog(
            visible = true,
            tipo = TipoDialogo.CONFIRMACION,
            titulo = "¿Eliminar Mesa N° ${item.mesa.numero}?",
            mensaje = "¿Estás seguro de que deseas eliminar permanentemente la Mesa N° ${item.mesa.numero} del restaurante? Esta acción no se puede deshacer.",
            textBotonOk = "Eliminar",
            textBotonCancel = "Cancelar",
            onAceptar = {
                val mesaId = item.mesa.id
                mesaParaEliminar = null
                VibrationHelper.vibrarExito(context)
                viewModel.eliminarMesa(mesaId)
            },
            onCancelar = { mesaParaEliminar = null }
        )
    }

    // Modal para ver y exhibir el QR de la mesa
    qrMesaParaMostrar?.let { mesa ->
        Dialog(onDismissRequest = { qrMesaParaMostrar = null }) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SuperficieCarta,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Código QR · Mesa N° ${mesa.numero}",
                            color = MarronOscuro,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { qrMesaParaMostrar = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = MarronOscuro)
                        }
                    }

                    val bitmap = remember(mesa.codigoQr) {
                        try {
                            QrGenerator.generar(mesa.codigoQr, 400)
                        } catch (_: Exception) {
                            null
                        }
                    }

                    if (bitmap != null) {
                        Box(
                            modifier = Modifier
                                .size(240.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(androidx.compose.ui.graphics.Color.White)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "QR Mesa ${mesa.numero}",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Text(
                        text = "Contenido: ${mesa.codigoQr}",
                        color = TextoSecundario,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Text(
                        text = "El comensal debe escanear este código QR físico desde su dispositivo para confirmar la asignación de su mesa.",
                        color = TextoSecundario,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )

                    CustomButton(
                        texto = "Listo",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { qrMesaParaMostrar = null }
                    )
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
            modifier = Modifier.fillMaxWidth()
        ) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(Modifier.width(6.dp))
            Column {
                Text(
                    text = "Gestión de Mesas",
                    color = MarronOscuro,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Control de ocupación, comensales y liberación",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
            }
        }

        // Barra de filtros rápidos
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FiltroChip(
                texto = "Todas ($totalMesas)",
                seleccionado = filtroSeleccionado == "TODAS",
                onClick = { filtroSeleccionado = "TODAS" },
                modifier = Modifier.weight(1f)
            )
            FiltroChip(
                texto = "Libres ($totalLibres)",
                seleccionado = filtroSeleccionado == "LIBRES",
                colorActivo = ExitoVerde,
                onClick = { filtroSeleccionado = "LIBRES" },
                modifier = Modifier.weight(1f)
            )
            FiltroChip(
                texto = "Ocupadas ($totalOcupadas)",
                seleccionado = filtroSeleccionado == "OCUPADAS",
                colorActivo = ErrorRojo,
                onClick = { filtroSeleccionado = "OCUPADAS" },
                modifier = Modifier.weight(1f)
            )
        }

        if (uiState is TableUiState.Loading && mesasConOcupantes.isEmpty()) {
            CompanySpinnerRow()
        }

        if (mesasFiltradas.isEmpty() && uiState !is TableUiState.Loading) {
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = if (filtroSeleccionado == "LIBRES") "No hay mesas libres en este momento."
                            else if (filtroSeleccionado == "OCUPADAS") "No hay mesas ocupadas actualmente."
                            else "No hay mesas registradas en el restaurante.",
                            color = TextoSecundario,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onDarDeAltaMesa,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NaranjaTermacota,
                                contentColor = CremaClaro
                            )
                        ) {
                            Text("+ Dar de Alta Mesa", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(mesasFiltradas, key = { it.mesa.id }) { item ->
                    TarjetaGestionMesa(
                        item = item,
                        onVerQr = { qrMesaParaMostrar = item.mesa },
                        onDesocupar = { mesaParaDesocupar = item },
                        onEliminar = { mesaParaEliminar = item },
                        onOcuparManual = { viewModel.ocuparMesa(item.mesa.id) }
                    )
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onDarDeAltaMesa,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NaranjaTermacota,
                            contentColor = CremaClaro
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "+ Dar de Alta Nueva Mesa",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun FiltroChip(
    texto: String,
    seleccionado: Boolean,
    colorActivo: androidx.compose.ui.graphics.Color = NaranjaTermacota,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (seleccionado) colorActivo else SuperficieCarta,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (seleccionado) colorActivo else BeigeTostado.copy(alpha = 0.6f)
        ),
        modifier = modifier
            .height(38.dp)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = texto,
                color = if (seleccionado) CremaClaro else MarronOscuro,
                fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun TarjetaGestionMesa(
    item: MesaConOcupante,
    onVerQr: () -> Unit,
    onDesocupar: () -> Unit,
    onEliminar: () -> Unit,
    onOcuparManual: () -> Unit
) {
    val mesa = item.mesa
    val ocupante = item.ocupante

    val (colorEstado, textoEstado) = when {
        mesa.estaLibre -> ExitoVerde to "Libre · Disponible"
        ocupante != null && ocupante.estado == "asignada" -> NaranjaTermacota to "Asignada · Esperando QR"
        ocupante != null && ocupante.estado == "atendida" -> ErrorRojo to "Ocupada en salón"
        else -> ErrorRojo to "Ocupada"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SuperficieCarta,
        border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Fila superior: Número de mesa, tipo y badge de estado
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Mesa ${mesa.numero}",
                        color = MarronOscuro,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${mesa.cantidadComensales} comensales · ${mesa.tipoEnum.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }}",
                        color = TextoSecundario,
                        fontSize = 13.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colorEstado.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colorEstado)
                    ) {
                        Text(
                            text = textoEstado,
                            color = colorEstado,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Botón con 'X' para eliminar la mesa
                    Surface(
                        shape = CircleShape,
                        color = ErrorRojo.copy(alpha = 0.10f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRojo.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable { onEliminar() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Eliminar Mesa ${mesa.numero}",
                                tint = ErrorRojo,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Fila central: Información del comensal asignado o estado libre
            if (ocupante != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = FondoApp.copy(alpha = 0.7f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(BeigeTostado)
                                .border(1.5.dp, NaranjaTermacota, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!ocupante.fotoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = ocupante.fotoUrl,
                                    contentDescription = "Foto ${ocupante.nombre}",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text(
                                    text = ocupante.nombre.take(1).uppercase(),
                                    color = MarronOscuro,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = ocupante.nombre,
                                    color = MarronOscuro,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (ocupante.esAnonimo) "Cliente anónimo" else "Cliente registrado",
                                color = TextoSecundario,
                                fontSize = 12.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (ocupante.estado != "asignada") {
                                    Icon(
                                        painter = painterResource(id = R.drawable.food),
                                        contentDescription = null,
                                        tint = ExitoVerde,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = if (ocupante.estado == "asignada") "Aguardando confirmación en mesa"
                                           else "En salón (comanda activa)",
                                    color = if (ocupante.estado == "asignada") NaranjaTermacota else ExitoVerde,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            } else if (!mesa.estaLibre) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = FondoApp.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = "Mesa ocupada manualmente en el salón.",
                        color = TextoSecundario,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else {
                Text(
                    text = "Mesa disponible para asignar a comensales.",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
            }

            // Fila de acciones sobre la mesa
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onVerQr,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MarronOscuro),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Contorno),
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.qr),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Ver QR", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                if (!mesa.estaLibre || ocupante != null) {
                    Button(
                        onClick = onDesocupar,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ErrorRojo,
                            contentColor = CremaClaro
                        ),
                        modifier = Modifier.weight(1.4f).height(40.dp)
                    ) {
                        Text(
                            text = if (ocupante != null) "Quitar cliente" else "Liberar mesa",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    Button(
                        onClick = onOcuparManual,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BotonPrimario,
                            contentColor = TextoSobreBoton
                        ),
                        modifier = Modifier.weight(1.4f).height(40.dp)
                    ) {
                        Text("Ocupar mesa", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompanySpinnerRow() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        CompanySpinnerInline(mensaje = "Cargando mesas...")
    }
}