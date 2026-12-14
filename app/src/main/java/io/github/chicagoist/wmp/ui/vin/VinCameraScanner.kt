package io.github.chicagoist.wmp.ui.vin

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.github.chicagoist.wmp.R
import io.github.chicagoist.wmp.domain.vin.VinTextFinder
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Reads a VIN with the camera.
 *
 * The text model is bundled in the APK and runs on the device: the frames are
 * never written to storage and never sent anywhere. The camera is optional —
 * the caller keeps the typed field as the fallback, and a denied permission
 * only closes this screen.
 */
@Composable
fun VinCameraScanner(
    onVinFound: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val requestPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { allowed -> granted = allowed }

    LaunchedEffect(granted) {
        if (!granted) requestPermission.launch(Manifest.permission.CAMERA)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.scanner_title),
            style = MaterialTheme.typography.headlineSmall,
        )

        if (!granted) {
            Text(
                text = stringResource(R.string.scanner_permission_hint),
                style = MaterialTheme.typography.bodySmall,
            )
            Button(onClick = { requestPermission.launch(Manifest.permission.CAMERA) }) {
                Text(stringResource(R.string.scanner_allow))
            }
            TextButton(onClick = onClose) {
                Text(stringResource(R.string.scanner_type_by_hand))
            }
            return@Column
        }

        Text(
            text = stringResource(R.string.scanner_instruction),
            style = MaterialTheme.typography.bodySmall,
        )

        CameraPreview(
            onVinFound = onVinFound,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )

        TextButton(onClick = onClose) {
            Text(stringResource(R.string.scanner_type_by_hand))
        }
    }
}

@Composable
private fun CameraPreview(
    onVinFound: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnVinFound by rememberUpdatedState(onVinFound)
    val handled = remember { AtomicBoolean(false) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val recognizer = remember {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
    val resources = remember { ScannerResources() }

    DisposableEffect(Unit) {
        onDispose {
            resources.provider?.unbindAll()
            recognizer.close()
            executor.shutdown()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            PreviewView(viewContext).also { previewView ->
                val pending = ProcessCameraProvider.getInstance(viewContext)
                pending.addListener({
                    val provider = pending.get()
                    resources.provider = provider

                    val preview = Preview.Builder().build().also { useCase ->
                        useCase.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(executor) { imageProxy ->
                        analyze(
                            imageProxy = imageProxy,
                            recognizer = recognizer,
                            handled = handled,
                            onVinFound = { vin -> previewView.post { currentOnVinFound(vin) } },
                        )
                    }

                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis,
                    )
                }, ContextCompat.getMainExecutor(viewContext))
            }
        },
    )
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private fun analyze(
    imageProxy: androidx.camera.core.ImageProxy,
    recognizer: com.google.mlkit.vision.text.TextRecognizer,
    handled: AtomicBoolean,
    onVinFound: (String) -> Unit,
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }

    val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    recognizer.process(input)
        .addOnSuccessListener { text ->
            val vin = VinTextFinder.best(text.text)
            // One answer is enough: the second frame would only repeat it.
            if (vin != null && handled.compareAndSet(false, true)) onVinFound(vin)
        }
        .addOnCompleteListener { imageProxy.close() }
}

/** Holds the camera binding outside the composition. */
private class ScannerResources {
    var provider: ProcessCameraProvider? = null
}
