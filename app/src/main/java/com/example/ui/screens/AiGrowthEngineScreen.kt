package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AiGenState
import com.example.data.model.AiOutputRecord
import com.example.data.model.AiToolType
import com.example.data.model.ContentLanguage
import com.example.data.model.DemoSampleData
import com.example.data.model.TikTokAccount
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.InlineErrorBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VividViolet

private val GrowthTools = listOf(
    AiToolType.GROWTH_STRATEGY,
    AiToolType.VIDEO_IDEAS,
    AiToolType.POSTING_SCHEDULE,
    AiToolType.LOW_PERF_FIX,
    AiToolType.WEEKLY_REPORT
)

@Composable
fun AiGrowthEngineScreen(
    activeAccount: TikTokAccount?,
    preferredLanguage: ContentLanguage,
    isDemoMode: Boolean,
    isSignedIn: Boolean,
    aiState: AiGenState,
    savedHistory: List<AiOutputRecord>,
    onRunAi: (AiToolType, ContentLanguage, String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onCopiedNotice: (String) -> Unit,
    onRequireSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var selectedTool by remember { mutableStateOf(AiToolType.GROWTH_STRATEGY) }
    var selectedLanguage by remember(preferredLanguage) { mutableStateOf(preferredLanguage) }
    var inputNotes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Insights, contentDescription = null, tint = VividViolet)
                    Text("AI Growth Engine", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                }
                Text(
                    text = if (activeAccount != null)
                        "Analyzing ${activeAccount.username} (${activeAccount.niche})"
                    else "Powered by Gemini via Firebase AI Logic",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Language Selector
        item {
            LanguageSelectorRow(
                selected = selectedLanguage,
                onSelect = { selectedLanguage = it }
            )
        }

        // Tool Selector Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GrowthTools.forEach { tool ->
                    FilterChip(
                        selected = selectedTool == tool,
                        onClick = { selectedTool = tool },
                        label = { Text(tool.shortLabel, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonPurple.copy(alpha = 0.30f),
                            selectedLabelColor = TextPrimary,
                            containerColor = CardSurface,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("growth_tool_${tool.name}")
                    )
                }
            }
        }

        // Prompt Card
        item {
            GlassCard(accentBorder = true) {
                Text(selectedTool.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isDemoMode) "Context uses clearly labeled Demo sample metrics."
                    else "No live metrics yet? Describe your recent video stats or topic for custom organic advice.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = inputNotes,
                    onValueChange = { inputNotes = it },
                    label = { Text("Topic, goal, or video issue") },
                    placeholder = {
                        Text(
                            when (selectedTool) {
                                AiToolType.LOW_PERF_FIX -> "e.g. Video got 250 views, drop-off at 2 seconds..."
                                AiToolType.POSTING_SCHEDULE -> "e.g. Pakistan audience, 4 videos/week..."
                                else -> "e.g. Growing a Tech Tips account to 10K organic followers..."
                            }
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    colors = viralTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("growth_engine_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                GradientButton(
                    text = if (isSignedIn) "Generate with Gemini AI" else "Sign in to Run Gemini AI",
                    icon = Icons.Filled.AutoAwesome,
                    loading = aiState is AiGenState.Loading,
                    onClick = {
                        if (!isSignedIn) onRequireSignIn()
                        else onRunAi(selectedTool, selectedLanguage, inputNotes)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "run_growth_engine_button"
                )
            }
        }

        // Live AI Response Card
        item {
            AiOutputPanel(
                aiState = aiState,
                onCopy = { text ->
                    clipboard.setText(AnnotatedString(text))
                    onCopiedNotice("Copied AI output to clipboard.")
                }
            )
        }

        // Recommended Posting Windows Card
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                    Text("Recommended Posting Windows (Sample)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(modifier = Modifier.height(10.dp))
                DemoSampleData.samplePostingSlots.forEach { slot ->
                    Column(modifier = Modifier.padding(vertical = 5.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${slot.day} · ${slot.window}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text("${slot.audienceActivity}%", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { slot.audienceActivity / 100f },
                            color = ElectricBlue,
                            trackColor = CardSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(slot.formatTip, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                }
            }
        }

        // Saved AI History
        if (savedHistory.isNotEmpty()) {
            item {
                Text("Saved AI Reports & Strategies", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            items(savedHistory.take(6), key = { it.id }) { record ->
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(record.toolType.replace("_", " "), VividViolet)
                        Row {
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(record.resultText))
                                    onCopiedNotice("Copied saved report.")
                                }
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", tint = ElectricBlue, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteHistory(record.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = RoseAlert, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Text(record.promptSummary, style = MaterialTheme.typography.labelMedium, color = TextSecondary, maxLines = 1)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(record.resultText, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 6)
                }
            }
        }
    }
}

@Composable
fun LanguageSelectorRow(
    selected: ContentLanguage,
    onSelect: (ContentLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ContentLanguage.entries.forEach { lang ->
            val isSelected = selected == lang
            Surface(
                color = if (isSelected) ElectricBlue.copy(alpha = 0.22f) else CardSurface,
                border = BorderStroke(1.dp, if (isSelected) ElectricBlue else com.example.ui.theme.BorderGlass),
                shape = RoundedCornerShape(12.dp),
                onClick = { onSelect(lang) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("lang_chip_${lang.name}")
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = lang.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) ElectricBlue else TextSecondary,
                        maxLines = 1
                    )
                    Text(
                        text = lang.nativeHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun AiOutputPanel(
    aiState: AiGenState,
    onCopy: (String) -> Unit,
    onSaveToDraft: ((String) -> Unit)? = null
) {
    when (aiState) {
        AiGenState.Idle -> Unit
        AiGenState.Loading -> {
            GlassCard {
                Text("Generating with Gemini AI...", style = MaterialTheme.typography.titleSmall, color = ElectricBlue)
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    color = ElectricBlue,
                    trackColor = CardSurface,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        is AiGenState.Streaming -> {
            GlassCard(accentBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill("Streaming Live", ElectricBlue, Icons.Filled.AutoAwesome)
                    Text(aiState.toolType.shortLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(aiState.text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            }
        }
        is AiGenState.Success -> {
            GlassCard(accentBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill("Gemini Ready", EmeraldOk, Icons.Filled.AutoAwesome)
                    Text(aiState.modelName, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(aiState.text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onCopy(aiState.text) },
                        border = BorderStroke(1.dp, ElectricBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy", color = ElectricBlue)
                    }
                    if (onSaveToDraft != null) {
                        OutlinedButton(
                            onClick = { onSaveToDraft(aiState.text) },
                            border = BorderStroke(1.dp, NeonPurple),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save Draft", color = NeonPurple)
                        }
                    }
                }
            }
        }
        is AiGenState.Error -> {
            InlineErrorBanner(aiState.message)
        }
    }
}
