package com.pitchpulse.ai.ui.home

import androidx.lifecycle.SavedStateHandle
import com.pitchpulse.ai.data.repository.PitchRepository
import com.pitchpulse.ai.domain.error.PitchPulseError
import com.pitchpulse.ai.domain.model.DataOutcome
import com.pitchpulse.ai.domain.model.DiscoveryQuestion
import com.pitchpulse.ai.domain.model.PitchAnalysis
import com.pitchpulse.ai.domain.model.ReviewDecision
import com.pitchpulse.ai.domain.model.SamplePitchPresets
import com.pitchpulse.ai.domain.validation.InputValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `invalid input surfaces inline field error without calling repository`() = runTest {
        val fakeRepo = FakePitchRepository()
        val vm = HomeViewModel(SavedStateHandle(), fakeRepo, InputValidator())
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        vm.onStartupIdeaChanged("Too short")
        vm.onAnalyzeClicked()

        assertNotNull(vm.uiState.value.ideaError)
        assertFalse(vm.uiState.value.pendingNavigateToAnalysis)
        assertEquals(0, fakeRepo.analyzeCalls)
        collectJob.cancel()
    }

    @Test
    fun `successful analyze updates state to navigate while preserving draft`() = runTest {
        val fakeRepo = FakePitchRepository()
        val vm = HomeViewModel(SavedStateHandle(), fakeRepo, InputValidator())
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        vm.onStartupIdeaChanged("AI waste & demand forecasting assistant for neighborhood bakeries")
        vm.onTargetCustomerChanged("Independent bakery owners")
        vm.onAnalyzeClicked()

        assertTrue(vm.uiState.value.pendingNavigateToAnalysis)
        assertEquals(1, fakeRepo.analyzeCalls)
        vm.onNavigationHandled()
        assertFalse(vm.uiState.value.pendingNavigateToAnalysis)
        collectJob.cancel()
    }

    @Test
    fun `error from repository preserves user draft and displays error`() = runTest {
        val fakeRepo = FakePitchRepository(failNextAnalyze = true)
        val vm = HomeViewModel(SavedStateHandle(), fakeRepo, InputValidator())
        val collectJob = backgroundScope.launch(testDispatcher) { vm.uiState.collect {} }

        val customIdea = "Automated supplier invoice reconciliation for local cafes"
        vm.onStartupIdeaChanged(customIdea)
        vm.onTargetCustomerChanged("Cafe owners")
        vm.onAnalyzeClicked()

        assertEquals(PitchPulseError.Timeout, vm.uiState.value.error)
        assertEquals(customIdea, vm.uiState.value.startupIdea)
        assertFalse(vm.uiState.value.pendingNavigateToAnalysis)
        collectJob.cancel()
    }
}

private class FakePitchRepository(
    private val failNextAnalyze: Boolean = false,
) : PitchRepository {
    private val pitches = MutableStateFlow(listOf(SamplePitchPresets.createBakerySampleAnalysis()))
    private val selected = MutableStateFlow<PitchAnalysis?>(pitches.value.first())
    var analyzeCalls = 0

    override fun getPitchesStream(): Flow<List<PitchAnalysis>> = pitches
    override fun getSelectedPitchStream(): Flow<PitchAnalysis?> = selected

    override suspend fun analyzePitch(rawIdea: String, rawCustomer: String): DataOutcome<PitchAnalysis> {
        analyzeCalls++
        return if (failNextAnalyze) {
            DataOutcome.Failure(PitchPulseError.Timeout)
        } else {
            val result = SamplePitchPresets.createBakerySampleAnalysis().copy(
                startupIdea = rawIdea,
                targetCustomer = rawCustomer,
            )
            selected.value = result
            DataOutcome.Success(result)
        }
    }

    override suspend fun loadSamplePitch(): PitchAnalysis = pitches.value.first()
    override suspend fun selectPitch(pitchId: String) {}
    override suspend fun updateDiscoveryQuestion(pitchId: String, questionId: String, updatedQuestion: String, updatedValidates: String) {}
    override suspend fun deleteDiscoveryQuestion(pitchId: String, questionId: String): DiscoveryQuestion? = null
    override suspend fun restoreDiscoveryQuestion(pitchId: String, question: DiscoveryQuestion) {}
    override suspend fun setInsightsReview(pitchId: String, decision: ReviewDecision) {}
    override suspend fun setAssumptionsReview(pitchId: String, decision: ReviewDecision) {}
    override suspend fun setQuestionReview(pitchId: String, questionId: String, decision: ReviewDecision) {}
    override suspend fun updateFounderNotes(pitchId: String, notes: String) {}
    override suspend fun approveAndSaveChecklist(pitchId: String): DataOutcome<PitchAnalysis> =
        DataOutcome.Success(pitches.value.first())
    override suspend fun retryCloudSync(pitchId: String): DataOutcome<PitchAnalysis> =
        DataOutcome.Success(pitches.value.first())
}
