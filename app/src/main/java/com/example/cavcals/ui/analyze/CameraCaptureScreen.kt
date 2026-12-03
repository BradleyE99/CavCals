package com.example.cavcals.ui.analyze

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.cavcals.R
import java.io.File

/**
 * The in-app meal camera: a live CameraX preview with a shutter button.
 *
 * CameraX's [LifecycleCameraController] does the heavy lifting. It is bound to the screen's
 * lifecycle, so the camera opens when the screen is visible and closes when it isn't (app in the
 * background, rotation, leaving the tab). Analogy: the controller is a light on a motion sensor;
 * nobody has to remember to switch it off.
 *
 * The photo is written to a new file in the app's cache, and [onPhotoTaken] gets its Uri. That's
 * the same Uri type the gallery picker hands over, so the analyze flow after this is unchanged.
 *
 * The caller must already hold the CAMERA permission.
 */
@Composable
fun CameraCaptureScreen(
    onPhotoTaken: (Uri) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Saved across rotation so the user stays on the lens they picked.
    var useFrontCamera by rememberSaveable { mutableStateOf(false) }
    // Not saved on purpose: a capture in flight is cancelled when the activity is recreated.
    var isCapturing by remember { mutableStateOf(false) }
    var captureFailed by rememberSaveable { mutableStateOf(false) }

    val controller = remember(context) {
        LifecycleCameraController(context).apply {
            // Preview is always on; we only need still pictures on top of it.
            setEnabledUseCases(CameraController.IMAGE_CAPTURE)
            imageCaptureMode = ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
        }
    }
    DisposableEffect(controller, lifecycleOwner) {
        controller.bindToLifecycle(lifecycleOwner)
        onDispose { controller.unbind() }
    }
    LaunchedEffect(controller, useFrontCamera) {
        controller.cameraSelector =
            if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
    }

    BackHandler(onBack = onCancel)

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { viewContext ->
                PreviewView(viewContext).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    this.controller = controller
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.5f))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (captureFailed) {
                Text(
                    text = stringResource(R.string.camera_error_capture),
                    color = MaterialTheme.colorScheme.errorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.camera_cancel), color = Color.White)
                }
                Button(
                    onClick = {
                        isCapturing = true
                        captureFailed = false
                        takePhoto(
                            context = context,
                            controller = controller,
                            onSaved = { uri ->
                                isCapturing = false
                                onPhotoTaken(uri)
                            },
                            onError = {
                                isCapturing = false
                                captureFailed = true
                            },
                        )
                    },
                    enabled = !isCapturing,
                ) {
                    if (isCapturing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.camera_capture))
                    }
                }
                OutlinedButton(
                    onClick = { useFrontCamera = !useFrontCamera },
                    enabled = !isCapturing,
                ) {
                    Text(stringResource(R.string.camera_switch), color = Color.White)
                }
            }
        }
    }
}

/**
 * Saves one full-size JPEG into cache/meal_photos. CameraX records the phone's orientation in the
 * file's EXIF data, which [AnalyzeViewModel] already reads to turn the picture upright.
 */
private fun takePhoto(
    context: Context,
    controller: LifecycleCameraController,
    onSaved: (Uri) -> Unit,
    onError: (ImageCaptureException) -> Unit,
) {
    val file = newPhotoFile(context)
    val output = ImageCapture.OutputFileOptions.Builder(file).build()
    controller.takePicture(
        output,
        // Callbacks on the main thread, so they can update Compose state directly.
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(results: ImageCapture.OutputFileResults) {
                onSaved(results.savedUri ?: Uri.fromFile(file))
            }

            override fun onError(exception: ImageCaptureException) {
                Log.w("CameraCaptureScreen", "Capture failed: ${exception.imageCaptureError}", exception)
                file.delete()
                onError(exception)
            }
        },
    )
}

// A fresh file per photo, so a retake never shows the previous picture from a cache.
private fun newPhotoFile(context: Context): File {
    val dir = File(context.cacheDir, "meal_photos").apply { mkdirs() }
    return File(dir, "meal_${System.currentTimeMillis()}.jpg")
}
