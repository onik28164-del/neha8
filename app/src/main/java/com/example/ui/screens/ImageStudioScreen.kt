package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.remote.firebase.ImageStudioModel
import com.example.data.remote.firebase.StudioAspectRatio
import com.example.data.remote.firestore.StudioType
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicDeepNavy
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WallpaperScreenScrim
import com.example.ui.viewmodel.PlatformViewModel

@Composable
fun ImageStudioScreen(
    platformVm: PlatformViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prompt by platformVm.imagePrompt.collectAsStateWithLifecycle()
    val aspectRatio by platformVm.selectedAspectRatio.collectAsStateWithLifecycle()
    val modelChoice by platformVm.selectedImageModel.collectAsStateWithLifecycle()
    val sourceBitmap by platformVm.sourceImageBitmap.collectAsStateWithLifecycle()
    val generatedBitmap by platformVm.generatedImageBitmap.collectAsStateWithLifecycle()
    val isGenerating by platformVm.isGeneratingImage.collectAsStateWithLifecycle()
    val statusBanner by platformVm.statusBanner.collectAsStateWithLifecycle()
    val errorBanner by platformVm.errorBanner.collectAsStateWithLifecycle()
    val history by platformVm.studioHistory.collectAsStateWithLifecycle()
    val imageHistory = history.filter { it.studioType == StudioType.IMAGE.name }.take(8)

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) platformVm.loadSourceImage(uri)
    }

    val stylePresets = listOf(
        "Cyberpunk Neon Portrait" to "Futuristic cyber-editorial portrait in electric blue and purple neon lighting, ultra-detailed glass reflections",
        "YouTube Thumbnail" to "Dramatic high-contrast futuristic tech studio scene with glowing cyan holograms, wide composition",
        "Minimalist Brand Logo" to "Clean geometric luxury crystal emblem icon on deep navy background, minimal vector aesthetic",
        "Anime Profile Avatar" to "Stylized luminous anime character avatar wearing glowing headphones in electric violet ambient light"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WallpaperScreenScrim)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NehastyleBrandHeader(
            subtitle = "AI Image Studio • Nano Banana",
            showBackButton = true,
            onBackClick = onBack,
            showApiSettingsButton = false
        )

        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!statusBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldGlow.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(statusBanner.orEmpty(), color = TextPrimary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }
            if (!errorBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CrimsonAlert.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(errorBanner.orEmpty(), color = TextPrimary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CosmicCard.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, CosmicCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Presets & Quick Prompts", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stylePresets.forEach { (label, fullPrompt) ->
                            FilterChip(
                                selected = false,
                                onClick = { platformVm.setImagePrompt(fullPrompt) },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = prompt,
                        onValueChange = platformVm::setImagePrompt,
                        label = { Text("Describe the image to generate or edit") },
                        placeholder = { Text("e.g., Futuristic glowing neural core on dark navy desk...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("image_studio_prompt_input")
                    )

                    Text("AI Engine", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ImageStudioModel.entries.forEach { entry ->
                            FilterChip(
                                selected = modelChoice == entry,
                                onClick = { platformVm.setImageModel(entry) },
                                label = { Text(entry.displayName) }
                            )
                        }
                    }

                    Text("Aspect Ratio", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioAspectRatio.entries.forEach { ratio ->
                            FilterChip(
                                selected = aspectRatio == ratio,
                                onClick = { platformVm.setAspectRatio(ratio) },
                                label = { Text(ratio.label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("image_studio_pick_photo_button")
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (sourceBitmap == null) "Reference / Edit Photo" else "Change Photo")
                        }

                        Button(
                            onClick = { platformVm.generateImage() },
                            enabled = !isGenerating,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("image_studio_generate_button")
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.size(6.dp))
                            Text(if (isGenerating) "Rendering..." else if (sourceBitmap != null) "Edit Image" else "Generate")
                        }
                    }

                    sourceBitmap?.let { src ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CosmicDeepNavy.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    bitmap = src.asImageBitmap(),
                                    contentDescription = "Source photo to edit",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Editing Reference Loaded", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    Text("Describe changes above (e.g., 'Turn night into golden sunset')", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                IconButton(onClick = platformVm::clearSourceImage) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove reference image", tint = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            if (isGenerating) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CosmicCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = ElectricCyan)
                        Text("Generating artwork with ${modelChoice.displayName}...", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
            }

            generatedBitmap?.let { bmp ->
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CosmicCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_studio_result_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Generated Artwork (${bmp.width}x${bmp.height})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Generated AI image",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f))
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { platformVm.saveGeneratedImageToGallery() },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGlow, contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("image_studio_save_button")
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Save to Gallery")
                            }
                            OutlinedButton(
                                onClick = {
                                    platformVm.shareGeneratedImage()?.let { intent ->
                                        context.startActivity(android.content.Intent.createChooser(intent, "Share AI Artwork"))
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("image_studio_share_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Share")
                            }
                        }
                    }
                }
            }

            if (imageHistory.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, CosmicCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Recent Studio Prompts", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        imageHistory.forEach { item ->
                            Surface(
                                onClick = { platformVm.setImagePrompt(item.prompt) },
                                shape = RoundedCornerShape(12.dp),
                                color = CosmicDeepNavy.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(item.prompt, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 2)
                                    Text(item.resultSummary, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
