package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AccountDataSource
import com.example.data.model.ConnectionStatus
import com.example.data.model.TikTokAccount
import com.example.data.model.TrendPoint
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ViralBorderGradient
import com.example.ui.theme.ViralBrandGradient
import com.example.ui.theme.ViralCardGlowGradient
import com.example.ui.theme.VividViolet
import kotlin.math.abs

fun formatCompactCount(value: Long): String = when {
    abs(value) >= 1_000_000L -> String.format("%.1fM", value / 1_000_000.0)
    abs(value) >= 1_000L -> String.format("%.1fK", value / 1_000.0)
    else -> value.toString()
}

@Composable
fun ViralBackdrop(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "viralBackdrop")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbDrift"
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = ObsidianVoid)
        val w = size.width
        val h = size.height
        // Top-left glowing purple nebula
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonPurple.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(w * (0.15f + 0.10f * drift), h * (0.08f + 0.04f * drift)),
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = Offset(w * (0.15f + 0.10f * drift), h * (0.08f + 0.04f * drift))
        )
        // Mid-right electric blue glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ElectricBlue.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(w * (0.92f - 0.08f * drift), h * (0.38f + 0.05f * drift)),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * (0.92f - 0.08f * drift), h * (0.38f + 0.05f * drift))
        )
        // Bottom subtle cobalt glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(CobaltBlue.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(w * 0.45f, h * 0.94f),
                radius = w * 0.6f
            ),
            radius = w * 0.6f,
            center = Offset(w * 0.45f, h * 0.94f)
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val baseMod = modifier
        .clip(shape)
        .background(brush = ViralCardGlowGradient, shape = shape)
        .border(
            width = if (accentBorder) 1.2.dp else 0.9.dp,
            brush = if (accentBorder) ViralBorderGradient else Brush.linearGradient(listOf(BorderGlass, BorderGlass)),
            shape = shape
        )
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Column(
        modifier = baseMod.padding(contentPadding),
        content = content
    )
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    testTag: String = "gradient_button"
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .heightIn(min = 50.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .background(
                    brush = if (enabled) ViralBrandGradient else Brush.linearGradient(
                        listOf(CardSurfaceElevated, CardSurface)
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = TextPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (enabled) TextPrimary else TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ConnectionStatusBadge(statusRaw: String, dataSourceRaw: String) {
    val status = ConnectionStatus.fromRaw(statusRaw)
    val source = AccountDataSource.fromRaw(dataSourceRaw)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (source == AccountDataSource.DEMO) {
            StatusPill("DEMO DATA", AmberWarn, Icons.Filled.Science)
        }
        when (status) {
            ConnectionStatus.CONNECTED -> StatusPill("OAuth Connected", EmeraldOk, Icons.Filled.CheckCircle)
            ConnectionStatus.PENDING_OAUTH -> StatusPill("Pending OAuth", ElectricBlue, Icons.Filled.Schedule)
            ConnectionStatus.UNVERIFIED -> StatusPill("Unverified", TextSecondary, Icons.Filled.WarningAmber)
        }
    }
}

@Composable
fun DemoModeBanner(
    onSwitchOff: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = AmberWarn.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Science,
                contentDescription = "Demo Mode",
                tint = AmberWarn,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Demo Mode · Sample Data",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberWarn
                )
                Text(
                    text = "Charts & follower counts below are sample preview data — never live TikTok stats.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            if (onSwitchOff != null) {
                Text(
                    text = "Hide",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberWarn,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onSwitchOff)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun MetricCard(
    label: String,
    value: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(accent.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = TextPrimary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AccountSwitcherStrip(
    accounts: List<TikTokAccount>,
    selectedAccountId: String?,
    onSelect: (TikTokAccount) -> Unit,
    onAddAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(accounts, key = { it.id }) { acc ->
            val selected = acc.id == selectedAccountId
            val isDemo = acc.dataSource == AccountDataSource.DEMO.name
            Surface(
                color = if (selected) NeonPurple.copy(alpha = 0.25f) else CardSurface.copy(alpha = 0.85f),
                border = BorderStroke(
                    width = if (selected) 1.4.dp else 1.dp,
                    brush = if (selected) ViralBorderGradient else Brush.linearGradient(listOf(BorderGlass, BorderGlass))
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onSelect(acc) }
                    .testTag("account_chip_${acc.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                when {
                                    isDemo -> AmberWarn
                                    acc.connectionStatus == ConnectionStatus.PENDING_OAUTH.name -> ElectricBlue
                                    else -> TextMuted
                                },
                                CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = acc.username,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) TextPrimary else TextSecondary,
                            maxLines = 1
                        )
                        Text(
                            text = if (isDemo) "${acc.niche} · Demo" else "${acc.niche} · Unverified",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        item {
            Surface(
                color = ElectricBlue.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onAddAccount)
                    .testTag("account_chip_add")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add TikTok Account",
                        tint = ElectricBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Add Account",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricBlue
                    )
                }
            }
        }
    }
}

@Composable
fun SmoothAreaLineChart(
    points: List<TrendPoint>,
    lineColor: Color = ElectricBlue,
    secondaryColor: Color = VividViolet,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "chartReveal"
    )
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val padX = 12f
            val padTop = 16f
            val padBottom = 14f
            val chartW = (size.width - padX * 2).coerceAtLeast(1f)
            val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

            val minV = points.minOf { it.value }
            val maxV = points.maxOf { it.value }
            val span = (maxV - minV).coerceAtLeast(1f)

            // Horizontal subtle grid lines
            for (i in 0..3) {
                val y = padTop + chartH * (i / 3f)
                drawLine(
                    color = BorderGlass.copy(alpha = 0.25f),
                    start = Offset(padX, y),
                    end = Offset(size.width - padX, y),
                    strokeWidth = 1f
                )
            }

            val coords = points.mapIndexed { idx, pt ->
                val x = padX + (idx.toFloat() / (points.size - 1)) * chartW
                val normalized = (pt.value - minV) / span
                val y = padTop + chartH * (1f - normalized * progress)
                Offset(x, y)
            }

            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val cx = (prev.x + curr.x) / 2f
                    cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                }
            }

            val areaPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, padTop + chartH)
                lineTo(coords.first().x, padTop + chartH)
                close()
            }

            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(secondaryColor.copy(alpha = 0.36f), Color.Transparent),
                    startY = padTop,
                    endY = padTop + chartH
                )
            )
            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(listOf(secondaryColor, lineColor)),
                style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            coords.forEach { pt ->
                drawCircle(color = ObsidianVoid, radius = 8f, center = pt)
                drawCircle(color = HyperCyan, radius = 5f, center = pt)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
fun GradientBarChart(
    points: List<TrendPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "barReveal"
    )
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            val maxV = points.maxOf { it.value }.coerceAtLeast(1f)
            val gap = 18f
            val count = points.size
            val barW = ((size.width - gap * (count + 1)) / count).coerceAtLeast(10f)
            points.forEachIndexed { idx, pt ->
                val x = gap + idx * (barW + gap)
                val barH = (pt.value / maxV) * (size.height - 16f) * progress
                val y = size.height - barH
                drawRoundRect(
                    color = CardSurfaceElevated,
                    topLeft = Offset(x, 8f),
                    size = Size(barW, size.height - 8f),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(ElectricBlue, NeonPurple)),
                    topLeft = Offset(x, y),
                    size = Size(barW, barH.coerceAtLeast(4f)),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
fun EmptyOrNoticeCard(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    accent: Color = ElectricBlue,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(accent.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(12.dp))
                GradientButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

@Composable
fun InlineErrorBanner(message: String, modifier: Modifier = Modifier) {
    Surface(
        color = RoseAlert.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.ErrorOutline, contentDescription = "Error", tint = RoseAlert, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
        }
    }
}
