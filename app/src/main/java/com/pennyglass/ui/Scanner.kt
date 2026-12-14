package com.pennyglass.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

/** Live camera barcode scanner (EAN, UPC, Code 128, QR and more) with a framed viewfinder. */
@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
@Composable
fun BarcodeScanner(hint: String, modifier: Modifier = Modifier, onCode: (String) -> Unit) {
    val ctx = LocalContext.current; val owner = LocalLifecycleOwner.current
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) perm.launch(Manifest.permission.CAMERA) }
    var camera by remember { mutableStateOf<Camera?>(null) }; var torch by remember { mutableStateOf(false) }
    LaunchedEffect(torch, camera) { camera?.cameraControl?.enableTorch(torch) }
    val latest by rememberUpdatedState(onCode)
    val executor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) { onDispose { runCatching { ProcessCameraProvider.getInstance(ctx).get().unbindAll() }; executor.shutdown() } }
    val inf = rememberInfiniteTransition(label = "scan")
    val accent = LocalPalette.current.primary
    val line by inf.animateFloat(.08f, .92f, infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Reverse), label = "line")

    Box(modifier) {
        if (granted) {
            AndroidView(modifier = Modifier.fillMaxSize(), factory = { c ->
                val pv = PreviewView(c).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE; scaleType = PreviewView.ScaleType.FILL_CENTER }
                val future = ProcessCameraProvider.getInstance(c)
                future.addListener({
                    val provider = future.get()
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
                    val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                    val scanner = BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS).build())
                    var lastCode = ""; var lastAt = 0L
                    analysis.setAnalyzer(executor) { proxy ->
                        val media = proxy.image
                        if (media == null) { proxy.close() } else {
                            scanner.process(InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees))
                                .addOnSuccessListener { codes ->
                                    val v = codes.firstOrNull { !it.rawValue.isNullOrEmpty() }?.rawValue
                                    val now = System.currentTimeMillis()
                                    if (v != null && (v != lastCode || now - lastAt > 2500)) { lastCode = v; lastAt = now; Handler(Looper.getMainLooper()).post { latest(v) } }
                                }.addOnCompleteListener { proxy.close() }
                        }
                    }
                    provider.unbindAll()
                    camera = provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                }, ContextCompat.getMainExecutor(c))
                pv
            })
            Canvas(Modifier.fillMaxSize().graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
                val side = size.width * .72f; val h = side * .62f
                val left = (size.width - side) / 2; val top = size.height * .30f
                drawRect(Color.Black.copy(alpha = .55f))
                drawRoundRect(Color.Transparent, Offset(left, top), Size(side, h), CornerRadius(28f), blendMode = BlendMode.Clear)
                val len = side * .14f; val sw = 9f
                fun corner(x: Float, y: Float, dx: Float, dy: Float) {
                    drawLine(Color.White, Offset(x, y), Offset(x + dx * len, y), sw, StrokeCap.Round); drawLine(Color.White, Offset(x, y), Offset(x, y + dy * len), sw, StrokeCap.Round)
                }
                corner(left, top, 1f, 1f); corner(left + side, top, -1f, 1f); corner(left, top + h, 1f, -1f); corner(left + side, top + h, -1f, -1f)
                drawLine(accent, Offset(left + 14f, top + h * line), Offset(left + side - 14f, top + h * line), 5f, StrokeCap.Round)
            }
            Text(hint, Modifier.align(Alignment.TopCenter).padding(top = 100.dp, start = 24.dp, end = 24.dp), color = Color.White, fontSize = 15.sp, textAlign = TextAlign.Center)
            IconButton({ torch = !torch }, Modifier.align(Alignment.BottomCenter).padding(bottom = 36.dp)) {
                Icon(if (torch) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff, "Torch", tint = Color.White, modifier = Modifier.size(34.dp))
            }
        } else {
            Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("Camera permission is needed to scan barcodes.", textAlign = TextAlign.Center)
                Button({ perm.launch(Manifest.permission.CAMERA) }, Modifier.padding(top = 12.dp)) { Text("Allow camera") }
            }
        }
    }
}
