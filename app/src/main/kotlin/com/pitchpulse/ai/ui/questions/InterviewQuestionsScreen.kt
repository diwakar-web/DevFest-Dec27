package com.pitchpulse.ai.ui.questions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.pitchpulse.ai.domain.model.DiscoveryQuestion
import com.pitchpulse.ai.domain.model.SamplePitchPresets
import com.pitchpulse.ai.domain.model.SyncStatus
import com.pitchpulse.ai.ui.components.PitchPulseTopBar
import com.pitchpulse.ai.ui.theme.MonoMetricStyle
import com.pitchpulse.ai.ui.theme.PitchPulseAITheme
import kotlinx.coroutines.launch

@Composable
fun InterviewQuestionsRoute(
    onNavigateToApproval: () -> Unit,
    viewModel: InterviewQuestionsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    InterviewQuestionsScreen(
        uiState = uiState,
        onStartEdit = viewModel::onStartEdit,
        onDismissEdit = viewModel::onDismissEdit,
        onSaveEdit = viewModel::onSaveEdit,
        onDeleteQuestion = viewModel::onDeleteQuestion,
        onUndoDelete = viewModel::onUndoDelete,
        onClearStatus = viewModel::onClearStatusMessage,
        onNavigateToApproval = onNavigateToApproval,
        onRetrySync = viewModel::onRetrySync,
    )
}

@Composable
fun InterviewQuestionsScreen(
    uiState: InterviewQuestionsUiState,
    onStartEdit: (DiscoveryQuestion) -> Unit,
    onDismissEdit: () -> Unit,
    onSaveEdit: (questionId: String, updatedText: String, updatedValidates: String) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onUndoDelete: () -> Unit,
    onClearStatus: () -> Unit,
    onNavigateToApproval: () -> Unit,
    onRetrySync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    val isWide = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val analysis = uiState.analysis
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(uiState.statusMessage, uiState.recentlyDeletedQuestion) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        val hasUndo = uiState.recentlyDeletedQuestion != null
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = if (hasUndo) "Undo" else null,
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed && hasUndo) {
            onUndoDelete()
        } else {
            onClearStatus()
        }
    }

    if (uiState.editingQuestion != null) {
        EditQuestionDialog(
            question = uiState.editingQuestion,
            onDismiss = onDismissEdit,
            onSave = { newText, newValidates ->
                onSaveEdit(uiState.editingQuestion.id, newText, newValidates)
            },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            PitchPulseTopBar(
                title = "Interview Questions",
                subtitle = "${analysis?.discoveryQuestions?.size ?: 0} Customer Discovery Questions",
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
                    text = "Analyze a startup idea first to generate discovery questions.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }

        val columns = if (isWide) GridCells.Adaptive(minSize = 340.dp) else GridCells.Fixed(1)

        LazyVerticalGrid(
            columns = columns,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = "Non-leading questions anchored in past behavior. Edit or remove questions before Human Approval.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            items(
                items = analysis.discoveryQuestions,
                key = { it.id },
            ) { item ->
                DiscoveryQuestionCard(
                    question = item,
                    canDelete = analysis.discoveryQuestions.size > 1,
                    onCopy = {
                        clipboard.setText(AnnotatedString(item.question))
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Copied question #${item.orderNumber}")
                        }
                    },
                    onEdit = { onStartEdit(item) },
                    onDelete = { onDeleteQuestion(item.id) },
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val formatted = analysis.discoveryQuestions.joinToString("\n\n") { q ->
                                "${q.orderNumber}. ${q.question}\n   (Validates: ${q.whatItValidates})"
                            }
                            clipboard.setText(AnnotatedString(formatted))
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Copied all ${analysis.discoveryQuestions.size} questions")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = CircleShape,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Copy All ${analysis.discoveryQuestions.size}")
                    }

                    Button(
                        onClick = onNavigateToApproval,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text("Review in Approval")
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoveryQuestionCard(
    question: DiscoveryQuestion,
    canDelete: Boolean,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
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
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = question.orderNumber.toString(),
                            style = MonoMetricStyle,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "Validates: ${question.whatItValidates}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Row {
                    IconButton(onClick = onCopy, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy question ${question.orderNumber}",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit question ${question.orderNumber}",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        enabled = canDelete,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete question ${question.orderNumber}",
                            modifier = Modifier.size(18.dp),
                            tint = if (canDelete) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        )
                    }
                }
            }

            Text(
                text = "\"${question.question}\"",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Interview tip · ${question.focusTag}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = question.interviewTip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun EditQuestionDialog(
    question: DiscoveryQuestion,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var questionText by rememberSaveable(question.id) { mutableStateOf(question.question) }
    var validatesText by rememberSaveable(question.id) { mutableStateOf(question.whatItValidates) }
    var errorMsg by rememberSaveable(question.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Question #${question.orderNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = questionText,
                    onValueChange = {
                        questionText = it
                        errorMsg = null
                    },
                    label = { Text("Discovery Question") },
                    minLines = 3,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = validatesText,
                    onValueChange = { validatesText = it },
                    label = { Text("What it validates") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (questionText.trim().length < 10) {
                        errorMsg = "Question should be at least 10 characters."
                    } else {
                        onSave(questionText, validatesText)
                    }
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Preview(name = "Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Preview(name = "Tablet", widthDp = 1024, heightDp = 768, showBackground = true)
@Composable
private fun InterviewQuestionsPreview() {
    PitchPulseAITheme {
        InterviewQuestionsScreen(
            uiState = InterviewQuestionsUiState(
                analysis = SamplePitchPresets.createBakerySampleAnalysis(),
            ),
            onStartEdit = {},
            onDismissEdit = {},
            onSaveEdit = { _, _, _ -> },
            onDeleteQuestion = {},
            onUndoDelete = {},
            onClearStatus = {},
            onNavigateToApproval = {},
            onRetrySync = {},
        )
    }
}
