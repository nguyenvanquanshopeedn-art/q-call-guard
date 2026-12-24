package com.example.qcallguard.service

import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import com.example.qcallguard.ai.FeatureExtractor
import com.example.qcallguard.ai.SpamScorer
import com.example.qcallguard.data.CallRecord
import com.example.qcallguard.data.LocalStore
import java.util.UUID

class SmartCallScreeningService : CallScreeningService() {

    private val scorer = SpamScorer()

    override fun onScreenCall(callDetails: Call.Details) {
        val rawNumber = callDetails.handle?.schemeSpecificPart
        val normalized = FeatureExtractor.normalizeNumber(rawNumber)
        val now = System.currentTimeMillis()
        val store = LocalStore(this)
        val state = store.load()

        if (!state.aiEnabled) {
            respondAllow(callDetails)
            return
        }

        if (normalized.isNotBlank() && isInContacts(normalized)) {
            respondAllow(callDetails)
            return
        }

        if (normalized.isNotBlank() && state.whitelist.contains(normalized)) {
            recordCall(store, state, normalized, now, 0.0, false, "Whitelist thủ công")
            respondAllow(callDetails)
            return
        }

        if (normalized.isNotBlank() && state.blacklist.contains(normalized)) {
            recordCall(store, state, normalized, now, 1.0, true, "Blacklist thủ công")
            respondReject(callDetails)
            return
        }

        val dayAgo = now - 24 * 60 * 60 * 1000L
        val prior24h = state.records.count { it.number == normalized && it.timestamp >= dayAgo }
        val priorMissed = state.records.count { it.number == normalized && it.blocked }
        val userSpam = state.records.count { it.number == normalized && it.userLabel == "spam" }
        val userSafe = state.records.count { it.number == normalized && it.userLabel == "safe" }

        val features = FeatureExtractor.extract(
            rawNumber = rawNumber,
            timestampMs = now,
            priorCallsIn24h = prior24h,
            priorMissedOrRejected = priorMissed,
            userSpamFeedback = userSpam,
            userSafeFeedback = userSafe
        )
        val result = scorer.score(features)
        val shouldBlock = result.probability >= state.blockThreshold

        val reasonText = "${result.reason} (${(result.probability * 100).toInt()}%)"
        recordCall(store, state, normalized.ifBlank { "Không hiển thị" }, now, result.probability, shouldBlock, reasonText)

        if (shouldBlock) {
            respondReject(callDetails)
        } else {
            respondAllow(callDetails)
        }
    }

    private fun isInContacts(normalizedNumber: String): Boolean {
        return runCatching {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(normalizedNumber)
            )
            contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)
                ?.use { cursor -> cursor.moveToFirst() } ?: false
        }.getOrDefault(false)
    }

    private fun recordCall(
        store: LocalStore,
        state: com.example.qcallguard.data.AppState,
        number: String,
        timestamp: Long,
        score: Double,
        blocked: Boolean,
        reason: String
    ) {
        val newRecord = CallRecord(
            id = UUID.randomUUID().toString(),
            number = number,
            timestamp = timestamp,
            score = score,
            blocked = blocked,
            reason = reason
        )
        store.save(state.copy(records = listOf(newRecord) + state.records))
    }

    private fun respondAllow(callDetails: Call.Details) {
        respondToCall(
            callDetails,
            CallResponse.Builder()
                .setDisallowCall(false)
                .setRejectCall(false)
                .setSkipCallLog(false)
                .setSkipNotification(false)
                .build()
        )
    }

    private fun respondReject(callDetails: Call.Details) {
        respondToCall(
            callDetails,
            CallResponse.Builder()
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(false)
                .build()
        )
    }
}
