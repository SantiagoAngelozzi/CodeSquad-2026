package com.example.tfi.core.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class EstadoCuenta(val value: String) {
    SOLICITADA("solicitada"),
    PAGADA_PENDIENTE("pagada_pendiente"),
    CONFIRMADA("confirmada");

    companion object {
        fun fromValue(value: String): EstadoCuenta =
            entries.firstOrNull { it.value == value } ?: SOLICITADA
    }
}

enum class NivelPropina(val porcentaje: Int, val etiqueta: String) {
    EXCELENTE(20, "Excelente"),
    MUY_BUENO(15, "Muy bueno"),
    BUENO(10, "Bueno"),
    REGULAR(5, "Regular"),
    MALO(0, "Malo");

    companion object {
        fun desdePorcentaje(porcentaje: Int?): NivelPropina? =
            entries.firstOrNull { it.porcentaje == porcentaje }

        fun desdeQr(contenido: String): NivelPropina? {
            val limpio = contenido.trim().uppercase()
            if (!limpio.startsWith("PROPINA")) return null
            val numero = limpio.removePrefix("PROPINA").trimStart(':', '-', '_', ' ').removeSuffix("%").trim().toIntOrNull()
            return desdePorcentaje(numero)
        }
    }
}

data class MontosCuenta(
    val subtotal: Double,
    val descuentoMonto: Double,
    val base: Double,
    val propinaMonto: Double,
    val total: Double
)

fun redondearMonto(valor: Double): Double = Math.round(valor * 100.0) / 100.0

fun calcularMontosCuenta(subtotal: Double, descuentoPorcentaje: Int, propinaPorcentaje: Int?): MontosCuenta {
    val descuento = redondearMonto(subtotal * descuentoPorcentaje / 100.0)
    val base = redondearMonto(subtotal - descuento)
    val propina = redondearMonto(base * (propinaPorcentaje ?: 0) / 100.0)
    return MontosCuenta(
        subtotal = redondearMonto(subtotal),
        descuentoMonto = descuento,
        base = base,
        propinaMonto = propina,
        total = redondearMonto(base + propina)
    )
}

@Serializable
data class Cuenta(
    val id: String = java.util.UUID.randomUUID().toString(),
    @SerialName("lista_espera_id") val listaEsperaId: String? = null,
    @SerialName("mesa_id") val mesaId: String,
    @SerialName("numero_mesa") val numeroMesa: Int,
    @SerialName("cliente_id") val clienteId: String? = null,
    @SerialName("nombre_cliente") val nombreCliente: String,
    val subtotal: Double = 0.0,
    @SerialName("descuento_juego") val descuentoJuego: String? = null,
    @SerialName("descuento_porcentaje") val descuentoPorcentaje: Int = 0,
    @SerialName("descuento_monto") val descuentoMonto: Double = 0.0,
    @SerialName("propina_porcentaje") val propinaPorcentaje: Int? = null,
    @SerialName("propina_monto") val propinaMonto: Double = 0.0,
    val total: Double = 0.0,
    val estado: String = EstadoCuenta.SOLICITADA.value,
    @SerialName("mozo_id") val mozoId: String? = null,
    @SerialName("creado_en") val creadoEn: String? = null,
    @SerialName("pagada_en") val pagadaEn: String? = null,
    @SerialName("confirmada_en") val confirmadaEn: String? = null
) {
    val estadoEnum: EstadoCuenta get() = EstadoCuenta.fromValue(estado)
    val nivelPropina: NivelPropina? get() = NivelPropina.desdePorcentaje(propinaPorcentaje)
    val montos: MontosCuenta
        get() = MontosCuenta(
            subtotal = subtotal,
            descuentoMonto = descuentoMonto,
            base = redondearMonto(subtotal - descuentoMonto),
            propinaMonto = propinaMonto,
            total = total
        )
}
