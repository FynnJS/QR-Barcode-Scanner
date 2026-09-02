package com.gamingfynn.qrbarcodescanner.ui.scanner

import android.util.Log
import android.util.Size
import android.view.ViewGroup
import androidx.camera.core.*
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@ExperimentalGetImage
@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    isTorchEnabled: Boolean = false,
    isFrontCamera: Boolean = false,
    zoomRatio: Float = 1f,
    onBarcodeScanned: (String, String) -> Unit,
    onZoomChanged: (Float) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val isDisposed = remember { AtomicBoolean(false) }
    val currentOnBarcodeScanned by rememberUpdatedState(onBarcodeScanned)
    
    // Configure scanner to support all formats for better barcode detection
    val barcodeScanner = remember { 
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
        BarcodeScanning.getClient(options) 
    }

    var camera: Camera? by remember { mutableStateOf(null) }
    
    val resolutionSelector = remember {
        ResolutionSelector.Builder()
            .setResolutionStrategy(
                ResolutionStrategy(
                    Size(1280, 720),
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                )
            )
            .build()
    }

    val preview = remember {
        Preview.Builder()
            .setResolutionSelector(resolutionSelector)
            .build()
    }
    val imageAnalysis = remember {
        ImageAnalysis.Builder()
            .setResolutionSelector(resolutionSelector)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
    }

    LaunchedEffect(lifecycleOwner, isFrontCamera) {
        isDisposed.set(false)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener(
            {
                if (isDisposed.get()) return@addListener

                val cameraProvider = try {
                    cameraProviderFuture.get()
                } catch (e: Exception) {
                    Log.e("CameraPreview", "Could not get camera provider", e)
                    return@addListener
                }
                
                val cameraSelector = if (isFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                if (!cameraProvider.hasCamera(cameraSelector)) {
                    imageAnalysis.clearAnalyzer()
                    return@addListener
                }

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    if (isDisposed.get()) {
                        imageProxy.close()
                    } else {
                        processImageProxy(
                            barcodeScanner = barcodeScanner,
                            imageProxy = imageProxy,
                            callbackExecutor = cameraExecutor,
                            onBarcodeScanned = currentOnBarcodeScanned,
                        )
                    }
                }

                try {
                    if (isDisposed.get()) {
                        imageAnalysis.clearAnalyzer()
                        return@addListener
                    }
                    cameraProvider.unbindAll()
                    camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalysis
                    )
                } catch (e: Exception) {
                    Log.e("CameraPreview", "Use case binding failed", e)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    AndroidView(
        modifier = modifier.pointerInput(Unit) {
            detectTransformGestures { _, _, zoom, _ ->
                val currentZoom = camera?.cameraInfo?.zoomState?.value?.zoomRatio ?: 1f
                val minZoom = camera?.cameraInfo?.zoomState?.value?.minZoomRatio ?: 1f
                val maxZoom = camera?.cameraInfo?.zoomState?.value?.maxZoomRatio ?: 1f
                val nextZoom = (currentZoom * zoom).coerceIn(minZoom, maxZoom)
                onZoomChanged(nextZoom)
            }
        },
        factory = { ctx ->
            PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                preview.setSurfaceProvider(surfaceProvider)
            }
        },
        update = {}
    )

    LaunchedEffect(isTorchEnabled, camera) {
        if (camera?.cameraInfo?.hasFlashUnit() == true) {
            camera?.cameraControl?.enableTorch(isTorchEnabled)
        }
    }

    LaunchedEffect(zoomRatio, camera) {
        camera?.cameraControl?.setZoomRatio(zoomRatio)
    }

    DisposableEffect(Unit) {
        onDispose {
            isDisposed.set(true)
            imageAnalysis.clearAnalyzer()
            
            // Also unbind all use cases to be safe when leaving the screen
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            if (cameraProviderFuture.isDone) {
                try {
                    cameraProviderFuture.get().unbindAll()
                } catch (e: Exception) {
                    Log.e("CameraPreview", "Camera unbind failed", e)
                }
            }
            cameraExecutor.shutdownNow()
            barcodeScanner.close()
        }
    }
}

@ExperimentalGetImage
private fun processImageProxy(
    barcodeScanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    imageProxy: ImageProxy,
    callbackExecutor: Executor,
    onBarcodeScanned: (String, String) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage != null) {
        try {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            barcodeScanner.process(image)
                .addOnSuccessListener(callbackExecutor) { barcodes ->
                    val barcode = barcodes.firstOrNull { it.rawValue != null }
                    barcode?.rawValue?.let { value ->
                        onBarcodeScanned(value, barcode.format.toString())
                    }
                }
                .addOnFailureListener(callbackExecutor) {
                    Log.e("CameraPreview", "Barcode scanning failed", it)
                }
                .addOnCompleteListener(callbackExecutor) {
                    imageProxy.close()
                }
        } catch (e: Exception) {
            Log.e("CameraPreview", "Barcode scanner rejected frame", e)
            imageProxy.close()
        }
    } else {
        imageProxy.close()
    }
}
