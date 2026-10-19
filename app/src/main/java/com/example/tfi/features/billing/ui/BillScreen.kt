package com.example.tfi.features.billing.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.R
import com.example.tfi.core.data.model.Cuenta
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.data.model.MontosCuenta
import com.example.tfi.core.data.model.NivelPropina
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.core.theme.BeigeTostado
import com.example.tfi.core.theme.BotonPrimario
import com.example.tfi.core.theme.CremaClaro
import com.example.tfi.core.theme.Dorado
import com.example.tfi.core.theme.ErrorRojo
import com.example.tfi.core.theme.ExitoVerde
import com.example.tfi.core.theme.FondoApp
import com.example.tfi.core.theme.MarronOscuro
import com.example.tfi.core.theme.NaranjaTermacota
import com.example.tfi.core.theme.SuperficieCarta
import com.example.tfi.core.theme.SuperficieCartaOscura
import com.example.tfi.core.theme.TextoSecundario
import com.example.tfi.core.theme.TextoSobreBoton
import com.example.tfi.features.billing.BillingViewModel
import com.example.tfi.features.billing.LineaCuenta
import com.example.tfi.features.billing.PasoCuenta
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.CompanySpinner
import com.example.tfi.shared.components.CompanySpinnerInline
import com.example.tfi.shared.components.ContenidoAdaptable
import com.example.tfi.shared.components.CustomDialog
import com.example.tfi.shared.components.DniQrScannerModal
import com.example.tfi.shared.components.ListaSinCortes
import com.example.tfi.shared.components.ScanMode
import com.example.tfi.shared.components.ScanResult
import com.example.tfi.shared.components.TipoDialogo
import com.example.tfi.shared.utils.FormatoMoneda
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val COLOR_MUY_BUENO = Color(0xFF8DA36B)

private fun colorNivel(nivel: NivelPropina): Color = when (nivel) {
    NivelPropina.EXCELENTE -> ExitoVerde
    NivelPropina.MUY_BUENO -> COLOR_MUY_BUENO
    NivelPropina.BUENO -> Dorado
    NivelPropina.REGULAR -> NaranjaTermacota
    NivelPropina.MALO -> ErrorRojo
}

private fun fechaLegible(iso: String?): String {
    if (iso.isNullOrBlank() || iso.length < 19) return "-"
    return try {
        val entrada = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val fecha = entrada.parse(iso.replace(" ", "T").take(19)) ?: return "-"
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(fecha)
    } catch (_: Exception) {
        "-"
    }
}

@Composable
fun BillScreen(
    mesa: Mesa,
    perfil: Perfil,
    onVolver: () -> Unit,
    onFinalizar: () -> Unit,
    viewModel: BillingViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsState()
    var escaneando by remember { mutableStateOf(false) }

    LaunchedEffect(mesa.id, perfil.id) {
        viewModel.cargar(perfil, mesa)
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.detenerObservacion() }
    }

    BackHandler { onVolver() }

    CompanySpinner(
        visible = estado.paso == PasoCuenta.CARGANDO || estado.procesando,
        mensaje = if (estado.procesando) "Procesando..." else "Cargando tu cuenta..."
    )

    CustomDialog(
        visible = estado.error != null,
        tipo = TipoDialogo.ERROR,
        titulo = "Cuenta",
        mensaje = estado.error.orEmpty(),
        onAceptar = { viewModel.cerrarError() }
    )

    if (escaneando) {
        DniQrScannerModal(
            mode = ScanMode.QR,
            onResult = { resultado ->
                escaneando = false
                if (resultado is ScanResult.QrText) {
                    viewModel.procesarQrPropina(resultado.content)
                } else {
                    viewModel.procesarQrPropina("")
                }
            },
            onDismiss = { escaneando = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "Mi cuenta",
                    color = MarronOscuro,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Mesa N° ${mesa.numero}",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
            }
        }

        when (estado.paso) {
            PasoCuenta.CARGANDO -> Box(modifier = Modifier
                .fillMaxWidth()
                .weight(1f))
            PasoCuenta.SOLICITAR -> PasoSolicitar(
                bloqueo = estado.bloqueo,
                onPedir = { viewModel.solicitarCuenta(perfil, mesa) },
                onVolver = onVolver
            )
            PasoCuenta.PROPINA -> PasoPropina(onEscanear = { escaneando = true })
            PasoCuenta.DETALLE -> PasoDetalle(
                lineas = estado.lineas,
                cuenta = estado.cuenta,
                montos = estado.montos,
                onPagar = { viewModel.pagar() },
                onCambiarPropina = {
                    viewModel.volverAEscanearPropina()
                }
            )
            PasoCuenta.ESPERANDO_CONFIRMACION -> PasoResultado(
                cuenta = estado.cuenta,
                confirmada = false,
                onVolver = onVolver
            )
            PasoCuenta.CONFIRMADA -> PasoResultado(
                cuenta = estado.cuenta,
                confirmada = true,
                onVolver = onFinalizar
            )
        }
    }
}

