package com.joyflickx.app.ui.camera

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.joyflickx.app.data.JoyflickxRepository
import com.joyflickx.app.model.ARLensItem
import com.joyflickx.app.ui.theme.*

@Composable
fun SnapCameraScreen(
    initialLensId: String? = null,
    onClose: () -> Unit,
    onSnapCaptured: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val lenses = JoyflickxRepository.arLenses
    var selectedLens by remember {
        mutableStateOf(lenses.find { it.id == initialLensId } ?: lenses.first())
    }
    var lensFactor by remember { mutableFloatStateOf(0.7f) }
    var lensActive by remember { mutableStateOf(true) }
    var lensToggled by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var cameraFacing by remember { mutableStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashEnabled by remember { mutableStateOf(false) }
    var captureSuccessMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("snap_camera_screen")
    ) {
        if (hasCameraPermission) {
            // CameraX Live Preview
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val cameraSelector = CameraSelector.Builder()
                            .requireLensFacing(cameraFacing)
                            .build()
                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )

            // AR Overlay Canvas based on selected Lens
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (selectedLens.id) {
                    "cyber_visor" -> {
                        // Cyan HUD Visor lines
                        val cy = size.height * 0.35f
                        drawLine(
                            color = Color(0xFF06B6D4).copy(alpha = 0.8f),
                            start = Offset(size.width * 0.15f, cy),
                            end = Offset(size.width * 0.85f, cy),
                            strokeWidth = 3.dp.toPx()
                        )
                        drawLine(
                            color = Color(0xFF06B6D4).copy(alpha = 0.4f),
                            start = Offset(size.width * 0.2f, cy - 25.dp.toPx()),
                            end = Offset(size.width * 0.8f, cy - 25.dp.toPx()),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }
                    "golden_hour" -> {
                        // Warm amber golden gradient
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x33FFB800), Color(0x55F97316), Color(0x33000000)),
                                center = Offset(size.width * 0.5f, size.height * 0.4f),
                                radius = size.width * 0.8f
                            )
                        )
                    }
                    "beauty_glow" -> {
                        // Subtle radiant glow vignette
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.Transparent, Color(0x33F59E0B)),
                                center = Offset(size.width * 0.5f, size.height * 0.4f),
                                radius = size.width * 0.7f
                            )
                        )
                    }
                    else -> Unit
                }
            }
        } else {
            // Permission Placeholder
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = JoySilver,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Camera Permission Required",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Grant camera access to capture Snaps and interactive Flick Tales.",
                    color = JoySilver,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = JoyElectricBlue)
                ) {
                    Text("Enable Camera")
                }
            }
        }

        // Top Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .testTag("camera_close_button")
            ) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Flash toggle
                IconButton(
                    onClick = { flashEnabled = !flashEnabled },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = if (flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = "Flash",
                        tint = if (flashEnabled) JoyGoldenYellow else Color.White
                    )
                }

                // Switch Camera front/back
                IconButton(
                    onClick = {
                        cameraFacing = if (cameraFacing == CameraSelector.LENS_FACING_BACK) {
                            CameraSelector.LENS_FACING_FRONT
                        } else {
                            CameraSelector.LENS_FACING_BACK
                        }
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Default.FlipCameraAndroid,
                        contentDescription = "Switch Camera",
                        tint = Color.White
                    )
                }
            }
        }

        // Success Feedback Toast Banner
        if (captureSuccessMessage != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = JoyElectricBlue,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 60.dp)
            ) {
                Text(
                    text = captureSuccessMessage!!,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Bottom Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Selected Lens Badge info
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(selectedLens.emoji, fontSize = 16.sp)
                    Text(
                        text = selectedLens.name,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Lenses Carousel
            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                items(lenses, key = { it.id }) { lens ->
                    val isSelected = lens.id == selectedLens.id
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 56.dp else 44.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) JoyElectricBlue else Color.Black.copy(alpha = 0.6f))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) Color.White else JoySilver.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                            .clickable { selectedLens = lens },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(lens.emoji, fontSize = if (isSelected) 24.sp else 18.sp)
                    }
                }
            }

            // Big Shutter Button
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .border(4.dp, Color.White, CircleShape)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(if (isRecording) JoyCoralPink else Color.White)
                    .clickable {
                        // Capture Snap photo
                        captureSuccessMessage = "Snap captured with ${selectedLens.name}!"
                        onSnapCaptured(selectedLens.id)
                    }
                    .testTag("camera_shutter_button"),
                contentAlignment = Alignment.Center
            ) {
                if (isRecording) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White)
                    )
                }
            }
        }
    }
}
