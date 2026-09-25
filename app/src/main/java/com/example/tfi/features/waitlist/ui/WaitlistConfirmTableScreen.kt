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
                                dialogo = TipoDialogo.EXITO to "¡Excelente! Te sentaste en la Mesa N° ${mesaEscaneada.numero}. Ya podés ver la carta y realizar tu comanda."
                            },
                            onNoCoincide = { correcto ->
                                dialogo = TipoDialogo.ERROR to
                                    if (correcto != null) "Esta no es tu mesa. Te asignaron la Mesa N° $correcto. Por favor dirigite hacia ella."
                                    else "Esta no es la mesa que te fue asignada."
                            }
                        )
                    }
                } else {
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

                CustomButton(
                    texto = "Escanear QR de la mesa",
                    habilitado = mesaAsignada != null,
                    onClick = { mostrarScanner = true }
                )
            }
        }
    }
}
