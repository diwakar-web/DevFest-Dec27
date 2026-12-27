package com.pitchpulse.ai.ui.questions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pitchpulse.ai.data.repository.PitchRepository
import com.pitchpulse.ai.domain.model.DiscoveryQuestion
import com.pitchpulse.ai.domain.model.PitchAnalysis
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InterviewQuestionsUiState(
    val analysis: PitchAnalysis? = null,
    val editingQuestion: DiscoveryQuestion? = null,
    val recentlyDeletedQuestion: DiscoveryQuestion? = null,
    val statusMessage: String? = null,
)

@HiltViewModel
class InterviewQuestionsViewModel @Inject constructor(
    private val pitchRepository: PitchRepository,
) : ViewModel() {

    private val editingQuestionFlow = MutableStateFlow<DiscoveryQuestion?>(null)
    private val deletedQuestionFlow = MutableStateFlow<DiscoveryQuestion?>(null)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<InterviewQuestionsUiState> = combine(
        pitchRepository.getSelectedPitchStream(),
        editingQuestionFlow,
        deletedQuestionFlow,
        statusMessageFlow,
    ) { pitch, editing, deleted, status ->
        InterviewQuestionsUiState(
            analysis = pitch,
            editingQuestion = editing,
            recentlyDeletedQuestion = deleted,
            statusMessage = status,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InterviewQuestionsUiState(),
    )

    fun onStartEdit(question: DiscoveryQuestion) {
        editingQuestionFlow.value = question
    }

    fun onDismissEdit() {
        editingQuestionFlow.value = null
    }

    fun onSaveEdit(questionId: String, updatedText: String, updatedValidates: String) {
        val pitchId = uiState.value.analysis?.id ?: return
        editingQuestionFlow.value = null
        viewModelScope.launch {
            pitchRepository.updateDiscoveryQuestion(
                pitchId = pitchId,
                questionId = questionId,
                updatedQuestion = updatedText,
                updatedValidates = updatedValidates,
            )
            statusMessageFlow.value = "Question updated"
        }
    }

    fun onDeleteQuestion(questionId: String) {
        val pitch = uiState.value.analysis ?: return
        if (pitch.discoveryQuestions.size <= 1) {
            statusMessageFlow.value = "Keep at least 1 customer discovery question."
            return
        }
        viewModelScope.launch {
            val deleted = pitchRepository.deleteDiscoveryQuestion(pitch.id, questionId)
            deletedQuestionFlow.value = deleted
            if (deleted != null) {
                statusMessageFlow.value = "Removed question #${deleted.orderNumber}"
            }
        }
    }

    fun onUndoDelete() {
        val pitchId = uiState.value.analysis?.id ?: return
        val deleted = deletedQuestionFlow.value ?: return
        deletedQuestionFlow.value = null
        viewModelScope.launch {
            pitchRepository.restoreDiscoveryQuestion(pitchId, deleted)
            statusMessageFlow.value = "Question restored"
        }
    }

    fun onClearStatusMessage() {
        statusMessageFlow.value = null
        deletedQuestionFlow.value = null
    }

    fun onRetrySync() {
        val id = uiState.value.analysis?.id ?: return
        viewModelScope.launch {
            pitchRepository.retryCloudSync(id)
        }
    }
}
