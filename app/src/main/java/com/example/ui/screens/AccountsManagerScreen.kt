package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountDataSource
import com.example.data.model.DemoSampleData
import com.example.data.model.TikTokAccount
import com.example.ui.components.ConnectionStatusBadge
import com.example.ui.components.EmptyOrNoticeCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientButton
import com.example.ui.components.InlineErrorBanner
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AccountsManagerScreen(
    accounts: List<TikTokAccount>,
    activeAccountId: String?,
    onSelectAccount: (TikTokAccount) -> Unit,
    onAddAccountClick: () -> Unit,
    onRequestOAuth: (TikTokAccount) -> Unit,
    onRemoveAccount: (TikTokAccount) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<TikTokAccount?>(null) }

    pendingDelete?.let { acc ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CardSurface,
            title = { Text("Remove ${acc.username}?", color = TextPrimary) },
            text = {
                Text(
                    "This removes the profile from your ViralGrow AI workspace. Your TikTok account itself is untouched.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveAccount(acc)
                        pendingDelete = null
                    }
                ) { Text("Remove", color = RoseAlert) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("accounts_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Column {
                        Text("Multi-Account Manager", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text("Manage & switch separate TikTok profiles", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }

        item {
            GradientButton(
                text = "Add TikTok Account Profile",
                icon = Icons.Filled.Add,
                onClick = onAddAccountClick,
                modifier = Modifier.fillMaxWidth(),
                testTag = "open_add_account_button"
            )
        }

        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Honest Connection Status", style = MaterialTheme.typography.titleSmall, color = ElectricBlue)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Username-only profiles stay labeled Unverified until official TikTok OAuth authorization succeeds on your backend. No account is ever falsely marked Connected.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        if (accounts.isEmpty()) {
            item {
                EmptyOrNoticeCard(
                    icon = Icons.Filled.Groups,
                    title = "No accounts added yet",
                    body = "Add one or multiple TikTok usernames to keep strategies, hooks, and content calendars organized independently.",
                    actionLabel = "Add First Profile",
                    onAction = onAddAccountClick
                )
            }
        } else {
            items(accounts, key = { it.id }) { acc ->
                val isSelected = acc.id == activeAccountId
                val isDemo = acc.dataSource == AccountDataSource.DEMO.name
                GlassCard(
                    accentBorder = isSelected,
                    onClick = { onSelectAccount(acc) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(NeonPurple.copy(alpha = 0.22f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = acc.username.removePrefix("@").take(1).uppercase().ifBlank { "T" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ElectricBlue
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(acc.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${acc.username} · ${acc.niche}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                        if (isSelected) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Active profile", tint = EmeraldOk, modifier = Modifier.size(20.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    ConnectionStatusBadge(acc.connectionStatus, acc.dataSource)

                    if (!acc.bio.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(acc.bio, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AccountMiniStat("Followers", if (isDemo) formatCompactCount(acc.followersCount) else "—")
                        AccountMiniStat("Views", if (isDemo) formatCompactCount(acc.totalViews) else "—")
                        AccountMiniStat("Eng.", if (isDemo) "${String.format("%.1f", acc.engagementRate)}%" else "—")
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onSelectAccount(acc) },
                            border = BorderStroke(1.dp, if (isSelected) EmeraldOk else ElectricBlue),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = if (isSelected) EmeraldOk else ElectricBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isSelected) "Active Profile" else "Switch To", maxLines = 1)
                        }
                        if (!isDemo) {
                            OutlinedButton(
                                onClick = { onRequestOAuth(acc) },
                                border = BorderStroke(1.dp, NeonPurple),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonPurple),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("OAuth", maxLines = 1)
                            }
                            IconButton(
                                onClick = { pendingDelete = acc },
                                modifier = Modifier.testTag("delete_account_${acc.id}")
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove account", tint = RoseAlert)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountMiniStat(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddTikTokAccountScreen(
    isBusy: Boolean,
    isSignedIn: Boolean,
    onSubmit: (username: String, displayName: String, niche: String, bio: String, markPendingOAuth: Boolean) -> Unit,
    onRequireSignIn: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var selectedNiche by remember { mutableStateOf(DemoSampleData.niches.first()) }
    var bio by remember { mutableStateOf("") }
    var markPendingOAuth by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("add_account_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Column {
                Text("Add TikTok Account", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text("Saved securely to your account workspace", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        if (!isSignedIn) {
            InlineErrorBanner("You are in Demo Preview. Sign in with Google to save your own TikTok account profiles to Firestore.")
        }

        GlassCard(accentBorder = true) {
            OutlinedTextField(
                value = username,
                onValueChange = {
                    username = it
                    validationError = null
                },
                label = { Text("TikTok Username") },
                placeholder = { Text("@yourhandle") },
                singleLine = true,
                colors = viralTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_account_username_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Profile Label / Display Name") },
                placeholder = { Text("e.g. Tech Tips PK") },
                singleLine = true,
                colors = viralTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_account_display_name_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("Primary Niche", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DemoSampleData.niches.forEach { niche ->
                    FilterChip(
                        selected = selectedNiche == niche,
                        onClick = { selectedNiche = niche },
                        label = { Text(niche, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonPurple.copy(alpha = 0.28f),
                            selectedLabelColor = TextPrimary,
                            containerColor = CardSurface,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(280) },
                label = { Text("Creator Goal / Bio Notes (Optional)") },
                placeholder = { Text("Target audience, posting style, language...") },
                minLines = 2,
                maxLines = 4,
                colors = viralTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { markPendingOAuth = !markPendingOAuth }
            ) {
                Checkbox(
                    checked = markPendingOAuth,
                    onCheckedChange = { markPendingOAuth = it }
                )
                Column {
                    Text("Queue for Official TikTok OAuth", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text(
                        "Marks status as Pending OAuth until Developer redirect completes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }

            if (validationError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                InlineErrorBanner(validationError!!)
            }

            Spacer(modifier = Modifier.height(16.dp))
            GradientButton(
                text = if (isSignedIn) "Save Unverified Profile" else "Sign in to Save Profile",
                loading = isBusy,
                onClick = {
                    if (!isSignedIn) {
                        onRequireSignIn()
                        return@GradientButton
                    }
                    val trimmed = username.trim().replace(" ", "")
                    if (trimmed.removePrefix("@").length < 2) {
                        validationError = "Please enter a valid TikTok username (at least 2 characters)."
                    } else if (trimmed.length > 63) {
                        validationError = "Username must be under 64 characters."
                    } else {
                        onSubmit(trimmed, displayName.trim(), selectedNiche, bio.trim(), markPendingOAuth)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "submit_add_account_button"
            )
        }
    }
}

@Composable
fun viralTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ElectricBlue,
    unfocusedBorderColor = BorderGlass,
    focusedLabelColor = ElectricBlue,
    unfocusedLabelColor = TextSecondary,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = ElectricBlue,
    focusedPlaceholderColor = TextMuted,
    unfocusedPlaceholderColor = TextMuted
)
