package com.example.tfi.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.core.data.repository.BebidaRepository
import com.example.tfi.core.data.repository.MesaRepository
import com.example.tfi.core.data.repository.PerfilRepository
import com.example.tfi.core.data.repository.PlatoRepository
import com.example.tfi.core.theme.*
import com.example.tfi.shared.components.CustomButton
import kotlinx.coroutines.launch

/**
 * Pantalla de diagnóstico temporal para verificar la integración con Supabase.
 * SOLO PARA DESARROLLO — eliminar o condicionarla con BuildConfig.DEBUG antes de release.
 */
@Composable
fun SupabaseDebugScreen() {
    val scope = rememberCoroutineScope()
    var resultado by remember { mutableStateOf("Presioná el botón para testear la conexión.") }
    var cargando by remember { mutableStateOf(false) }
    var exito by remember { mutableStateOf<Boolean?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "🔌 Debug – Supabase",
            color = MarronOscuro,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Verifica la conexión con la API y carga datos reales de la BD.",
            color = TextoSecundario,
            fontSize = 13.sp
        )

        HorizontalDivider(color = BeigeTostado)

        if (cargando) {
            CircularProgressIndicator(color = NaranjaTermacota)
            Text("Conectando con Supabase...", color = TextoSecundario, fontSize = 13.sp)
        } else {
            CustomButton(
                texto = "🚀 Testear conexión",
                onClick = {
                    cargando = true
                    exito = null
                    scope.launch {
                        val sb = StringBuilder()
                        var todoOk = true

                        try {
                            val perfiles = PerfilRepository.getEmpleados() + PerfilRepository.getClientes()
                            sb.appendLine("✅ PERFILES (${perfiles.size} registros)")
                            perfiles.forEach { p ->
                                sb.appendLine("   • ${p.nombreCompleto} [${p.rol}]")
                            }
                        } catch (e: Exception) {
                            sb.appendLine("❌ PERFILES: ${e.message}")
                            todoOk = false
                        }

                        sb.appendLine()

                        try {
                            val platos = PlatoRepository.getTodos()
                            sb.appendLine("✅ PLATOS (${platos.size} registros)")
                            platos.forEach { p ->
                                sb.appendLine("   • ${p.nombre} — ${"%.0f".format(p.precio)}")
                            }
                        } catch (e: Exception) {
                            sb.appendLine("❌ PLATOS: ${e.message}")
                            todoOk = false
                        }

                        sb.appendLine()

                        try {
                            val bebidas = BebidaRepository.getTodas()
                            sb.appendLine("✅ BEBIDAS (${bebidas.size} registros)")
                            bebidas.forEach { b ->
                                sb.appendLine("   • ${b.nombre} — ${"%.0f".format(b.precio)}")
                            }
                        } catch (e: Exception) {
                            sb.appendLine("❌ BEBIDAS: ${e.message}")
                            todoOk = false
                        }

                        sb.appendLine()

                        try {
                            val mesas = MesaRepository.getTodas()
                            sb.appendLine("✅ MESAS (${mesas.size} registros)")
                            mesas.forEach { m ->
                                sb.appendLine("   • Mesa ${m.numero} [${m.tipo}] — ${m.disponibilidad}")
                            }
                        } catch (e: Exception) {
                            sb.appendLine("❌ MESAS: ${e.message}")
                            todoOk = false
                        }

                        resultado = sb.toString()
                        exito = todoOk
                        cargando = false
                    }
                }
            )
        }

        // Cuadro de resultados
        if (resultado.isNotBlank() && resultado != "Presioná el botón para testear la conexión.") {
            val borderColor = when (exito) {
                true  -> Color(0xFF4CAF50)
                false -> Color(0xFFE53935)
                null  -> BeigeTostado
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
                    .background(Color(0xFFFFF8F0), RoundedCornerShape(12.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = resultado,
                    color = MarronOscuro,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 18.sp
                )
            }
        } else {
            Text(resultado, color = TextoSecundario, fontSize = 13.sp)
        }
    }
}
