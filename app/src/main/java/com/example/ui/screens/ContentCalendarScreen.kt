package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ContentItem
import com.example.data.model.ContentLanguage
import com.example.data.model.ContentStatus
import com.example.data.model.TikTokAccount
import com.example.ui.components.EmptyOrNoticeCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ContentCalendarScreen(
    items: List<ContentItem>,
    activeAccount: TikTokAccount?,
    preferredLanguage: ContentLanguage,
    isSignedIn: Boolean,
    isBusy: Boolean,
    onCreateDraft: (
        title: String,
        hook: String,
        caption: String,
        hashtagsRaw: String,
        language: ContentLanguage,
        status: ContentStatus,
        dateIso: String,
        timeLabel: String,
        reminderEnabled: Boolean
    ) -> Unit,
    onUpdateStatus: (ContentItem, ContentStatus, Boolean?) -> Unit,
    onDelete: (ContentItem) -> Unit,
    onRequireSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf("ALL") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filtered = remember(items, filter) {
        if (filter == "ALL") items else items.filter { it.status == filter }
    }

    if (showCreateDialog) {
        CreateDraftDialog(
            defaultLanguage = preferredLanguage,
            isBusy = isBusy,
            onDismiss = { showCreateDialog = false },
            onSave = { title, hook, caption, tags, lang, status, date, time, remind ->
                onCreateDraft(title, hook, caption, tags, lang, status, date, time, remind)
                showCreateDialog = false
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = EmeraldOk)
                    Text("Content Calendar", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                }
                Text("Plan drafts, captions, and safe posting reminders", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        item {
            GradientButton(
                text = if (isSignedIn) "New Draft or Reminder" else "Sign in to Schedule Drafts",
                icon = Icons.Filled.Add,
                onClick = {
                    if (!isSignedIn) onRequireSignIn()
                    else showCreateDialog = true
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "calendar_new_draft_button"
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL" to "All", "DRAFT" to "Drafts", "SCHEDULED" to "Scheduled", "PUBLISHED" to "Published").forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonPurple.copy(alpha = 0.28f),
                            selectedLabelColor = TextPrimary,
                            containerColor = CardSurface,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyOrNoticeCard(
                    icon = Icons.Filled.CalendarMonth,
                    title = "No posts in this view",
                    body = "Create a draft with your AI hook and caption or generate ideas in the Content Studio.",
                    actionLabel = "Add Draft",
                    onAction = {
                        if (!isSignedIn) onRequireSignIn()
                        else showCreateDialog = true
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { post ->
                val isDemo = post.id.startsWith("demo_")
                val statusColor = when (ContentStatus.fromRaw(post.status)) {
                    ContentStatus.PUBLISHED -> EmeraldOk
                    ContentStatus.SCHEDULED -> ElectricBlue
                    ContentStatus.REMINDED -> AmberWarn
                    ContentStatus.DRAFT -> NeonPurple
                }
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(ContentStatus.fromRaw(post.status).label, statusColor)
                            if (isDemo) StatusPill("DEMO", AmberWarn)
                            StatusPill(ContentLanguage.fromRaw(post.language).label, TextSecondary)
                        }
                        if (!isDemo) {
                            IconButton(onClick = { onDelete(post) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete draft", tint = RoseAlert, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(post.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "${post.accountUsername} · ${post.scheduledDateIso} ${post.scheduledTimeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                    if (!post.hook.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Hook: ${post.hook}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    if (!post.caption.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(post.caption, style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 3)
                    }
                    if (!post.hashtags.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(post.hashtags.joinToString(" "), style = MaterialTheme.typography.labelSmall, color = NeonPurple)
                    }
                    if (!isDemo) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = {
                                    val next = if (post.status == ContentStatus.PUBLISHED.name) ContentStatus.SCHEDULED else ContentStatus.PUBLISHED
                                    onUpdateStatus(post, next, null)
                                },
                                border = BorderStroke(1.dp, EmeraldOk),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp), tint = EmeraldOk)
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(if (post.status == ContentStatus.PUBLISHED.name) "Re-schedule" else "Mark Posted", color = EmeraldOk, maxLines = 1)
                            }
                            IconButton(onClick = {
                                onUpdateStatus(post, ContentStatus.fromRaw(post.status), !post.reminderEnabled)
                            }) {
                                Icon(
                                    imageVector = if (post.reminderEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                                    contentDescription = "Toggle reminder",
                                    tint = if (post.reminderEnabled) AmberWarn else TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateDraftDialog(
    defaultLanguage: ContentLanguage,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, ContentLanguage, ContentStatus, String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var hook by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("#TikTokGrowth #OrganicReach") }
    var dateIso by remember { mutableStateOf("2026-12-21") }
    var timeLabel by remember { mutableStateOf("8:00 PM PKT") }
    var language by remember { mutableStateOf(defaultLanguage) }
    var scheduleNow by remember { mutableStateOf(true) }
    var remind by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Create Content Draft", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Video Title *") },
                    singleLine = true,
                    colors = viralTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hook,
                    onValueChange = { hook = it },
                    label = { Text("Opening Hook (0-2s)") },
                    colors = viralTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Caption") },
                    colors = viralTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Hashtags") },
                    colors = viralTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateIso,
                        onValueChange = { dateIso = it },
                        label = { Text("Date") },
                        singleLine = true,
                        colors = viralTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = timeLabel,
                        onValueChange = { timeLabel = it },
                        label = { Text("Time") },
                        singleLine = true,
                        colors = viralTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Mark Scheduled & Reminder", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Switch(checked = scheduleNow && remind, onCheckedChange = { scheduleNow = it; remind = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.trim().isNotEmpty() && !isBusy,
                onClick = {
                    onSave(
                        title,
                        hook,
                        caption,
                        tags,
                        language,
                        if (scheduleNow) ContentStatus.SCHEDULED else ContentStatus.DRAFT,
                        dateIso,
                        timeLabel,
                        remind
                    )
                }
            ) { Text("Save", color = ElectricBlue) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