@Composable
private fun BotonPrincipal(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, habilitado: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = habilitado,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = BotonPrimario,
            contentColor = TextoSobreBoton,
            disabledContainerColor = BeigeTostado.copy(alpha = 0.6f),
            disabledContentColor = TextoSecundario
        )
    ) {
        Text(text = texto, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
    }
}

@Composable
private fun ColumnScope.PasoSolicitar(
    bloqueo: String?,
    onPedir: () -> Unit,
    onVolver: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        shape = RoundedCornerShape(18.dp),
        color = SuperficieCarta,
        border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.7f)),
        shadowElevation = 2.dp
    ) {
        ContenidoAdaptable(modifier = Modifier.padding(20.dp)) {
            Surface(
                modifier = Modifier.size(84.dp),
                shape = CircleShape,
                color = if (bloqueo == null) NaranjaTermacota else ErrorRojo
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(id = if (bloqueo == null) R.drawable.mozo else R.drawable.warning),
                        contentDescription = null,
                        tint = CremaClaro,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            Text(
                text = if (bloqueo == null) "¿Listo para pagar?" else "Todavía no se puede pedir la cuenta",
                color = MarronOscuro,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )

            if (bloqueo != null) {
                Text(
                    text = bloqueo,
                    color = TextoSecundario,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    PasoNumerado(1, "Pedís la cuenta y avisamos al mozo.")
                    PasoNumerado(2, "Escaneás el QR de propina según tu nivel de satisfacción.")
                    PasoNumerado(3, "Revisás el detalle, pagás y esperás la confirmación del mozo.")
                }
            }
        }
    }

    if (bloqueo == null) {
        BotonPrincipal(texto = "Pedir la cuenta", onClick = onPedir)
    } else {
        BotonPrincipal(texto = "Volver", onClick = onVolver)
    }
}

@Composable
private fun PasoNumerado(numero: Int, texto: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = CircleShape,
            color = MarronOscuro
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = numero.toString(),
                    color = CremaClaro,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = texto,
            color = MarronOscuro,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 22.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ColumnScope.PasoPropina(onEscanear: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        shape = RoundedCornerShape(18.dp),
        color = SuperficieCarta,
        border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.7f)),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Elegí tu propina con el QR",
                color = MarronOscuro,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Pedile al mozo el código QR que corresponde a tu nivel de satisfacción y escanealo. Sin propina no se genera la cuenta.",
                color = TextoSecundario,
                fontSize = 14.sp,
                lineHeight = 19.sp
            )
            ListaSinCortes(
                elementos = NivelPropina.entries.toList(),
                alturaMinima = 56.dp,
                alturaMaxima = 80.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { nivel ->
                FilaNivelPropina(nivel)
            }
        }
    }

    BotonPrincipal(texto = "Escanear QR de propina", onClick = onEscanear)
}

