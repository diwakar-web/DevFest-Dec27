package com.pitchpulse.ai.data.dto

import com.pitchpulse.ai.domain.model.ApprovalStatus
import com.pitchpulse.ai.domain.model.Assumption
import com.pitchpulse.ai.domain.model.AssumptionCategory
import com.pitchpulse.ai.domain.model.DiscoveryQuestion
import com.pitchpulse.ai.domain.model.PitchAnalysis
import com.pitchpulse.ai.domain.model.PitchInput
import com.pitchpulse.ai.domain.model.ReviewDecision
import com.pitchpulse.ai.domain.model.SignalMetrics
import com.pitchpulse.ai.domain.model.SyncStatus
import kotlinx.serialization.Serializable

@Serializable
data class GeminiPitchResponseDto(
    val isActionable: Boolean = true,
    val rejectionReason: String? = null,
    val title: String = "",
    val readinessScore: Int = 0,
    val readinessVerdict: String = "NEEDS VALIDATION",
    val problem: String = "",
    val solution: String = "",
    val targetCustomerInsight: String = "",
    val biggestRisk: String = "",
    val valuePropositionSummary: String = "",
    val strengths: List<String> = emptyList(),
    val blindSpots: List<String> = emptyList(),
    val signals: GeminiSignalMetricsDto = GeminiSignalMetricsDto(),
    val assumptions: List<GeminiAssumptionDto> = emptyList(),
    val discoveryQuestions: List<GeminiDiscoveryQuestionDto> = emptyList(),
)

@Serializable
data class GeminiSignalMetricsDto(
    val problemUrgency: Int = 0,
    val icpClarity: Int = 0,
    val willingnessToPay: Int = 0,
    val executionRisk: Int = 0,
)

@Serializable
data class GeminiAssumptionDto(
    val title: String = "",
    val description: String = "",
    val category: String = "DESIRABILITY",
    val riskScore: Int = 50,
    val uncertaintyScore: Int = 50,
    val severityLabel: String = "Medium",
)

@Serializable
data class GeminiDiscoveryQuestionDto(
    val question: String = "",
    val whatItValidates: String = "",
    val interviewTip: String = "",
    val focusTag: String = "Past behavior",
)

fun GeminiPitchResponseDto.toDomain(
    id: String,
    input: PitchInput,
    nowEpochMs: Long,
): PitchAnalysis {
    return PitchAnalysis(
        id = id,
        title = title.ifBlank { input.startupIdea.take(36) },
        startupIdea = input.startupIdea,
        targetCustomer = input.targetCustomer,
        readinessScore = readinessScore,
        readinessVerdict = readinessVerdict.ifBlank { "VALIDATED" },
        problem = problem,
        solution = solution,
        targetCustomerInsight = targetCustomerInsight,
        biggestRisk = biggestRisk,
        valuePropositionSummary = valuePropositionSummary.ifBlank { "$problem $solution".trim() },
        strengths = strengths.filter { it.isNotBlank() },
        blindSpots = blindSpots.filter { it.isNotBlank() },
        signals = SignalMetrics(
            problemUrgency = signals.problemUrgency,
            icpClarity = signals.icpClarity,
            willingnessToPay = signals.willingnessToPay,
            executionRisk = signals.executionRisk,
        ),
        assumptions = assumptions.mapIndexed { index, item ->
            Assumption(
                id = "${id}_a${index + 1}",
                orderNumber = index + 1,
                title = item.title,
                description = item.description,
                category = parseCategory(item.category),
                riskScore = item.riskScore,
                uncertaintyScore = item.uncertaintyScore,
                severityLabel = item.severityLabel.ifBlank { inferSeverity(item.riskScore, item.uncertaintyScore) },
            )
        },
        discoveryQuestions = discoveryQuestions.mapIndexed { index, item ->
            DiscoveryQuestion(
                id = "${id}_q${index + 1}",
                orderNumber = index + 1,
                question = item.question.trim(),
                whatItValidates = item.whatItValidates.trim(),
                interviewTip = item.interviewTip.ifBlank {
                    "Keep the prompt open-ended and ask for specific recent examples."
                },
                focusTag = item.focusTag.ifBlank { "Past behavior" },
                reviewDecision = ReviewDecision.APPROVED,
            )
        },
        insightsReview = ReviewDecision.APPROVED,
        assumptionsReview = ReviewDecision.APPROVED,
        founderNotes = "",
        approvalStatus = ApprovalStatus.PENDING_REVIEW,
        syncStatus = SyncStatus.LOCAL_ONLY,
        createdAtEpochMs = nowEpochMs,
        updatedAtEpochMs = nowEpochMs,
    )
}

private fun parseCategory(raw: String): AssumptionCategory {
    return AssumptionCategory.entries.firstOrNull {
        it.name.equals(raw.trim(), ignoreCase = true)
    } ?: AssumptionCategory.DESIRABILITY
}

private fun inferSeverity(risk: Int, uncertainty: Int): String {
    return when {
        risk >= 75 && uncertainty >= 60 -> "Critical"
        risk >= 60 -> "High"
        risk >= 35 -> "Medium"
        else -> "Low"
    }
}
