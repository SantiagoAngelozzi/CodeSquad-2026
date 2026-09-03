package com.example.tfi.services.camera

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.common.util.concurrent.ListenableFuture

/**
 * Utilidad compartida de CameraX.
 *
 * La usa el módulo de QR/DNI (con ImageAnalysis + ML Kit) y también sirve
 * para los formularios que piden foto tomada directamente del dispositivo
 * (empleado, cliente, plato, bebida, mesa) — la foto NUNCA debe salir de
 * la galería para empleados/clientes, según el enunciado.
 */
 
object CameraHelper {

    /**
     * Inicializa CameraX y conecta preview + (opcional) análisis de imagen
     * + (opcional) captura de foto sobre el PreviewView dado.
     *
     * @param analyzer si se pasa, se agrega como caso de uso ImageAnalysis
     *   (lo usa el scanner de QR/DNI para leer cada frame).
     */
    fun bindCamera(
        context: Context,
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        analyzer: ImageAnalysis.Analyzer? = null,
        onImageCaptureReady: (ImageCapture) -> Unit = {}
    ) {
        val cameraProviderFuture: ListenableFuture<ProcessCameraProvider> =
            ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }

            val imageCapture = ImageCapture.Builder().build()

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            cameraProvider.unbindAll()

            val useCases = mutableListOf<androidx.camera.core.UseCase>(preview, imageCapture)

            if (analyzer != null) {
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { it.setAnalyzer(ContextCompat.getMainExecutor(context), analyzer) }
                useCases.add(imageAnalysis)
            }

            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                *useCases.toTypedArray()
            )

            onImageCaptureReady(imageCapture)
        }, ContextCompat.getMainExecutor(context))
    }

    fun takePhoto(
        context: Context,
        imageCapture: ImageCapture,
        onSaved: (android.net.Uri) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val photoFile = java.io.File(
            context.cacheDir,
            "foto_${System.currentTimeMillis()}.jpg"
        )
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    onSaved(android.net.Uri.fromFile(photoFile))
                }

                override fun onError(exception: ImageCaptureException) {
                    onError(exception)
                }
            }
        )
    }
}

typealias ImageCaptureException = androidx.camera.core.ImageCaptureException