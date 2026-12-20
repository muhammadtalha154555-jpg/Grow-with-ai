package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountDataSource
import com.example.data.model.ContentItem
import com.example.data.model.DemoSampleData
import com.example.data.model.TikTokAccount
import com.example.ui.components.AccountSwitcherStrip
import com.example.ui.components.ConnectionStatusBadge
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.EmptyOrNoticeCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricCard
import com.example.ui.components.SmoothAreaLineChart
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VividViolet

@Composable
fun ViralDashboardScreen(
    displayName: String,
    accounts: List<TikTokAccount>,
    activeAccount: TikTokAccount?,
    demoModeActive: Boolean,
    upcomingItems: List<ContentItem>,
    onSelectAccount: (TikTokAccount) -> Unit,
    onHideDemoMode: (() -> Unit)?,
    onOpenAddAccount: () -> Unit,
    onOpenAccountsManager: () -> Unit,
    onOpenGrowthEngine: () -> Unit,
    onOpenContentStudio: () -> Unit,
    onOpenHashtagExplorer: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActiveDemo = activeAccount?.dataSource == AccountDataSource.DEMO.name
    val hasMetrics = isActiveDemo || activeAccount?.dataSource == AccountDataSource.AUTHORIZED_API.name

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Welcome back, ${displayName.substringBefore(" ")}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Your organic multi-account TikTok command center",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        if (demoModeActive) {
            item {
                DemoModeBanner(onSwitchOff = onHideDemoMode)
            }
        }

        // Account Switcher Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active TikTok Profile",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "Manage (${accounts.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricBlue,
                        modifier = Modifier
                            .clickable(onClick = onOpenAccountsManager)
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                            .testTag("dashboard_manage_accounts")
                    )
                }
                AccountSwitcherStrip(
                    accounts = accounts,
                    selectedAccountId = activeAccount?.id,
                    onSelect = onSelectAccount,
                    onAddAccount = onOpenAddAccount
                )
            }
        }

        // Active Account Overview Card or Empty State
        item {
            if (activeAccount == null) {
                EmptyOrNoticeCard(
                    icon = Icons.Filled.Groups,
                    title = "No TikTok Profile Added Yet",
                    body = "Add your TikTok username to unlock tailored AI growth strategies, hooks, Urdu/Roman Urdu captions, and calendar reminders. Profiles remain Unverified until OAuth connects.",
                    actionLabel = "Add TikTok Account",
                    onAction = onOpenAddAccount
                )
            } else {
                GlassCard(accentBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeAccount.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "${activeAccount.username} · ${activeAccount.niche}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ConnectionStatusBadge(activeAccount.connectionStatus, activeAccount.dataSource)
                    if (!hasMetrics) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No authorized TikTok API analytics connected yet. We never fabricate numbers — use AI Studio with this niche or connect TikTok OAuth once configured.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        label = "Followers",
                        value = if (hasMetrics) formatCompactCount(activeAccount!!.followersCount) else "—",
                        subtitle = if (isActiveDemo) "Sample +6.8% / wk" else if (hasMetrics) "Authorized API" else "Awaiting OAuth",
                        accent = ElectricBlue,
                        icon = Icons.Filled.Groups,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = "Video Views",
                        value = if (hasMetrics) formatCompactCount(activeAccount!!.totalViews) else "—",
                        subtitle = if (isActiveDemo) "Sample 7-day peak" else if (hasMetrics) "Authorized API" else "Awaiting OAuth",
                        accent = NeonPurple,
                        icon = Icons.Filled.PlayArrow,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        label = "Total Likes",
                        value = if (hasMetrics) formatCompactCount(activeAccount!!.totalLikes) else "—",
                        subtitle = if (isActiveDemo) "Sample organic reach" else if (hasMetrics) "Authorized API" else "Awaiting OAuth",
                        accent = RoseAlert,
                        icon = Icons.Filled.Favorite,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = "Engagement",
                        value = if (hasMetrics) "${String.format("%.1f", activeAccount!!.engagementRate)}%" else "—",
                        subtitle = if (isActiveDemo) "Sample avg rate" else if (hasMetrics) "Authorized API" else "Awaiting OAuth",
                        accent = EmeraldOk,
                        icon = Icons.Filled.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Follower Growth Trend Chart
        if (isActiveDemo && activeAccount != null) {
            item {
                GlassCard(onClick = onOpenAnalytics) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Follower Growth Trend", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Sample 7-day curve · Demo Mode", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = "View Analytics", tint = ElectricBlue)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SmoothAreaLineChart(points = DemoSampleData.dailyFollowerTrend(activeAccount.id))
                }
            }
        }

        // Quick Actions Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Quick Workspace Actions", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile("AI Growth Engine", "Strategy & Reports", Icons.Filled.Insights, NeonPurple, onOpenGrowthEngine, Modifier.weight(1f), "quick_growth")
                    QuickActionTile("Content Studio", "Ideas, Hooks, Urdu", Icons.Filled.AutoAwesome, ElectricBlue, onOpenContentStudio, Modifier.weight(1f), "quick_studio")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile("Hashtag Explorer", "Balanced organic sets", Icons.Filled.Tag, HyperCyan, onOpenHashtagExplorer, Modifier.weight(1f), "quick_hashtags")
                    QuickActionTile("Content Calendar", "Drafts & Reminders", Icons.Filled.CalendarMonth, EmeraldOk, onOpenCalendar, Modifier.weight(1f), "quick_calendar")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile("Add Account", "Multi-profile setup", Icons.Filled.AddCircleOutline, VividViolet, onOpenAddAccount, Modifier.weight(1f), "quick_add_account")
                    QuickActionTile("Full Analytics", "Views & Retention", Icons.Filled.TrendingUp, ElectricBlue, onOpenAnalytics, Modifier.weight(1f), "quick_analytics")
                }
            }
        }

        // Upcoming Scheduled Posts Preview
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Upcoming Schedule", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = "Open Calendar",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricBlue,
                        modifier = Modifier.clickable(onClick = onOpenCalendar)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (upcomingItems.isEmpty()) {
                    Text(
                        text = "No drafts scheduled yet. Generate a hook in Content Studio and save it to your calendar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    upcomingItems.take(3).forEach { post ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(if (post.status == "SCHEDULED") ElectricBlue else NeonPurple, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(post.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
                                Text(
                                    "${post.accountUsername} · ${post.scheduledDateIso} ${post.scheduledTimeLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                    maxLines = 1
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
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    GlassCard(
        modifier = modifier.testTag(testTag),
        onClick = onClick,
        contentPadding = PaddingValues(13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(accent.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 1)
    }
}
