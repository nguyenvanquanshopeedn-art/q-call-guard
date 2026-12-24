package com.example.qcallguard.data

data class CallRecord(
    val id: String,
    val number: String,
    val timestamp: Long,
    val score: Double,
    val blocked: Boolean,
    val reason: String,
    val userLabel: String? = null // "spam" | "safe" | null
)

data class AppState(
    val aiEnabled: Boolean = true,
    val blockThreshold: Double = 0.65,
    val whitelist: Set<String> = emptySet(),
    val blacklist: Set<String> = emptySet(),
    val records: List<CallRecord> = emptyList()
)
