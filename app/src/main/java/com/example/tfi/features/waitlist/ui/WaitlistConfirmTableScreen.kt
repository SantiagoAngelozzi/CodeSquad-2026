package com.example.tfi.features.waitlist.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.model.ListaEspera
import com.example.tfi.core.data.repository.MesaRepository
import com.example.tfi.core.theme.*
import com.example.tfi.features.waitlist.WaitlistViewModel
import com.example.tfi.shared.components.*
import kotlinx.coroutines.launch

/**
 * Punto 10 (lado cliente): una vez que el metre le asignó una mesa,
 * el cliente tiene que escanear el QR de ESA mesa específica para
 * confirmar. Si escanea otra mesa, se rechaza y se le indica cuál es
 * la correcta.
 */
@Composable
fun WaitlistConfirmTableScreen(
    miEntrada: ListaEspera,
    onMesaConfirmada: () -> Unit,
    onVolver: () -> Unit,
    viewModel: WaitlistViewModel = viewModel()
) {
    var numeroAsignado by remember { mutableStateOf<Int?>(null) }
    var mostrarScanner by remember { mutableStateOf(false) }
    var dialogo by remember { mutableStateOf<Pair<TipoDialogo, String>?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(miEntrada.mesaId) {
        miEntrada.mesaId?.let { id -> numeroAsignado = MesaRepository.getPorId(id)?.numero }
    }

    CustomDialog(
        visible = dialogo != null,
        tipo = dialogo?.first ?: TipoDialogo.INFORMACION,
        titulo = if (dialogo?.first == TipoDialogo.EXITO) "¡Mesa confirmada!" else "No es tu mesa",
        mensaje = dialogo?.second.orEmpty(),
        onAceptar = {
            val fueExito = dialogo?.first == TipoDialogo.EXITO
            dialogo = null
            if (fueExito) onMesaConfirmada()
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
                            dialogo = TipoDialogo.ERROR to "Ese código no corresponde a ninguna mesa."
                            return@launch
                        }
                        viewModel.confirmarMesaEscaneada(
                            entradaId = miEntrada.id,
                            mesaEscaneada = mesaEscaneada,
                            onConfirmada = { dialogo = TipoDialogo.EXITO to "¡Perfecto! Ya podés ver el menú y hacer tu pedido." },
                            onNoCoincide = { correcto ->
                                dialogo = TipoDialogo.ERROR to
                                    if (correcto != null) "Esta no es tu mesa. Tu mesa asignada es la N° $correcto."
                                    else "Esta no es tu mesa asignada."
                            }
                        )
                    }
                } else {
                    dialogo = TipoDialogo.ERROR to "No se reconoció el código escaneado."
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
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onVolver, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text("Volver") }
            Spacer(Modifier.width(4.dp))
            Text("Tu mesa", color = MarronOscuro, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = SuperficieCarta,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    numeroAsignado?.let { "Te asignaron la mesa N° $it" } ?: "Esperando que te asignen una mesa...",
                    color = MarronOscuro,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Escaneá el QR de esa mesa para confirmar y empezar a pedir.",
                    color = TextoSecundario,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(20.dp))
                CustomButton(
                    texto = "Escanear QR de la mesa",
                    modifier = Modifier.height(44.dp),
                    habilitado = numeroAsignado != null,
                    onClick = { mostrarScanner = true }
                )
            }
        }
    }
}