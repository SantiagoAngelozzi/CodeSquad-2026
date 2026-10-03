package com.example.tfi.features.employees.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.tfi.R
import com.example.tfi.core.theme.*
import com.example.tfi.services.camera.CameraHelper
import com.example.tfi.shared.components.*
import com.example.tfi.shared.utils.Validators
import com.example.tfi.shared.utils.VibrationHelper

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.ui.layout.ContentScale

import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tfi.features.employees.EmployeeUiState
import com.example.tfi.features.employees.EmployeeViewModel

private val perfilesEmpleado = listOf("Cocinero", "Cantinero", "Mètre", "Supervisor", "Mozo")

@Composable
fun AddEmployeeScreen(
    onVolver: () -> Unit,
    viewModel: EmployeeViewModel = viewModel()
) {
	val context = LocalContext.current
	val lifecycleOwner = LocalLifecycleOwner.current
	val uiState by viewModel.uiState.collectAsState()
	var nombres by remember { mutableStateOf("") }
	var apellidos by remember { mutableStateOf("") }
	var dni by remember { mutableStateOf("") }
	var cuil by remember { mutableStateOf("") }
	var email by remember { mutableStateOf("") }
	var contrasenia by remember { mutableStateOf("") }
	var perfil by remember { mutableStateOf<String?>(null) }
	var fotoUri by remember { mutableStateOf<Uri?>(null) }
	var mostrarCamara by remember { mutableStateOf(false) }
	var mostrarScanner by remember { mutableStateOf(false) }
	var captura by remember { mutableStateOf<ImageCapture?>(null) }
	var errores by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
	var dialogo by remember { mutableStateOf<Pair<TipoDialogo, String>?>(null) }
	var menuPerfilAbierto by remember { mutableStateOf(false) }

	val permisoCamara = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
		if (concedido) mostrarCamara = true
		else dialogo = TipoDialogo.ERROR to "Necesitás permitir el uso de la cámara para tomar la foto."
	}

	fun abrirCamara() {
		if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
			mostrarCamara = true
		} else {
			permisoCamara.launch(Manifest.permission.CAMERA)
		}
	}

	fun validar(): Boolean {
		val nuevos = buildMap {
			Validators.nombre(nombres, "Los nombres")?.let { put("nombres", it) }
			Validators.nombre(apellidos, "Los apellidos")?.let { put("apellidos", it) }
			Validators.dni(dni)?.let { put("dni", it) }
			Validators.cuil(cuil)?.let { put("cuil", it) }
			Validators.email(email)?.let { put("email", it) }
			Validators.contrasenia(contrasenia)?.let { put("contrasenia", it) }
			if (perfil == null) put("perfil", "Seleccioná un perfil de empleado.")
			if (fotoUri == null) put("foto", "La foto personal es obligatoria.")
		}
		errores = nuevos
		if (nuevos.isNotEmpty()) {
			VibrationHelper.vibrarError(context)
			dialogo = TipoDialogo.ERROR to nuevos.values.first()
			return false
		}
		return true
	}

	LaunchedEffect(uiState) {
		when (val estado = uiState) {
			is EmployeeUiState.Success -> {
				VibrationHelper.vibrarExito(context)
				dialogo = TipoDialogo.EXITO to "¡Empleado registrado con éxito!"
				nombres = ""
				apellidos = ""
				dni = ""
				cuil = ""
				email = ""
				contrasenia = ""
				perfil = null
				fotoUri = null
				viewModel.resetearEstado()
			}
			is EmployeeUiState.Error -> {
				VibrationHelper.vibrarError(context)
				dialogo = TipoDialogo.ERROR to estado.mensaje
				viewModel.resetearEstado()
			}
			else -> Unit
		}
	}

	CompanySpinner(
		visible = uiState is EmployeeUiState.Loading,
		mensaje = "Registrando empleado..."
	)

	CustomDialog(
		visible = dialogo != null,
		tipo = dialogo?.first ?: TipoDialogo.INFORMACION,
		titulo = if (dialogo?.first == TipoDialogo.EXITO) "Empleado registrado" else "Revisá los datos",
		mensaje = dialogo?.second.orEmpty(),
		onAceptar = { dialogo = null }
	)

	if (mostrarScanner) {
		DniQrScannerModal(
			mode = ScanMode.DNI,
			onResult = { resultado ->
				when (resultado) {
					is ScanResult.DniResult -> {
						nombres = resultado.data.nombre.trim()
						apellidos = resultado.data.apellido.trim()
						val dniLimpio = resultado.data.dni.filter(Char::isDigit)
						dni = dniLimpio
						cuil = resultado.data.cuil
							?: Validators.generarCuil(dniLimpio, resultado.data.sexo)
							?: ""
						errores = errores - "nombres" - "apellidos" - "dni" - "cuil"
						VibrationHelper.vibrarExito(context)
						mostrarScanner = false
					}
					ScanResult.UnrecognizedFormat -> {
						VibrationHelper.vibrarError(context)
						dialogo = TipoDialogo.ERROR to "El código escaneado no corresponde a un DNI argentino válido."
						mostrarScanner = false
					}
					else -> Unit
				}
			},
			onDismiss = { mostrarScanner = false }
		)
	}

	if (mostrarCamara) {
		Dialog(
			onDismissRequest = { mostrarCamara = false },
			properties = DialogProperties(usePlatformDefaultWidth = false)
		) {
			Box(Modifier.fillMaxSize().background(MarronOscuro)) {
				AndroidView(
					modifier = Modifier.fillMaxSize(),
					factory = { viewContext ->
						PreviewView(viewContext).also { preview ->
							CameraHelper.bindCamera(
								context = viewContext,
								lifecycleOwner = lifecycleOwner,
								previewView = preview,
								onImageCaptureReady = { captura = it }
							)
						}
					}
				)
				Row(
					modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp),
					horizontalArrangement = Arrangement.spacedBy(12.dp)
				) {
					TextButton(onClick = { mostrarCamara = false }) {
						Text("Cancelar", color = CremaClaro, fontSize = 16.sp)
					}
					CustomButton(
						texto = "Tomar foto",
						modifier = Modifier.width(180.dp),
						habilitado = captura != null,
						onClick = {
							captura?.let { imageCapture ->
								CameraHelper.takePhoto(
									context = context,
									imageCapture = imageCapture,
									onSaved = { uri ->
										fotoUri = uri
										errores = errores - "foto"
										mostrarCamara = false
										VibrationHelper.vibrarExito(context)
									},
									onError = {
										VibrationHelper.vibrarError(context)
										dialogo = TipoDialogo.ERROR to "No se pudo tomar la foto. Intentá nuevamente."
									}
								)
							}
						}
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
			.imePadding()
			.padding(horizontal = 16.dp, vertical = 10.dp),
		verticalArrangement = Arrangement.spacedBy(8.dp)
	) {
		Row(verticalAlignment = Alignment.CenterVertically) {
			BotonVolverAtras(onVolver = onVolver)
			Spacer(Modifier.width(4.dp))
			Text("Agregar empleado", color = MarronOscuro, fontSize = 24.sp, fontWeight = FontWeight.Bold)
		}
		Text("Completá los datos personales y tomá la fotografía.", color = TextoSecundario, fontSize = 14.sp)

		Surface(
			modifier = Modifier
				.fillMaxWidth()
				.weight(1f),
			shape = RoundedCornerShape(14.dp),
			color = SuperficieCarta,
			shadowElevation = 3.dp
		) {
			Column(
				modifier = Modifier
					.fillMaxSize()
					.verticalScroll(rememberScrollState())
					.padding(horizontal = 16.dp, vertical = 14.dp),
				horizontalAlignment = Alignment.CenterHorizontally,
				verticalArrangement = Arrangement.spacedBy(12.dp)
			) {
				// --- Cuadro de foto del empleado agrandado y centrado (140x140 dp) ---
				Column(
					horizontalAlignment = Alignment.CenterHorizontally,
					verticalArrangement = Arrangement.spacedBy(6.dp)
				) {
					Box(
						modifier = Modifier
							.size(140.dp)
							.clip(RoundedCornerShape(16.dp))
							.background(if (fotoUri != null) SuperficieCartaOscura else SuperficieCartaOscura.copy(alpha = 0.6f))
							.border(
								width = 2.dp,
								color = when {
									errores.containsKey("foto") -> ErrorRojo
									fotoUri != null -> NaranjaTermacota
									else -> BeigeTostado
								},
								shape = RoundedCornerShape(16.dp)
							)
							.clickable { abrirCamara() },
						contentAlignment = Alignment.Center
					) {
						if (fotoUri != null) {
							val bitmap = remember(fotoUri) {
								context.contentResolver.openInputStream(fotoUri!!)?.use(BitmapFactory::decodeStream)
							}
							if (bitmap != null) {
								Image(
									bitmap = bitmap.asImageBitmap(),
									contentDescription = "Foto personal del empleado",
									modifier = Modifier.fillMaxSize(),
									contentScale = ContentScale.Crop
								)
							}
						} else {
							Column(
								horizontalAlignment = Alignment.CenterHorizontally,
								verticalArrangement = Arrangement.Center,
								modifier = Modifier.padding(8.dp)
							) {
								Icon(
									imageVector = Icons.Default.AddAPhoto,
									contentDescription = "Tomar foto",
									tint = NaranjaTermacota,
									modifier = Modifier.size(40.dp)
								)
								Spacer(Modifier.height(6.dp))
								Text(
									text = "Tomar foto",
									color = MarronOscuro,
									fontSize = 13.sp,
									fontWeight = FontWeight.Bold
								)
							}
						}
					}

					Text(
						text = if (fotoUri == null) "Foto personal obligatoria" else "Tocar para cambiar foto",
						color = if (errores.containsKey("foto")) ErrorRojo else TextoSecundario,
						fontSize = 12.sp,
						fontWeight = FontWeight.Medium
					)
				}

				// --- Formulario condensado en pares de campos ---
				Row(
					modifier = Modifier.fillMaxWidth(),
					horizontalArrangement = Arrangement.spacedBy(8.dp)
				) {
					CustomTextField(
						valor = nombres,
						onValorCambia = { nombres = it; errores = errores - "nombres" },
						etiqueta = "Nombres",
						mensajeError = errores["nombres"],
						longitudMaxima = 60,
						modifier = Modifier.weight(1f)
					)
					CustomTextField(
						valor = apellidos,
						onValorCambia = { apellidos = it; errores = errores - "apellidos" },
						etiqueta = "Apellidos",
						mensajeError = errores["apellidos"],
						longitudMaxima = 60,
						modifier = Modifier.weight(1f)
					)
				}

				Row(
					modifier = Modifier.fillMaxWidth(),
					horizontalArrangement = Arrangement.spacedBy(8.dp)
				) {
					CustomTextField(
						valor = dni,
						onValorCambia = { nuevoDni ->
							val filtrado = nuevoDni.filter(Char::isDigit)
							dni = filtrado
							errores = errores - "dni"
							if (cuil.isBlank() && filtrado.length in 7..8) {
								Validators.generarCuil(filtrado)?.let {
									cuil = it
									errores = errores - "cuil"
								}
							}
						},
						etiqueta = "DNI",
						mensajeError = errores["dni"],
						soloNumeros = true,
						longitudMaxima = 8,
						modifier = Modifier.weight(1f)
					)
					CustomTextField(
						valor = cuil,
						onValorCambia = { nuevoCuil ->
							val filtrado = nuevoCuil.filter(Char::isDigit)
							if (filtrado.length == 10 && nuevoCuil.length > cuil.length) {
								val dv = Validators.calcularDigitoVerificador(filtrado)
								cuil = if (dv != null) filtrado + dv else filtrado
							} else {
								cuil = filtrado
							}
							errores = errores - "cuil"
						},
						etiqueta = "CUIL (11 dígitos)",
						mensajeError = errores["cuil"],
						soloNumeros = true,
						longitudMaxima = 11,
						modifier = Modifier.weight(1f)
					)
				}

				OutlinedButton(
					onClick = { mostrarScanner = true },
					modifier = Modifier
						.fillMaxWidth()
						.height(44.dp),
					shape = RoundedCornerShape(10.dp),
					colors = ButtonDefaults.outlinedButtonColors(
						contentColor = NaranjaTermacota.copy(alpha = 0.70f)
					),
					border = androidx.compose.foundation.BorderStroke(1.dp, NaranjaTermacota.copy(alpha = 0.45f))
				) {
					Icon(
						painter = painterResource(id = R.drawable.camera_outline),
						contentDescription = null,
						modifier = Modifier.size(16.dp),
						tint = NaranjaTermacota.copy(alpha = 0.70f)
					)
					Spacer(Modifier.width(6.dp))
					Text(
						text = "Autocompletar con DNI (usa la cámara)",
						fontWeight = FontWeight.SemiBold,
						fontSize = 13.sp,
						color = NaranjaTermacota.copy(alpha = 0.70f)
					)
				}

				CustomTextField(
					valor = email,
					onValorCambia = { email = it; errores = errores - "email" },
					etiqueta = "Correo electrónico",
					mensajeError = errores["email"],
					iconoRes = R.drawable.mail,
					modifier = Modifier.fillMaxWidth()
				)

				CustomTextField(
					valor = contrasenia,
					onValorCambia = { contrasenia = it; errores = errores - "contrasenia" },
					etiqueta = "Contraseña",
					mensajeError = errores["contrasenia"],
					iconoRes = R.drawable.lock,
					esContrasenia = true,
					accionTeclado = ImeAction.Done,
					modifier = Modifier.fillMaxWidth()
				)

				// Selector de perfil
				Box(modifier = Modifier.fillMaxWidth()) {
					Row(
						modifier = Modifier
							.fillMaxWidth()
							.clip(RoundedCornerShape(12.dp))
							.background(SuperficieCarta)
							.border(1.dp, if (errores.containsKey("perfil")) ErrorRojo else BeigeTostado, RoundedCornerShape(12.dp))
							.clickable { menuPerfilAbierto = true }
							.padding(horizontal = 16.dp, vertical = 14.dp),
						verticalAlignment = Alignment.CenterVertically
					) {
						Text(
							text = perfil ?: "Seleccionar tipo de perfil",
							color = if (perfil == null) TextoSecundario else MarronOscuro,
							modifier = Modifier.weight(1f),
							fontSize = 15.sp
						)
						Text(if (menuPerfilAbierto) "▲" else "▼", color = NaranjaTermacota, fontSize = 14.sp)
					}
					DropdownMenu(
						expanded = menuPerfilAbierto,
						onDismissRequest = { menuPerfilAbierto = false },
						modifier = Modifier
							.fillMaxWidth()
							.background(SuperficieCarta)
							.border(1.dp, BeigeTostado, RoundedCornerShape(10.dp)),
						containerColor = SuperficieCarta,
						shape = RoundedCornerShape(10.dp)
					) {
						perfilesEmpleado.forEach { opcion ->
							DropdownMenuItem(
								text = { Text(opcion, color = MarronOscuro, fontWeight = FontWeight.Medium, fontSize = 15.sp) },
								colors = MenuDefaults.itemColors(textColor = MarronOscuro, trailingIconColor = NaranjaTermacota),
								onClick = {
									perfil = opcion
									errores = errores - "perfil"
									menuPerfilAbierto = false
								}
							)
						}
					}
				}
				errores["perfil"]?.let { Text(it, color = ErrorRojo, fontSize = 12.sp) }

				Spacer(Modifier.height(4.dp))

				CustomButton(
					texto = "Agregar empleado",
					modifier = Modifier
						.fillMaxWidth()
						.height(48.dp),
					habilitado = uiState !is EmployeeUiState.Loading,
					onClick = {
						if (validar()) {
							viewModel.crearEmpleado(
								nombres = nombres,
								apellidos = apellidos,
								dni = dni,
								cuil = cuil,
								email = email,
								rol = perfil ?: "Mozo",
								fotoUrl = fotoUri?.toString()
							)
						}
					}
				)
			}
		}
	}
}
