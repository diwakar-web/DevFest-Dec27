package com.pitchpulse.ai.data.source

import com.pitchpulse.ai.domain.model.DataOutcome
import com.pitchpulse.ai.domain.model.PitchAnalysis
import com.pitchpulse.ai.domain.model.PitchInput

interface GeminiAnalysisDataSource {
    suspend fun analyzePitch(input: PitchInput): DataOutcome<PitchAnalysis>
}
