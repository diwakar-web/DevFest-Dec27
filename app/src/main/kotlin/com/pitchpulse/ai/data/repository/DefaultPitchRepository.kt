package com.pitchpulse.ai.data.repository

import com.pitchpulse.ai.data.network.ConnectivityChecker
import com.pitchpulse.ai.data.source.FirestorePitchDataSource
import com.pitchpulse.ai.data.source.GeminiAnalysisDataSource
import com.pitchpulse.ai.domain.error.PitchPulseError
import com.pitchpulse.ai.domain.model.ApprovalStatus
import com.pitchpulse.ai.domain.model.DataOutcome
import com.pitchpulse.ai.domain.model.DiscoveryQuestion
import com.pitchpulse.ai.domain.model.PitchAnalysis
import com.pitchpulse.ai.domain.model.ReviewDecision
import com.pitchpulse.ai.domain.model.SamplePitchPresets
import com.pitchpulse.ai.domain.model.SyncStatus
import com.pitchpulse.ai.domain.validation.InputValidator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultPitchRepository @Inject constructor(
    private val geminiDataSource: GeminiAnalysisDataSource,
    private val firestoreDataSource: FirestorePitchDataSource,
    private val connectivityChecker: ConnectivityChecker,
    private val inputValidator: InputValidator,
    private val ioDispatcher: CoroutineDispatcher,
    applicationScope: CoroutineScope,
) : PitchRepository {

    private val localPitches = MutableStateFlow(
        listOf(SamplePitchPresets.createBakerySampleAnalysis()),
    )
    private val selectedPitchId = MutableStateFlow<String?>(null)

    private val mergedPitches: Flow<List<PitchAnalysis>> = combine(
        localPitches,
        firestoreDataSource.observePitches(),
    ) { local, remote ->
        val byId = linkedMapOf<String, PitchAnalysis>()
        remote.forEach { byId[it.id] = it }
        local.forEach { item ->
            val existing = byId[item.id]
            if (existing == null || item.updatedAtEpochMs >= existing.updatedAtEpochMs) {
                byId[item.id] = item
            }
        }
        byId.values.sortedByDescending { it.updatedAtEpochMs }
    }

    init {
        applicationScope.launch(ioDispatcher) {
            if (selectedPitchId.value == null) {
                selectedPitchId.value = localPitches.value.firstOrNull()?.id
            }
        }
    }

    override fun getPitchesStream(): Flow<List<PitchAnalysis>> = mergedPitches

    override fun getSelectedPitchStream(): Flow<PitchAnalysis?> = combine(
        mergedPitches,
        selectedPitchId,
    ) { pitches, selectedId ->
        pitches.firstOrNull { it.id == selectedId } ?: pitches.firstOrNull()
    }

    override suspend fun analyzePitch(
        rawIdea: String,
        rawCustomer: String,
    ): DataOutcome<PitchAnalysis> = withContext(ioDispatcher) {
        val validation = inputValidator.validate(rawIdea, rawCustomer)
        if (!validation.isValid) {
            return@withContext DataOutcome.Failure(
                PitchPulseError.Validation(
                    ideaError = validation.ideaError,
                    customerError = validation.customerError,
                ),
            )
        }

        if (!connectivityChecker.isNetworkAvailable()) {
            return@withContext DataOutcome.Failure(PitchPulseError.Offline)
        }

        when (val aiResult = geminiDataSource.analyzePitch(validation.sanitizedInput)) {
            is DataOutcome.Failure -> aiResult
            is DataOutcome.Success -> {
                val analysis = aiResult.data
                upsertLocal(analysis)
                selectedPitchId.value = analysis.id

                val synced = persistWithGracefulFallback(analysis)
                DataOutcome.Success(synced)
            }
        }
    }

    override suspend fun loadSamplePitch(): PitchAnalysis = withContext(ioDispatcher) {
        val sample = SamplePitchPresets.createBakerySampleAnalysis(nowMs = System.currentTimeMillis())
        upsertLocal(sample)
        selectedPitchId.value = sample.id
        sample
    }

    override suspend fun selectPitch(pitchId: String) {
        selectedPitchId.value = pitchId
    }

    override suspend fun updateDiscoveryQuestion(
        pitchId: String,
        questionId: String,
        updatedQuestion: String,
        updatedValidates: String,
    ) {
        val trimmedQ = updatedQuestion.trim()
        val trimmedValidates = updatedValidates.trim()
        if (trimmedQ.isBlank()) return

        mutatePitch(pitchId) { pitch ->
            pitch.copy(
                discoveryQuestions = pitch.discoveryQuestions.map { q ->
                    if (q.id == questionId) {
                        q.copy(
                            question = trimmedQ,
                            whatItValidates = trimmedValidates.ifBlank { q.whatItValidates },
                            reviewDecision = ReviewDecision.APPROVED,
                        )
                    } else {
                        q
                    }
                },
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        }
    }

    override suspend fun deleteDiscoveryQuestion(
        pitchId: String,
        questionId: String,
    ): DiscoveryQuestion? {
        var removed: DiscoveryQuestion? = null
        mutatePitch(pitchId) { pitch ->
            if (pitch.discoveryQuestions.size <= 1) return@mutatePitch pitch
            removed = pitch.discoveryQuestions.firstOrNull { it.id == questionId }
            val remaining = pitch.discoveryQuestions
                .filterNot { it.id == questionId }
                .mapIndexed { idx, q -> q.copy(orderNumber = idx + 1) }
            pitch.copy(
                discoveryQuestions = remaining,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        }
        return removed
    }

    override suspend fun restoreDiscoveryQuestion(
        pitchId: String,
        question: DiscoveryQuestion,
    ) {
        mutatePitch(pitchId) { pitch ->
            if (pitch.discoveryQuestions.any { it.id == question.id }) return@mutatePitch pitch
            val insertAt = (question.orderNumber - 1).coerceIn(0, pitch.discoveryQuestions.size)
            val mutable = pitch.discoveryQuestions.toMutableList()
            mutable.add(insertAt, question)
            val renumbered = mutable.mapIndexed { idx, item -> item.copy(orderNumber = idx + 1) }
            pitch.copy(
                discoveryQuestions = renumbered,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        }
    }

    override suspend fun setInsightsReview(pitchId: String, decision: ReviewDecision) {
        mutatePitch(pitchId) {
            it.copy(insightsReview = decision, updatedAtEpochMs = System.currentTimeMillis())
        }
    }

    override suspend fun setAssumptionsReview(pitchId: String, decision: ReviewDecision) {
        mutatePitch(pitchId) {
            it.copy(assumptionsReview = decision, updatedAtEpochMs = System.currentTimeMillis())
        }
    }

    override suspend fun setQuestionReview(
        pitchId: String,
        questionId: String,
        decision: ReviewDecision,
    ) {
        mutatePitch(pitchId) { pitch ->
            pitch.copy(
                discoveryQuestions = pitch.discoveryQuestions.map { q ->
                    if (q.id == questionId) q.copy(reviewDecision = decision) else q
                },
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        }
    }

    override suspend fun updateFounderNotes(pitchId: String, notes: String) {
        mutatePitch(pitchId) {
            it.copy(founderNotes = notes.take(500), updatedAtEpochMs = System.currentTimeMillis())
        }
    }

    override suspend fun approveAndSaveChecklist(pitchId: String): DataOutcome<PitchAnalysis> =
        withContext(ioDispatcher) {
            val current = localPitches.value.firstOrNull { it.id == pitchId }
                ?: return@withContext DataOutcome.Failure(PitchPulseError.Unexpected("Pitch not found"))

            val approved = current.copy(
                approvalStatus = ApprovalStatus.APPROVED,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
            upsertLocal(approved)

            if (!firestoreDataSource.isConfigured) {
                return@withContext DataOutcome.Success(
                    approved.copy(syncStatus = SyncStatus.LOCAL_ONLY),
                )
            }

            when (val saved = firestoreDataSource.savePitch(approved)) {
                is DataOutcome.Success -> {
                    upsertLocal(saved.data)
                    DataOutcome.Success(saved.data)
                }
                is DataOutcome.Failure -> {
                    val failedSync = approved.copy(syncStatus = SyncStatus.SYNC_FAILED)
                    upsertLocal(failedSync)
                    DataOutcome.Failure(saved.error)
                }
            }
        }

    override suspend fun retryCloudSync(pitchId: String): DataOutcome<PitchAnalysis> =
        withContext(ioDispatcher) {
            val current = localPitches.value.firstOrNull { it.id == pitchId }
                ?: return@withContext DataOutcome.Failure(PitchPulseError.Unexpected("Pitch not found"))

            when (val saved = firestoreDataSource.savePitch(current)) {
                is DataOutcome.Success -> {
                    upsertLocal(saved.data)
                    DataOutcome.Success(saved.data)
                }
                is DataOutcome.Failure -> {
                    upsertLocal(current.copy(syncStatus = SyncStatus.SYNC_FAILED))
                    saved
                }
            }
        }

    private suspend fun persistWithGracefulFallback(analysis: PitchAnalysis): PitchAnalysis {
        if (!firestoreDataSource.isConfigured) {
            return analysis.copy(syncStatus = SyncStatus.LOCAL_ONLY)
        }
        return when (val saved = firestoreDataSource.savePitch(analysis)) {
            is DataOutcome.Success -> {
                upsertLocal(saved.data)
                saved.data
            }
            is DataOutcome.Failure -> {
                val marked = analysis.copy(syncStatus = SyncStatus.SYNC_FAILED)
                upsertLocal(marked)
                marked
            }
        }
    }

    private fun mutatePitch(pitchId: String, transform: (PitchAnalysis) -> PitchAnalysis) {
        localPitches.update { list ->
            list.map { item ->
                if (item.id == pitchId) transform(item) else item
            }
        }
    }

    private fun upsertLocal(pitch: PitchAnalysis) {
        localPitches.update { list ->
            val filtered = list.filterNot { it.id == pitch.id }
            listOf(pitch) + filtered
        }
    }
}
