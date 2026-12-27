package com.pitchpulse.ai.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pitchpulse.ai.data.repository.PitchRepository
import com.pitchpulse.ai.domain.error.PitchPulseError
import com.pitchpulse.ai.domain.model.DataOutcome
import com.pitchpulse.ai.domain.model.PitchAnalysis
import com.pitchpulse.ai.domain.model.SamplePitchPresets
import com.pitchpulse.ai.domain.validation.InputValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val startupIdea: String = "",
    val targetCustomer: String = "",
    val ideaError: String? = null,
    val customerError: String? = null,
    val isAnalyzing: Boolean = false,
    val error: PitchPulseError? = null,
    val recentPitches: List<PitchAnalysis> = emptyList(),
    val activePitchId: String? = null,
    val pendingNavigateToAnalysis: Boolean = false,
) {
    val ideaCharCount: Int get() = startupIdea.length
    val customerCharCount: Int get() = targetCustomer.length
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val pitchRepository: PitchRepository,
    private val inputValidator: InputValidator,
) : ViewModel() {

    private val ideaFlow = savedStateHandle.getStateFlow(
        KEY_IDEA,
        SamplePitchPresets.bakerySampleInput.startupIdea,
    )
    private val customerFlow = savedStateHandle.getStateFlow(
        KEY_CUSTOMER,
        SamplePitchPresets.bakerySampleInput.targetCustomer,
    )
    private val fieldErrorsFlow = MutableStateFlow<Pair<String?, String?>>(null to null)
    private val loadingFlow = MutableStateFlow(false)
    private val errorFlow = MutableStateFlow<PitchPulseError?>(null)
    private val navigateFlow = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        ideaFlow,
        customerFlow,
        fieldErrorsFlow,
        loadingFlow,
        errorFlow,
        pitchRepository.getPitchesStream(),
        pitchRepository.getSelectedPitchStream(),
        navigateFlow,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        HomeUiState(
            startupIdea = values[0] as String,
            targetCustomer = values[1] as String,
            ideaError = (values[2] as Pair<String?, String?>).first,
            customerError = (values[2] as Pair<String?, String?>).second,
            isAnalyzing = values[3] as Boolean,
            error = values[4] as PitchPulseError?,
            recentPitches = values[5] as List<PitchAnalysis>,
            activePitchId = (values[6] as PitchAnalysis?)?.id,
            pendingNavigateToAnalysis = values[7] as Boolean,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(
            startupIdea = ideaFlow.value,
            targetCustomer = customerFlow.value,
        ),
    )

    fun onStartupIdeaChanged(newValue: String) {
        savedStateHandle[KEY_IDEA] = newValue.take(InputValidator.MAX_IDEA_CHARS)
        fieldErrorsFlow.value = null to fieldErrorsFlow.value.second
        errorFlow.value = null
    }

    fun onTargetCustomerChanged(newValue: String) {
        savedStateHandle[KEY_CUSTOMER] = newValue.take(InputValidator.MAX_CUSTOMER_CHARS)
        fieldErrorsFlow.value = fieldErrorsFlow.value.first to null
        errorFlow.value = null
    }

    fun onPersonaChipSelected(personaText: String) {
        onTargetCustomerChanged(personaText)
    }

    fun onAnalyzeClicked() {
        if (loadingFlow.value) return

        val validation = inputValidator.validate(ideaFlow.value, customerFlow.value)
        if (!validation.isValid) {
            fieldErrorsFlow.value = validation.ideaError to validation.customerError
            return
        }

        fieldErrorsFlow.value = null to null
        errorFlow.value = null
        loadingFlow.value = true

        viewModelScope.launch {
            when (val outcome = pitchRepository.analyzePitch(ideaFlow.value, customerFlow.value)) {
                is DataOutcome.Success -> {
                    loadingFlow.value = false
                    navigateFlow.value = true
                }
                is DataOutcome.Failure -> {
                    loadingFlow.value = false
                    if (outcome.error is PitchPulseError.Validation) {
                        fieldErrorsFlow.value = outcome.error.ideaError to outcome.error.customerError
                    } else {
                        errorFlow.value = outcome.error
                    }
                }
            }
        }
    }

    fun onLoadSampleClicked() {
        viewModelScope.launch {
            val sample = pitchRepository.loadSamplePitch()
            savedStateHandle[KEY_IDEA] = sample.startupIdea
            savedStateHandle[KEY_CUSTOMER] = sample.targetCustomer
            fieldErrorsFlow.value = null to null
            errorFlow.value = null
            navigateFlow.value = true
        }
    }

    fun onSelectRecentPitch(pitchId: String) {
        viewModelScope.launch {
            pitchRepository.selectPitch(pitchId)
            navigateFlow.value = true
        }
    }

    fun onDismissError() {
        errorFlow.value = null
    }

    fun onNavigationHandled() {
        navigateFlow.value = false
    }

    companion object {
        private const val KEY_IDEA = "draft_startup_idea"
        private const val KEY_CUSTOMER = "draft_target_customer"
    }
}
