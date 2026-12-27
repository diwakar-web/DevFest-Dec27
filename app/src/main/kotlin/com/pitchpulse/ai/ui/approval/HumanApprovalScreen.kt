package com.pitchpulse.ai.ui.approval

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.pitchpulse.ai.domain.model.DiscoveryQuestion
import com.pitchpulse.ai.domain.model.PitchAnalysis
import com.pitchpulse.ai.domain.model.ReviewDecision
import com.pitchpulse.ai.domain.model.SamplePitchPresets
import com.pitchpulse.ai.domain.model.SyncStatus
import com.pitchpulse.ai.ui.components.PitchErrorBanner
import com.pitchpulse.ai.ui.components.PitchPulseTopBar
import com.pitchpulse.ai.ui.questions.EditQuestionDialog
import com.pitchpulse.ai.ui.theme.LocalPitchPulseColors
import com.pitchpulse.ai.ui.theme.MonoMetricStyle
import com.pitchpulse.ai.ui.theme.PitchPulseAITheme

@Composable
fun HumanApprovalRoute(
    viewModel: HumanApprovalViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HumanApprovalScreen(
        uiState = uiState,
        onInsightsDecision = viewModel::onInsightsDecision,
        onAssumptionsDecision = viewModel::onAssumptionsDecision,
        onQuestionDecision = viewModel::onQuestionDecision,
        onStartEditQuestion = viewModel::onStartEditQuestion,
        onDismissEdit = viewModel::onDismissEdit,
        onSaveEditedQuestion = viewModel::onSaveEditedQuestion,
        onDeleteQuestion = viewModel::onDeleteQuestion,
        onFounderNotesChange = viewModel::onFounderNotesChanged,
        onApproveAndSave = viewModel::onApproveAndSaveClicked,
        onDismissMessages = viewModel::onDismissMessages,
    )
}

@Composable
fun HumanApprovalScreen(
    uiState: HumanApprovalUiState,
    onInsightsDecision: (ReviewDecision) -> Unit,
    onAssumptionsDecision: (ReviewDecision) -> Unit,
    onQuestionDecision: (String, ReviewDecision) -> Unit,
    onStartEditQuestion: (DiscoveryQuestion) -> Unit,
    onDismissEdit: () -> Unit,
    onSaveEditedQuestion: (String, String, String) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onFounderNotesChange: (String) -> Unit,
    onApproveAndSave: () -> Unit,
    onDismissMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    val isWide = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val analysis = uiState.analysis

    if (uiState.editingQuestion != null) {
        EditQuestionDialog(
            question = uiState.editingQuestion,
            onDismiss = onDismissEdit,
            onSave = { newText, newValidates ->
                onSaveEditedQuestion(uiState.editingQuestion.id, newText, newValidates)
            },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            PitchPulseTopBar(
                title = "Human Approval",
                subtitle = "Founder Sign-Off",
                syncStatus = analysis?.syncStatus ?: SyncStatus.LOCAL_ONLY,
                onRetrySync = onApproveAndSave,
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
                    text = "Analyze a startup idea first before reviewing for approval.",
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
                .imePadding()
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
                    Column(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ReviewProgressCard(analysis = analysis)
                        ReviewChecklistItems(
                            analysis = analysis,
                            onInsightsDecision = onInsightsDecision,
                            onAssumptionsDecision = onAssumptionsDecision,
                            onQuestionDecision = onQuestionDecision,
                            onEditQuestion = onStartEditQuestion,
                            onDeleteQuestion = onDeleteQuestion,
                        )
                    }

                    ApprovalSignOffPanel(
                        uiState = uiState,
                        analysis = analysis,
                        onFounderNotesChange = onFounderNotesChange,
                        onApproveAndSave = onApproveAndSave,
                        onDismissMessages = onDismissMessages,
                        modifier = Modifier.weight(0.9f),
                    )
                }
            } else {
                ReviewProgressCard(analysis = analysis)
                ReviewChecklistItems(
                    analysis = analysis,
                    onInsightsDecision = onInsightsDecision,
                    onAssumptionsDecision = onAssumptionsDecision,
                    onQuestionDecision = onQuestionDecision,
                    onEditQuestion = onStartEditQuestion,
                    onDeleteQuestion = onDeleteQuestion,
                )
                ApprovalSignOffPanel(
                    uiState = uiState,
                    analysis = analysis,
                    onFounderNotesChange = onFounderNotesChange,
                    onApproveAndSave = onApproveAndSave,
                    onDismissMessages = onDismissMessages,
                )
            }
        }
    }
}

