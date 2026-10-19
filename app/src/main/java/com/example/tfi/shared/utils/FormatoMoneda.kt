package com.example.tfi.shared.utils

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object FormatoMoneda {

    private val simbolos = DecimalFormatSymbols(Locale("es", "AR")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    fun formatear(monto: Double): String =
        "$ " + DecimalFormat("#,##0.00", simbolos).format(monto)
}
