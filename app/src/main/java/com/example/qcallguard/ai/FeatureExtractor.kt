package com.example.qcallguard.ai

import java.util.Calendar

data class CallFeatures(
    val normalizedNumber: String,
    val isUnknownNumber: Boolean,
    val isInternational: Boolean,
    val isShortCode: Boolean,
    val isOffHours: Boolean,
    val priorCallsIn24h: Int,
    val priorMissedOrRejected: Int,
    val userSpamFeedback: Int,
    val userSafeFeedback: Int
)

object FeatureExtractor {

    fun normalizeNumber(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val cleaned = raw.trim().replace(Regex("[^+0-9]"), "")
        return when {
            cleaned.startsWith("+84") -> "0" + cleaned.removePrefix("+84")
            cleaned.startsWith("84") && cleaned.length >= 11 -> "0" + cleaned.removePrefix("84")
            else -> cleaned
        }
    }

    fun extract(
        rawNumber: String?,
        timestampMs: Long,
        priorCallsIn24h: Int,
        priorMissedOrRejected: Int,
        userSpamFeedback: Int,
        userSafeFeedback: Int
    ): CallFeatures {
        val norm = normalizeNumber(rawNumber)
        val digitsOnly = norm.removePrefix("+")
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMs }
        val hour = cal.get(Calendar.HOUR_OF_DAY)

        return CallFeatures(
            normalizedNumber = norm,
            isUnknownNumber = norm.isBlank(),
            isInternational = norm.startsWith("+") && !norm.startsWith("+84"),
            isShortCode = digitsOnly.length in 3..6,
            isOffHours = hour < 7 || hour >= 21,
            priorCallsIn24h = priorCallsIn24h,
            priorMissedOrRejected = priorMissedOrRejected,
            userSpamFeedback = userSpamFeedback,
            userSafeFeedback = userSafeFeedback
        )
    }
}
