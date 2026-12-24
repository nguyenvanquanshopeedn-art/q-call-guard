package com.example.qcallguard.ai

import kotlin.math.exp

data class ScoreResult(
    val probability: Double,
    val reason: String
)

class SpamScorer(
    private val wBias: Double = -1.2,
    private val wUnknown: Double = 1.1,
    private val wInternational: Double = 1.5,
    private val wShortCode: Double = 0.8,
    private val wOffHours: Double = 0.9,
    private val wRepeat24h: Double = 0.7,
    private val wMissed: Double = 0.5,
    private val wUserSpam: Double = 1.8,
    private val wUserSafe: Double = -2.2
) {

    fun score(features: CallFeatures): ScoreResult {
        val reasons = mutableListOf<String>()
        var z = wBias

        if (features.isUnknownNumber) {
            z += wUnknown
            reasons += "Số ẩn"
        }
        if (features.isInternational) {
            z += wInternational
            reasons += "Đầu số quốc tế"
        }
        if (features.isShortCode) {
            z += wShortCode
            reasons += "Đầu số ngắn"
        }
        if (features.isOffHours) {
            z += wOffHours
            reasons += "Ngoài giờ"
        }
        if (features.priorCallsIn24h >= 2) {
            val repeatBoost = (features.priorCallsIn24h - 1).coerceAtMost(4) * wRepeat24h
            z += repeatBoost
            reasons += "Gọi lặp ${features.priorCallsIn24h} lần/24h"
        }
        if (features.priorMissedOrRejected > 0) {
            z += features.priorMissedOrRejected.coerceAtMost(3) * wMissed
            reasons += "Từng bị nhỡ/từ chối"
        }
        if (features.userSpamFeedback > 0) {
            z += features.userSpamFeedback.coerceAtMost(3) * wUserSpam
            reasons += "Đã báo spam"
        }
        if (features.userSafeFeedback > 0) {
            z += features.userSafeFeedback.coerceAtMost(3) * wUserSafe
            reasons += "Đã gắn tin cậy"
        }

        val prob = 1.0 / (1.0 + exp(-z.coerceIn(-20.0, 20.0)))
        val summary = if (reasons.isEmpty()) "Ít dấu hiệu rác" else reasons.joinToString(", ")
        return ScoreResult(probability = prob, reason = summary)
    }
}
