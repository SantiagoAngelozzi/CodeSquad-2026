package com.example.tfi.shared.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix

/**
 * Genera códigos QR como Bitmap, en el momento, dentro de la app.
 * Es el complemento "escritor" del lector que ya tenemos con ML Kit.
 *
 * Convención de contenido usada en todo el proyecto: "MESA:<numero>".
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

    /** Guarda el bitmap del QR generado en la galería o almacenamiento del dispositivo. */
    fun guardarQrEnGaleria(context: Context, bitmap: Bitmap, nombreArchivo: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, "$nombreArchivo.png")
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/SaboresRestaurante")
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                    }
                    true
                } else false
            } else {
                val imagesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).toString() + "/SaboresRestaurante"
                val file = java.io.File(imagesDir)
                if (!file.exists()) file.mkdirs()
                val image = java.io.File(imagesDir, "$nombreArchivo.png")
                java.io.FileOutputStream(image).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                true
            }
        } catch (e: Exception) {
            android.util.Log.e("QrGenerator", "Error guardando QR: ${e.message}")
            false
        }
    }
}