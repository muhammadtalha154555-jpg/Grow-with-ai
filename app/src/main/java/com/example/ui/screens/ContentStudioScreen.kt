package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.model.AiGenState
import com.example.data.model.AiToolType
import com.example.data.model.ContentLanguage
import com.example.data.model.DemoSampleData
import com.example.data.model.TikTokAccount
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val StudioTools = listOf(
    AiToolType.VIDEO_IDEAS,
    AiToolType.HOOK,
    AiToolType.CAPTION,
    AiToolType.DESCRIPTION,
    AiToolType.HASHTAGS
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContentStudioScreen(
    activeAccount: TikTokAccount?,
    preferredLanguage: ContentLanguage,
    isSignedIn: Boolean,
    aiState: AiGenState,
    onGenerate: (AiToolType, ContentLanguage, String) -> Unit,
    onSaveOutputAsDraft: (title: String, body: String, language: ContentLanguage) -> Unit,
    onCopiedNotice: (String) -> Unit,
    onRequireSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var selectedTool by remember { mutableStateOf(AiToolType.VIDEO_IDEAS) }
    var selectedLanguage by remember(preferredLanguage) { mutableStateOf(preferredLanguage) }
    var topic by remember { mutableStateOf(activeAccount?.niche.orEmpty()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricBlue)
                    Text("AI Content Studio", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                }
                Text(
                    text = "Viral ideas, hooks, captions, SEO descriptions & hashtags",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            LanguageSelectorRow(
                selected = selectedLanguage,
                onSelect = { selectedLanguage = it }
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioTools.forEach { tool ->
                    FilterChip(
                        selected = selectedTool == tool,
                        onClick = { selectedTool = tool },
                        label = { Text(tool.shortLabel, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue.copy(alpha = 0.25f),
                            selectedLabelColor = ElectricBlue,
                            containerColor = CardSurface,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("studio_tool_${tool.name}")
                    )
                }
            }
        }

        item {
            GlassCard(accentBorder = true) {
                Text(selectedTool.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Video Topic / Niche / Product") },
                    placeholder = { Text("e.g. Budget smartphone tips, Desi biryani hack...") },
                    minLines = 2,
                    maxLines = 4,
                    colors = viralTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_topic_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("Quick Niche Presets", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DemoSampleData.niches.take(6).forEach { preset ->
                        FilterChip(
                            selected = topic == preset,
                            onClick = { topic = preset },
                            label = { Text(preset, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonPurple.copy(alpha = 0.25f),
                                selectedLabelColor = TextPrimary,
                                containerColor = CardSurface,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                GradientButton(
                    text = if (isSignedIn) "Generate ${selectedTool.shortLabel}" else "Sign in to Generate",
                    icon = Icons.Filled.AutoAwesome,
                    loading = aiState is AiGenState.Loading,
                    onClick = {
                        if (!isSignedIn) onRequireSignIn()
                        else onGenerate(selectedTool, selectedLanguage, topic)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "studio_generate_button"
                )
            }
        }

        item {
            AiOutputPanel(
                aiState = aiState,
                onCopy = { text ->
                    clipboard.setText(AnnotatedString(text))
                    onCopiedNotice("Copied to clipboard.")
                },
                onSaveToDraft = if (isSignedIn) {
                    { text ->
                        val title = "${selectedTool.shortLabel}: ${topic.ifBlank { activeAccount?.niche ?: "TikTok Post" }}".take(80)
                        onSaveOutputAsDraft(title, text, selectedLanguage)
                    }
                } else null
            )
        }
    }
}
