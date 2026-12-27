package com.pitchpulse.ai.data.dto

import com.pitchpulse.ai.domain.model.PitchInput
import com.pitchpulse.ai.domain.validation.AiOutputValidator
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiPitchResponseDtoTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val validator = AiOutputValidator()

    @Test
    fun `structured Gemini JSON parses and validates problem, solution, target customer, assumptions, biggest risk, and 5 questions`() {
        val rawGeminiJson = """
            {
              "isActionable": true,
              "title": "Clinic Triage Copilot",
              "readinessScore": 81,
              "readinessVerdict": "VIABLE",
              "problem": "Independent dental clinics lose front-desk hours manually sorting missed-call voicemails.",
              "solution": "Automated intake triage summarizing patient urgency and insurance readiness before callback.",
              "targetCustomerInsight": "Multi-chair independent dental practices with 1-2 front-desk coordinators.",
              "biggestRisk": "Staff may refuse to trust AI triage urgency flags without EHR calendar integration.",
              "valuePropositionSummary": "Cuts morning voicemail backlog in half for independent dental front desks.",
              "strengths": ["Clear time savings", "Measurable missed-booking recovery"],
              "blindSpots": ["HIPAA BAA friction", "PMS integration complexity"],
              "signals": {
                "problemUrgency": 85,
                "icpClarity": 80,
                "willingnessToPay": 76,
                "executionRisk": 62
              },
              "assumptions": [
                {"title": "Front desks miss 15+ calls/day", "description": "Check call logs", "category": "DESIRABILITY", "riskScore": 82, "uncertaintyScore": 70, "severityLabel": "Critical"},
                {"title": "Practices pay $199/mo", "description": "Compare against answering service spend", "category": "VIABILITY", "riskScore": 74, "uncertaintyScore": 45, "severityLabel": "High"}
              ],
              "discoveryQuestions": [
                {"question": "Walk me through Monday 8 AM when you open the voicemail inbox—what happened last week?", "whatItValidates": "Morning Backlog", "interviewTip": "Ask for exact call counts.", "focusTag": "Past behavior"},
                {"question": "How did your team decide which missed patients to call back first yesterday?", "whatItValidates": "Triage Criteria", "interviewTip": "Check sticky notes or spreadsheets.", "focusTag": "Workflow"},
                {"question": "Tell me about the last time an urgent patient slipped through or booked elsewhere.", "whatItValidates": "Lost Revenue Pain", "interviewTip": "Quantify lost hygiene/crown value.", "focusTag": "Pain frequency"},
                {"question": "What practice management tools or answering services did you pay for over the past year?", "whatItValidates": "Budget Precedent", "interviewTip": "Listen for existing spend.", "focusTag": "Past spend"},
                {"question": "When you adopted your last front-desk software, what made staff keep or abandon it?", "whatItValidates": "Adoption Friction", "interviewTip": "Uncover onboarding blockers.", "focusTag": "Adoption"}
              ]
            }
        """.trimIndent()

        val dto = json.decodeFromString<GeminiPitchResponseDto>(rawGeminiJson)
        val domain = dto.toDomain(
            id = "test-id",
            input = PitchInput("Dental voicemail triage copilot", "Independent dental clinics"),
            nowEpochMs = 1_000L,
        )

        val validated = validator.validate(domain)
        assertTrue(validated.isSuccess)
        val analysis = validated.getOrThrow()
        assertEquals("Independent dental clinics lose front-desk hours manually sorting missed-call voicemails.", analysis.problem)
        assertEquals("Automated intake triage summarizing patient urgency and insurance readiness before callback.", analysis.solution)
        assertEquals("Multi-chair independent dental practices with 1-2 front-desk coordinators.", analysis.targetCustomerInsight)
        assertEquals("Staff may refuse to trust AI triage urgency flags without EHR calendar integration.", analysis.biggestRisk)
        assertEquals(2, analysis.assumptions.size)
        assertEquals(5, analysis.discoveryQuestions.size)
    }
}
