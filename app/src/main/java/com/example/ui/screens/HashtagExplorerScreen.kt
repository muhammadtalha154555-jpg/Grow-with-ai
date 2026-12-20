package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.model.ContentLanguage
import com.example.data.model.HashtagIdea
import com.example.data.model.UiStreamState
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.InlineErrorBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HashtagExplorerScreen(
    preferredLanguage: ContentLanguage,
    hashtagsState: UiStreamState<List<HashtagIdea>>,
    hashtagsFromAi: Boolean,
    isSignedIn: Boolean,
    onExplore: (keyword: String, language: ContentLanguage) -> Unit,
    onCopiedNotice: (String) -> Unit,
    onRequireSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var keyword by remember { mutableStateOf("") }
    var selectedLanguage by remember(preferredLanguage) { mutableStateOf(preferredLanguage) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Tag, contentDescription = null, tint = HyperCyan)
                    Text("Hashtag Explorer", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                }
                Text("Discover balanced low/medium competition organic hashtag packs", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        item {
            LanguageSelectorRow(selected = selectedLanguage, onSelect = { selectedLanguage = it })
        }

        item {
            GlassCard(accentBorder = true) {
                OutlinedTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    label = { Text("Niche or Keyword") },
                    placeholder = { Text("e.g. Street food Pakistan, AI tools, Fitness...") },
                    singleLine = true,
                    colors = viralTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hashtag_keyword_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                GradientButton(
                    text = if (isSignedIn) "Explore with Gemini AI" else "Sign in for Live Hashtag AI",
                    icon = Icons.Filled.AutoAwesome,
                    loading = hashtagsState is UiStreamState.Loading,
                    onClick = {
                        if (!isSignedIn) onRequireSignIn()
                        else onExplore(keyword, selectedLanguage)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "explore_hashtags_button"
                )
            }
        }

        when (hashtagsState) {
            UiStreamState.Loading -> {
                item {
                    GlassCard {
                        Text("Curating strategic hashtags...", style = MaterialTheme.typography.titleSmall, color = ElectricBlue)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(color = ElectricBlue, trackColor = CardSurface, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            is UiStreamState.Error -> {
                item { InlineErrorBanner(hashtagsState.message) }
            }
            is UiStreamState.Success -> {
                val list = hashtagsState.data
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = if (hashtagsFromAi) "Gemini Generated" else "Sample Starter Pack",
                            color = if (hashtagsFromAi) EmeraldOk else AmberWarn
                        )
                        OutlinedButton(
                            onClick = {
                                val pack = list.joinToString(" ") { it.tag }
                                clipboard.setText(AnnotatedString(pack))
                                onCopiedNotice("Copied all ${list.size} hashtags!")
                            },
                            border = BorderStroke(1.dp, ElectricBlue),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp), tint = ElectricBlue)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Pack", color = ElectricBlue)
                        }
                    }
                }
                items(list, key = { it.tag + it.nicheFit }) { item ->
                    val compColor = when {
                        item.competition.contains("Low", ignoreCase = true) -> EmeraldOk
                        item.competition.contains("High", ignoreCase = true) -> AmberWarn
                        else -> ElectricBlue
                    }
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.tag, style = MaterialTheme.typography.titleLarge, color = ElectricBlue)
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(item.tag))
                                onCopiedNotice("Copied ${item.tag}")
                            }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy hashtag", tint = TextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill("${item.competition} Comp.", compColor)
                            StatusPill(item.reachTier, NeonPurple)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(item.whyItWorks, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("Best fit: ${item.nicheFit}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }
        }
    }
}
