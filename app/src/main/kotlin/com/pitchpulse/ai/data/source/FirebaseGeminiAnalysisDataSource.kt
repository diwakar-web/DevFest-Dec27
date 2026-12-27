package com.pitchpulse.ai.data.source

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.pitchpulse.ai.data.dto.GeminiPitchResponseDto
import com.pitchpulse.ai.data.dto.toDomain
import com.pitchpulse.ai.domain.error.PitchPulseError
import com.pitchpulse.ai.domain.model.DataOutcome
import com.pitchpulse.ai.domain.model.PitchAnalysis
import com.pitchpulse.ai.domain.model.PitchInput
import com.pitchpulse.ai.domain.validation.AiOutputValidator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.net.UnknownHostException
import java.util.UUID
import javax.inject.Inject

class FirebaseGeminiAnalysisDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
    private val outputValidator: AiOutputValidator,
) : GeminiAnalysisDataSource {

    override suspend fun analyzePitch(input: PitchInput): DataOutcome<PitchAnalysis> {
        if (FirebaseApp.getApps(context).isEmpty()) {
            return DataOutcome.Failure(PitchPulseError.ConfigurationMissing)
        }

        val initialPrompt = buildPrompt(input, repairAttempt = false)
        return when (val firstAttempt = executeGeminiCall(input, initialPrompt)) {
            is DataOutcome.Success -> firstAttempt
            is DataOutcome.Failure -> {
                if (firstAttempt.error is PitchPulseError.MalformedAiOutput) {
                    executeGeminiCall(input, buildPrompt(input, repairAttempt = true))
                } else {
                    firstAttempt
                }
            }
        }
    }

    private suspend fun executeGeminiCall(
        input: PitchInput,
        promptText: String,
    ): DataOutcome<PitchAnalysis> {
        return try {
            val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = MODEL_NAME,
                generationConfig = generationConfig {
                    temperature = 0.4f
                    responseMimeType = "application/json"
                    responseSchema = pitchResponseSchema()
                },
                systemInstruction = content {
                    text(SYSTEM_INSTRUCTION)
                },
            )

            val response = withTimeout(REQUEST_TIMEOUT_MS) {
                model.generateContent(content { text(promptText) })
            }

            val rawText = response.text?.trim().orEmpty()
            if (rawText.isBlank()) {
                return DataOutcome.Failure(PitchPulseError.MalformedAiOutput("Empty AI response"))
            }

            val dto = json.decodeFromString<GeminiPitchResponseDto>(rawText)
            if (!dto.isActionable) {
                return DataOutcome.Failure(PitchPulseError.SafetyBlocked(dto.rejectionReason))
            }

            val nowMs = System.currentTimeMillis()
            val domain = dto.toDomain(
                id = UUID.randomUUID().toString(),
                input = input,
                nowEpochMs = nowMs,
            )

            outputValidator.validate(domain).fold(
                onSuccess = { valid -> DataOutcome.Success(valid) },
                onFailure = { error -> DataOutcome.Failure(outputValidator.toError(error)) },
            )
        } catch (_: TimeoutCancellationException) {
            DataOutcome.Failure(PitchPulseError.Timeout)
        } catch (e: PromptBlockedException) {
            DataOutcome.Failure(PitchPulseError.SafetyBlocked(e.message))
        } catch (e: ResponseStoppedException) {
            DataOutcome.Failure(PitchPulseError.SafetyBlocked(e.message))
        } catch (e: SerializationException) {
            DataOutcome.Failure(PitchPulseError.MalformedAiOutput(e.message ?: "Invalid JSON"))
        } catch (_: UnknownHostException) {
            DataOutcome.Failure(PitchPulseError.Offline)
        } catch (e: Exception) {
            DataOutcome.Failure(mapException(e))
        }
    }

    private fun mapException(exception: Exception): PitchPulseError {
        val msg = exception.message.orEmpty()
        return when {
            msg.contains("429") || msg.contains("quota", ignoreCase = true) || msg.contains("resource exhausted", ignoreCase = true) ->
                PitchPulseError.RateLimited
            msg.contains("network", ignoreCase = true) || msg.contains("Unable to resolve host", ignoreCase = true) ->
                PitchPulseError.Offline
            msg.contains("FirebaseApp", ignoreCase = true) || msg.contains("API key", ignoreCase = true) ->
                PitchPulseError.ConfigurationMissing
            else -> PitchPulseError.Unexpected(msg.takeIf { it.isNotBlank() })
        }
    }

    private fun buildPrompt(input: PitchInput, repairAttempt: Boolean): String {
        val repairNote = if (repairAttempt) {
            "\nCRITICAL REQUIREMENT: Return non-empty problem, solution, targetCustomerInsight, biggestRisk, 5 assumptions, and EXACTLY 5 discoveryQuestions."
        } else {
            ""
        }
        return """
            Analyze this startup concept for founder validation:
            - Startup Idea: ${input.startupIdea}
            - Target Customer: ${input.targetCustomer}

            Generate:
            1. Clear problem statement, proposed solution, refined targetCustomerInsight, biggestRisk, and valuePropositionSummary.
            2. Realistic readinessScore (0-100), readinessVerdict (e.g., VIABLE, PROMISING, HIGH RISK), and 4 signal scores (problemUrgency, icpClarity, willingnessToPay, executionRisk).
            3. Concise strengths (2 items) and blindSpots (2 items).
            4. Exactly 5 assumptions with riskScore (0-100), uncertaintyScore (0-100), category (DESIRABILITY, FEASIBILITY, VIABILITY, USABILITY), severityLabel, and description.
            5. Exactly 5 non-leading, past-behavior customer discovery questions following The Mom Test (no hypothetical "Would you buy this?"), each with whatItValidates, interviewTip, and focusTag.$repairNote
        """.trimIndent()
    }

    private fun pitchResponseSchema(): Schema {
        val signalSchema = Schema.obj(
            properties = mapOf(
                "problemUrgency" to Schema.integer(),
                "icpClarity" to Schema.integer(),
                "willingnessToPay" to Schema.integer(),
                "executionRisk" to Schema.integer(),
            ),
        )

        val assumptionSchema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(),
                "description" to Schema.string(),
                "category" to Schema.enumeration(listOf("DESIRABILITY", "FEASIBILITY", "VIABILITY", "USABILITY")),
                "riskScore" to Schema.integer(),
                "uncertaintyScore" to Schema.integer(),
                "severityLabel" to Schema.enumeration(listOf("Critical", "High", "Medium", "Low")),
            ),
        )

        val questionSchema = Schema.obj(
            properties = mapOf(
                "question" to Schema.string(),
                "whatItValidates" to Schema.string(),
                "interviewTip" to Schema.string(),
                "focusTag" to Schema.string(),
            ),
        )

        return Schema.obj(
            properties = mapOf(
                "isActionable" to Schema.boolean(),
                "rejectionReason" to Schema.string(),
                "title" to Schema.string(),
                "readinessScore" to Schema.integer(),
                "readinessVerdict" to Schema.string(),
                "problem" to Schema.string(),
                "solution" to Schema.string(),
                "targetCustomerInsight" to Schema.string(),
                "biggestRisk" to Schema.string(),
                "valuePropositionSummary" to Schema.string(),
                "strengths" to Schema.array(Schema.string()),
                "blindSpots" to Schema.array(Schema.string()),
                "signals" to signalSchema,
                "assumptions" to Schema.array(assumptionSchema),
                "discoveryQuestions" to Schema.array(questionSchema),
            ),
            optionalProperties = listOf("rejectionReason"),
        )
    }

    companion object {
        private const val MODEL_NAME = "gemini-2.5-flash"
        private const val REQUEST_TIMEOUT_MS = 25_000L

        private const val SYSTEM_INSTRUCTION = """
            You are PitchPulse AI, an objective venture validation coach trained in The Mom Test customer discovery methodology.
            Evaluate startup ideas candidly without generic praise.
            If the startup idea or target customer is gibberish, nonsensical, or unsafe, set isActionable=false and explain clearly in rejectionReason.
            All 5 discoveryQuestions must ask about concrete past behavior, workflows, workarounds, or actual budget spent—never pitch the solution or ask hypothetical future questions.
        """
    }
}
