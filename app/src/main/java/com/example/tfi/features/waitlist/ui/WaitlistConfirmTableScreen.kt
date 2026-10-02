package com.example.tfi.features.waitlist.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import com.example.tfi.R
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.model.ListaEspera
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.data.repository.MesaRepository
import com.example.tfi.core.data.repository.WaitlistRepository
import com.example.tfi.core.theme.*
import com.example.tfi.features.waitlist.WaitlistViewModel
import com.example.tfi.shared.components.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Pantalla de confirmación de mesa para el comensal (Punto 10).
 * El comensal debe escanear el QR físico de la mesa que el Mètre le asignó.
 * Si escanea una mesa incorrecta, se le notifica cuál es la suya.
 */
@Composable
fun WaitlistConfirmTableScreen(
    miEntrada: ListaEspera,
    onMesaConfirmada: (Mesa) -> Unit,
    onVolver: () -> Unit,
    viewModel: WaitlistViewModel = viewModel()
) {
    val context = LocalContext.current
    var mesaAsignada by remember { mutableStateOf<Mesa?>(null) }
    var mostrarScanner by remember { mutableStateOf(false) }
    var dialogo by remember { mutableStateOf<Pair<TipoDialogo, String>?>(null) }
    var mesaConfirmadaExitosa by remember { mutableStateOf<Mesa?>(null) }
    val scope = rememberCoroutineScope()

    BackHandler {
        onVolver()
    }

    LaunchedEffect(miEntrada.id) {
        while (isActive) {
            try {
                val entradaActual = WaitlistRepository.getPorId(miEntrada.id)
                val mId = entradaActual?.mesaId ?: miEntrada.mesaId
                if (mId != null && (mesaAsignada == null || mesaAsignada?.id != mId)) {
                    mesaAsignada = MesaRepository.getPorId(mId)
                }
            } catch (e: Exception) {
                // Silenciar error momentáneo de red
            }
            delay(2000)
        }
    }

    CustomDialog(
        visible = dialogo != null,
        tipo = dialogo?.first ?: TipoDialogo.INFORMACION,
        titulo = if (dialogo?.first == TipoDialogo.EXITO) "¡Mesa confirmada!" else "Mesa incorrecta",
        mensaje = dialogo?.second.orEmpty(),
        onAceptar = {
            val fueExito = dialogo?.first == TipoDialogo.EXITO
            val mesa = mesaConfirmadaExitosa
            dialogo = null
            if (fueExito && mesa != null) {
                onMesaConfirmada(mesa)
            }
        }
    )

    if (mostrarScanner) {
        DniQrScannerModal(
            mode = ScanMode.QR,
            onResult = { resultado ->
                mostrarScanner = false
                if (resultado is ScanResult.QrText) {
                    scope.launch {
                        val mesaEscaneada = MesaRepository.getPorQr(resultado.content)
                        if (mesaEscaneada == null) {
                            dialogo = TipoDialogo.ERROR to "El código QR escaneado no corresponde a ninguna mesa del restaurante."
                            return@launch
                        }

                        viewModel.confirmarMesaEscaneada(
                            context = context,
                            entradaId = miEntrada.id,
                            mesaEscaneada = mesaEscaneada,
                            onConfirmada = {
                                mesaConfirmadaExitosa = mesaEscaneada
                                com.example.tfi.shared.utils.VibrationHelper.vibrarExito(context)
                                dialogo = TipoDialogo.EXITO to "¡Excelente! Te sentaste en la Mesa N° ${mesaEscaneada.numero}. Ya podés ver la carta y realizar tu comanda."
                            },
                            onNoCoincide = { correcto ->
                                com.example.tfi.shared.utils.VibrationHelper.vibrarError(context)
                                dialogo = TipoDialogo.ERROR to
                                    if (correcto != null) "Esta no es tu mesa. Te asignaron la Mesa N° $correcto. Por favor dirigite hacia ella."
                                    else "Esta no es la mesa que te fue asignada."
                            }
                        )
                    }
                } else {
                    com.example.tfi.shared.utils.VibrationHelper.vibrarError(context)
                    dialogo = TipoDialogo.ERROR to "No se pudo reconocer el código QR."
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
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            BotonVolverAtras(onVolver = onVolver)
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Tu mesa asignada",
                color = MarronOscuro,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = SuperficieCarta,
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (mesaAsignada != null) "¡Mesa Asignada!" else "Aguardando asignación...",
                    color = NaranjaTermacota,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(14.dp))

                Text(
                    text = mesaAsignada?.let { "Te asignaron la Mesa N° ${it.numero}\nCapacidad: ${it.cantidadComensales} personas (${it.tipo.replaceFirstChar { c -> c.uppercase() }})" }
                        ?: "El Mètre te asignará una mesa disponible en unos instantes.",
                    color = MarronOscuro,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    lineHeight = 24.sp
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Al llegar a tu mesa, escaneá el código QR que se encuentra sobre ella para confirmar tu estadía y habilitar la carta y el chat con el mozo.",
                    color = TextoSecundario,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(Modifier.height(28.dp))

                Button(
                    onClick = { mostrarScanner = true },
                    enabled = mesaAsignada != null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BotonPrimario,
                        contentColor = TextoSobreBoton,
                        disabledContainerColor = BeigeTostado,
                        disabledContentColor = TextoSecundario
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.qr),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Escanear QR de la mesa",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        textAlign = TextAlign.Center
                    )
                }

                if (mesaAsignada != null) {
                    val mesaObj = mesaAsignada
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            if (mesaObj != null) {
                                viewModel.confirmarMesaEscaneada(
                                    context = context,
                                    entradaId = miEntrada.id,
                                    mesaEscaneada = mesaObj,
                                    onConfirmada = {
                                        mesaConfirmadaExitosa = mesaObj
                                        com.example.tfi.shared.utils.VibrationHelper.vibrarExito(context)
                                        dialogo = TipoDialogo.EXITO to "¡Excelente! Te sentaste en la Mesa N° ${mesaObj.numero}. Ya podés ver la carta y realizar tu comanda."
                                    },
                                    onNoCoincide = { correcto ->
                                        com.example.tfi.shared.utils.VibrationHelper.vibrarError(context)
                                        dialogo = TipoDialogo.ERROR to "Esta no es tu mesa. Te asignaron la Mesa N° $correcto."
                                    }
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ExitoVerde),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ExitoVerde)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.rapido),
                            contentDescription = null,
                            tint = ExitoVerde,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Simular escaneo de mi mesa (Mesa ${mesaObj?.numero})", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val otraMesa = MesaRepository.getTodas().firstOrNull { it.id != mesaObj?.id }
                                    ?: Mesa(id = "otra", numero = if (mesaObj?.numero == 1) 2 else 1, cantidadComensales = 2, tipo = "estandar", disponibilidad = "libre", codigoQr = "MESA:99")
                                viewModel.confirmarMesaEscaneada(
                                    context = context,
                                    entradaId = miEntrada.id,
                                    mesaEscaneada = otraMesa,
                                    onConfirmada = {
                                        dialogo = TipoDialogo.EXITO to "Confirmada"
                                    },
                                    onNoCoincide = { correcto ->
                                        com.example.tfi.shared.utils.VibrationHelper.vibrarError(context)
                                        dialogo = TipoDialogo.ERROR to
                                            if (correcto != null) "Esta no es tu mesa. Te asignaron la Mesa N° $correcto. Por favor dirigite hacia ella."
                                            else "Esta no es la mesa que te fue asignada."
                                    }
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRojo),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRojo)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.rapido),
                            contentDescription = null,
                            tint = ErrorRojo,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Simular escaneo de otra mesa (validar error)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
