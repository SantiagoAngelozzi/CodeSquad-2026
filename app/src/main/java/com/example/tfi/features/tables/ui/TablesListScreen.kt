package com.example.tfi.features.tables.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.model.EstadoMesa
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.theme.*
import com.example.tfi.features.tables.TableUiState
import com.example.tfi.features.tables.TableViewModel
import com.example.tfi.shared.components.BotonVolverAtras
import com.example.tfi.shared.components.CustomButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun TablesListScreen(
    onVolver: () -> Unit,
    viewModel: TableViewModel = viewModel()
) {
    val mesas by viewModel.mesas.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    // Sincronización en tiempo real con otros dispositivos cada 2.5 segundos
    DisposableEffect(Unit) {
        val job = scope.launch {
            while (isActive) {
                delay(2500)
                viewModel.cargarMesasSilencioso()
            }
        }
        onDispose { job.cancel() }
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
            Spacer(Modifier.width(4.dp))
            Text("Mesas del salón", color = MarronOscuro, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        if (uiState is TableUiState.Loading) {
            CompanySpinnerRow()
        }

        if (mesas.isEmpty() && uiState !is TableUiState.Loading) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Todavía no hay mesas cargadas.",
                    color = TextoSecundario,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(mesas, key = { it.id }) { mesa ->
                    TarjetaMesa(
                        mesa = mesa,
                        onCambiarDisponibilidad = {
                            if (mesa.estaLibre) viewModel.ocuparMesa(mesa.id)
                            else viewModel.liberarMesa(mesa.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaMesa(mesa: Mesa, onCambiarDisponibilidad: () -> Unit) {
    val (colorEstado, textoEstado) = when (mesa.estadoEnum) {
        EstadoMesa.LIBRE -> ExitoVerde to "Libre"
        EstadoMesa.OCUPADA -> ErrorRojo to "Ocupada"
        EstadoMesa.RESERVADA -> NaranjaTermacota to "Reservada"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SuperficieCarta,
        border = androidx.compose.foundation.BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.6f)),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Mesa ${mesa.numero}",
                    color = MarronOscuro,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${mesa.cantidadComensales} comensales · ${mesa.tipoEnum.name.lowercase().replace('_', ' ')}",
                    color = TextoSecundario,
                    fontSize = 14.sp
                )
                Text(
                    text = textoEstado,
                    color = colorEstado,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            CustomButton(
                texto = if (mesa.estaLibre) "Ocupar" else "Liberar",
                modifier = Modifier.width(115.dp).height(44.dp),
                onClick = onCambiarDisponibilidad
            )
        }
    }
}

@Composable
private fun CompanySpinnerRow() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        com.example.tfi.shared.components.CompanySpinnerInline(mensaje = "Cargando mesas...")
    }
}