package com.example.medicinereminder.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.medicinereminder.data.UserPreferences
import com.example.medicinereminder.repository.DrugInfoRepository
import com.example.medicinereminder.util.MedicineLabelParser
import com.example.medicinereminder.util.ReminderPhrases
import com.example.medicinereminder.util.TextRecognitionHelper
import com.example.medicinereminder.util.TextToSpeechHelper
import com.example.medicinereminder.util.TranslationHelper
import com.example.medicinereminder.view.theme.DangerRed
import com.example.medicinereminder.view.theme.TealPrimary
import kotlinx.coroutines.launch

/**
 * Lives inside the Add/Edit Medicine flow, not the dashboard - its job is to fill the
 * Name/Dosage fields on that form so the user doesn't have to type a medicine name they can't
 * easily read or spell, and along the way show a plain-language "what is this for" lookup via
 * openFDA, read aloud on request. onScanned hands the parsed values back to the caller; this
 * screen never saves anything itself.
 */
@Composable
fun ScanMedicineScreen(
    onBack: () -> Unit,
    onScanned: (name: String, dosage: String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val recognizer = remember { TextRecognitionHelper() }
    val tts = remember { TextToSpeechHelper(context) }
    val prefs = remember { UserPreferences(context) }
    val languageCode by prefs.languageCode.collectAsState(initial = "en")

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    var isProcessing by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    // Set once OCR + parsing succeeds; while non-null we show the info/lookup panel
    // instead of the camera.
    var scannedLabel by remember { mutableStateOf<MedicineLabelParser.ParsedLabel?>(null) }
    var isLookingUp by remember { mutableStateOf(false) }
    var lookupResult by remember { mutableStateOf<DrugInfoRepository.LookupResult?>(null) }

    // openFDA only ever returns English text. Translated separately from the lookup so a
    // later language change (user backs out to Settings and back) re-translates without
    // re-querying the network.
    var isTranslating by remember { mutableStateOf(false) }
    var translatedPurpose by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
        onDispose {
            recognizer.close()
            tts.shutdown()
        }
    }

    LaunchedEffect(scannedLabel) {
        val label = scannedLabel ?: return@LaunchedEffect
        isLookingUp = true
        translatedPurpose = null
        lookupResult = DrugInfoRepository.lookupPurpose(label.name)
        isLookingUp = false
    }

    LaunchedEffect(lookupResult, languageCode) {
        val found = lookupResult as? DrugInfoRepository.LookupResult.Found ?: return@LaunchedEffect
        isTranslating = true
        val result = TranslationHelper.translateFromEnglish(found.purpose, languageCode)
        translatedPurpose = when (result) {
            is TranslationHelper.Result.Translated -> result.text
            // Unsupported/Failed both fall back to the original English text rather than
            // showing nothing - a readable English sentence beats a blank info panel.
            else -> found.purpose
        }
        isTranslating = false
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(TealPrimary)
                .padding(vertical = 16.dp, horizontal = 8.dp)
        ) {
            IconButton(
                onClick = {
                    if (scannedLabel != null) {
                        scannedLabel = null
                        lookupResult = null
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                if (scannedLabel != null) "Medicine Found" else "Scan Medicine Label",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        val label = scannedLabel
        if (label != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                // Scrollable: fetched/translated purpose text can run long (and translation
                // tends to expand length further), so this must never be allowed to push the
                // action buttons below the fixed section off the bottom of the screen.
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(label.name, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        "Dosage: ${label.dosage}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Spacer(Modifier.height(24.dp))

                    when {
                        isLookingUp -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    color = TealPrimary,
                                    modifier = Modifier.height(24.dp).width(24.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    "Looking up what this medicine is for...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        lookupResult is DrugInfoRepository.LookupResult.Found -> {
                            val found = lookupResult as DrugInfoRepository.LookupResult.Found
                            val displayPurpose = translatedPurpose ?: found.purpose
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Text(
                                        "Used for:",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        displayPurpose,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                    if (isTranslating) {
                                        Text(
                                            "Translating...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        lookupResult is DrugInfoRepository.LookupResult.NetworkError -> {
                            Text(
                                "Couldn't reach the internet to look up this medicine. You can still continue - the reminder will work normally.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        lookupResult is DrugInfoRepository.LookupResult.NotFound -> {
                            Text(
                                "No additional information was found for this medicine online. You can still continue - the reminder will work normally.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Fixed/pinned: always on screen and tappable, independent of how long the
                // text above is.
                Spacer(Modifier.height(16.dp))

                if (lookupResult is DrugInfoRepository.LookupResult.Found) {
                    val found = lookupResult as DrugInfoRepository.LookupResult.Found
                    val displayPurpose = translatedPurpose ?: found.purpose
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val locale = ReminderPhrases.localeFor(languageCode)
                                val speechText = "${found.matchedName}. $displayPurpose"
                                val result = tts.speak(speechText, locale)
                                if (result == TextToSpeechHelper.SpeakResult.LANGUAGE_UNAVAILABLE) {
                                    Toast.makeText(
                                        context,
                                        "This language's voice isn't installed on your device - reading in English instead.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    tts.speak("${found.matchedName}. ${found.purpose}")
                                }
                            }
                        },
                        enabled = !isTranslating,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TealPrimary)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = TealPrimary)
                        Spacer(Modifier.width(10.dp))
                        Text("Read Aloud", style = MaterialTheme.typography.labelLarge, color = TealPrimary)
                    }
                    Spacer(Modifier.height(12.dp))
                }

                Button(
                    onClick = { onScanned(label.name, label.dosage) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Text("Use This Information", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        scannedLabel = null
                        lookupResult = null
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TealPrimary)
                ) {
                    Text("Scan Again", style = MaterialTheme.typography.labelLarge, color = TealPrimary)
                }
            }
        } else if (!hasCameraPermission) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Camera access is needed to scan medicine labels.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                    ) {
                        Text("Grant Camera Access", color = Color.White)
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            val capture = ImageCapture.Builder().build()
                            imageCapture = capture

                            try {
                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    capture
                                )
                            } catch (e: Exception) {
                                Toast.makeText(ctx, "Unable to start camera", Toast.LENGTH_SHORT).show()
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    }
                )

                Text(
                    "Line up the medicine name and dosage in view, then tap Capture",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )

                // Shown until the user dismisses it - a medicine-dosing screen for elderly
                // users is the wrong place for a toast that vanishes in two seconds.
                scanError?.let { message ->
                    Card(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = DangerRed
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { scanError = null },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                            ) {
                                Text("Try Again", color = Color.White)
                            }
                        }
                    }
                }

                if (isProcessing) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }

                Button(
                    onClick = {
                        val capture = imageCapture ?: return@Button
                        isProcessing = true
                        capture.takePicture(
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    val buffer = image.planes[0].buffer
                                    val bytes = ByteArray(buffer.remaining())
                                    buffer.get(bytes)
                                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                    val rotation = image.imageInfo.rotationDegrees
                                    image.close()

                                    scope.launch {
                                        try {
                                            val text = recognizer.recognize(bitmap, rotation)
                                            val parsed = MedicineLabelParser.parse(text)
                                            if (parsed != null) {
                                                scannedLabel = parsed
                                            } else if (text.isBlank()) {
                                                scanError = "No text was found. Hold the camera closer, with good lighting, and try again."
                                            } else {
                                                scanError = "This doesn't look like a medicine label. Please scan the medicine's name and dosage."
                                            }
                                        } catch (e: Exception) {
                                            scanError = "Couldn't read the label. Please try again."
                                        } finally {
                                            isProcessing = false
                                        }
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    isProcessing = false
                                    Toast.makeText(
                                        context,
                                        "Capture failed: ${exception.message}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                    },
                    enabled = !isProcessing && scanError == null,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 32.dp)
                        .fillMaxWidth(0.7f)
                        .height(64.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(12.dp))
                    Text("Capture", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                }
            }
        }
    }
}