@Composable
private fun FilaNivelPropina(nivel: NivelPropina) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(14.dp),
        color = SuperficieCartaOscura.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, BeigeTostado)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colorNivel(nivel)
            ) {
                Text(
                    text = "${nivel.porcentaje}%",
                    color = CremaClaro,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = nivel.etiqueta,
                color = MarronOscuro,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ColumnScope.PasoDetalle(
    lineas: List<LineaCuenta>,
    cuenta: Cuenta?,
    montos: MontosCuenta?,
    onPagar: () -> Unit,
    onCambiarPropina: () -> Unit
) {
    if (cuenta == null || montos == null) return
    val totalTexto = FormatoMoneda.formatear(montos.total)
    val nivel = cuenta.nivelPropina

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = NaranjaTermacota,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Total a pagar",
                color = CremaClaro.copy(alpha = 0.9f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = totalTexto,
                color = CremaClaro,
                fontSize = when {
                    totalTexto.length <= 11 -> 44.sp
                    totalTexto.length <= 13 -> 38.sp
                    else -> 32.sp
                },
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = "Sabores Restaurante · Mesa N° ${cuenta.numeroMesa}",
                color = CremaClaro.copy(alpha = 0.9f),
                fontSize = 13.sp
            )
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        shape = RoundedCornerShape(18.dp),
        color = SuperficieCarta,
        border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.7f)),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Detalle del consumo",
                color = MarronOscuro,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold
            )

            ListaSinCortes(
                elementos = lineas,
                alturaMinima = 58.dp,
                alturaMaxima = 78.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { linea ->
                FilaProducto(linea)
            }

            HorizontalDivider(color = BeigeTostado.copy(alpha = 0.7f))

            FilaMonto("Subtotal", FormatoMoneda.formatear(montos.subtotal))
            if (cuenta.descuentoPorcentaje > 0) {
                FilaMonto(
                    etiqueta = "Descuento ${cuenta.descuentoPorcentaje}% (${cuenta.descuentoJuego.orEmpty()})",
                    valor = "- ${FormatoMoneda.formatear(montos.descuentoMonto)}",
                    color = ExitoVerde
                )
            }
            FilaMonto(
                etiqueta = "Propina ${cuenta.propinaPorcentaje ?: 0}%" + (nivel?.let { " (${it.etiqueta})" } ?: ""),
                valor = FormatoMoneda.formatear(montos.propinaMonto)
            )
            HorizontalDivider(color = BeigeTostado.copy(alpha = 0.7f))
            FilaMonto("Total", totalTexto, destacado = true)
        }
    }

    BotonPrincipal(texto = "Pagar $totalTexto", onClick = onPagar)

    OutlinedButton(
        onClick = onCambiarPropina,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MarronOscuro),
        border = BorderStroke(1.dp, BeigeTostado)
    ) {
        Text("Cambiar propina", fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun FilaProducto(linea: LineaCuenta) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(12.dp),
        color = SuperficieCartaOscura.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.8f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = linea.nombre,
                    color = MarronOscuro,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${linea.cantidad} x ${FormatoMoneda.formatear(linea.precioUnitario)}",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = FormatoMoneda.formatear(linea.subtotal),
                color = MarronOscuro,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun FilaMonto(
    etiqueta: String,
    valor: String,
    destacado: Boolean = false,
    color: Color = MarronOscuro
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = etiqueta,
            color = color,
            fontSize = if (destacado) 18.sp else 14.sp,
            fontWeight = if (destacado) FontWeight.ExtraBold else FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = valor,
            color = if (destacado) NaranjaTermacota else color,
            fontSize = if (destacado) 22.sp else 15.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun ColumnScope.PasoResultado(
    cuenta: Cuenta?,
    confirmada: Boolean,
    onVolver: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        shape = RoundedCornerShape(18.dp),
        color = SuperficieCarta,
        border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.7f)),
        shadowElevation = 2.dp
    ) {
        ContenidoAdaptable(modifier = Modifier.padding(20.dp)) {
            if (confirmada) {
                Surface(
                    modifier = Modifier.size(96.dp),
                    shape = CircleShape,
                    color = ExitoVerde
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = CremaClaro,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }
            } else {
                CompanySpinnerInline(tamanio = 96.dp)
            }

            Text(
                text = if (confirmada) "¡Pago confirmado!" else "Pago enviado",
                color = MarronOscuro,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (confirmada) {
                    "El mozo confirmó tu pago. ¡Gracias por visitarnos!"
                } else {
                    "Esperando la confirmación del mozo. No hace falta que hagas nada más."
                },
                color = TextoSecundario,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )

            if (cuenta != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = FondoApp,
                    border = BorderStroke(1.dp, BeigeTostado)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilaMonto("Mesa", "N° ${cuenta.numeroMesa}")
                        FilaMonto("Fecha", fechaLegible(cuenta.pagadaEn ?: cuenta.creadoEn))
                        FilaMonto("Subtotal", FormatoMoneda.formatear(cuenta.subtotal))
                        if (cuenta.descuentoPorcentaje > 0) {
                            FilaMonto(
                                "Descuento ${cuenta.descuentoPorcentaje}%",
                                "- ${FormatoMoneda.formatear(cuenta.descuentoMonto)}",
                                color = ExitoVerde
                            )
                        }
                        FilaMonto("Propina ${cuenta.propinaPorcentaje ?: 0}%", FormatoMoneda.formatear(cuenta.propinaMonto))
                        HorizontalDivider(color = BeigeTostado)
                        FilaMonto("Total pagado", FormatoMoneda.formatear(cuenta.total), destacado = true)
                    }
                }
            }
        }
    }

    if (confirmada) {
        BotonPrincipal(texto = "Volver al inicio", onClick = onVolver)
    }
}
