package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.example.ui.theme.OpenInNew
import androidx.compose.material.icons.filled.Call
import com.example.ui.theme.CameraAlt
import com.example.ui.theme.ChatBubble
import com.example.ui.theme.Launch
import com.example.ui.theme.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.automation.ChatDeepLinkAction
import com.example.automation.DeepLinkKind
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MintSoft
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.TextPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatDeepLinkChipRow(
    actions: List<ChatDeepLinkAction>,
    onLaunchAction: (ChatDeepLinkAction) -> Unit,
    modifier: Modifier = Modifier
) {
    if (actions.isEmpty()) return
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        actions.forEach { action ->
            val accent = accentColorForKind(action.kind)
            Surface(
                onClick = { onLaunchAction(action) },
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("chat_deeplink_${action.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = iconForKind(action.kind),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = action.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = action.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Launch ${action.label}",
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun QuickPromptWithDeepLinkRow(
    prompt: String,
    deepLinkAction: ChatDeepLinkAction?,
    onRunPrompt: () -> Unit,
    onLaunchAction: (ChatDeepLinkAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = onRunPrompt,
            shape = RoundedCornerShape(16.dp),
            color = CosmicCard.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, CosmicCardBorder),
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ChatBubble,
                    contentDescription = null,
                    tint = CoralAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (deepLinkAction != null) {
            val accent = accentColorForKind(deepLinkAction.kind)
            Surface(
                onClick = { onLaunchAction(deepLinkAction) },
                shape = RoundedCornerShape(16.dp),
                color = CosmicCard.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.75f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("quick_prompt_deeplink_${deepLinkAction.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = iconForKind(deepLinkAction.kind),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open ${deepLinkAction.label}",
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

private fun iconForKind(kind: DeepLinkKind): ImageVector = when (kind) {
    DeepLinkKind.WHATSAPP -> Icons.Filled.ChatBubble
    DeepLinkKind.YOUTUBE, DeepLinkKind.YOUTUBE_MUSIC -> Icons.Filled.PlayArrow
    DeepLinkKind.PHONE_CALL -> Icons.Filled.Call
    DeepLinkKind.SETTINGS -> Icons.Filled.Settings
    DeepLinkKind.CAMERA -> Icons.Filled.CameraAlt
    DeepLinkKind.GALLERY -> Icons.Filled.PhotoLibrary
    DeepLinkKind.INSTAGRAM, DeepLinkKind.FACEBOOK -> Icons.Filled.Launch
}

@Composable
private fun accentColorForKind(kind: DeepLinkKind): Color = when (kind) {
    DeepLinkKind.WHATSAPP -> EmeraldGlow
    DeepLinkKind.YOUTUBE, DeepLinkKind.YOUTUBE_MUSIC -> RosePrimary
    DeepLinkKind.INSTAGRAM -> CoralAccent
    DeepLinkKind.FACEBOOK, DeepLinkKind.SETTINGS, DeepLinkKind.CAMERA, DeepLinkKind.GALLERY, DeepLinkKind.PHONE_CALL -> MintSoft
}
