package com.example.notifications

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class PeriodTransitionSpec(
    val id: String,
    val romanNumeral: String,
    val label: String,
    val startMinutes: Int,
    val summary: String,
)

object NotificationPreferences {
    private const val PREFS_NAME = "govt_urdu_hss_notif_prefs"
    private const val KEY_DAILY_REMINDERS_ENABLED = "daily_reminders_enabled"
    private const val KEY_PERIOD_ALERTS_ENABLED = "period_alerts_enabled"
    private const val KEY_PERIOD_TRANSITIONS_JSON = "period_transitions_json"
    private const val KEY_LAST_HANDLED_KEYS = "last_handled_alert_keys"
    private const val MAX_HANDLED_KEYS = 40

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isDailyRemindersEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DAILY_REMINDERS_ENABLED, true)

    fun setDailyRemindersEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_DAILY_REMINDERS_ENABLED, enabled).apply()
    }

    fun isPeriodAlertsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PERIOD_ALERTS_ENABLED, true)

    fun setPeriodAlertsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_PERIOD_ALERTS_ENABLED, enabled).apply()
    }

    fun savePeriodTransitions(context: Context, specs: List<PeriodTransitionSpec>) {
        val array = JSONArray()
        specs.forEach { spec ->
            array.put(
                JSONObject().apply {
                    put("id", spec.id)
                    put("roman", spec.romanNumeral)
                    put("label", spec.label)
                    put("startMinutes", spec.startMinutes)
                    put("summary", spec.summary)
                }
            )
        }
        prefs(context).edit().putString(KEY_PERIOD_TRANSITIONS_JSON, array.toString()).apply()
    }

    fun loadPeriodTransitions(context: Context): List<PeriodTransitionSpec> {
        val raw = prefs(context).getString(KEY_PERIOD_TRANSITIONS_JSON, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val startMinutes = obj.optInt("startMinutes", -1)
                    if (id.isNotEmpty() && startMinutes in 0..1439) {
                        add(
                            PeriodTransitionSpec(
                                id = id,
                                romanNumeral = obj.optString("roman"),
                                label = obj.optString("label"),
                                startMinutes = startMinutes,
                                summary = obj.optString("summary"),
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun wasAlertHandled(context: Context, key: String): Boolean {
        val existing = prefs(context).getStringSet(KEY_LAST_HANDLED_KEYS, emptySet()).orEmpty()
        return key in existing
    }

    fun markAlertHandled(context: Context, key: String) {
        val clean = key.trim()
        if (clean.isEmpty()) return
        val p = prefs(context)
        val current = p.getStringSet(KEY_LAST_HANDLED_KEYS, emptySet()).orEmpty().toMutableList()
        if (clean in current) return
        current.add(clean)
        val trimmed = if (current.size > MAX_HANDLED_KEYS) current.takeLast(MAX_HANDLED_KEYS) else current
        p.edit().putStringSet(KEY_LAST_HANDLED_KEYS, trimmed.toSet()).apply()
    }
}
