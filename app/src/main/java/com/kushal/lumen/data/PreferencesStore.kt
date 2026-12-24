package com.kushal.lumen.data

import android.content.Context

class PreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("flashguesture_prefs_v2", Context.MODE_PRIVATE)

    fun loadGestureConfigs(): Map<GestureId, GestureConfig> {
        return GestureCatalog.all.associate { spec ->
            val key = spec.id.name
            spec.id to GestureConfig(
                enabled = prefs.getBoolean("g_en_$key", spec.defaultEnabled),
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
        return AppSettings(
            pocketGuard = prefs.getBoolean("s_pocket", true),
            hapticsEnabled = prefs.getBoolean("s_haptics", true),
            soundFxEnabled = prefs.getBoolean("s_sound", false),
            autoOffMinutes = prefs.getInt("s_autooff", 0),
            backgroundService = prefs.getBoolean("s_bg", false),
            reduceMotion = prefs.getBoolean("s_reduce", false),
            labThreshold = prefs.getFloat("s_thresh", 0.62f),
            selectedLabChannel = prefs.getInt("s_chan", 0),
            skin = runCatching {
                AppSkin.valueOf(prefs.getString("s_skin", AppSkin.OBSIDIAN_DECK.name) ?: AppSkin.OBSIDIAN_DECK.name)
            }.getOrDefault(AppSkin.OBSIDIAN_DECK)
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putBoolean("s_pocket", settings.pocketGuard)
            .putBoolean("s_haptics", settings.hapticsEnabled)
            .putBoolean("s_sound", settings.soundFxEnabled)
            .putInt("s_autooff", settings.autoOffMinutes)
            .putBoolean("s_bg", settings.backgroundService)
            .putBoolean("s_reduce", settings.reduceMotion)
            .putFloat("s_thresh", settings.labThreshold)
            .putInt("s_chan", settings.selectedLabChannel)
            .putString("s_skin", settings.skin.name)
            .apply()
    }
}
