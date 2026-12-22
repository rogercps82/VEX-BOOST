package com.vexboost.app.apps

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Small bounded local audit trail. This records attempts/results, not private app data. */
object AppOperationAudit {
    private const val PREFS = "vex_boost_operation_audit"
    private const val KEY_ENTRIES = "entries"
    private const val MAX_ENTRIES = 100

    fun record(context: Context, operation: String, packageName: String, result: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val previous = runCatching { JSONArray(prefs.getString(KEY_ENTRIES, "[]")) }
            .getOrDefault(JSONArray())
        val next = JSONArray()
        val start = (previous.length() - MAX_ENTRIES + 1).coerceAtLeast(0)
        for (index in start until previous.length()) next.put(previous.getJSONObject(index))
        next.put(JSONObject().apply {
            put("timestamp", System.currentTimeMillis())
            put("operation", operation)
            put("package", packageName)
            put("result", result.take(500))
        })
        prefs.edit().putString(KEY_ENTRIES, next.toString()).apply()
    }

    fun read(context: Context): List<JSONObject> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ENTRIES, "[]")
        val array = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return (0 until array.length()).mapNotNull { index ->
            runCatching { array.getJSONObject(index) }.getOrNull()
        }.reversed()
    }
}