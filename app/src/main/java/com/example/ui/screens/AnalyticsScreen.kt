package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountDataSource
import com.example.data.model.DemoSampleData
import com.example.data.model.TikTokAccount
import com.example.ui.components.AccountSwitcherStrip
import com.example.ui.components.ConnectionStatusBadge
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.EmptyOrNoticeCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientBarChart
import com.example.ui.components.MetricCard
import com.example.ui.components.SmoothAreaLineChart
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AnalyticsScreen(
    accounts: List<TikTokAccount>,
    activeAccount: TikTokAccount?,
    onSelectAccount: (TikTokAccount) -> Unit,
    onAddAccount: () -> Unit,
    onRequestOAuth: (TikTokAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    var reportPeriod by remember { mutableStateOf("Daily") }
    val isDemo = activeAccount?.dataSource == AccountDataSource.DEMO.name

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Analytics, contentDescription = null, tint = ElectricBlue)
                    Text("Analytics", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                }
                Text("Honest performance reporting · Zero fabricated metrics", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        item {
            AccountSwitcherStrip(
                accounts = accounts,
                selectedAccountId = activeAccount?.id,
                onSelect = onSelectAccount,
                onAddAccount = onAddAccount
            )
        }

        if (activeAccount == null) {
            item {
                EmptyOrNoticeCard(
                    icon = Icons.Filled.Analytics,
                    title = "Select or Add a Profile",
                    body = "Add a TikTok account profile or enable Demo Mode in Settings to preview the analytics dashboard.",
                    actionLabel = "Add TikTok Account",
                    onAction = onAddAccount
                )
            }
        } else if (!isDemo && activeAccount.dataSource != AccountDataSource.AUTHORIZED_API.name) {
            item {
                GlassCard(accentBorder = true) {
                    Text(activeAccount.username, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    ConnectionStatusBadge(activeAccount.connectionStatus, activeAccount.dataSource)
                }
            }
            item {
                EmptyOrNoticeCard(
                    icon = Icons.Filled.LinkOff,
                    title = "No Authorized Analytics Connected",
                    body = "Username-only accounts do not have live TikTok API access. To protect accuracy, ViralGrow AI never fabricates follower counts, views, or engagement rates. Queue TikTok OAuth once your Developer App credentials are ready.",
                    actionLabel = "Queue TikTok OAuth",
                    onAction = { onRequestOAuth(activeAccount) },
                    accent = AmberWarn
                )
            }
        } else {
            item {
                DemoModeBanner()
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Daily", "Weekly").forEach { period ->
                        FilterChip(
                            selected = reportPeriod == period,
                            onClick = { reportPeriod = period },
                            label = { Text("$period Report") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue.copy(alpha = 0.25f),
                                selectedLabelColor = ElectricBlue,
                                containerColor = CardSurface,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricCard("Followers", formatCompactCount(activeAccount.followersCount), "Sample $reportPeriod", ElectricBlue, Icons.Filled.Groups, Modifier.weight(1f))
                        MetricCard("Views", formatCompactCount(activeAccount.totalViews), "Sample $reportPeriod", NeonPurple, Icons.Filled.PlayArrow, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricCard("Likes", formatCompactCount(activeAccount.totalLikes), "Sample total", RoseAlert, Icons.Filled.Favorite, Modifier.weight(1f))
                        MetricCard("Comments", formatCompactCount(activeAccount.totalComments), "Sample total", HyperCyan, Icons.Filled.Comment, Modifier.weight(1f))
                    }
                    MetricCard("Engagement Rate", "${String.format("%.1f", activeAccount.engagementRate)}%", "Sample (Likes + Comments) / Views", EmeraldOk, Icons.Filled.TrendingUp, Modifier.fillMaxWidth())
                }
            }

            item {
                GlassCard {
                    Text(
                        text = if (reportPeriod == "Daily") "Daily Follower Growth (Sample)" else "Weekly Reach Growth (K Views · Sample)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (reportPeriod == "Daily") {
                        SmoothAreaLineChart(points = DemoSampleData.dailyFollowerTrend(activeAccount.id))
                    } else {
                        GradientBarChart(points = DemoSampleData.weeklyViewsTrend(activeAccount.id))
                    }
                }
            }

            item {
                Text("Video Performance Breakdown (Sample)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            items(DemoSampleData.sampleVideos(activeAccount.id), key = { it.id }) { vid ->
                val tagColor = when (vid.performanceTag) {
                    "Top Performer" -> EmeraldOk
                    "Strong" -> ElectricBlue
                    "Steady" -> NeonPurple
                    else -> AmberWarn
                }
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(vid.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                        StatusPill(vid.performanceTag, tagColor)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${formatCompactCount(vid.views)} views", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("${formatCompactCount(vid.likes)} likes", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("${vid.comments} comments", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("${vid.engagementRate}% eng", style = MaterialTheme.typography.bodySmall, color = ElectricBlue)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Avg Watch Retention", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text("${vid.retentionPct}%", style = MaterialTheme.typography.labelSmall, color = tagColor)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { vid.retentionPct / 100f },
                        color = tagColor,
                        trackColor = CardSurface,
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
                }
            }
        }
    }
}
