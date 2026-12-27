package com.pitchpulse.ai.ui.approval

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pitchpulse.ai.data.repository.PitchRepository
import com.pitchpulse.ai.domain.error.PitchPulseError
import com.pitchpulse.ai.domain.model.DataOutcome
import com.pitchpulse.ai.domain.model.DiscoveryQuestion
import com.pitchpulse.ai.domain.model.PitchAnalysis
import com.pitchpulse.ai.domain.model.ReviewDecision
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HumanApprovalUiState(
    val analysis: PitchAnalysis? = null,
    val editingQuestion: DiscoveryQuestion? = null,
    val isSaving: Boolean = false,
    val saveError: PitchPulseError? = null,
    val saveSuccessMessage: String? = null,
)

@HiltViewModel
class HumanApprovalViewModel @Inject constructor(
    private val pitchRepository: PitchRepository,
) : ViewModel() {

    private val editingQuestionFlow = MutableStateFlow<DiscoveryQuestion?>(null)
    private val isSavingFlow = MutableStateFlow(false)
    private val saveErrorFlow = MutableStateFlow<PitchPulseError?>(null)
    private val saveSuccessFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HumanApprovalUiState> = combine(
        pitchRepository.getSelectedPitchStream(),
        editingQuestionFlow,
        isSavingFlow,
        saveErrorFlow,
        saveSuccessFlow,
    ) { pitch, editing, saving, error, success ->
        HumanApprovalUiState(
            analysis = pitch,
            editingQuestion = editing,
            isSaving = saving,
            saveError = error,
            saveSuccessMessage = success,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HumanApprovalUiState(),
    )

    fun onInsightsDecision(decision: ReviewDecision) {
        val pitchId = uiState.value.analysis?.id ?: return
        viewModelScope.launch {
            pitchRepository.setInsightsReview(pitchId, decision)
        }
    }

    fun onAssumptionsDecision(decision: ReviewDecision) {
        val pitchId = uiState.value.analysis?.id ?: return
        viewModelScope.launch {
            pitchRepository.setAssumptionsReview(pitchId, decision)
        }
    }

    fun onQuestionDecision(questionId: String, decision: ReviewDecision) {
        val pitchId = uiState.value.analysis?.id ?: return
        viewModelScope.launch {
            pitchRepository.setQuestionReview(pitchId, questionId, decision)
        }
    }

    fun onStartEditQuestion(question: DiscoveryQuestion) {
        editingQuestionFlow.value = question
    }

    fun onDismissEdit() {
        editingQuestionFlow.value = null
    }

    fun onSaveEditedQuestion(questionId: String, updatedText: String, updatedValidates: String) {
        val pitchId = uiState.value.analysis?.id ?: return
        editingQuestionFlow.value = null
        viewModelScope.launch {
            pitchRepository.updateDiscoveryQuestion(pitchId, questionId, updatedText, updatedValidates)
        }
    }

    fun onDeleteQuestion(questionId: String) {
        val pitch = uiState.value.analysis ?: return
        if (pitch.discoveryQuestions.size <= 1) return
        viewModelScope.launch {
            pitchRepository.deleteDiscoveryQuestion(pitch.id, questionId)
        }
    }

    fun onFounderNotesChanged(notes: String) {
        val pitchId = uiState.value.analysis?.id ?: return
        viewModelScope.launch {
            pitchRepository.updateFounderNotes(pitchId, notes)
        }
    }

    fun onApproveAndSaveClicked() {
        val pitch = uiState.value.analysis ?: return
        if (isSavingFlow.value) return

        saveErrorFlow.value = null
        saveSuccessFlow.value = null
        isSavingFlow.value = true

        viewModelScope.launch {
            when (val result = pitchRepository.approveAndSaveChecklist(pitch.id)) {
                is DataOutcome.Success -> {
                    isSavingFlow.value = false
                    saveSuccessFlow.value = when (result.data.syncStatus) {
                        com.pitchpulse.ai.domain.model.SyncStatus.SYNCED ->
                            "Checklist approved and saved to Cloud Firestore."
                        else ->
                            "Checklist approved locally. Add google-services.json to sync with Cloud Firestore."
                    }
                }
                is DataOutcome.Failure -> {
                    isSavingFlow.value = false
                    saveErrorFlow.value = result.error
                }
            }
        }
    }

    fun onDismissMessages() {
        saveErrorFlow.value = null
        saveSuccessFlow.value = null
    }
}
