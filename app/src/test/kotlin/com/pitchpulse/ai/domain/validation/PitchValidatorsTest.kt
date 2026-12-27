package com.pitchpulse.ai.domain.validation

import com.pitchpulse.ai.domain.model.SamplePitchPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PitchValidatorsTest {

    private val inputValidator = InputValidator()
    private val aiOutputValidator = AiOutputValidator()

    @Test
    fun `input validator rejects short or single word startup idea`() {
        val result = inputValidator.validate(
            startupIdea = "Bakery app",
            targetCustomer = "Independent bakery owners",
        )
        assertFalse(result.isValid)
        assertNotNull(result.ideaError)
        assertNull(result.customerError)
    }

    @Test
    fun `input validator rejects blank or vague target customer`() {
        val result = inputValidator.validate(
            startupIdea = "AI waste and demand forecasting tool for neighborhood bakeries",
            targetCustomer = "Users",
        )
        assertFalse(result.isValid)
        assertNull(result.ideaError)
        assertNotNull(result.customerError)
    }

    @Test
    fun `input validator sanitizes whitespace and accepts valid input`() {
        val result = inputValidator.validate(
            startupIdea = "   AI   waste forecasting   assistant for neighborhood bakeries   ",
            targetCustomer = "  Independent bakery owners  ",
        )
        assertTrue(result.isValid)
        assertEquals(
            "AI waste forecasting assistant for neighborhood bakeries",
            result.sanitizedInput.startupIdea,
        )
        assertEquals("Independent bakery owners", result.sanitizedInput.targetCustomer)
    }

    @Test
    fun `ai output validator requires exactly five discovery questions`() {
        val validSample = SamplePitchPresets.createBakerySampleAnalysis()
        assertTrue(aiOutputValidator.validate(validSample).isSuccess)

        val fourQuestions = validSample.copy(
            discoveryQuestions = validSample.discoveryQuestions.take(4),
        )
        assertTrue(aiOutputValidator.validate(fourQuestions).isFailure)
    }

    @Test
    fun `ai output validator clamps readiness score and rejects blank biggest risk`() {
        val sample = SamplePitchPresets.createBakerySampleAnalysis()
        val outOfBounds = sample.copy(readinessScore = 130)
        val validated = aiOutputValidator.validate(outOfBounds).getOrThrow()
        assertEquals(100, validated.readinessScore)

        val missingRisk = sample.copy(biggestRisk = "   ")
        assertTrue(aiOutputValidator.validate(missingRisk).isFailure)
    }
}
