package com.pitchpulse.ai.data.source

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.pitchpulse.ai.domain.error.PitchPulseError
import com.pitchpulse.ai.domain.model.ApprovalStatus
import com.pitchpulse.ai.domain.model.Assumption
import com.pitchpulse.ai.domain.model.AssumptionCategory
import com.pitchpulse.ai.domain.model.DataOutcome
import com.pitchpulse.ai.domain.model.DiscoveryQuestion
import com.pitchpulse.ai.domain.model.PitchAnalysis
import com.pitchpulse.ai.domain.model.ReviewDecision
import com.pitchpulse.ai.domain.model.SignalMetrics
import com.pitchpulse.ai.domain.model.SyncStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirebaseFirestorePitchDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : FirestorePitchDataSource {

    override val isConfigured: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    override fun observePitches(): Flow<List<PitchAnalysis>> {
        if (!isConfigured) return flowOf(emptyList())

        val auth = FirebaseAuth.getInstance()
        val uid = auth.currentUser?.uid ?: return flowOf(emptyList())
        val firestore = FirebaseFirestore.getInstance()

        return callbackFlow {
            val registration = firestore
                .collection(USERS_COLLECTION)
                .document(uid)
                .collection(PITCHES_COLLECTION)
                .orderBy("updatedAtEpochMs", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        return@addSnapshotListener
                    }
                    val pitches = snapshot.documents.mapNotNull { doc ->
                        mapDocumentToPitch(doc.id, doc.data)
                    }
                    trySend(pitches)
                }

            awaitClose { registration.remove() }
        }
    }

    override suspend fun savePitch(pitch: PitchAnalysis): DataOutcome<PitchAnalysis> {
        if (!isConfigured) {
            return DataOutcome.Failure(PitchPulseError.ConfigurationMissing)
        }

        val uid = ensureSignedInUid()
            ?: return DataOutcome.Failure(PitchPulseError.AuthFailed())

        return try {
            val firestore = FirebaseFirestore.getInstance()
            val syncedPitch = pitch.copy(syncStatus = SyncStatus.SYNCED)
            firestore
                .collection(USERS_COLLECTION)
                .document(uid)
                .collection(PITCHES_COLLECTION)
                .document(pitch.id)
                .set(pitchToFirestoreMap(syncedPitch))
                .await()

            DataOutcome.Success(syncedPitch)
        } catch (e: Exception) {
            DataOutcome.Failure(PitchPulseError.FirestoreSyncFailed(e.message))
        }
    }

    override suspend fun deletePitch(pitchId: String): DataOutcome<Unit> {
        if (!isConfigured) {
            return DataOutcome.Failure(PitchPulseError.ConfigurationMissing)
        }
        val uid = ensureSignedInUid()
            ?: return DataOutcome.Failure(PitchPulseError.AuthFailed())

        return try {
            FirebaseFirestore.getInstance()
                .collection(USERS_COLLECTION)
                .document(uid)
                .collection(PITCHES_COLLECTION)
                .document(pitchId)
                .delete()
                .await()
            DataOutcome.Success(Unit)
        } catch (e: Exception) {
            DataOutcome.Failure(PitchPulseError.FirestoreSyncFailed(e.message))
        }
    }

    private suspend fun ensureSignedInUid(): String? {
        val auth = FirebaseAuth.getInstance()
        auth.currentUser?.uid?.let { return it }
        return try {
            auth.signInAnonymously().await().user?.uid
        } catch (_: Exception) {
            null
        }
    }

    private fun pitchToFirestoreMap(pitch: PitchAnalysis): Map<String, Any> = mapOf(
        "id" to pitch.id,
        "title" to pitch.title,
        "startupIdea" to pitch.startupIdea,
        "targetCustomer" to pitch.targetCustomer,
        "readinessScore" to pitch.readinessScore,
        "readinessVerdict" to pitch.readinessVerdict,
        "problem" to pitch.problem,
        "solution" to pitch.solution,
        "targetCustomerInsight" to pitch.targetCustomerInsight,
        "biggestRisk" to pitch.biggestRisk,
        "valuePropositionSummary" to pitch.valuePropositionSummary,
        "strengths" to pitch.strengths,
        "blindSpots" to pitch.blindSpots,
        "signals" to mapOf(
            "problemUrgency" to pitch.signals.problemUrgency,
            "icpClarity" to pitch.signals.icpClarity,
            "willingnessToPay" to pitch.signals.willingnessToPay,
            "executionRisk" to pitch.signals.executionRisk,
        ),
        "assumptions" to pitch.assumptions.map { assumption ->
            mapOf(
                "id" to assumption.id,
                "orderNumber" to assumption.orderNumber,
                "title" to assumption.title,
                "description" to assumption.description,
                "category" to assumption.category.name,
                "riskScore" to assumption.riskScore,
                "uncertaintyScore" to assumption.uncertaintyScore,
                "severityLabel" to assumption.severityLabel,
            )
        },
        "discoveryQuestions" to pitch.discoveryQuestions.map { question ->
            mapOf(
                "id" to question.id,
                "orderNumber" to question.orderNumber,
                "question" to question.question,
                "whatItValidates" to question.whatItValidates,
                "interviewTip" to question.interviewTip,
                "focusTag" to question.focusTag,
                "reviewDecision" to question.reviewDecision.name,
            )
        },
        "insightsReview" to pitch.insightsReview.name,
        "assumptionsReview" to pitch.assumptionsReview.name,
        "founderNotes" to pitch.founderNotes,
        "approvalStatus" to pitch.approvalStatus.name,
        "createdAtEpochMs" to pitch.createdAtEpochMs,
        "updatedAtEpochMs" to pitch.updatedAtEpochMs,
    )

    @Suppress("UNCHECKED_CAST")
    private fun mapDocumentToPitch(docId: String, data: Map<String, Any>?): PitchAnalysis? {
        if (data == null) return null
        val startupIdea = data["startupIdea"] as? String ?: return null
        val targetCustomer = data["targetCustomer"] as? String ?: return null

        val signalMap = data["signals"] as? Map<String, Any> ?: emptyMap()
        val signals = SignalMetrics(
            problemUrgency = (signalMap["problemUrgency"] as? Number)?.toInt() ?: 0,
            icpClarity = (signalMap["icpClarity"] as? Number)?.toInt() ?: 0,
            willingnessToPay = (signalMap["willingnessToPay"] as? Number)?.toInt() ?: 0,
            executionRisk = (signalMap["executionRisk"] as? Number)?.toInt() ?: 0,
        )

        val rawAssumptions = data["assumptions"] as? List<Map<String, Any>> ?: emptyList()
        val assumptions = rawAssumptions.mapIndexed { idx, map ->
            Assumption(
                id = map["id"] as? String ?: "${docId}_a${idx + 1}",
                orderNumber = (map["orderNumber"] as? Number)?.toInt() ?: (idx + 1),
                title = map["title"] as? String ?: "",
                description = map["description"] as? String ?: "",
                category = runCatching {
                    AssumptionCategory.valueOf(map["category"] as? String ?: "DESIRABILITY")
                }.getOrDefault(AssumptionCategory.DESIRABILITY),
                riskScore = (map["riskScore"] as? Number)?.toInt() ?: 50,
                uncertaintyScore = (map["uncertaintyScore"] as? Number)?.toInt() ?: 50,
                severityLabel = map["severityLabel"] as? String ?: "Medium",
            )
        }

        val rawQuestions = data["discoveryQuestions"] as? List<Map<String, Any>> ?: emptyList()
        val questions = rawQuestions.mapIndexed { idx, map ->
            DiscoveryQuestion(
                id = map["id"] as? String ?: "${docId}_q${idx + 1}",
                orderNumber = (map["orderNumber"] as? Number)?.toInt() ?: (idx + 1),
                question = map["question"] as? String ?: "",
                whatItValidates = map["whatItValidates"] as? String ?: "",
                interviewTip = map["interviewTip"] as? String ?: "",
                focusTag = map["focusTag"] as? String ?: "Past behavior",
                reviewDecision = runCatching {
                    ReviewDecision.valueOf(map["reviewDecision"] as? String ?: "APPROVED")
                }.getOrDefault(ReviewDecision.APPROVED),
            )
        }

        return PitchAnalysis(
            id = docId,
            title = data["title"] as? String ?: startupIdea.take(36),
            startupIdea = startupIdea,
            targetCustomer = targetCustomer,
            readinessScore = (data["readinessScore"] as? Number)?.toInt() ?: 0,
            readinessVerdict = data["readinessVerdict"] as? String ?: "VALIDATED",
            problem = data["problem"] as? String ?: "",
            solution = data["solution"] as? String ?: "",
            targetCustomerInsight = data["targetCustomerInsight"] as? String ?: targetCustomer,
            biggestRisk = data["biggestRisk"] as? String ?: "",
            valuePropositionSummary = data["valuePropositionSummary"] as? String ?: "",
            strengths = (data["strengths"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
            blindSpots = (data["blindSpots"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
            signals = signals,
            assumptions = assumptions,
            discoveryQuestions = questions,
            insightsReview = runCatching {
                ReviewDecision.valueOf(data["insightsReview"] as? String ?: "APPROVED")
            }.getOrDefault(ReviewDecision.APPROVED),
            assumptionsReview = runCatching {
                ReviewDecision.valueOf(data["assumptionsReview"] as? String ?: "APPROVED")
            }.getOrDefault(ReviewDecision.APPROVED),
            founderNotes = data["founderNotes"] as? String ?: "",
            approvalStatus = runCatching {
                ApprovalStatus.valueOf(data["approvalStatus"] as? String ?: "PENDING_REVIEW")
            }.getOrDefault(ApprovalStatus.PENDING_REVIEW),
            syncStatus = SyncStatus.SYNCED,
            createdAtEpochMs = (data["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
            updatedAtEpochMs = (data["updatedAtEpochMs"] as? Number)?.toLong() ?: 0L,
        )
    }

    companion object {
        private const val USERS_COLLECTION = "users"
        private const val PITCHES_COLLECTION = "pitches"
    }
}
