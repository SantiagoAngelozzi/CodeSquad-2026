package com.example.tfi.features.waitlist.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.core.data.model.ListaEspera
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.data.repository.MesaRepository
import com.example.tfi.core.theme.*
import com.example.tfi.features.waitlist.WaitlistUiState
import com.example.tfi.features.waitlist.WaitlistViewModel
import com.example.tfi.shared.components.*
import kotlinx.coroutines.launch

@Composable
fun WaitlistManageScreen(
    onVolver: () -> Unit,
    viewModel: WaitlistViewModel = viewModel()
) {
    val lista by viewModel.lista.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    var mesasLibres by remember { mutableStateOf<List<Mesa>>(emptyList()) }
    var entradaParaAsignar by remember { mutableStateOf<ListaEspera?>(null) }
    var dialogo by remember { mutableStateOf<Pair<TipoDialogo, String>?>(null) }

    LaunchedEffect(Unit) { viewModel.cargarListaEspera() }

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

    CompanySpinner(visible = uiState is WaitlistUiState.Loading, mensaje = "Procesando...")

    CustomDialog(
        visible = dialogo != null,
        tipo = dialogo?.first ?: TipoDialogo.INFORMACION,
        titulo = "Lista de espera",
        mensaje = dialogo?.second.orEmpty(),
        onAceptar = { dialogo = null }
    )

    entradaParaAsignar?.let { entrada ->
        Dialog(onDismissRequest = { entradaParaAsignar = null }) {
            Surface(shape = RoundedCornerShape(14.dp), color = SuperficieCarta) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Asignar mesa a ${entrada.nombre}", color = MarronOscuro, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    if (mesasLibres.isEmpty()) {
                        Text("No hay mesas libres en este momento.", color = TextoSecundario, fontSize = 13.sp)
                    }
                    mesasLibres.forEach { mesa ->
                        CustomButton(
                            texto = "Mesa ${mesa.numero} (${mesa.cantidadComensales} comensales)",
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            onClick = {
                                viewModel.asignarMesa(entrada.id, mesa)
                                entradaParaAsignar = null
                            }
                        )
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onVolver, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text("Volver") }
            Spacer(Modifier.width(4.dp))
            Text("Lista de espera", color = MarronOscuro, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        if (lista.isEmpty()) {
            Text("Nadie esperando por ahora.", color = TextoSecundario, fontSize = 14.sp)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(lista, key = { it.id }) { entrada ->
                TarjetaEspera(
                    entrada = entrada,
                    onEliminar = { viewModel.eliminarDeLista(entrada.id) },
                    onAsignarMesa = {
                        scope.launch {
                            mesasLibres = MesaRepository.getLibres()
                            entradaParaAsignar = entrada
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun TarjetaEspera(
    entrada: ListaEspera,
    onEliminar: () -> Unit,
    onAsignarMesa: () -> Unit
) {
    // Nota: entrada.fotoUrl va a estar en null hasta que se implemente
    // la subida a Supabase Storage (ver TODO en WaitlistJoinScreen).
    // Mientras tanto se muestra un círculo con la inicial del nombre.
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = SuperficieCarta,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(48.dp).clip(CircleShape).background(BeigeTostado),
                contentAlignment = Alignment.Center
            ) {
                Text(entrada.nombre.take(1).uppercase(), color = MarronOscuro, fontWeight = FontWeight.Bold)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(entrada.nombre, color = MarronOscuro, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    if (entrada.esAnonimo) "Cliente anónimo" else "Cliente registrado",
                    color = TextoSecundario,
                    fontSize = 12.sp
                )
            }

            TextButton(onClick = onEliminar) {
                Text("Quitar", color = ErrorRojo, fontSize = 13.sp)
            }

            CustomButton(
                texto = "Asignar mesa",
                modifier = Modifier.width(120.dp).height(38.dp),
                onClick = onAsignarMesa
            )
        }
    }
}