package com.kushal.lumen.data

import android.content.Context

class PreferencesStore(context: Context) {
    // v3 clean store ensures all 25 gestures start OFF on fresh install or upgrade
    private val prefs = context.getSharedPreferences("flashguesture_prefs_v3", Context.MODE_PRIVATE)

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

    fun loadSettings(): AppSettings {
        val defaults = listOf(
            GestureId.MOTO_CHOP,
            GestureId.DOUBLE_CLAP,
            GestureId.PROXIMITY_WAVE,
            GestureId.MAGNET_SNAP
        )
        val slots = (0..3).map { i ->
            val saved = prefs.getString("slot_$i", defaults[i].name) ?: defaults[i].name
            runCatching { GestureId.valueOf(saved) }.getOrDefault(defaults[i])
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
        settings.quickSlots.take(4).forEachIndexed { idx, id ->
            editor.putString("slot_$idx", id.name)
        }
        editor.apply()
    }
}
