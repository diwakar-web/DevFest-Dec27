package com.pitchpulse.ai.ui.analysis

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.pitchpulse.ai.domain.model.PitchAnalysis
import com.pitchpulse.ai.domain.model.SamplePitchPresets
import com.pitchpulse.ai.domain.model.SyncStatus
import com.pitchpulse.ai.ui.components.MatContentCard
import com.pitchpulse.ai.ui.components.PitchPulseTopBar
import com.pitchpulse.ai.ui.components.ReadinessGaugeCard
import com.pitchpulse.ai.ui.components.SignalBreakdownCard
import com.pitchpulse.ai.ui.theme.LocalPitchPulseColors
import com.pitchpulse.ai.ui.theme.PitchPulseAITheme

@Composable
fun AnalysisDashboardRoute(
    onOpenMatrix: () -> Unit,
    onOpenQuestions: () -> Unit,
    viewModel: AnalysisDashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AnalysisDashboardScreen(
        analysis = uiState.analysis,
        onOpenMatrix = onOpenMatrix,
        onOpenQuestions = onOpenQuestions,
        onRetrySync = viewModel::onRetryCloudSync,
    )
}

@Composable
fun AnalysisDashboardScreen(
    analysis: PitchAnalysis?,
    onOpenMatrix: () -> Unit,
    onOpenQuestions: () -> Unit,
    onRetrySync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    val isWide = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            PitchPulseTopBar(
                title = "Analysis Dashboard",
                subtitle = analysis?.title ?: "No pitch selected",
                syncStatus = analysis?.syncStatus ?: SyncStatus.LOCAL_ONLY,
                onRetrySync = onRetrySync,
            )
        },
    ) { innerPadding ->
        if (analysis == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Enter a startup idea on Home to generate your analysis dashboard.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    ReadinessGaugeCard(
                        analysis = analysis,
                        modifier = Modifier.weight(1f),
                    )
                    SignalBreakdownCard(
                        signals = analysis.signals,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    MatContentCard(
                        title = "Problem",
                        body = analysis.problem,
                        badgeText = "PAIN",
                        modifier = Modifier.weight(1f),
                    )
                    MatContentCard(
                        title = "Solution & Value Prop",
                        body = analysis.solution,
                        badgeText = "VALUE",
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    MatContentCard(
                        title = "Target Customer",
                        body = analysis.targetCustomerInsight,
                        badgeText = "ICP",
                        modifier = Modifier.weight(1f),
                    )
                    BiggestRiskSpotlightCard(
                        biggestRisk = analysis.biggestRisk,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    BulletHighlightCard(
                        title = "Strengths",
                        items = analysis.strengths,
                        isWarning = false,
                        modifier = Modifier.weight(1f),
                    )
                    BulletHighlightCard(
                        title = "Blind Spots",
                        items = analysis.blindSpots,
                        isWarning = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                ReadinessGaugeCard(analysis = analysis)
                SignalBreakdownCard(signals = analysis.signals)
                MatContentCard(
                    title = "Problem",
                    body = analysis.problem,
                    badgeText = "PAIN",
                )
                MatContentCard(
                    title = "Solution & Value Prop",
                    body = analysis.solution,
                    badgeText = "VALUE",
                )
                MatContentCard(
                    title = "Target Customer",
                    body = analysis.targetCustomerInsight,
                    badgeText = "ICP",
                )
                BiggestRiskSpotlightCard(biggestRisk = analysis.biggestRisk)
                BulletHighlightCard(
                    title = "Strengths",
                    items = analysis.strengths,
                    isWarning = false,
                )
                BulletHighlightCard(
                    title = "Blind Spots",
                    items = analysis.blindSpots,
                    isWarning = true,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickNavDestinationCard(
                    title = "Assumption Matrix",
                    subtitle = "Inspect ${analysis.assumptions.size} plotted risks",
                    isPrimary = false,
                    onClick = onOpenMatrix,
                    modifier = Modifier.weight(1f),
                )
                QuickNavDestinationCard(
                    title = "Interview Questions",
                    subtitle = "${analysis.discoveryQuestions.size} unbiased scripts ready",
                    isPrimary = true,
                    onClick = onOpenQuestions,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BiggestRiskSpotlightCard(
    biggestRisk: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                )
                Text(
                    text = "Biggest Risk to Validate First",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            Text(
                text = biggestRisk,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun BulletHighlightCard(
    title: String,
    items: List<String>,
    isWarning: Boolean,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPitchPulseColors.current
    val accent = if (isWarning) semantic.warning else semantic.success
    val icon = if (isWarning) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircleOutline

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items.forEach { bullet ->
                Text(
                    text = "• $bullet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun QuickNavDestinationCard(
    title: String,
    subtitle: String,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (isPrimary) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val fg = if (isPrimary) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = bg,
        contentColor = fg,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = fg,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = fg.copy(alpha = 0.85f),
                )
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = fg,
            )
        }
    }
}

@Preview(name = "Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Preview(name = "Tablet", widthDp = 1024, heightDp = 768, showBackground = true)
@Composable
private fun AnalysisDashboardPreview() {
    PitchPulseAITheme {
        AnalysisDashboardScreen(
            analysis = SamplePitchPresets.createBakerySampleAnalysis(),
            onOpenMatrix = {},
            onOpenQuestions = {},
            onRetrySync = {},
        )
    }
}