@Composable
private fun ReviewProgressCard(
    analysis: PitchAnalysis,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPitchPulseColors.current
    val ratio = if (analysis.totalChecklistItems == 0) 0f else {
        analysis.verifiedChecklistItems.toFloat() / analysis.totalChecklistItems.toFloat()
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = semantic.spotlightSurface,
        contentColor = semantic.onSpotlightSurface,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Review Progress",
                    style = MaterialTheme.typography.titleMedium,
                    color = semantic.onSpotlightSurface,
                )
                Text(
                    text = "${analysis.verifiedChecklistItems}/${analysis.totalChecklistItems} items verified",
                    style = MonoMetricStyle,
                    color = semantic.spotlightAccent,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(semantic.onSpotlightSurface.copy(alpha = 0.2f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio.coerceIn(0f, 1f))
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(semantic.spotlightAccent),
                )
            }

            Text(
                text = "Inspect Gemini AI insights and edit or delete interview questions before committing to Firebase.",
                style = MaterialTheme.typography.bodySmall,
                color = semantic.onSpotlightSurface.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun ReviewChecklistItems(
    analysis: PitchAnalysis,
    onInsightsDecision: (ReviewDecision) -> Unit,
    onAssumptionsDecision: (ReviewDecision) -> Unit,
    onQuestionDecision: (String, ReviewDecision) -> Unit,
    onEditQuestion: (DiscoveryQuestion) -> Unit,
    onDeleteQuestion: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ApprovalToggleCard(
            sectionLabel = "SECTION 1 · AI INSIGHTS",
            title = "Readiness (${analysis.readinessScore}/100) & Problem/Solution",
            subtitle = analysis.valuePropositionSummary,
            decision = analysis.insightsReview,
            onDecisionChange = onInsightsDecision,
        )

        ApprovalToggleCard(
            sectionLabel = "SECTION 2 · ASSUMPTIONS & BIGGEST RISK",
            title = "${analysis.assumptions.size} Risk Assumptions Mapped",
            subtitle = analysis.biggestRisk,
            decision = analysis.assumptionsReview,
            onDecisionChange = onAssumptionsDecision,
        )

        analysis.discoveryQuestions.forEach { question ->
            ApprovalToggleCard(
                sectionLabel = "QUESTION ${question.orderNumber} · ${question.whatItValidates.uppercase()}",
                title = "\"${question.question}\"",
                subtitle = question.interviewTip,
                decision = question.reviewDecision,
                onDecisionChange = { decision -> onQuestionDecision(question.id, decision) },
                trailingActions = {
                    IconButton(
                        onClick = { onEditQuestion(question) },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit question ${question.orderNumber}",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = { onDeleteQuestion(question.id) },
                        enabled = analysis.discoveryQuestions.size > 1,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete question ${question.orderNumber}",
                            modifier = Modifier.size(16.dp),
                            tint = if (analysis.discoveryQuestions.size > 1) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun ApprovalToggleCard(
    sectionLabel: String,
    title: String,
    subtitle: String,
    decision: ReviewDecision,
    onDecisionChange: (ReviewDecision) -> Unit,
    trailingActions: (@Composable () -> Unit)? = null,
) {
    val semantic = LocalPitchPulseColors.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = sectionLabel,
                    style = MonoMetricStyle,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                if (trailingActions != null) {
                    Row { trailingActions() }
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = decision == ReviewDecision.APPROVED,
                    onClick = { onDecisionChange(ReviewDecision.APPROVED) },
                    label = { Text("Approve") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                )
                FilterChip(
                    selected = decision == ReviewDecision.NEEDS_EDIT,
                    onClick = { onDecisionChange(ReviewDecision.NEEDS_EDIT) },
                    label = { Text("Request Edit") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = semantic.warningContainer,
                        selectedLabelColor = semantic.onWarningContainer,
                    ),
                )
            }
        }
    }
}

@Composable
private fun ApprovalSignOffPanel(
    uiState: HumanApprovalUiState,
    analysis: PitchAnalysis,
    onFounderNotesChange: (String) -> Unit,
    onApproveAndSave: () -> Unit,
    onDismissMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPitchPulseColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (uiState.saveError != null) {
            PitchErrorBanner(
                error = uiState.saveError,
                onRetry = onApproveAndSave,
                onDismiss = onDismissMessages,
            )
        }

        if (uiState.saveSuccessMessage != null) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = semantic.successContainer,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = semantic.onSuccessContainer,
                    )
                    Text(
                        text = uiState.saveSuccessMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.onSuccessContainer,
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Founder Notes (Optional)",
                    style = MaterialTheme.typography.labelMedium,
                )
                OutlinedTextField(
                    value = analysis.founderNotes,
                    onValueChange = onFounderNotesChange,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    placeholder = {
                        Text("Add interview context or next-step reminders before saving...")
                    },
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                )
            }
        }

        Button(
            onClick = onApproveAndSave,
            enabled = !uiState.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            if (uiState.isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(10.dp))
                Text("Saving checklist...")
            } else {
                Icon(
                    imageVector = Icons.Rounded.BookmarkAdded,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("Approve & Save to Firebase")
            }
        }
    }
}

@Preview(name = "Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Preview(name = "Tablet", widthDp = 1024, heightDp = 768, showBackground = true)
@Composable
private fun HumanApprovalPreview() {
    PitchPulseAITheme {
        HumanApprovalScreen(
            uiState = HumanApprovalUiState(
                analysis = SamplePitchPresets.createBakerySampleAnalysis(),
            ),
            onInsightsDecision = {},
            onAssumptionsDecision = {},
            onQuestionDecision = { _, _ -> },
            onStartEditQuestion = {},
            onDismissEdit = {},
            onSaveEditedQuestion = { _, _, _ -> },
            onDeleteQuestion = {},
            onFounderNotesChange = {},
            onApproveAndSave = {},
            onDismissMessages = {},
        )
    }
}
