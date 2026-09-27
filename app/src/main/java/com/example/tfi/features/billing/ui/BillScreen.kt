package com.example.tfi.features.billing.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.model.ListaEspera
import com.example.tfi.core.theme.*
import com.example.tfi.features.billing.BillingUiState
import com.example.tfi.features.billing.BillingViewModel
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.CustomButton
import com.example.tfi.shared.components.CustomDialog
import com.example.tfi.shared.components.DniQrScannerModal
import com.example.tfi.shared.components.ScanMode
import com.example.tfi.shared.components.ScanResult
import com.example.tfi.shared.components.TipoDialogo
import com.example.tfi.shared.services.NotificationService

/**
 * Punto 21 completo: pedir la cuenta (avisa al mozo por push), no se
 * genera el detalle sin antes leer el QR de propina, y el cliente puede
 * hacer el pago simulado (que también avisa al mozo).
 */
@Composable
fun BillScreen(
    mesaId: String,
    numeroMesa: Int,
    entrada: ListaEspera,
    onVolver: () -> Unit,
    viewModel: BillingViewModel = viewModel()
) {
    val context = LocalContext.current
    val detalle by viewModel.detalle.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    var mostrarScanner by remember { mutableStateOf(false) }
    var dialogo by remember { mutableStateOf<Pair<TipoDialogo, String>?>(null) }
    var pagoRealizado by remember { mutableStateOf(entrada.pagoSolicitado) }

    LaunchedEffect(mesaId) {
        NotificationService.notificarSolicitudCuenta(context, numeroMesa)
        viewModel.cargarCuenta(mesaId, entrada)
    }

    LaunchedEffect(uiState) {
        if (uiState is BillingUiState.Error) {
            dialogo = TipoDialogo.ERROR to (uiState as BillingUiState.Error).mensaje
            viewModel.resetearEstado()
        }
    }

    CustomDialog(
        visible = dialogo != null,
        tipo = dialogo?.first ?: TipoDialogo.INFORMACION,
        titulo = "La cuenta",
        mensaje = dialogo?.second.orEmpty(),
        onAceptar = { dialogo = null }
    )

    if (mostrarScanner) {
        DniQrScannerModal(
            mode = ScanMode.QR,
            onResult = { resultado ->
                mostrarScanner = false
                if (resultado is ScanResult.QrText && resultado.content.startsWith("PROPINA:")) {
                    val pct = resultado.content.removePrefix("PROPINA:").toIntOrNull()
                    if (pct != null) {
                        viewModel.elegirPropina(entrada, mesaId, pct)
                    } else {
                        dialogo = TipoDialogo.ERROR to "No se pudo leer el porcentaje de propina."
                    }
                } else {
                    dialogo = TipoDialogo.ERROR to "Ese no es un código de propina válido."
                }
            },
            onDismiss = { mostrarScanner = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(Modifier.width(8.dp))
            Text("Tu cuenta", color = MarronOscuro, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = SuperficieCarta,
            shadowElevation = 2.dp
        ) {
            val d = detalle
            if (d == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Cargando tu cuenta...", color = TextoSecundario)
                }
            } else if (d.propinaPct == null) {
                // No se genera el detalle de la cuenta hasta elegir la propina.
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        "Para generar tu cuenta, primero contanos cómo estuvo tu experiencia.",
                        color = MarronOscuro,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Escaneá el QR de propina que te acercó el mozo.",
                        color = TextoSecundario,
                        fontSize = 13.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    CustomButton(
                        texto = "Escanear QR de propina",
                        modifier = Modifier.height(46.dp),
                        onClick = { mostrarScanner = true }
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Detalle del pedido", color = MarronOscuro, fontWeight = FontWeight.Bold, fontSize = 15.sp)

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        d.items.forEach { item ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "${item.cantidad}x ${item.nombre} ($${"%.2f".format(item.precioUnitario)} c/u)",
                                    color = MarronOscuro,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("$${"%.2f".format(item.subtotal)}", color = MarronOscuro, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    HorizontalDivider(color = BeigeTostado)

                    FilaResumen("Subtotal", d.subtotal)
                    if (d.descuentoJuegoPct > 0) {
                        FilaResumen("Descuento por juego (${d.descuentoJuegoPct}%)", -d.montoDescuento, color = ExitoVerde)
                    }
                    FilaResumen("Propina (${d.propinaPct}%)", d.montoPropina)

                    HorizontalDivider(color = BeigeTostado)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("TOTAL", color = MarronOscuro, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        Text("$${"%.2f".format(d.total)}", color = NaranjaTermacota, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    if (!pagoRealizado) {
                        CustomButton(
                            texto = "Pagar (simulado)",
                            modifier = Modifier.height(46.dp),
                            habilitado = uiState !is BillingUiState.Loading,
                            onClick = {
                                viewModel.realizarPagoSimulado(entrada)
                                NotificationService.notificarPagoRealizado(context, numeroMesa)
                                pagoRealizado = true
                            }
                        )
                        Text(
                            "Es un pago simulado, no se procesa ningún cobro real.",
                            color = TextoSecundario,
                            fontSize = 11.sp
                        )
                    } else {
                        Text(
                            "¡Listo! Tu pago quedó registrado. Esperá a que el mozo lo confirme y libere la mesa.",
                            color = ExitoVerde,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaResumen(etiqueta: String, monto: Double, color: androidx.compose.ui.graphics.Color = MarronOscuro) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(etiqueta, color = TextoSecundario, fontSize = 13.sp)
        Text("$${"%.2f".format(monto)}", color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}