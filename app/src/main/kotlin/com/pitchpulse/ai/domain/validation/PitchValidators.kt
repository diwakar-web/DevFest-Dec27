package com.pitchpulse.ai.domain.validation

import com.pitchpulse.ai.domain.error.PitchPulseError
import com.pitchpulse.ai.domain.model.PitchAnalysis
import com.pitchpulse.ai.domain.model.PitchInput

data class InputValidationResult(
    val sanitizedInput: PitchInput,
    val ideaError: String? = null,
    val customerError: String? = null,
) {
    val isValid: Boolean
        get() = ideaError == null && customerError == null
}

class InputValidator {
    fun sanitize(raw: String): String {
        val cleaned = raw
            .replace(CONTROL_CHARS_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .replace(MULTI_NEWLINE_REGEX, "\n\n")
            .trim()
        return cleaned
    }

    fun validate(startupIdea: String, targetCustomer: String): InputValidationResult {
        val cleanIdea = sanitize(startupIdea)
        val cleanCustomer = sanitize(targetCustomer)

        val ideaWords = cleanIdea.split(WHITESPACE_REGEX).count { it.isNotBlank() }
        val customerWords = cleanCustomer.split(WHITESPACE_REGEX).count { it.isNotBlank() }

        val ideaError = when {
            cleanIdea.isBlank() -> "Describe the startup idea and problem you're solving."
            cleanIdea.length < MIN_IDEA_CHARS -> "Add at least $MIN_IDEA_CHARS characters for useful AI analysis."
            ideaWords < MIN_IDEA_WORDS -> "Include at least $MIN_IDEA_WORDS words describing the workflow and pain."
            cleanIdea.length > MAX_IDEA_CHARS -> "Startup idea cannot exceed $MAX_IDEA_CHARS characters."
            else -> null
        }

        val customerError = when {
            cleanCustomer.isBlank() -> "Specify who your target customer is."
            cleanCustomer.length < MIN_CUSTOMER_CHARS -> "Target customer must be at least $MIN_CUSTOMER_CHARS characters."
            customerWords < MIN_CUSTOMER_WORDS -> "Be more specific (at least $MIN_CUSTOMER_WORDS words, e.g. \"independent bakery owners\")."
            cleanCustomer.length > MAX_CUSTOMER_CHARS -> "Target customer cannot exceed $MAX_CUSTOMER_CHARS characters."
            else -> null
        }

        return InputValidationResult(
            sanitizedInput = PitchInput(
                startupIdea = cleanIdea,
                targetCustomer = cleanCustomer,
            ),
            ideaError = ideaError,
            customerError = customerError,
        )
    }

    companion object {
        const val MIN_IDEA_CHARS = 20
        const val MAX_IDEA_CHARS = 1000
        const val MIN_IDEA_WORDS = 4

        const val MIN_CUSTOMER_CHARS = 5
        const val MAX_CUSTOMER_CHARS = 250
        const val MIN_CUSTOMER_WORDS = 2

        private val CONTROL_CHARS_REGEX = Regex("[\\p{Cntrl}&&[^\n\t]]")
        private val MULTI_SPACE_REGEX = Regex("[ \\t]+")
        private val MULTI_NEWLINE_REGEX = Regex("\\n{3,}")
        private val WHITESPACE_REGEX = Regex("\\s+")
    }
}

class AiOutputValidator {
    fun validate(analysis: PitchAnalysis): Result<PitchAnalysis> {
        if (analysis.problem.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing problem statement"))
        }
        if (analysis.solution.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing solution summary"))
        }
        if (analysis.targetCustomerInsight.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing target customer insight"))
        }
        if (analysis.biggestRisk.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing biggest risk insight"))
        }
        if (analysis.assumptions.isEmpty()) {
            return Result.failure(IllegalArgumentException("Missing assumptions"))
        }
        if (analysis.discoveryQuestions.size != REQUIRED_QUESTION_COUNT) {
            return Result.failure(
                IllegalArgumentException(
                    "Expected $REQUIRED_QUESTION_COUNT discovery questions, got ${analysis.discoveryQuestions.size}",
                ),
            )
        }
        val invalidQuestion = analysis.discoveryQuestions.any {
            it.question.isBlank() || it.whatItValidates.isBlank()
        }
        if (invalidQuestion) {
            return Result.failure(IllegalArgumentException("Blank discovery question text or validation goal"))
        }

        val normalized = analysis.copy(
            readinessScore = analysis.readinessScore.coerceIn(0, 100),
            signals = analysis.signals.copy(
                problemUrgency = analysis.signals.problemUrgency.coerceIn(0, 100),
                icpClarity = analysis.signals.icpClarity.coerceIn(0, 100),
                willingnessToPay = analysis.signals.willingnessToPay.coerceIn(0, 100),
                executionRisk = analysis.signals.executionRisk.coerceIn(0, 100),
            ),
            assumptions = analysis.assumptions.mapIndexed { index, item ->
                item.copy(
                    orderNumber = index + 1,
                    riskScore = item.riskScore.coerceIn(0, 100),
                    uncertaintyScore = item.uncertaintyScore.coerceIn(0, 100),
                )
            },
            discoveryQuestions = analysis.discoveryQuestions.mapIndexed { index, q ->
                q.copy(orderNumber = index + 1)
            },
        )
        return Result.success(normalized)
    }

    fun toError(throwable: Throwable): PitchPulseError.MalformedAiOutput =
        PitchPulseError.MalformedAiOutput(throwable.message ?: "Schema mismatch")

    companion object {
        const val REQUIRED_QUESTION_COUNT = 5
    }
}
