package com.pitchpulse.ai.data.repository

import com.pitchpulse.ai.data.network.ConnectivityChecker
import com.pitchpulse.ai.data.source.FirestorePitchDataSource
import com.pitchpulse.ai.data.source.GeminiAnalysisDataSource
import com.pitchpulse.ai.domain.error.PitchPulseError
import com.pitchpulse.ai.domain.model.ApprovalStatus
import com.pitchpulse.ai.domain.model.DataOutcome
import com.pitchpulse.ai.domain.model.PitchAnalysis
import com.pitchpulse.ai.domain.model.PitchInput
import com.pitchpulse.ai.domain.model.SamplePitchPresets
import com.pitchpulse.ai.domain.model.SyncStatus
import com.pitchpulse.ai.domain.validation.InputValidator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultPitchRepositoryTest {

    @Test
    fun `analyzePitch returns Offline error when connectivity unavailable`() = runTest {
        val repo = createRepository(isOnline = false)
        val outcome = repo.analyzePitch(
            rawIdea = "AI waste and demand forecasting assistant for bakeries",
            rawCustomer = "Independent bakery owners",
        )
        assertTrue(outcome is DataOutcome.Failure)
        assertEquals(PitchPulseError.Offline, (outcome as DataOutcome.Failure).error)
    }

    @Test
    fun `analyzePitch returns AI analysis even when Firestore sync fails`() = runTest {
        val repo = createRepository(
            isOnline = true,
            firestoreFailsSave = true,
        )
        val outcome = repo.analyzePitch(
            rawIdea = "AI waste and demand forecasting assistant for bakeries",
            rawCustomer = "Independent bakery owners",
        )
        assertTrue(outcome is DataOutcome.Success)
        val saved = (outcome as DataOutcome.Success).data
        assertEquals(SyncStatus.SYNC_FAILED, saved.syncStatus)
        assertEquals(5, saved.discoveryQuestions.size)
    }

    @Test
    fun `edit, delete, restore question and approve checklist update repository state`() = runTest {
        val firestore = FakeFirestorePitchDataSource(configured = true, failSave = false)
        val repo = createRepository(firestore = firestore)

        val sample = repo.loadSamplePitch()
        repo.updateDiscoveryQuestion(
            pitchId = sample.id,
            questionId = "q1",
            updatedQuestion = "Tell me about your last Friday morning overbake.",
            updatedValidates = "Friday Waste",
        )
        val deleted = repo.deleteDiscoveryQuestion(sample.id, "q5")!!
        var current = repo.getSelectedPitchStream().first()!!
        assertEquals(4, current.discoveryQuestions.size)
        assertEquals(
            "Tell me about your last Friday morning overbake.",
            current.discoveryQuestions.first().question,
        )

        repo.restoreDiscoveryQuestion(sample.id, deleted)
        current = repo.getSelectedPitchStream().first()!!
        assertEquals(5, current.discoveryQuestions.size)

        val approved = repo.approveAndSaveChecklist(sample.id)
        assertTrue(approved is DataOutcome.Success)
        val approvedPitch = (approved as DataOutcome.Success).data
        assertEquals(ApprovalStatus.APPROVED, approvedPitch.approvalStatus)
        assertEquals(SyncStatus.SYNCED, approvedPitch.syncStatus)
        assertTrue(firestore.savedIds.contains(sample.id))
    }

    private fun TestScope.createRepository(
        isOnline: Boolean = true,
        firestoreFailsSave: Boolean = false,
        firestore: FakeFirestorePitchDataSource = FakeFirestorePitchDataSource(
            configured = true,
            failSave = firestoreFailsSave,
        ),
    ): DefaultPitchRepository {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        return DefaultPitchRepository(
            geminiDataSource = FakeGeminiAnalysisDataSource(),
            firestoreDataSource = firestore,
            connectivityChecker = object : ConnectivityChecker {
                override fun isNetworkAvailable(): Boolean = isOnline
            },
            inputValidator = InputValidator(),
            ioDispatcher = dispatcher,
            applicationScope = backgroundScope,
        )
    }
}

private class FakeGeminiAnalysisDataSource : GeminiAnalysisDataSource {
    override suspend fun analyzePitch(input: PitchInput): DataOutcome<PitchAnalysis> {
        return DataOutcome.Success(
            SamplePitchPresets.createBakerySampleAnalysis().copy(
                id = "generated-1",
                startupIdea = input.startupIdea,
                targetCustomer = input.targetCustomer,
            ),
        )
    }
}

private class FakeFirestorePitchDataSource(
    private val configured: Boolean,
    private val failSave: Boolean,
) : FirestorePitchDataSource {

    private val remoteFlow = MutableStateFlow<List<PitchAnalysis>>(emptyList())
    val savedIds = mutableSetOf<String>()

    override val isConfigured: Boolean get() = configured

    override fun observePitches(): Flow<List<PitchAnalysis>> = remoteFlow

    override suspend fun savePitch(pitch: PitchAnalysis): DataOutcome<PitchAnalysis> {
        if (failSave) {
            return DataOutcome.Failure(PitchPulseError.FirestoreSyncFailed("Simulated failure"))
        }
        val synced = pitch.copy(syncStatus = SyncStatus.SYNCED)
        savedIds.add(pitch.id)
        remoteFlow.value = listOf(synced) + remoteFlow.value.filterNot { it.id == pitch.id }
        return DataOutcome.Success(synced)
    }

    override suspend fun deletePitch(pitchId: String): DataOutcome<Unit> {
        remoteFlow.value = remoteFlow.value.filterNot { it.id == pitchId }
        return DataOutcome.Success(Unit)
    }
}
