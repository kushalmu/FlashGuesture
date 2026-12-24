package com.kushal.lumen.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class PreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("flashguesture_prefs_v4", Context.MODE_PRIVATE)

    fun loadGestureConfigs(): Map<GestureId, GestureConfig> {
        return GestureCatalog.all.associate { spec ->
            val key = spec.id.name
            spec.id to GestureConfig(
                enabled = prefs.getBoolean("g_en_$key", false),
                sensitivity = prefs.getFloat("g_sn_$key", spec.defaultSensitivity),
                action = runCatching {
                    GestureAction.valueOf(prefs.getString("g_ac_$key", spec.defaultAction.name) ?: spec.defaultAction.name)
                }.getOrDefault(spec.defaultAction),
                triggerCount = prefs.getInt("g_ct_$key", 0)
            )
        }
    }

    fun saveGestureConfig(id: GestureId, config: GestureConfig) {
        val key = id.name
        prefs.edit()
            .putBoolean("g_en_$key", config.enabled)
            .putFloat("g_sn_$key", config.sensitivity)
            .putString("g_ac_$key", config.action.name)
            .putInt("g_ct_$key", config.triggerCount)
            .apply()
    }

    fun loadCustomGestures(): List<CustomGesture> {
        val raw = prefs.getString("custom_gestures_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val tplArr = o.getJSONArray("tpl")
                    val pathArr = o.getJSONArray("path")
                    add(
                        CustomGesture(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            template = FloatArray(tplArr.length()) { tplArr.getDouble(it).toFloat() },
                            pathPreview = FloatArray(pathArr.length()) { pathArr.getDouble(it).toFloat() },
                            minEnergy = o.optDouble("energy", 1.5).toFloat(),
                            enabled = o.optBoolean("enabled", false),
                            sensitivity = o.optDouble("sens", 0.6).toFloat(),
                            action = runCatching { GestureAction.valueOf(o.getString("action")) }.getOrDefault(GestureAction.TOGGLE),
                            triggerCount = o.optInt("count", 0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomGestures(list: List<CustomGesture>) {
        val arr = JSONArray()
        list.forEach { g ->
            val tplArr = JSONArray().apply { g.template.forEach { put(it.toDouble()) } }
            val pathArr = JSONArray().apply { g.pathPreview.forEach { put(it.toDouble()) } }
            arr.put(
                JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("tpl", tplArr)
                    put("path", pathArr)
                    put("energy", g.minEnergy.toDouble())
                    put("enabled", g.enabled)
                    put("sens", g.sensitivity.toDouble())
                    put("action", g.action.name)
                    put("count", g.triggerCount)
                }
            )
        }
        prefs.edit().putString("custom_gestures_json", arr.toString()).apply()
    }

    fun loadSettings(): AppSettings {
        val defaults = listOf(
            "B:${GestureId.MOTO_CHOP.name}",
            "B:${GestureId.DOUBLE_CLAP.name}",
            "B:${GestureId.PROXIMITY_WAVE.name}",
            "B:${GestureId.MAGNET_SNAP.name}"
        )
        val slots = (0..3).map { i ->
            prefs.getString("slot_v4_$i", defaults[i]) ?: defaults[i]
        }
        return AppSettings(
            pocketGuard = prefs.getBoolean("s_pocket", true),
            hapticsEnabled = prefs.getBoolean("s_haptics", true),
            autoOffMinutes = prefs.getInt("s_autooff", 0),
            backgroundService = prefs.getBoolean("s_bg", false),
            quickSlots = slots
        )
    }

    fun saveSettings(settings: AppSettings) {
        val editor = prefs.edit()
            .putBoolean("s_pocket", settings.pocketGuard)
            .putBoolean("s_haptics", settings.hapticsEnabled)
            .putInt("s_autooff", settings.autoOffMinutes)
            .putBoolean("s_bg", settings.backgroundService)
        settings.quickSlots.take(4).forEachIndexed { idx, key ->
            editor.putString("slot_v4_$idx", key)
        }
        editor.apply()
    }
}
