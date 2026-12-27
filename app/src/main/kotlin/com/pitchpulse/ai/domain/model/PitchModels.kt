package com.pitchpulse.ai.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class PitchInput(
    val startupIdea: String = "",
    val targetCustomer: String = "",
)

@Serializable
data class SignalMetrics(
    val problemUrgency: Int,
    val icpClarity: Int,
    val willingnessToPay: Int,
    val executionRisk: Int,
)

@Serializable
enum class AssumptionCategory(val displayName: String) {
    DESIRABILITY("Desirability"),
    FEASIBILITY("Feasibility"),
    VIABILITY("Viability"),
    USABILITY("Usability"),
}

enum class MatrixQuadrant(val label: String) {
    TEST_IMMEDIATELY("TEST IMMEDIATELY"),
    VALIDATE_NEXT("VALIDATE NEXT"),
    DEFER_WATCH("DEFER / WATCH"),
    MONITOR("MONITOR"),
}

@Serializable
data class Assumption(
    val id: String,
    val orderNumber: Int,
    val title: String,
    val description: String,
    val category: AssumptionCategory,
    val riskScore: Int,
    val uncertaintyScore: Int,
    val severityLabel: String,
) {
    val quadrant: MatrixQuadrant
        get() = when {
            riskScore >= 50 && uncertaintyScore >= 50 -> MatrixQuadrant.TEST_IMMEDIATELY
            riskScore >= 50 && uncertaintyScore < 50 -> MatrixQuadrant.VALIDATE_NEXT
            riskScore < 50 && uncertaintyScore >= 50 -> MatrixQuadrant.DEFER_WATCH
            else -> MatrixQuadrant.MONITOR
        }
}

@Serializable
enum class ReviewDecision {
    APPROVED,
    NEEDS_EDIT,
    PENDING,
}

@Serializable
data class DiscoveryQuestion(
    val id: String,
    val orderNumber: Int,
    val question: String,
    val whatItValidates: String,
    val interviewTip: String,
    val focusTag: String = "Past behavior",
    val reviewDecision: ReviewDecision = ReviewDecision.APPROVED,
)

@Serializable
enum class ApprovalStatus(val label: String) {
    DRAFT("Draft"),
    PENDING_REVIEW("Pending review"),
    APPROVED("Approved in Firebase"),
}

@Serializable
enum class SyncStatus(val label: String) {
    SYNCED("Firebase Synced"),
    LOCAL_ONLY("Local Preview"),
    SYNC_FAILED("Sync Failed"),
}

@Serializable
data class PitchAnalysis(
    val id: String,
    val title: String,
    val startupIdea: String,
    val targetCustomer: String,
    val readinessScore: Int,
    val readinessVerdict: String,
    val problem: String,
    val solution: String,
    val targetCustomerInsight: String,
    val biggestRisk: String,
    val valuePropositionSummary: String,
    val strengths: List<String>,
    val blindSpots: List<String>,
    val signals: SignalMetrics,
    val assumptions: List<Assumption>,
    val discoveryQuestions: List<DiscoveryQuestion>,
    val insightsReview: ReviewDecision = ReviewDecision.APPROVED,
    val assumptionsReview: ReviewDecision = ReviewDecision.APPROVED,
    val founderNotes: String = "",
    val approvalStatus: ApprovalStatus = ApprovalStatus.PENDING_REVIEW,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
) {
    val totalChecklistItems: Int
        get() = 2 + discoveryQuestions.size

    val verifiedChecklistItems: Int
        get() {
            val sectionCount = listOf(insightsReview, assumptionsReview).count { it == ReviewDecision.APPROVED }
            val questionCount = discoveryQuestions.count { it.reviewDecision == ReviewDecision.APPROVED }
            return sectionCount + questionCount
        }
}
