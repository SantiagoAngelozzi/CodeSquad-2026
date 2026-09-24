package com.example.tfi.shared.utils

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix

/**
 * Genera códigos QR como Bitmap, en el momento, dentro de la app.
 * Es el complemento "escritor" del lector que ya tenemos con ML Kit
 * (ML Kit solo lee, no genera — por eso usamos ZXing acá).
 *
 * Convención de contenido usada en todo el proyecto (coincide con los
 * QR estáticos ya generados para la demo): "MESA:<numero>".
 */
object QrGenerator {

    fun generar(contenido: String, tamanioPx: Int = 512): Bitmap {
        val bitMatrix: BitMatrix = MultiFormatWriter().encode(
            contenido,
            BarcodeFormat.QR_CODE,
            tamanioPx,
            tamanioPx
        )

        val bitmap = Bitmap.createBitmap(tamanioPx, tamanioPx, Bitmap.Config.RGB_565)
        for (x in 0 until tamanioPx) {
            for (y in 0 until tamanioPx) {
                bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE)
            }
        }
        return bitmap
    }

    /** Contenido estándar del QR de una mesa, usado por toda la app para buscarla. */
    fun contenidoMesa(numero: Int): String = "MESA:$numero"
}