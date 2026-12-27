package com.pitchpulse.ai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pitchpulse.ai.domain.error.PitchPulseError
import com.pitchpulse.ai.domain.model.PitchAnalysis
import com.pitchpulse.ai.domain.model.SignalMetrics
import com.pitchpulse.ai.domain.model.SyncStatus
import com.pitchpulse.ai.ui.theme.LocalPitchPulseColors
import com.pitchpulse.ai.ui.theme.MonoMetricStyle

@Composable
fun PitchPulseLogoMark(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(36.dp),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primary,
    ) {
        Canvas(modifier = Modifier.padding(8.dp)) {
            val w = size.width
            val h = size.height
            val pulse = Path().apply {
                moveTo(0f, h * 0.55f)
                lineTo(w * 0.22f, h * 0.55f)
                lineTo(w * 0.36f, h * 0.16f)
                lineTo(w * 0.54f, h * 0.86f)
                lineTo(w * 0.68f, h * 0.34f)
                lineTo(w * 0.78f, h * 0.55f)
                lineTo(w, h * 0.55f)
            }
            drawPath(
                path = pulse,
                color = Color.White,
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PitchPulseTopBar(
    title: String,
    subtitle: String,
    syncStatus: SyncStatus,
    onRetrySync: (() -> Unit)? = null,
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PitchPulseLogoMark()
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        actions = {
            SyncStatusPill(
                syncStatus = syncStatus,
                onClick = onRetrySync,
                modifier = Modifier.padding(end = 12.dp),
            )
        },
    )
}

@Composable
fun SyncStatusPill(
    syncStatus: SyncStatus,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val semantic = LocalPitchPulseColors.current
    val (bg, fg, icon) = when (syncStatus) {
        SyncStatus.SYNCED -> Triple(
            semantic.successContainer,
            semantic.onSuccessContainer,
            Icons.Rounded.Check,
        )
        SyncStatus.LOCAL_ONLY -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Rounded.Check,
        )
        SyncStatus.SYNC_FAILED -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Rounded.CloudOff,
        )
    }

    Surface(
        modifier = modifier
            .clip(CircleShape)
            .then(
                if (syncStatus == SyncStatus.SYNC_FAILED && onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            ),
        shape = CircleShape,
        color = bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = syncStatus.label,
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = syncStatus.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
            )
        }
    }
}

@Composable
fun ReadinessGaugeCard(
    analysis: PitchAnalysis,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPitchPulseColors.current
    val criticalCount = analysis.assumptions.count {
        it.severityLabel.equals("Critical", ignoreCase = true)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = semantic.spotlightSurface,
        contentColor = semantic.onSpotlightSurface,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Idea Readiness Score",
                        style = MaterialTheme.typography.titleLarge,
                        color = semantic.onSpotlightSurface,
                    )
                    Text(
                        text = analysis.targetCustomer,
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.onSpotlightSurface.copy(alpha = 0.78f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = analysis.readinessVerdict.uppercase(),
                        style = MonoMetricStyle,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                val trackColor = Color(0xFF434847)
                val arcColor = semantic.spotlightAccent
                val sweep = 180f * (analysis.readinessScore.coerceIn(0, 100) / 100f)

                Canvas(modifier = Modifier.size(width = 220.dp, height = 120.dp)) {
                    val strokeWidth = 14.dp.toPx()
                    val diameter = size.width - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f + 10.dp.toPx())
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = trackColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = arcColor,
                        startAngle = 180f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 8.dp),
                ) {
                    Text(
                        text = analysis.readinessScore.toString(),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = semantic.onSpotlightSurface,
                        style = MaterialTheme.typography.displayLarge,
                    )
                    Text(
                        text = "OUT OF 100",
                        style = MonoMetricStyle,
                        color = semantic.onSpotlightSurface.copy(alpha = 0.72f),
                    )
                }
            }

            HorizontalDivider(color = semantic.onSpotlightSurface.copy(alpha = 0.16f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Risk Assumptions",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.onSpotlightSurface.copy(alpha = 0.75f),
                    )
                    Text(
                        text = "${analysis.assumptions.size} mapped ($criticalCount critical)",
                        style = MonoMetricStyle,
                        color = semantic.spotlightAccent,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Discovery Script",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.onSpotlightSurface.copy(alpha = 0.75f),
                    )
                    Text(
                        text = "${analysis.discoveryQuestions.size} questions ready",
                        style = MonoMetricStyle,
                        color = semantic.onSpotlightSurface,
                    )
                }
            }
        }
    }
}

@Composable
fun SignalBreakdownCard(
    signals: SignalMetrics,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPitchPulseColors.current
    val items = listOf(
        Triple("Problem Urgency", signals.problemUrgency, semantic.vizTeal),
        Triple("ICP Clarity", signals.icpClarity, semantic.vizMint),
        Triple("Willingness to Pay", signals.willingnessToPay, semantic.vizAmber),
        Triple("Execution Risk", signals.executionRisk, semantic.vizCoral),
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Signal Breakdown",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "4 dimensions",
                    style = MonoMetricStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            items.forEach { (label, score, color) ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(
                            text = "${score.coerceIn(0, 100)}%",
                            style = MonoMetricStyle,
                            color = color,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(score.coerceIn(0, 100) / 100f)
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MatContentCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (badgeText != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun PitchErrorBanner(
    error: PitchPulseError,
    onRetry: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = error.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            Text(
                text = error.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            if (error.canRetry && onRetry != null || onDismiss != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (error.canRetry && onRetry != null) {
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                    if (onDismiss != null) {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        ) {
                            Text("Dismiss")
                        }
                    }
                }
            }
        }
    }
}
