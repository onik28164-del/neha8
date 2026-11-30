package com.example.ui.screens

import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.FormattedMessageText
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.theme.AmberGlow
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
fun VideoStudioScreen(
    platformVm: PlatformViewModel,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val videoUri by platformVm.videoUri.collectAsStateWithLifecycle()
    val topic by platformVm.videoTopicInput.collectAsStateWithLifecycle()
    val tone by platformVm.videoTone.collectAsStateWithLifecycle()
    val outputText by platformVm.videoOutputText.collectAsStateWithLifecycle()
    val thumbnailBitmap by platformVm.videoThumbnailBitmap.collectAsStateWithLifecycle()
    val isLoading by platformVm.isLoadingVideoAi.collectAsStateWithLifecycle()
    val statusBanner by platformVm.statusBanner.collectAsStateWithLifecycle()
    val errorBanner by platformVm.errorBanner.collectAsStateWithLifecycle()

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        platformVm.setVideoUri(uri)
    }

    val tones = listOf("Cinematic", "Educational", "Shorts / Viral", "Documentary", "Product Promo")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WallpaperScreenScrim)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NehastyleBrandHeader(
            subtitle = "AI Video Studio • Script & Thumbnail",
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
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AmberGlow.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AmberGlow.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Generates real video scripts, storyboards, titles/hashtags, 16:9 AI thumbnails, and plays uploaded clips. Direct MP4 text-to-video synthesis requires an external video rendering provider.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }

            if (!statusBanner.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(14.dp), color = EmeraldGlow.copy(alpha = 0.16f), border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.5f))) {
                    Text(statusBanner.orEmpty(), color = TextPrimary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }
            if (!errorBanner.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(14.dp), color = CrimsonAlert.copy(alpha = 0.16f), border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.5f))) {
                    Text(errorBanner.orEmpty(), color = TextPrimary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CosmicCard.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, CosmicCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = platformVm::setVideoTopic,
                        label = { Text("Video Topic, Story Concept or Hook") },
                        placeholder = { Text("e.g., 60-second explainer on how AI memory helps daily productivity") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_studio_topic_input")
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tones.forEach { t ->
                            FilterChip(
                                selected = tone == t,
                                onClick = { platformVm.setVideoTone(t) },
                                label = { Text(t) }
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { platformVm.runVideoStudioTask("SCRIPT") },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                            modifier = Modifier.weight(1f).testTag("video_generate_script_button")
                        ) {
                            Text("Script & Shots")
                        }
                        Button(
                            onClick = { platformVm.runVideoStudioTask("CAPTIONS") },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple, contentColor = Color.White),
                            modifier = Modifier.weight(1f).testTag("video_generate_captions_button")
                        ) {
                            Text("Titles & Tags")
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { platformVm.generateVideoThumbnail() },
                            enabled = !isLoading,
                            modifier = Modifier.weight(1f).testTag("video_generate_thumbnail_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("16:9 Thumbnail")
                        }
                        OutlinedButton(
                            onClick = {
                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            },
                            modifier = Modifier.weight(1f).testTag("video_upload_clip_button")
                        ) {
                            Icon(Icons.Filled.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Preview Clip")
                        }
                    }
                }
            }

            if (isLoading) {
                Surface(shape = RoundedCornerShape(18.dp), color = CosmicCard, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = ElectricCyan, modifier = Modifier.size(22.dp))
                        Text("Producing video assets...", color = TextPrimary)
                    }
                }
            }

            videoUri?.let { uri ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Uploaded Video Preview", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setVideoURI(uri)
                                    setOnPreparedListener { mp -> mp.isLooping = false }
                                    start()
                                }
                            },
                            update = { view -> view.setVideoURI(uri) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                }
            }

            thumbnailBitmap?.let { bmp ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AI 16:9 Thumbnail", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Generated video thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                }
            }

            if (outputText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicDeepNavy.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, CosmicCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Production Output", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                            IconButton(onClick = { clipboard.setText(AnnotatedString(outputText)) }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy script", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            }
                        }
                        FormattedMessageText(text = outputText, textColor = TextPrimary)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
