package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ContentLanguage
import com.example.data.model.GrowthNotification
import com.example.data.model.NotificationCategory
import com.example.data.model.ViralUserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsNotificationsScreen(
    profile: ViralUserProfile?,
    userEmail: String?,
    isSignedIn: Boolean,
    demoModeEnabled: Boolean,
    notifications: List<GrowthNotification>,
    onToggleDemoMode: (Boolean) -> Unit,
    onSelectLanguage: (ContentLanguage) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onToggleWeeklyReport: (Boolean) -> Unit,
    onMarkNotificationRead: (GrowthNotification) -> Unit,
    onDeleteNotification: (GrowthNotification) -> Unit,
    onOpenAccountsManager: () -> Unit,
    onSignOut: () -> Unit,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeLang = ContentLanguage.fromRaw(profile?.preferredLanguage)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Settings, contentDescription = null, tint = NeonPurple)
                    Text("Settings & Alerts", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                }
                Text(userEmail ?: "Demo Preview Mode", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        // Preferences Card
        item {
            GlassCard(accentBorder = true) {
                Text("Preferences", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(10.dp))

                Text("Default AI Content Language", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                LanguageSelectorRow(
                    selected = activeLang,
                    onSelect = onSelectLanguage
                )

                Spacer(modifier = Modifier.height(14.dp))
                PrefToggleRow(
                    title = "Demo Mode (Sample Data)",
                    subtitle = "Show clearly labeled sample metrics & charts for previewing features",
                    checked = demoModeEnabled,
                    onCheckedChange = onToggleDemoMode
                )
                PrefToggleRow(
                    title = "Posting Reminders",
                    subtitle = "Create in-app alerts when content is scheduled",
                    checked = profile?.remindersEnabled ?: true,
                    onCheckedChange = onToggleReminders
                )
                PrefToggleRow(
                    title = "Weekly Growth Reports",
                    subtitle = "Prepare weekly organic summary snapshots",
                    checked = profile?.weeklyReportEnabled ?: true,
                    onCheckedChange = onToggleWeeklyReport
                )
            }
        }

        // TikTok OAuth Setup Card
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Link, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                    Text("Official TikTok OAuth Status", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Username-only profiles stay Unverified until you configure approved TikTok Developer OAuth credentials (Client Key, Secret, and server-side Redirect URI callback). ViralGrow AI never stores passwords or simulates unauthorized connections.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenAccountsManager,
                    border = BorderStroke(1.dp, ElectricBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Multi-Account Manager", color = ElectricBlue)
                }
            }
        }

        // Organic Policy Card
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(18.dp))
                    Text("Organic Growth Guarantee", style = MaterialTheme.typography.titleMedium, color = EmeraldOk)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "ViralGrow AI strictly prohibits fake views, automated likes, bot comments, engagement pods, or scraping. All strategies focus on creative hooks, retention, SEO, and safe scheduling reminders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Notification Center
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Notifications, contentDescription = null, tint = AmberWarn, modifier = Modifier.size(18.dp))
                Text("Notification Center (${notifications.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
        }

        if (notifications.isEmpty()) {
            item {
                GlassCard {
                    Text("All caught up — no active alerts.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        } else {
            items(notifications, key = { it.id }) { notif ->
                val isDemo = notif.id.startsWith("demo_")
                val badgeColor = when (NotificationCategory.fromRaw(notif.category)) {
                    NotificationCategory.REMINDER -> AmberWarn
                    NotificationCategory.GROWTH_TIP -> ElectricBlue
                    NotificationCategory.ACCOUNT -> NeonPurple
                    NotificationCategory.SYSTEM -> EmeraldOk
                }
                GlassCard(
                    modifier = Modifier.clickable { if (!notif.read) onMarkNotificationRead(notif) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(NotificationCategory.fromRaw(notif.category).label, badgeColor)
                            if (!notif.read) StatusPill("New", ElectricBlue)
                        }
                        if (!isDemo) {
                            Row {
                                if (!notif.read) {
                                    IconButton(onClick = { onMarkNotificationRead(notif) }) {
                                        Icon(Icons.Filled.Check, contentDescription = "Mark read", tint = EmeraldOk, modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(onClick = { onDeleteNotification(notif) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete notification", tint = RoseAlert, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(notif.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text(notif.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        // Auth Action
        item {
            Spacer(modifier = Modifier.height(4.dp))
            if (isSignedIn) {
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseAlert),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            } else {
                OutlinedButton(
                    onClick = onSignInClick,
                    border = BorderStroke(1.dp, ElectricBlue),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricBlue),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Exit Demo & Sign In with Google")
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PrefToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
