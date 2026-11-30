package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.example.ui.theme.OpenInNew
import com.example.ui.theme.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicObsidian
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.StaticThemeTokens
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class ApiPortalLink(
    val title: String,
    val subtitle: String,
    val url: String,
    val badgeLabel: String,
    val accentColor: Color,
    val testTag: String
)

object OfficialApiLinks {
    const val ELEVENLABS_API_KEYS = "https://elevenlabs.io/app/settings/api-keys"
    const val ELEVENLABS_VOICE_LIBRARY = "https://elevenlabs.io/app/voice-library"
    const val GEMINI_API_KEYS = "https://aistudio.google.com/app/apikey"
    const val GEMINI_MODELS_DOCS = "https://ai.google.dev/gemini-api/docs/models"
    const val YAHOO_FINANCE_MARKET = "https://finance.yahoo.com"

    val directory = listOf(
        ApiPortalLink(
            title = "ElevenLabs TTS API",
            subtitle = "elevenlabs.io/app/settings/api-keys",
            url = ELEVENLABS_API_KEYS,
            badgeLabel = "Get Key",
            accentColor = StaticThemeTokens.ElectricBlue,
            testTag = "directory_link_elevenlabs"
        ),
        ApiPortalLink(
            title = "ElevenLabs Voice IDs",
            subtitle = "elevenlabs.io/app/voice-library",
            url = ELEVENLABS_VOICE_LIBRARY,
            badgeLabel = "Voices",
            accentColor = StaticThemeTokens.ElectricPurple,
            testTag = "directory_link_elevenlabs_voices"
        ),
        ApiPortalLink(
            title = "Google Gemini API",
            subtitle = "aistudio.google.com/app/apikey",
            url = GEMINI_API_KEYS,
            badgeLabel = "Get Key",
            accentColor = StaticThemeTokens.ElectricCyan,
            testTag = "directory_link_gemini"
        ),
        ApiPortalLink(
            title = "Gemini Models Reference",
            subtitle = "ai.google.dev/gemini-api/docs/models",
            url = GEMINI_MODELS_DOCS,
            badgeLabel = "Docs",
            accentColor = StaticThemeTokens.ElectricPurple,
            testTag = "directory_link_gemini_docs"
        ),
        ApiPortalLink(
            title = "Stock Market Data API",
            subtitle = "finance.yahoo.com",
            url = YAHOO_FINANCE_MARKET,
            badgeLabel = "Open",
            accentColor = StaticThemeTokens.MintEmerald,
            testTag = "directory_link_market"
        )
    )
}

@Composable
fun ApiExternalLinkPill(
    label: String,
    url: String,
    accentColor: Color = Color.Unspecified,
    testTag: String,
    onOpenFailed: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val resolvedAccent = accentColor.takeOrElse { CoralAccent }
    val uriHandler = LocalUriHandler.current
    Surface(
        onClick = {
            runCatching { uriHandler.openUri(url) }
                .onFailure { onOpenFailed("Could not open link: $url") }
        },
        shape = RoundedCornerShape(50),
        color = resolvedAccent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, resolvedAccent.copy(alpha = 0.7f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = resolvedAccent,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open $label",
                tint = resolvedAccent,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun InlineApiLinkRow(
    label: String,
    url: String,
    accentColor: Color = Color.Unspecified,
    testTag: String,
    onOpenFailed: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val resolvedAccent = accentColor.takeOrElse { CoralAccent }
    val uriHandler = LocalUriHandler.current
    Surface(
        onClick = {
            runCatching { uriHandler.openUri(url) }
                .onFailure { onOpenFailed("Could not open link: $url") }
        },
        shape = RoundedCornerShape(12.dp),
        color = CosmicObsidian.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, resolvedAccent.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Link,
                contentDescription = null,
                tint = resolvedAccent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open $label",
                tint = resolvedAccent,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
fun ApiDirectoryLinksCard(
    onOpenFailed: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CosmicCard.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, CosmicCardBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("api_directory_links_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Link,
                    contentDescription = null,
                    tint = RosePrimary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "API Quick Links",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Official portals beside each integrated API",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            OfficialApiLinks.directory.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CosmicObsidian.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, CosmicCardBorder.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        ApiExternalLinkPill(
                            label = item.badgeLabel,
                            url = item.url,
                            accentColor = item.accentColor,
                            testTag = item.testTag,
                            onOpenFailed = onOpenFailed
                        )
                    }
                }
            }
        }
    }
}
