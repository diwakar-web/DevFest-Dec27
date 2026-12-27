package com.pitchpulse.ai.data.source

import com.pitchpulse.ai.domain.model.DataOutcome
import com.pitchpulse.ai.domain.model.PitchAnalysis
import kotlinx.coroutines.flow.Flow

interface FirestorePitchDataSource {
    val isConfigured: Boolean
    fun observePitches(): Flow<List<PitchAnalysis>>
    suspend fun savePitch(pitch: PitchAnalysis): DataOutcome<PitchAnalysis>
    suspend fun deletePitch(pitchId: String): DataOutcome<Unit>
}
