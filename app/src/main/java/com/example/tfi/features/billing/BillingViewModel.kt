package com.example.tfi.features.billing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tfi.core.data.SessionManager
import com.example.tfi.core.data.model.Cuenta
import com.example.tfi.core.data.model.EstadoCuenta
import com.example.tfi.core.data.model.EstadoPedido
import com.example.tfi.core.data.model.Mesa
import com.example.tfi.core.data.model.MontosCuenta
import com.example.tfi.core.data.model.NivelPropina
import com.example.tfi.core.data.model.Pedido
import com.example.tfi.core.data.model.Perfil
import com.example.tfi.features.games.model.ReglasJuegos
import com.example.tfi.core.data.model.calcularMontosCuenta
import com.example.tfi.core.data.repository.CuentaRepository
import com.example.tfi.core.data.repository.JuegosRepository
import com.example.tfi.core.data.repository.PedidoRepository
import com.example.tfi.core.data.repository.WaitlistRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PasoCuenta { CARGANDO, SOLICITAR, PROPINA, DETALLE, ESPERANDO_CONFIRMACION, CONFIRMADA }

data class LineaCuenta(
    val nombre: String,
    val cantidad: Int,
    val precioUnitario: Double,
    val subtotal: Double
)

data class BillingUiState(
    val paso: PasoCuenta = PasoCuenta.CARGANDO,
    val lineas: List<LineaCuenta> = emptyList(),
    val cuenta: Cuenta? = null,
    val montos: MontosCuenta? = null,
    val descuentoPorcentaje: Int = 0,
    val descuentoJuego: String? = null,
    val procesando: Boolean = false,
    val bloqueo: String? = null,
    val error: String? = null
)

class BillingViewModel : ViewModel() {

    private val _estado = MutableStateFlow(BillingUiState())
    val estado: StateFlow<BillingUiState> = _estado.asStateFlow()

    private var estadiaId: String? = null
    private var jobObservacion: Job? = null

    // Solo la estadía actual: un pedido viejo de la misma mesa con el mismo nombre no se cobra de nuevo
    private fun pedidosDeLaEstadia(pedidos: List<Pedido>, estadia: String): List<Pedido> =
        pedidos.filter { it.listaEsperaId == estadia }

    private fun pasoDesdeCuenta(cuenta: Cuenta): PasoCuenta = when (cuenta.estadoEnum) {
        EstadoCuenta.CONFIRMADA -> PasoCuenta.CONFIRMADA
        EstadoCuenta.PAGADA_PENDIENTE -> PasoCuenta.ESPERANDO_CONFIRMACION
        EstadoCuenta.SOLICITADA -> if (cuenta.propinaPorcentaje == null) PasoCuenta.PROPINA else PasoCuenta.DETALLE
    }

    fun cargar(perfil: Perfil, mesa: Mesa) {
        _estado.value = BillingUiState(paso = PasoCuenta.CARGANDO)
        viewModelScope.launch {
            try {
                val estadia = WaitlistRepository.resolverEstadiaId(perfil)
                estadiaId = estadia
                if (estadia == null) {
                    _estado.value = BillingUiState(
                        paso = PasoCuenta.SOLICITAR,
                        bloqueo = "No encontramos tu estadía en el local. Escaneá el QR de tu mesa para continuar."
                    )
                    return@launch
                }

                // El descuento sale de la base: si no se puede leer, no se arma una cuenta sin él
                val descuento = if (perfil.rol == "cliente_registrado") {
                    try {
                        val intentos = JuegosRepository.getIntentosRemotos(estadia)
                        SessionManager.hidratarJuegos(intentos)
                        ReglasJuegos.primerDescuento(intentos)
                    } catch (e: Exception) {
                        _estado.value = BillingUiState(
                            paso = PasoCuenta.SOLICITAR,
                            bloqueo = "No pudimos verificar tus descuentos de los juegos. Revisá tu conexión y volvé a abrir Mi cuenta."
                        )
                        return@launch
                    }
                } else {
                    null
                }

                val pedidos = pedidosDeLaEstadia(PedidoRepository.getPedidosPorMesa(mesa.id), estadia)
                val entregados = pedidos.filter { it.estadoEnum == EstadoPedido.ENTREGADO }
                val sinEntregar = pedidos.filter {
                    it.estadoEnum in listOf(
                        EstadoPedido.PENDIENTE,
                        EstadoPedido.CONFIRMADO,
                        EstadoPedido.EN_PREPARACION,
                        EstadoPedido.LISTO,
                        EstadoPedido.MODIFICADO
                    )
                }

                val lineas = entregados
                    .flatMap { it.items }
                    .groupBy { it.nombre to it.precioUnitario }
                    .map { (clave, grupo) ->
                        LineaCuenta(
                            nombre = clave.first,
                            cantidad = grupo.sumOf { it.cantidad },
                            precioUnitario = clave.second,
                            subtotal = grupo.sumOf { it.subtotal }
                        )
                    }

                val descuentoPorcentaje = descuento?.porcentaje ?: 0
                val cuenta = CuentaRepository.getPorEstadia(estadia)

                if (cuenta != null) {
                    _estado.value = BillingUiState(
                        paso = pasoDesdeCuenta(cuenta),
                        lineas = lineas,
                        cuenta = cuenta,
                        montos = cuenta.montos,
                        descuentoPorcentaje = cuenta.descuentoPorcentaje,
                        descuentoJuego = cuenta.descuentoJuego
                    )
                    iniciarObservacion()
                    return@launch
                }

                val bloqueo = when {
                    sinEntregar.isNotEmpty() -> "Todavía tenés pedidos sin entregar. Podés pedir la cuenta cuando te hayan entregado todo."
                    lineas.isEmpty() -> "Todavía no tenés consumos para incluir en la cuenta."
                    else -> null
                }

                _estado.value = BillingUiState(
                    paso = PasoCuenta.SOLICITAR,
                    lineas = lineas,
                    montos = calcularMontosCuenta(lineas.sumOf { it.subtotal }, descuentoPorcentaje, null),
                    descuentoPorcentaje = descuentoPorcentaje,
                    descuentoJuego = descuento?.juego,
                    bloqueo = bloqueo
                )
            } catch (e: Exception) {
                _estado.value = _estado.value.copy(
                    paso = PasoCuenta.SOLICITAR,
                    bloqueo = "No pudimos cargar tu cuenta: ${e.message}"
                )
            }
        }
    }

