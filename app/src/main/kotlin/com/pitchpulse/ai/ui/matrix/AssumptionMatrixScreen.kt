package com.pitchpulse.ai.ui.matrix

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.pitchpulse.ai.domain.model.Assumption
import com.pitchpulse.ai.domain.model.MatrixQuadrant
import com.pitchpulse.ai.domain.model.SamplePitchPresets
import com.pitchpulse.ai.domain.model.SyncStatus
import com.pitchpulse.ai.ui.components.PitchPulseTopBar
import com.pitchpulse.ai.ui.theme.LocalPitchPulseColors
import com.pitchpulse.ai.ui.theme.MonoMetricStyle
import com.pitchpulse.ai.ui.theme.PitchPulseAITheme
import kotlin.math.roundToInt

@Composable
fun AssumptionMatrixRoute(
    viewModel: AssumptionMatrixViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AssumptionMatrixScreen(
        uiState = uiState,
        onAssumptionSelected = viewModel::onAssumptionSelected,
        onRetrySync = viewModel::onRetrySync,
    )
}

@Composable
fun AssumptionMatrixScreen(
    uiState: AssumptionMatrixUiState,
    onAssumptionSelected: (String) -> Unit,
    onRetrySync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    val isWide = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val analysis = uiState.analysis

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            PitchPulseTopBar(
                title = "Assumption Matrix",
                subtitle = "Risk vs. Uncertainty",
                syncStatus = analysis?.syncStatus ?: SyncStatus.LOCAL_ONLY,
                onRetrySync = onRetrySync,
            )
        },
    ) { innerPadding ->
        if (analysis == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Run an idea analysis first to view plotted assumptions.",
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
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    QuadrantMatrixCard(
                        assumptions = analysis.assumptions,
                        selectedId = uiState.selectedAssumptionId,
                        onSelectAssumption = onAssumptionSelected,
                        modifier = Modifier.weight(1f),
                    )
                    AssumptionsListSection(
                        assumptions = analysis.assumptions,
                        selectedId = uiState.selectedAssumptionId,
                        onSelectAssumption = onAssumptionSelected,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                QuadrantMatrixCard(
                    assumptions = analysis.assumptions,
                    selectedId = uiState.selectedAssumptionId,
                    onSelectAssumption = onAssumptionSelected,
                )
                AssumptionsListSection(
                    assumptions = analysis.assumptions,
                    selectedId = uiState.selectedAssumptionId,
                    onSelectAssumption = onAssumptionSelected,
                )
            }
        }
    }
}

