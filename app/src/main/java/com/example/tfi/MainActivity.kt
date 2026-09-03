package com.example.tfi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.core.theme.*
import com.example.tfi.debug.SupabaseDebugScreen
import com.example.tfi.features.auth.ui.SplashScreen
import com.example.tfi.features.auth.ui.components.QuickAccessBar
import com.example.tfi.shared.components.*
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SaboresTheme {
                // Estado: "splash" → "app"
                var splashTerminada by remember { mutableStateOf(false) }

                if (!splashTerminada) {
                    SplashScreen(onSplashFinished = { splashTerminada = true })
                } else {
                    var mostrarDebug by remember { mutableStateOf(false) }
                    if (mostrarDebug) {
                        Column {
                            CustomButton(
                                texto = "← Volver al Design System",
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 48.dp),
                                onClick = { mostrarDebug = false }
                            )
                            SupabaseDebugScreen()
                        }
                    } else {
                        PantallaPreviewDesignSystem(onAbrirDebug = { mostrarDebug = true })
                    }
                }
            }
        }
    }
}


@Composable
fun PantallaPreviewDesignSystem(onAbrirDebug: () -> Unit = {}) {
    // Estados para controlar el spinner y el diálogo de demo
    var mostrarSpinner by remember { mutableStateOf(false) }
    var mostrarDialogoError by remember { mutableStateOf(false) }
    var mostrarDialogoExito by remember { mutableStateOf(false) }
    var perfilSeleccionado by remember { mutableStateOf("Ninguno") }

    // Auto-cierra el spinner después de 3 segundos
    LaunchedEffect(mostrarSpinner) {
        if (mostrarSpinner) {
            delay(3000L)
            mostrarSpinner = false
        }
    }

    CompanySpinner(
        visible = mostrarSpinner,
        mensaje = "Iniciando sesión...",
        onDismissRequest = { mostrarSpinner = false },
    )

    CustomDialog(
        visible = mostrarDialogoError,
        tipo = TipoDialogo.ERROR,
        titulo = "Error de validación",
        mensaje = "El correo electrónico ingresado no tiene un formato válido. Por favor, revisá el dato.",
        onAceptar = { mostrarDialogoError = false }
    )

    CustomDialog(
        visible = mostrarDialogoExito,
        tipo = TipoDialogo.EXITO,
        titulo = "¡Registro exitoso!",
        mensaje = "El empleado fue agregado correctamente al sistema.",
        onAceptar = { mostrarDialogoExito = false }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Título de la pantalla demo
        Text(
            text = "Design System – TFI 2026",
            color = MarronOscuro,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold
        )

        HorizontalDivider(color = BeigeTostado)

        // --- Spinner ---
        SeccionDemo(titulo = "Spinner de carga") {
            CompanySpinnerInline(mensaje = "Esto aparece en operaciones asíncronas")
        }

        HorizontalDivider(color = BeigeTostado)

        // --- Botones de prueba para diálogos ---
        SeccionDemo(titulo = "Diálogos personalizados") {
            CustomButton(
                texto = "Ver Spinner completo (3s)",
                onClick = {
                    mostrarSpinner = true
                    // Auto-cierra después de 3 segundos en demo
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            CustomButton(
                texto = "Mostrar error (vibra!)",
                onClick = { mostrarDialogoError = true }
            )
            Spacer(modifier = Modifier.height(8.dp))
            CustomButton(
                texto = "Mostrar éxito",
                onClick = { mostrarDialogoExito = true }
            )
        }

        HorizontalDivider(color = BeigeTostado)

        // --- Acceso rápido ---
        SeccionDemo(titulo = "Botones de ingreso rápido") {
            QuickAccessBar(
                onPerfilSeleccionado = { email, _ ->
                    perfilSeleccionado = email
                }
            )
            if (perfilSeleccionado != "Ninguno") {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "✓ Seleccionado: $perfilSeleccionado",
                    color = ExitoVerde,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        HorizontalDivider(color = BeigeTostado)

        // --- Debug Supabase ---
        SeccionDemo(titulo = "Integración Supabase") {
            CustomButton(
                texto = "🔌 Abrir panel de debug",
                onClick = onAbrirDebug
            )
        }
    }
}

@Composable
private fun SeccionDemo(titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = titulo,
            color = TextoSecundario,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        contenido()
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF4E2CD)
@Composable
fun PreviewDesignSystem() {
    SaboresTheme {
        PantallaPreviewDesignSystem()
    }
}