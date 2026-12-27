package com.pitchpulse.ai.ui.matrix

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pitchpulse.ai.data.repository.PitchRepository
import com.pitchpulse.ai.domain.model.PitchAnalysis
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AssumptionMatrixUiState(
    val analysis: PitchAnalysis? = null,
    val selectedAssumptionId: String? = null,
)

@HiltViewModel
class AssumptionMatrixViewModel @Inject constructor(
    private val pitchRepository: PitchRepository,
) : ViewModel() {

    private val selectedAssumptionIdFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AssumptionMatrixUiState> = combine(
        pitchRepository.getSelectedPitchStream(),
        selectedAssumptionIdFlow,
    ) { pitch, selectedId ->
        val effectiveId = selectedId
            ?.takeIf { id -> pitch?.assumptions?.any { it.id == id } == true }
            ?: pitch?.assumptions?.firstOrNull()?.id
        AssumptionMatrixUiState(
            analysis = pitch,
            selectedAssumptionId = effectiveId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AssumptionMatrixUiState(),
    )

    fun onAssumptionSelected(assumptionId: String) {
        selectedAssumptionIdFlow.value =
            if (selectedAssumptionIdFlow.value == assumptionId) null else assumptionId
    }

    fun onRetrySync() {
        val id = uiState.value.analysis?.id ?: return
        viewModelScope.launch {
            pitchRepository.retryCloudSync(id)
        }
    }
}
