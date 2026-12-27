package com.pitchpulse.ai.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.pitchpulse.ai.domain.model.PitchAnalysis
import com.pitchpulse.ai.domain.model.SamplePitchPresets
import com.pitchpulse.ai.domain.model.SyncStatus
import com.pitchpulse.ai.domain.validation.InputValidator
import com.pitchpulse.ai.ui.components.PitchErrorBanner
import com.pitchpulse.ai.ui.components.PitchPulseTopBar
import com.pitchpulse.ai.ui.theme.LocalPitchPulseColors
import com.pitchpulse.ai.ui.theme.MonoMetricStyle
import com.pitchpulse.ai.ui.theme.PitchPulseAITheme

@Composable
fun HomeRoute(
    onNavigateToAnalysis: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.pendingNavigateToAnalysis) {
        if (uiState.pendingNavigateToAnalysis) {
            viewModel.onNavigationHandled()
            onNavigateToAnalysis()
        }
    }

    HomeScreen(
        uiState = uiState,
        onIdeaChange = viewModel::onStartupIdeaChanged,
        onCustomerChange = viewModel::onTargetCustomerChanged,
        onPersonaSelected = viewModel::onPersonaChipSelected,
        onAnalyzeClick = viewModel::onAnalyzeClicked,
        onLoadSampleClick = viewModel::onLoadSampleClicked,
        onSelectRecentPitch = viewModel::onSelectRecentPitch,
        onDismissError = viewModel::onDismissError,
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onIdeaChange: (String) -> Unit,
    onCustomerChange: (String) -> Unit,
    onPersonaSelected: (String) -> Unit,
    onAnalyzeClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    onSelectRecentPitch: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    val isWide = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val activeSync = uiState.recentPitches.firstOrNull { it.id == uiState.activePitchId }?.syncStatus
        ?: SyncStatus.LOCAL_ONLY

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            PitchPulseTopBar(
                title = "PitchPulse AI",
                subtitle = "Gemini Idea Validator",
                syncStatus = activeSync,
            )
        },
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    PitchInputCard(
                        uiState = uiState,
                        onIdeaChange = onIdeaChange,
                        onCustomerChange = onCustomerChange,
                        onPersonaSelected = onPersonaSelected,
                        onAnalyzeClick = onAnalyzeClick,
                        onLoadSampleClick = onLoadSampleClick,
                        onDismissError = onDismissError,
                        modifier = Modifier.weight(1.1f),
                    )
                    RecentPitchesSection(
                        pitches = uiState.recentPitches,
                        activePitchId = uiState.activePitchId,
                        onSelectPitch = onSelectRecentPitch,
                        modifier = Modifier.weight(0.9f),
                    )
                }
            } else {
                PitchInputCard(
                    uiState = uiState,
                    onIdeaChange = onIdeaChange,
                    onCustomerChange = onCustomerChange,
                    onPersonaSelected = onPersonaSelected,
                    onAnalyzeClick = onAnalyzeClick,
                    onLoadSampleClick = onLoadSampleClick,
                    onDismissError = onDismissError,
                )
                RecentPitchesSection(
                    pitches = uiState.recentPitches,
                    activePitchId = uiState.activePitchId,
                    onSelectPitch = onSelectRecentPitch,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PitchInputCard(
    uiState: HomeUiState,
    onIdeaChange: (String) -> Unit,
    onCustomerChange: (String) -> Unit,
    onPersonaSelected: (String) -> Unit,
    onAnalyzeClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Validate a startup idea",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = "Gemini 2.5",
                        style = MonoMetricStyle,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (uiState.error != null) {
                PitchErrorBanner(
                    error = uiState.error,
                    onRetry = if (uiState.error.canRetry) onAnalyzeClick else null,
                    onDismiss = onDismissError,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Startup Idea",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Text(
                        text = "${uiState.ideaCharCount}/${InputValidator.MAX_IDEA_CHARS}",
                        style = MonoMetricStyle,
                        color = if (uiState.ideaCharCount > 900) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }

                OutlinedTextField(
                    value = uiState.startupIdea,
                    onValueChange = onIdeaChange,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isAnalyzing,
                    minLines = 3,
                    maxLines = 6,
                    isError = uiState.ideaError != null,
                    placeholder = {
                        Text("Describe the core workflow, operational pain, and daily user context")
                    },
                    supportingText = {
                        Text(
                            text = uiState.ideaError
                                ?: "Include the core workflow, operational pain, and who feels it daily.",
                        )
                    },
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Target Customer",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Text(
                        text = "${uiState.customerCharCount}/${InputValidator.MAX_CUSTOMER_CHARS}",
                        style = MonoMetricStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                OutlinedTextField(
                    value = uiState.targetCustomer,
                    onValueChange = onCustomerChange,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isAnalyzing,
                    singleLine = true,
                    isError = uiState.customerError != null,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.PersonOutline,
                            contentDescription = null,
                        )
                    },
                    placeholder = {
                        Text("e.g., Independent bakery owners operating 1-3 storefronts")
                    },
                    supportingText = uiState.customerError?.let { msg -> { Text(msg) } },
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SamplePitchPresets.personaSuggestions.forEach { (chipLabel, fullPersona) ->
                        val selected = uiState.targetCustomer.equals(fullPersona, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { onPersonaSelected(fullPersona) },
                            enabled = !uiState.isAnalyzing,
                            label = { Text(chipLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onAnalyzeClick,
                    enabled = !uiState.isAnalyzing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    if (uiState.isAnalyzing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Analyzing with Gemini...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Analyze Idea")
                    }
                }

                OutlinedButton(
                    onClick = onLoadSampleClick,
                    enabled = !uiState.isAnalyzing,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Preview Sample Bakery Analysis")
                }
            }
        }
    }
}

@Composable
private fun RecentPitchesSection(
    pitches: List<PitchAnalysis>,
    activePitchId: String?,
    onSelectPitch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPitchPulseColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Recent Pitches",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "${pitches.size} saved",
                style = MonoMetricStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        pitches.forEach { pitch ->
            val isSelected = pitch.id == activePitchId
            val scoreBg = if (pitch.readinessScore >= 70) {
                semantic.successContainer
            } else {
                semantic.warningContainer
            }
            val scoreFg = if (pitch.readinessScore >= 70) {
                semantic.onSuccessContainer
            } else {
                semantic.onWarningContainer
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable { onSelectPitch(pitch.id) },
                shape = MaterialTheme.shapes.large,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.surfaceContainerLow
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = pitch.title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = scoreBg,
                        ) {
                            Text(
                                text = "${pitch.readinessScore}/100",
                                style = MonoMetricStyle,
                                color = scoreFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Text(
                        text = pitch.targetCustomer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${pitch.verifiedChecklistItems}/${pitch.totalChecklistItems} verified",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = pitch.approvalStatus.label,
                            style = MonoMetricStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Preview(name = "Tablet", widthDp = 1024, heightDp = 768, showBackground = true)
@Composable
private fun HomeScreenPreview() {
    val sample = SamplePitchPresets.createBakerySampleAnalysis()
    PitchPulseAITheme {
        HomeScreen(
            uiState = HomeUiState(
                startupIdea = sample.startupIdea,
                targetCustomer = sample.targetCustomer,
                recentPitches = listOf(sample),
                activePitchId = sample.id,
            ),
            onIdeaChange = {},
            onCustomerChange = {},
            onPersonaSelected = {},
            onAnalyzeClick = {},
            onLoadSampleClick = {},
            onSelectRecentPitch = {},
            onDismissError = {},
        )
    }
}
