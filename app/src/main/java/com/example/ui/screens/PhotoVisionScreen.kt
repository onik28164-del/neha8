package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.example.ui.theme.AddPhotoAlternate
import com.example.ui.theme.AutoAwesome
import com.example.ui.theme.CameraAlt
import com.example.ui.theme.DocumentScanner
import com.example.ui.theme.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.LocalUriImage
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MintSoft
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.WallpaperScreenScrim
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ModulesViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoVisionScreen(
    viewModel: ModulesViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val imageUri by viewModel.visionImageUri.collectAsStateWithLifecycle()
    val visionReport by viewModel.visionReport.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoadingVision.collectAsStateWithLifecycle()

    var customQuestion by remember { mutableStateOf("Identify objects, describe the scene, and extract any readable text.") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var cameraPermissionMessage by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            cameraPermissionMessage = null
            viewModel.setVisionImageUri(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUri != null) {
            cameraPermissionMessage = null
            viewModel.setVisionImageUri(pendingCameraUri)
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionMessage = null
            val uri = createTempCameraUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionMessage = "Camera permission is required to capture a photo. You can still upload one from your gallery."
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WallpaperScreenScrim)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NehastyleBrandHeader(
                subtitle = "Photo & Vision AI",
                showBackButton = true,
                onBackClick = onBack,
                showApiSettingsButton = false
            )

            if (cameraPermissionMessage != null) {
                Surface(
                    onClick = { cameraPermissionMessage = null },
                    shape = RoundedCornerShape(14.dp),
                    color = AmberGlow.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberGlow.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = cameraPermissionMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Photo Upload / Capture Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("vision_pick_photo_btn")
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("Upload Photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = {
                        val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED
                        if (hasCam) {
                            cameraPermissionMessage = null
                            val uri = createTempCameraUri(context)
                            pendingCameraUri = uri
                            cameraLauncher.launch(uri)
                        } else {
                            cameraPermLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    border = BorderStroke(1.dp, CoralAccent),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("vision_capture_btn")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = CoralAccent)
                    Spacer(Modifier.size(6.dp))
                    Text("Capture", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Image Preview
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, CosmicCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                if (imageUri != null) {
                    LocalUriImage(
                        model = imageUri,
                        contentDescription = "Selected photo for analysis",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(20.dp))
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.DocumentScanner, contentDescription = null, tint = MintSoft, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Select or capture a photo to analyze", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }

            // Quick Vision Task Chips
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Identify Objects" to "Identify all prominent objects and brands in this image.",
                    "Describe Scene" to "Provide a rich scene description including setting, lighting, and context.",
                    "Read Text (OCR)" to "Transcribe all visible text from this image accurately.",
                    "Document Analysis" to "Analyze this document, summarize key fields, dates, and action items."
                ).forEach { (label, prompt) ->
                    FilterChip(
                        selected = customQuestion == prompt,
                        onClick = { customQuestion = prompt },
                        label = { Text(label) }
                    )
                }
            }

            OutlinedTextField(
                value = customQuestion,
                onValueChange = { customQuestion = it },
                label = { Text("Question about image") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { viewModel.analyzeVisionImage(customQuestion, speakResult = false) },
                    enabled = imageUri != null && !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("vision_analyze_btn")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TextPrimary)
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    }
                    Spacer(Modifier.size(6.dp))
                    Text("Analyze Image", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = { viewModel.analyzeVisionImage(customQuestion, speakResult = true) },
                    enabled = imageUri != null && !isLoading,
                    border = BorderStroke(1.dp, EmeraldGlow),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = EmeraldGlow)
                    Spacer(Modifier.size(6.dp))
                    Text("Analyze & Speak", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (visionReport.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Gemini Vision Output", style = MaterialTheme.typography.titleMedium, color = MintSoft)
                        Text(visionReport, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
