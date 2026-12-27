package com.pitchpulse.ai.ui.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pitchpulse.ai.data.repository.PitchRepository
import com.pitchpulse.ai.domain.model.DataOutcome
import com.pitchpulse.ai.domain.model.PitchAnalysis
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AnalysisDashboardUiState(
    val analysis: PitchAnalysis? = null,
    val syncNotice: String? = null,
)

@HiltViewModel
class AnalysisDashboardViewModel @Inject constructor(
    private val pitchRepository: PitchRepository,
) : ViewModel() {

    private val syncNoticeFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AnalysisDashboardUiState> = combine(
        pitchRepository.getSelectedPitchStream(),
        syncNoticeFlow,
    ) { pitch, notice ->
        AnalysisDashboardUiState(
            analysis = pitch,
            syncNotice = notice,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnalysisDashboardUiState(),
    )

    fun onRetryCloudSync() {
        val id = uiState.value.analysis?.id ?: return
        viewModelScope.launch {
            when (val res = pitchRepository.retryCloudSync(id)) {
                is DataOutcome.Success -> syncNoticeFlow.value = "Synced to Firebase"
                is DataOutcome.Failure -> syncNoticeFlow.value = res.error.message
            }
        }
    }
}
