package com.pitchpulse.ai.domain.error

sealed interface PitchPulseError {
    val title: String
    val message: String
    val canRetry: Boolean

    data class Validation(
        val ideaError: String? = null,
        val customerError: String? = null,
    ) : PitchPulseError {
        override val title: String = "Check your pitch details"
        override val message: String = listOfNotNull(ideaError, customerError).joinToString(" ")
        override val canRetry: Boolean = false
    }

    data object Offline : PitchPulseError {
        override val title: String = "You're offline"
        override val message: String = "No network connection detected. Your draft is safe—reconnect and tap retry."
        override val canRetry: Boolean = true
    }

    data object Timeout : PitchPulseError {
        override val title: String = "Analysis timed out"
        override val message: String = "Gemini took too long to respond. Your input is preserved—tap to try again."
        override val canRetry: Boolean = true
    }

    data object RateLimited : PitchPulseError {
        override val title: String = "AI is busy right now"
        override val message: String = "Rate limit or quota reached. Please wait a few seconds before retrying."
        override val canRetry: Boolean = true
    }

    data class SafetyBlocked(
        val detail: String? = null,
    ) : PitchPulseError {
        override val title: String = "Unable to analyze this phrasing"
        override val message: String = detail?.takeIf { it.isNotBlank() }
            ?: "Please rephrase your startup idea or target customer with clearer product context."
        override val canRetry: Boolean = false
    }

    data class MalformedAiOutput(
        val detail: String,
    ) : PitchPulseError {
        override val title: String = "Couldn't structure analysis"
        override val message: String = "The AI response didn't match the expected 5-question format ($detail). Tap to retry."
        override val canRetry: Boolean = true
    }

    data object ConfigurationMissing : PitchPulseError {
        override val title: String = "Firebase configuration needed"
        override val message: String =
            "Add app/google-services.json from Firebase Console (with Firebase AI Logic & Firestore enabled) for live analysis, or preview the sample flow."
        override val canRetry: Boolean = false
    }

    data class AuthFailed(
        val detail: String? = null,
    ) : PitchPulseError {
        override val title: String = "Authentication unavailable"
        override val message: String = detail ?: "Unable to initialize a Firebase session. Check Anonymous Auth settings."
        override val canRetry: Boolean = true
    }

    data class FirestoreSyncFailed(
        val detail: String? = null,
    ) : PitchPulseError {
        override val title: String = "Cloud sync failed"
        override val message: String = detail ?: "Saved locally on device, but couldn't sync to Cloud Firestore."
        override val canRetry: Boolean = true
    }

    data class Unexpected(
        val detail: String? = null,
    ) : PitchPulseError {
        override val title: String = "Something went wrong"
        override val message: String = detail ?: "An unexpected error occurred while analyzing your startup idea."
        override val canRetry: Boolean = true
    }
}
