package com.engboost.buisnesslogic.ui.toolneuron.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.engboost.buisnesslogic.ui.toolneuron.components.StandardCard
import com.engboost.buisnesslogic.ui.toolneuron.icons.TnIcons
import com.engboost.buisnesslogic.ui.toolneuron.theme.LocalDimens
import com.engboost.buisnesslogic.ui.toolneuron.theme.Motion
import kotlinx.coroutines.delay

@Composable
fun SettingsScreen(
    innerPadding: PaddingValues,
    onOpenTheming: () -> Unit,
) {
    val dimens = LocalDimens.current
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(40)
        visible = true
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = dimens.screenPadding,
            end = dimens.screenPadding,
            top = innerPadding.calculateTopPadding() + dimens.spacingSm,
            bottom = innerPadding.calculateBottomPadding() + dimens.spacingSm,
        ),
        verticalArrangement = Arrangement.spacedBy(dimens.spacingXs),
    ) {
        itemsIndexed(SETTINGS_CARDS, key = { _, card -> card.title }) { index, card ->
            var ready by remember { mutableStateOf(false) }
            LaunchedEffect(visible) {
                if (visible) {
                    delay((index * 40).toLong())
                    ready = true
                }
            }
            AnimatedVisibility(
                visible = ready,
                enter = fadeIn(Motion.entrance()) + slideInVertically(Motion.entrance()) { it / 8 },
            ) {
                StandardCard(
                    title = card.title,
                    description = card.description,
                    icon = card.icon,
                    onClick = if (card.opensTheming) onOpenTheming else ({ }),
                    trailing = {
                        Icon(
                            imageVector = TnIcons.ArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(dimens.iconMd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
            }
        }
    }
}

private data class SettingsCard(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val opensTheming: Boolean = false,
)

private val SETTINGS_CARDS = listOf(
    SettingsCard("Chat & RAG", "Embeddings, rerank, retrieval debugging", TnIcons.MessageCircle),
    SettingsCard("Voice", "Default text-to-speech and speech-to-text", TnIcons.Volume),
    SettingsCard("Theming", "Mode, palette, and live preview", TnIcons.Sparkles, opensTheming = true),
    SettingsCard("Vision", "Image quality for VLM (multimodal) models", TnIcons.Photo),
    SettingsCard("Model", "Performance and per-model configuration", TnIcons.Sliders),
    SettingsCard("Plugins", "ONNX execution provider, installed plugins", TnIcons.Puzzle),
    SettingsCard("Privacy", "App lock, panic PIN, vault", TnIcons.Shield),
    SettingsCard("Diagnostics", "Recent errors, crashes, exportable bundle", TnIcons.AlertTriangle),
    SettingsCard("Storage", "Disk usage by category", TnIcons.HardDrive),
    SettingsCard("About", "Version, license, terms, credits", TnIcons.Info),
)