@Composable
private fun QuadrantMatrixCard(
    assumptions: List<Assumption>,
    selectedId: String?,
    onSelectAssumption: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Priority Quadrants",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "${assumptions.size} assumptions",
                    style = MonoMetricStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "RISK ↑",
                    style = MonoMetricStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Tap a pin to inspect",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
            ) {
                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()
                val dividerColor = MaterialTheme.colorScheme.outlineVariant
                val validateNextBg = Color(0x55FEF3C7)
                val testNowBg = Color(0x70FFDAD3)
                val monitorBg = MaterialTheme.colorScheme.surfaceContainerLow
                val deferBg = MaterialTheme.colorScheme.surfaceContainer

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gap = 6.dp.toPx()
                    val halfW = (size.width - gap) / 2f
                    val halfH = (size.height - gap) / 2f
                    val radius = CornerRadius(10.dp.toPx(), 10.dp.toPx())

                    drawRoundRect(validateNextBg, Offset.Zero, Size(halfW, halfH), radius)
                    drawRoundRect(testNowBg, Offset(halfW + gap, 0f), Size(halfW, halfH), radius)
                    drawRoundRect(monitorBg, Offset(0f, halfH + gap), Size(halfW, halfH), radius)
                    drawRoundRect(deferBg, Offset(halfW + gap, halfH + gap), Size(halfW, halfH), radius)

                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                    drawLine(
                        color = dividerColor,
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(size.width / 2f, size.height),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = dash,
                    )
                    drawLine(
                        color = dividerColor,
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = dash,
                    )
                }

                // Quadrant corner labels
                Text(
                    text = "VALIDATE NEXT",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF78350F),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                )
                Text(
                    text = "TEST IMMEDIATELY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                )
                Text(
                    text = "MONITOR",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                )
                Text(
                    text = "DEFER / WATCH",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                )

                val pinSizePx = with(androidx.compose.ui.platform.LocalDensity.current) { 30.dp.toPx() }
                assumptions.forEach { assumption ->
                    val xFraction = assumption.uncertaintyScore.coerceIn(8, 92) / 100f
                    val yFraction = 1f - (assumption.riskScore.coerceIn(8, 92) / 100f)
                    val offsetX = (widthPx * xFraction - pinSizePx / 2f).roundToInt()
                    val offsetY = (heightPx * yFraction - pinSizePx / 2f).roundToInt()
                    val isSelected = assumption.id == selectedId

                    MatrixPin(
                        number = assumption.orderNumber,
                        quadrant = assumption.quadrant,
                        isSelected = isSelected,
                        onClick = { onSelectAssumption(assumption.id) },
                        modifier = Modifier.offset { IntOffset(offsetX, offsetY) },
                    )
                }
            }

            Text(
                text = "UNCERTAINTY →",
                style = MonoMetricStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun MatrixPin(
    number: Int,
    quadrant: MatrixQuadrant,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPitchPulseColors.current
    val bgColor = when (quadrant) {
        MatrixQuadrant.TEST_IMMEDIATELY -> MaterialTheme.colorScheme.tertiary
        MatrixQuadrant.VALIDATE_NEXT -> semantic.warning
        MatrixQuadrant.DEFER_WATCH -> MaterialTheme.colorScheme.primary
        MatrixQuadrant.MONITOR -> MaterialTheme.colorScheme.secondary
    }

    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(
                width = if (isSelected) 3.dp else 2.dp,
                color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = number.toString(),
            style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
        )
    }
}

@Composable
private fun AssumptionsListSection(
    assumptions: List<Assumption>,
    selectedId: String?,
    onSelectAssumption: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPitchPulseColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Plotted Assumptions",
            style = MaterialTheme.typography.titleLarge,
        )

        assumptions.forEach { assumption ->
            val isExpanded = assumption.id == selectedId
            val pinColor = when (assumption.quadrant) {
                MatrixQuadrant.TEST_IMMEDIATELY -> MaterialTheme.colorScheme.tertiary
                MatrixQuadrant.VALIDATE_NEXT -> semantic.warning
                MatrixQuadrant.DEFER_WATCH -> MaterialTheme.colorScheme.primary
                MatrixQuadrant.MONITOR -> MaterialTheme.colorScheme.secondary
            }
            val severityBg = when (assumption.severityLabel.lowercase()) {
                "critical" -> MaterialTheme.colorScheme.errorContainer
                "high" -> semantic.warningContainer
                "medium" -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainer
            }
            val severityFg = when (assumption.severityLabel.lowercase()) {
                "critical" -> MaterialTheme.colorScheme.onErrorContainer
                "high" -> semantic.onWarningContainer
                "medium" -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable { onSelectAssumption(assumption.id) },
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(
                    width = if (isExpanded) 1.5.dp else 1.dp,
                    color = if (isExpanded) pinColor else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(pinColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = assumption.orderNumber.toString(),
                                style = MonoMetricStyle,
                                color = Color.White,
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = assumption.title,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = severityBg,
                                ) {
                                    Text(
                                        text = assumption.severityLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = severityFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                ) {
                                    Text(
                                        text = assumption.category.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }

                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = assumption.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Zone: ${assumption.quadrant.label} · Risk ${assumption.riskScore} · Uncertainty ${assumption.uncertaintyScore}",
                                style = MonoMetricStyle,
                                color = pinColor,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Preview(name = "Tablet", widthDp = 1024, heightDp = 768, showBackground = true)
@Composable
private fun AssumptionMatrixPreview() {
    val sample = SamplePitchPresets.createBakerySampleAnalysis()
    PitchPulseAITheme {
        AssumptionMatrixScreen(
            uiState = AssumptionMatrixUiState(
                analysis = sample,
                selectedAssumptionId = sample.assumptions.first().id,
            ),
            onAssumptionSelected = {},
            onRetrySync = {},
        )
    }
}