    fun solicitarCuenta(perfil: Perfil, mesa: Mesa) {
        val actual = _estado.value
        val estadia = estadiaId
        if (estadia == null || actual.bloqueo != null || actual.lineas.isEmpty()) return
        _estado.value = actual.copy(procesando = true)
        viewModelScope.launch {
            try {
                val montos = calcularMontosCuenta(actual.lineas.sumOf { it.subtotal }, actual.descuentoPorcentaje, null)
                val creada = CuentaRepository.crear(
                    Cuenta(
                        listaEsperaId = estadia,
                        mesaId = mesa.id,
                        numeroMesa = mesa.numero,
                        clienteId = perfil.id.takeIf { perfil.rol == "cliente_registrado" },
                        nombreCliente = perfil.nombreCompleto.trim(),
                        subtotal = montos.subtotal,
                        descuentoJuego = actual.descuentoJuego,
                        descuentoPorcentaje = actual.descuentoPorcentaje,
                        descuentoMonto = montos.descuentoMonto,
                        total = montos.total
                    )
                )
                _estado.value = actual.copy(
                    paso = PasoCuenta.PROPINA,
                    cuenta = creada,
                    montos = creada.montos,
                    procesando = false
                )
            } catch (e: Exception) {
                _estado.value = actual.copy(procesando = false, error = "No pudimos pedir la cuenta: ${e.message}")
            }
        }
    }

    fun procesarQrPropina(contenido: String) {
        val actual = _estado.value
        val cuenta = actual.cuenta ?: return
        val nivel = NivelPropina.desdeQr(contenido)
        if (nivel == null) {
            _estado.value = actual.copy(error = "Ese código QR no corresponde a un nivel de propina. Escaneá uno de los 5 códigos de satisfacción que te muestra el mozo.")
            return
        }
        _estado.value = actual.copy(procesando = true)
        viewModelScope.launch {
            try {
                val montos = calcularMontosCuenta(cuenta.subtotal, cuenta.descuentoPorcentaje, nivel.porcentaje)
                val actualizada = CuentaRepository.registrarPropina(cuenta.id, nivel.porcentaje, montos)
                _estado.value = actual.copy(
                    paso = PasoCuenta.DETALLE,
                    cuenta = actualizada,
                    montos = actualizada.montos,
                    procesando = false
                )
            } catch (e: Exception) {
                _estado.value = actual.copy(procesando = false, error = "No pudimos registrar la propina: ${e.message}")
            }
        }
    }

    fun pagar() {
        val actual = _estado.value
        val cuenta = actual.cuenta ?: return
        if (cuenta.propinaPorcentaje == null) {
            _estado.value = actual.copy(error = "Antes de pagar tenés que escanear el QR de propina.")
            return
        }
        _estado.value = actual.copy(procesando = true)
        viewModelScope.launch {
            try {
                val pagada = CuentaRepository.registrarPago(cuenta.id)
                _estado.value = actual.copy(
                    paso = PasoCuenta.ESPERANDO_CONFIRMACION,
                    cuenta = pagada,
                    montos = pagada.montos,
                    procesando = false
                )
                iniciarObservacion()
            } catch (e: Exception) {
                _estado.value = actual.copy(procesando = false, error = "No pudimos registrar tu pago: ${e.message}")
            }
        }
    }

    fun volverAEscanearPropina() {
        val actual = _estado.value
        if (actual.cuenta?.estadoEnum == EstadoCuenta.SOLICITADA) {
            _estado.value = actual.copy(paso = PasoCuenta.PROPINA)
        }
    }

    private fun iniciarObservacion() {
        jobObservacion?.cancel()
        jobObservacion = viewModelScope.launch {
            while (isActive) {
                val actual = _estado.value
                val cuenta = actual.cuenta
                if (cuenta != null && cuenta.estadoEnum != EstadoCuenta.CONFIRMADA) {
                    try {
                        val remota = CuentaRepository.getPorId(cuenta.id)
                        if (remota != null && remota.estado != cuenta.estado) {
                            _estado.value = _estado.value.copy(
                                paso = pasoDesdeCuenta(remota),
                                cuenta = remota,
                                montos = remota.montos
                            )
                        }
                    } catch (_: Exception) {
                    }
                }
                delay(2500)
            }
        }
    }

    fun detenerObservacion() {
        jobObservacion?.cancel()
        jobObservacion = null
    }

    fun cerrarError() {
        _estado.value = _estado.value.copy(error = null)
    }

    override fun onCleared() {
        detenerObservacion()
        super.onCleared()
    }
}
