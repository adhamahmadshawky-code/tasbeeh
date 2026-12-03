package com.tasbeeh.app

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class Counter { PRIMARY, SECONDARY }

data class VibrationSettings(
    val enabled: Boolean = true,
    val normalDurationMs: Long = 60,
    val normalAmplitude: Int = 255,
    val milestoneDurationMs: Long = 250,
    val milestoneAmplitude: Int = 255,
    val milestone: Int = 33,
    val customMilestone: Boolean = false
)

data class TasbeehState(
    val primary: Int = 0,
    val secondary: Int = 0,
    val volumeUpEnabled: Boolean = true,
    val volumeDownEnabled: Boolean = true,
    val volumeUpCounter: Counter = Counter.PRIMARY,
    val volumeDownCounter: Counter = Counter.SECONDARY,
    val vibration: VibrationSettings = VibrationSettings(),
    val dhikrs: List<Dhikr> = emptyList(),
    val activePrimaryDhikrId: String? = null,
    val activeSecondaryDhikrId: String? = null,
    val selectedThemeId: String = ThemeRegistry.DEFAULT_ID,
    val unlockedRewardedThemeIds: Set<String> = emptySet()
)

class TasbeehViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("tasbeeh", Context.MODE_PRIVATE)
    private val vibrationFeedback = VibrationFeedback(application)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<TasbeehState> = _state

    /** Kept separate from the mode so an entitlement or rewarded-ad gate can replace it later. */
    fun canUseBlackScreenMode(): Boolean = true

    fun selectTheme(themeId: String) {
        val theme = ThemeRegistry.resolve(themeId)
        if (!isThemeAvailable(theme, _state.value)) return
        val next = _state.value.copy(selectedThemeId = theme.id)
        _state.value = next
        save(next)
    }

    fun unlockRewardedTheme(themeId: String) {
        val theme = ThemeRegistry.find(themeId) ?: return
        if (theme.access != ThemeAccess.REWARDED) return
        val next = _state.value.copy(unlockedRewardedThemeIds = _state.value.unlockedRewardedThemeIds + theme.id)
        _state.value = next
        save(next)
    }

    fun isThemeAvailable(theme: ThemeDefinition): Boolean = isThemeAvailable(theme, _state.value)

    fun increment(counter: Counter) {
        val old = _state.value
        val currentCount = if (counter == Counter.PRIMARY) old.primary else old.secondary
        if (currentCount == Int.MAX_VALUE) return

        val next = if (counter == Counter.PRIMARY) old.copy(primary = currentCount + 1) else old.copy(secondary = currentCount + 1)
        _state.value = next; save(next)
        val target = next.activeDhikrFor(counter)?.target ?: next.vibration.milestone
        vibrationFeedback.playForCount(next.vibration.copy(milestone = target), currentCount + 1)
    }
    fun reset(counter: Counter) {
        val old = _state.value
        _state.value = if (counter == Counter.PRIMARY) old.copy(primary = 0) else old.copy(secondary = 0)
        save(_state.value)
    }
    fun update(block: (TasbeehState) -> TasbeehState) { _state.value = block(_state.value); save(_state.value) }

    fun addDhikr(name: String, target: Int, counter: Counter): Boolean {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty() || target <= 0) return false
        val next = normalizeDhikrSelection(_state.value.copy(dhikrs = _state.value.dhikrs + Dhikr(newDhikrId(), trimmedName, target, counter)))
        _state.value = next; save(next)
        return true
    }

    fun updateDhikr(id: String, name: String, target: Int, counter: Counter): Boolean {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty() || target <= 0 || _state.value.dhikrs.none { it.id == id }) return false
        val next = normalizeDhikrSelection(_state.value.copy(dhikrs = _state.value.dhikrs.map {
            if (it.id == id) it.copy(name = trimmedName, target = target, counter = counter) else it
        }))
        _state.value = next; save(next)
        return true
    }

    fun deleteDhikr(id: String) {
        if (_state.value.dhikrs.none { it.id == id }) return
        val next = normalizeDhikrSelection(_state.value.copy(dhikrs = _state.value.dhikrs.filterNot { it.id == id }))
        _state.value = next; save(next)
    }

    fun selectActiveDhikr(counter: Counter, id: String) {
        if (_state.value.dhikrs.none { it.id == id && it.counter == counter }) return
        val next = if (counter == Counter.PRIMARY) _state.value.copy(activePrimaryDhikrId = id) else _state.value.copy(activeSecondaryDhikrId = id)
        _state.value = next; save(next)
    }
    private fun load(): TasbeehState {
        val normalDuration = prefs.getLong("normalVibrationDuration", 60)
        val normalAmplitude = prefs.getInt("normalVibrationAmplitude", 255)
        val milestoneDuration = prefs.getLong("milestoneVibrationDuration", 250)
        val milestoneAmplitude = prefs.getInt("milestoneVibrationAmplitude", 255)
        val hasUnchangedLegacyDefaults = !prefs.getBoolean("vibrationDefaultsV2", false) &&
            normalDuration == 18L && normalAmplitude == 55 &&
            milestoneDuration == 90L && milestoneAmplitude == 180

        val vibration = if (hasUnchangedLegacyDefaults) {
            VibrationSettings(
                enabled = prefs.getBoolean("vibration", true),
                milestone = prefs.getInt("cycle", 33).coerceAtLeast(1),
                customMilestone = prefs.getBoolean("customMilestone", false)
            ).also { updated ->
                prefs.edit()
                    .putLong("normalVibrationDuration", updated.normalDurationMs)
                    .putInt("normalVibrationAmplitude", updated.normalAmplitude)
                    .putLong("milestoneVibrationDuration", updated.milestoneDurationMs)
                    .putInt("milestoneVibrationAmplitude", updated.milestoneAmplitude)
                    .putBoolean("vibrationDefaultsV2", true)
                    .apply()
            }
        } else {
            VibrationSettings(
                enabled = prefs.getBoolean("vibration", true),
                normalDurationMs = normalDuration,
                normalAmplitude = normalAmplitude,
                milestoneDurationMs = milestoneDuration,
                milestoneAmplitude = milestoneAmplitude,
                milestone = prefs.getInt("cycle", 33).coerceAtLeast(1),
                customMilestone = prefs.getBoolean("customMilestone", false)
            )
        }

        val dhikrs = loadDhikrs()
        val unlockedThemeIds = prefs.getStringSet("unlockedRewardedThemeIds", emptySet()).orEmpty().toSet()
        val restoredThemeId = loadThemeId()
        val restoredTheme = ThemeRegistry.resolve(restoredThemeId)
        val selectedThemeId = if (restoredTheme.access == ThemeAccess.REWARDED && restoredTheme.id !in unlockedThemeIds) {
            ThemeRegistry.DEFAULT_ID
        } else {
            restoredTheme.id
        }
        if (selectedThemeId != restoredThemeId) prefs.edit().putString("themeId", selectedThemeId).apply()
        return TasbeehState(
            primary = prefs.getInt("primary", 0), secondary = prefs.getInt("secondary", 0),
            volumeUpEnabled = prefs.getBoolean("upEnabled", true), volumeDownEnabled = prefs.getBoolean("downEnabled", true),
            volumeUpCounter = Counter.valueOf(prefs.getString("upCounter", Counter.PRIMARY.name)!!),
            volumeDownCounter = Counter.valueOf(prefs.getString("downCounter", Counter.SECONDARY.name)!!),
            vibration = vibration,
            dhikrs = dhikrs,
            activePrimaryDhikrId = resolveActiveId(dhikrs, Counter.PRIMARY, prefs.getString("activePrimaryDhikrId", null)),
            activeSecondaryDhikrId = resolveActiveId(dhikrs, Counter.SECONDARY, prefs.getString("activeSecondaryDhikrId", null)),
            selectedThemeId = selectedThemeId,
            unlockedRewardedThemeIds = unlockedThemeIds
        )
    }
    private fun save(s: TasbeehState) = prefs.edit().putInt("primary", s.primary).putInt("secondary", s.secondary)
        .putBoolean("upEnabled", s.volumeUpEnabled).putBoolean("downEnabled", s.volumeDownEnabled)
        .putString("upCounter", s.volumeUpCounter.name).putString("downCounter", s.volumeDownCounter.name)
        .putBoolean("vibration", s.vibration.enabled)
        .putLong("normalVibrationDuration", s.vibration.normalDurationMs)
        .putInt("normalVibrationAmplitude", s.vibration.normalAmplitude)
        .putLong("milestoneVibrationDuration", s.vibration.milestoneDurationMs)
        .putInt("milestoneVibrationAmplitude", s.vibration.milestoneAmplitude)
        .putInt("cycle", s.vibration.milestone)
        .putBoolean("customMilestone", s.vibration.customMilestone)
        .putBoolean("vibrationDefaultsV2", true)
        .putString("dhikrs", encodeDhikrs(s.dhikrs))
        .putString("activePrimaryDhikrId", s.activePrimaryDhikrId)
        .putString("activeSecondaryDhikrId", s.activeSecondaryDhikrId)
        .putStringSet("unlockedRewardedThemeIds", s.unlockedRewardedThemeIds)
        .putString("themeId", ThemeRegistry.resolve(s.selectedThemeId).id).apply()

    private fun isThemeAvailable(theme: ThemeDefinition, state: TasbeehState): Boolean = when (theme.access) {
        ThemeAccess.FREE -> true
        ThemeAccess.REWARDED -> theme.id in state.unlockedRewardedThemeIds
        ThemeAccess.PREMIUM -> false
    }

    private fun loadThemeId(): String {
        val savedThemeId = prefs.getString("themeId", null)
        if (savedThemeId != null) return ThemeRegistry.resolve(savedThemeId).id

        val migratedId = ThemeRegistry.fromLegacyIndex(prefs.getInt("theme", 0)).id
        prefs.edit().putString("themeId", migratedId).apply()
        return migratedId
    }

    private fun loadDhikrs(): List<Dhikr> {
        if (!prefs.contains("dhikrs")) {
            val previousMilestone = prefs.getInt("cycle", 33).coerceAtLeast(1)
            return defaultDhikrs(previousMilestone).also { prefs.edit().putString("dhikrs", encodeDhikrs(it)).apply() }
        }
        return runCatching {
            val array = JSONArray(prefs.getString("dhikrs", "[]"))
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val name = item.optString("name").trim()
                    val target = item.optInt("target", 0)
                    val counter = runCatching { Counter.valueOf(item.optString("counter")) }.getOrNull()
                    if (item.optString("id").isNotBlank() && name.isNotEmpty() && target > 0 && counter != null) {
                        add(Dhikr(item.getString("id"), name, target, counter))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeDhikrs(dhikrs: List<Dhikr>): String = JSONArray().apply {
        dhikrs.forEach { dhikr -> put(JSONObject().apply {
            put("id", dhikr.id); put("name", dhikr.name); put("target", dhikr.target); put("counter", dhikr.counter.name)
        }) }
    }.toString()

    private fun resolveActiveId(dhikrs: List<Dhikr>, counter: Counter, candidate: String?): String? =
        dhikrs.firstOrNull { it.id == candidate && it.counter == counter }?.id
            ?: dhikrs.firstOrNull { it.counter == counter }?.id

    private fun normalizeDhikrSelection(state: TasbeehState): TasbeehState = state.copy(
        activePrimaryDhikrId = resolveActiveId(state.dhikrs, Counter.PRIMARY, state.activePrimaryDhikrId),
        activeSecondaryDhikrId = resolveActiveId(state.dhikrs, Counter.SECONDARY, state.activeSecondaryDhikrId)
    )
}
