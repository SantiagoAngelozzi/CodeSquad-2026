package com.example.tfi.features.games.model

import com.example.tfi.core.data.model.IntentoJuego

sealed class AccesoJuego {
    data class Permitido(val libre: Boolean) : AccesoJuego()
    data class Bloqueado(val titulo: String, val mensaje: String) : AccesoJuego()
}

/** Datos de la estadía que definen si el cliente puede jugar y si la partida suma descuento */
data class HabilitacionJuegos(
    val tieneEstadia: Boolean = false,
    val pedidoConfirmado: Boolean = false,
    val cuentaPedida: Boolean = false
)

object ReglasJuegos {

    /** El descuento es el del primer intento ganado de la estadía (no acumulativo) */
    fun primerDescuento(intentos: List<IntentoJuego>): DescuentoJuego? =
        intentos.sortedBy { it.creadoEn ?: "" }
            .firstOrNull { it.gano && it.porcentaje > 0 }
            ?.let { DescuentoJuego(it.juego, it.porcentaje) }

    fun evaluarAcceso(
        esAnonimo: Boolean,
        habilitacion: HabilitacionJuegos,
        beneficioObtenido: Boolean,
        yaJugo: Boolean
    ): AccesoJuego = when {
        esAnonimo -> AccesoJuego.Bloqueado(
            "Acceso restringido",
            "Los juegos con descuento son exclusivos para clientes registrados. Los clientes anónimos no pueden participar."
        )
        !habilitacion.tieneEstadia || !habilitacion.pedidoConfirmado -> AccesoJuego.Bloqueado(
            "Juegos todavía no habilitados",
            "Los juegos se habilitan cuando tenés una mesa asignada y el mozo confirmó tu pedido."
        )
        beneficioObtenido -> AccesoJuego.Permitido(libre = true)
        habilitacion.cuentaPedida -> AccesoJuego.Bloqueado(
            "Ya pediste la cuenta",
            "Con la cuenta pedida ya no se pueden ganar descuentos."
        )
        yaJugo -> AccesoJuego.Bloqueado(
            "Ya participaste",
            "Solo se permite un intento por juego hasta obtener el descuento. Probá con otro juego."
        )
        else -> AccesoJuego.Permitido(libre = false)
    }
}
