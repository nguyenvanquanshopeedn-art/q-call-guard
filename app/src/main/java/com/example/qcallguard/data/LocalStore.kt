package com.example.qcallguard.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class LocalStore(context: Context) {

    private val file = File(context.applicationContext.filesDir, "call_guard_state.json")

    fun load(): AppState {
        if (!file.exists()) return AppState()
        return runCatching {
            val root = JSONObject(file.readText())
            val whitelist = root.optJSONArray("whitelist").toStringSet()
            val blacklist = root.optJSONArray("blacklist").toStringSet()
            val recordsArr = root.optJSONArray("records") ?: JSONArray()
            val records = buildList {
                for (i in 0 until recordsArr.length()) {
                    val obj = recordsArr.optJSONObject(i) ?: continue
                    add(
                        CallRecord(
                            id = obj.optString("id"),
                            number = obj.optString("number"),
                            timestamp = obj.optLong("timestamp"),
                            score = obj.optDouble("score", 0.0),
                            blocked = obj.optBoolean("blocked", false),
                            reason = obj.optString("reason"),
                            userLabel = if (obj.isNull("userLabel")) null else obj.optString("userLabel")
                        )
                    )
                }
            }
            AppState(
                aiEnabled = root.optBoolean("aiEnabled", true),
                blockThreshold = root.optDouble("blockThreshold", 0.65),
                whitelist = whitelist,
                blacklist = blacklist,
                records = records
            )
        }.getOrDefault(AppState())
    }

    fun save(state: AppState) {
        val root = JSONObject().apply {
            put("aiEnabled", state.aiEnabled)
            put("blockThreshold", state.blockThreshold)
            put("whitelist", JSONArray(state.whitelist.toList()))
            put("blacklist", JSONArray(state.blacklist.toList()))
            put("records", JSONArray().apply {
                state.records.take(200).forEach { rec ->
                    put(
                        JSONObject().apply {
                            put("id", rec.id)
                            put("number", rec.number)
                            put("timestamp", rec.timestamp)
                            put("score", rec.score)
                            put("blocked", rec.blocked)
                            put("reason", rec.reason)
                            put("userLabel", rec.userLabel ?: JSONObject.NULL)
                        }
                    )
                }
            })
        }
        file.writeText(root.toString())
    }

    private fun JSONArray?.toStringSet(): Set<String> {
        if (this == null) return emptySet()
        return buildSet {
            for (i in 0 until length()) {
                val value = optString(i).trim()
                if (value.isNotEmpty()) add(value)
            }
        }
    }
}
