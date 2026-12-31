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
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.awaitCancellation

enum class CameraError {
    PROVIDER_UNAVAILABLE,
    CAMERA_UNAVAILABLE,
    BIND_FAILED
}

@ExperimentalGetImage
@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    isTorchEnabled: Boolean = false,
    isFrontCamera: Boolean = false,
    zoomRatio: Float = 1f,
    onBarcodeScanned: (String, String) -> Unit,
    onZoomChanged: (Float) -> Unit,
    onCameraError: (CameraError) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val isDisposed = remember { AtomicBoolean(false) }
    val taskTracker = remember { FrameTaskTracker() }
    val currentOnBarcodeScanned by rememberUpdatedState(onBarcodeScanned)
    val currentOnCameraError by rememberUpdatedState(onCameraError)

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
        var active = true
        camera = null
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener(
            {
                if (!active || isDisposed.get()) return@addListener

                val cameraProvider = try {
                    cameraProviderFuture.get()
                } catch (e: Exception) {
                    Log.e("CameraPreview", "Could not get camera provider", e)
                    currentOnCameraError(CameraError.PROVIDER_UNAVAILABLE)
                    return@addListener
                }

                val cameraSelector = if (isFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                val hasCamera = try {
                    cameraProvider.hasCamera(cameraSelector)
                } catch (e: Exception) {
                    Log.e("CameraPreview", "Could not check camera availability", e)
                    false
                }
                if (!hasCamera) {
                    imageAnalysis.clearAnalyzer()
                    currentOnCameraError(CameraError.CAMERA_UNAVAILABLE)
                    return@addListener
                }

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    if (isDisposed.get()) {
                        imageProxy.close()
                    } else {
                        processImageProxy(
                            barcodeScanner = barcodeScanner,
                            imageProxy = imageProxy,
                            callbackExecutor = mainExecutor,
                            taskTracker = taskTracker,
                            onBarcodeScanned = currentOnBarcodeScanned,
                        )
                    }
                }

                try {
                    if (!active || isDisposed.get()) return@addListener
                    cameraProvider.unbind(preview, imageAnalysis)
                    camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalysis
                    )
                } catch (e: Exception) {
                    Log.e("CameraPreview", "Use case binding failed", e)
                    camera = null
                    imageAnalysis.clearAnalyzer()
                    currentOnCameraError(CameraError.BIND_FAILED)
                }
            },
            mainExecutor,
        )
        try {
            awaitCancellation()
        } finally {
            active = false
        }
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
            val closeScannerNow = taskTracker.markDisposed()
            if (closeScannerNow) {
                barcodeScanner.close()
            }

            // Unbind only this preview's use cases so a replacement preview stays bound.
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            if (cameraProviderFuture.isDone) {
                try {
                    cameraProviderFuture.get().unbind(preview, imageAnalysis)
                } catch (e: Exception) {
                    Log.e("CameraPreview", "Camera unbind failed", e)
                }
            } else {
                cameraProviderFuture.addListener(
                    {
                        try {
                            cameraProviderFuture.get().unbind(preview, imageAnalysis)
                        } catch (e: Exception) {
                            Log.e("CameraPreview", "Camera unbind failed", e)
                        }
                    },
                    mainExecutor,
                )
            }
            // Let queued analyzer tasks finish; they close their ImageProxy.
            cameraExecutor.shutdown()
        }
    }
}

@ExperimentalGetImage
private fun processImageProxy(
    barcodeScanner: BarcodeScanner,
    imageProxy: ImageProxy,
    callbackExecutor: Executor,
    taskTracker: FrameTaskTracker,
    onBarcodeScanned: (String, String) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }

    val image = try {
        InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    } catch (e: Exception) {
        Log.e("CameraPreview", "Could not create input image", e)
        imageProxy.close()
        return
    }

    if (!taskTracker.beginTask()) {
        imageProxy.close()
        return
    }

    try {
        barcodeScanner.process(image)
            .addOnSuccessListener(callbackExecutor) { barcodes ->
                if (!taskTracker.isDisposed()) {
                    val barcode = selectFirstBarcodeWithValue(barcodes) { it.rawValue }
                    val value = barcode?.rawValue
                    if (value != null) {
                        onBarcodeScanned(value, barcode.format.toString())
                    }
                }
            }
            .addOnFailureListener(callbackExecutor) {
                Log.e("CameraPreview", "Barcode scanning failed", it)
            }
            .addOnCompleteListener(callbackExecutor) {
                try {
                    imageProxy.close()
                } finally {
                    if (taskTracker.endTask()) {
                        barcodeScanner.close()
                    }
                }
            }
    } catch (e: Exception) {
        Log.e("CameraPreview", "Barcode scanner rejected frame", e)
        imageProxy.close()
        if (taskTracker.endTask()) {
            callbackExecutor.execute { barcodeScanner.close() }
        }
    }
}

private class FrameTaskTracker {
    private val lock = Any()
    private var disposed = false
    private var inFlight = 0
    private var scannerClosed = false

    fun beginTask(): Boolean = synchronized(lock) {
        if (disposed) {
            false
        } else {
            inFlight++
            true
        }
    }

    fun endTask(): Boolean = synchronized(lock) {
        if (inFlight > 0) inFlight--
        if (disposed && inFlight == 0 && !scannerClosed) {
            scannerClosed = true
            true
        } else {
            false
        }
    }

    fun markDisposed(): Boolean = synchronized(lock) {
        disposed = true
        if (inFlight == 0 && !scannerClosed) {
            scannerClosed = true
            true
        } else {
            false
        }
    }

    fun isDisposed(): Boolean = synchronized(lock) { disposed }
}
