package com.pitchpulse.ai.data.repository

import com.pitchpulse.ai.domain.model.DataOutcome
import com.pitchpulse.ai.domain.model.DiscoveryQuestion
import com.pitchpulse.ai.domain.model.PitchAnalysis
import com.pitchpulse.ai.domain.model.ReviewDecision
import kotlinx.coroutines.flow.Flow

interface PitchRepository {
    fun getPitchesStream(): Flow<List<PitchAnalysis>>
    fun getSelectedPitchStream(): Flow<PitchAnalysis?>
    suspend fun analyzePitch(rawIdea: String, rawCustomer: String): DataOutcome<PitchAnalysis>
    suspend fun loadSamplePitch(): PitchAnalysis
    suspend fun selectPitch(pitchId: String)
    suspend fun updateDiscoveryQuestion(
        pitchId: String,
        questionId: String,
        updatedQuestion: String,
        updatedValidates: String,
    )
    suspend fun deleteDiscoveryQuestion(pitchId: String, questionId: String): DiscoveryQuestion?
    suspend fun restoreDiscoveryQuestion(pitchId: String, question: DiscoveryQuestion)
    suspend fun setInsightsReview(pitchId: String, decision: ReviewDecision)
    suspend fun setAssumptionsReview(pitchId: String, decision: ReviewDecision)
    suspend fun setQuestionReview(pitchId: String, questionId: String, decision: ReviewDecision)
    suspend fun updateFounderNotes(pitchId: String, notes: String)
    suspend fun approveAndSaveChecklist(pitchId: String): DataOutcome<PitchAnalysis>
    suspend fun retryCloudSync(pitchId: String): DataOutcome<PitchAnalysis>
}
