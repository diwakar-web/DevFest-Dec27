package com.pitchpulse.ai.domain.model

import com.pitchpulse.ai.domain.error.PitchPulseError

sealed interface DataOutcome<out T> {
    data class Success<T>(val data: T) : DataOutcome<T>
    data class Failure(val error: PitchPulseError) : DataOutcome<Nothing>
}
