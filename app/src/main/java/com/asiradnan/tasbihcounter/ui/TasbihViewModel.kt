package com.asiradnan.tasbihcounter.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.asiradnan.tasbihcounter.data.BuiltInDhikr
import com.asiradnan.tasbihcounter.data.DailyHistoryEntry
import com.asiradnan.tasbihcounter.data.DhikrItem
import com.asiradnan.tasbihcounter.data.TasbihPreferences
import com.asiradnan.tasbihcounter.data.TasbihStore
import com.asiradnan.tasbihcounter.data.ThemeMode
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

data class TasbihUiState(
    val selectedDhikrId: String = BuiltInDhikr.GENERAL_ID,
    val customDhikrs: List<DhikrItem> = emptyList(),
    val counts: Map<String, Int> = emptyMap(),
    val dailyHistory: Map<String, Int> = emptyMap(),
    val lifetimeTotal: Long = 0L,
    val leftHandEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val volumeKeyCountEnabled: Boolean = false,
    val keepScreenOnEnabled: Boolean = false,
    val isLoaded: Boolean = false
) {
    val allDhikrs: List<DhikrItem>
        get() = BuiltInDhikr.list + customDhikrs

    val selectedDhikr: DhikrItem
        get() = allDhikrs.firstOrNull { it.id == selectedDhikrId } ?: BuiltInDhikr.list.first()

    val count: Int
        get() = counts[selectedDhikr.id] ?: 0

    val targetCount: Int?
        get() = selectedDhikr.targetCount

    val completedRounds: Int
        get() {
            val target = targetCount ?: return 0
            return count / target
        }

    val progressInRound: Float
        get() {
            val target = targetCount ?: return 0f
            if (count == 0) return 0f
            val remainder = count % target
            return if (remainder == 0) 1f else remainder.toFloat() / target.toFloat()
        }

    val countInCurrentRound: Int
        get() {
            val target = targetCount ?: return count
            if (count == 0) return 0
            val remainder = count % target
            return if (remainder == 0) target else remainder
        }

    fun todayTotal(todayIso: String = LocalDate.now().toString()): Int =
        dailyHistory[todayIso] ?: 0

    val recentHistory: List<DailyHistoryEntry>
        get() = dailyHistory.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.key }
            .take(7)
            .map { (date, value) -> DailyHistoryEntry(date, value) }
}

sealed interface TasbihEvent {
    data object TapHaptic : TasbihEvent
    data class MilestoneReached(val haptic: Boolean, val sound: Boolean) : TasbihEvent
    data class CountReset(val dhikrId: String, val previousCount: Int) : TasbihEvent
}

class TasbihViewModel(
    private val store: TasbihStore,
    private val todayProvider: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(TasbihUiState())
    val uiState: StateFlow<TasbihUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<TasbihEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<TasbihEvent> = _events.asSharedFlow()

    // Serialized write queue guarantees rapid taps persist in exact order without race flicker.
    private val persistenceQueue = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        viewModelScope.launch {
            val initial = store.preferencesFlow.first()
            _uiState.value = initial.toUiState()

            for (writeAction in persistenceQueue) {
                writeAction()
            }
        }
    }

    fun increment() {
        val state = _uiState.value
        val dhikr = state.selectedDhikr
        val newCount = state.count + 1
        val todayKey = todayProvider().toString()
        val updatedHistory = state.dailyHistory.toMutableMap().apply {
            this[todayKey] = (this[todayKey] ?: 0) + 1
        }
        val updatedLifetime = state.lifetimeTotal + 1L

        _uiState.update { current ->
            current.copy(
                counts = current.counts + (dhikr.id to newCount),
                dailyHistory = updatedHistory,
                lifetimeTotal = updatedLifetime
            )
        }

        val target = dhikr.targetCount
        val hitMilestone = target != null && newCount > 0 && newCount % target == 0
        if (hitMilestone) {
            _events.tryEmit(
                TasbihEvent.MilestoneReached(
                    haptic = state.hapticsEnabled,
                    sound = state.soundEnabled
                )
            )
        } else if (state.hapticsEnabled) {
            _events.tryEmit(TasbihEvent.TapHaptic)
        }

        enqueuePersist {
            store.setCount(dhikr.id, newCount)
            store.setHistory(updatedHistory, updatedLifetime)
        }
    }

    fun decrement() {
        val state = _uiState.value
        if (state.count <= 0) return

        val dhikr = state.selectedDhikr
        val newCount = state.count - 1
        val todayKey = todayProvider().toString()
        val currentToday = state.dailyHistory[todayKey] ?: 0
        val updatedHistory = state.dailyHistory.toMutableMap().apply {
            if (currentToday > 1) {
                this[todayKey] = currentToday - 1
            } else {
                remove(todayKey)
            }
        }
        val updatedLifetime = (state.lifetimeTotal - 1L).coerceAtLeast(0L)

        _uiState.update { current ->
            current.copy(
                counts = current.counts + (dhikr.id to newCount),
                dailyHistory = updatedHistory,
                lifetimeTotal = updatedLifetime
            )
        }

        if (state.hapticsEnabled) {
            _events.tryEmit(TasbihEvent.TapHaptic)
        }

        enqueuePersist {
            store.setCount(dhikr.id, newCount)
            store.setHistory(updatedHistory, updatedLifetime)
        }
    }

    fun resetCurrent() {
        val state = _uiState.value
        val previousCount = state.count
        if (previousCount <= 0) return

        val dhikrId = state.selectedDhikr.id
        _uiState.update { current ->
            current.copy(counts = current.counts + (dhikrId to 0))
        }
        _events.tryEmit(TasbihEvent.CountReset(dhikrId, previousCount))

        enqueuePersist { store.setCount(dhikrId, 0) }
    }

    fun undoReset(dhikrId: String, previousCount: Int) {
        val safeCount = previousCount.coerceAtLeast(0)
        _uiState.update { current ->
            current.copy(counts = current.counts + (dhikrId to safeCount))
        }
        enqueuePersist { store.setCount(dhikrId, safeCount) }
    }

    fun selectDhikr(dhikrId: String) {
        if (_uiState.value.selectedDhikrId == dhikrId) return
        if (_uiState.value.allDhikrs.none { it.id == dhikrId }) return

        _uiState.update { it.copy(selectedDhikrId = dhikrId) }
        enqueuePersist { store.setSelectedDhikrId(dhikrId) }
    }

    fun addCustomDhikr(name: String, arabicText: String?, targetCount: Int?) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return

        val newItem = DhikrItem(
            id = "custom_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            name = trimmedName,
            arabicText = arabicText?.trim()?.takeIf { it.isNotEmpty() },
            targetCount = targetCount?.takeIf { it > 0 },
            isBuiltIn = false
        )
        val updatedCustom = _uiState.value.customDhikrs + newItem

        _uiState.update { current ->
            current.copy(
                customDhikrs = updatedCustom,
                selectedDhikrId = newItem.id,
                counts = current.counts + (newItem.id to 0)
            )
        }

        enqueuePersist {
            store.setCustomDhikrs(updatedCustom)
            store.setSelectedDhikrId(newItem.id)
        }
    }

    fun deleteCustomDhikr(dhikrId: String) {
        val existing = _uiState.value.customDhikrs.firstOrNull { it.id == dhikrId } ?: return
        val updatedCustom = _uiState.value.customDhikrs.filterNot { it.id == existing.id }
        val newSelectedId = if (_uiState.value.selectedDhikrId == dhikrId) {
            BuiltInDhikr.GENERAL_ID
        } else {
            _uiState.value.selectedDhikrId
        }

        _uiState.update { current ->
            current.copy(
                customDhikrs = updatedCustom,
                selectedDhikrId = newSelectedId,
                counts = current.counts - dhikrId
            )
        }

        enqueuePersist {
            store.setCustomDhikrs(updatedCustom)
            store.removeCount(dhikrId)
            store.setSelectedDhikrId(newSelectedId)
        }
    }

    fun clearHistory() {
        _uiState.update { current ->
            current.copy(
                dailyHistory = emptyMap(),
                lifetimeTotal = 0L
            )
        }
        enqueuePersist { store.setHistory(emptyMap(), 0L) }
    }

    fun toggleLeftHand() {
        val newValue = !_uiState.value.leftHandEnabled
        _uiState.update { it.copy(leftHandEnabled = newValue) }
        enqueuePersist { store.setLeftHandEnabled(newValue) }
    }

    fun cycleThemeMode() {
        val nextMode = _uiState.value.themeMode.next()
        _uiState.update { it.copy(themeMode = nextMode) }
        enqueuePersist { store.setThemeMode(nextMode) }
    }

    fun toggleHaptics() {
        val newValue = !_uiState.value.hapticsEnabled
        _uiState.update { it.copy(hapticsEnabled = newValue) }
        enqueuePersist { store.setHapticsEnabled(newValue) }
    }

    fun toggleSound() {
        val newValue = !_uiState.value.soundEnabled
        _uiState.update { it.copy(soundEnabled = newValue) }
        enqueuePersist { store.setSoundEnabled(newValue) }
    }

    fun toggleVolumeKeyCount() {
        val newValue = !_uiState.value.volumeKeyCountEnabled
        _uiState.update { it.copy(volumeKeyCountEnabled = newValue) }
        enqueuePersist { store.setVolumeKeyCountEnabled(newValue) }
    }

    fun toggleKeepScreenOn() {
        val newValue = !_uiState.value.keepScreenOnEnabled
        _uiState.update { it.copy(keepScreenOnEnabled = newValue) }
        enqueuePersist { store.setKeepScreenOnEnabled(newValue) }
    }

    private fun enqueuePersist(action: suspend () -> Unit) {
        persistenceQueue.trySend(action)
    }

    private fun TasbihPreferences.toUiState(): TasbihUiState = TasbihUiState(
        selectedDhikrId = selectedDhikrId,
        customDhikrs = customDhikrs,
        counts = counts,
        dailyHistory = dailyHistory,
        lifetimeTotal = lifetimeTotal,
        leftHandEnabled = leftHandEnabled,
        themeMode = themeMode,
        hapticsEnabled = hapticsEnabled,
        soundEnabled = soundEnabled,
        volumeKeyCountEnabled = volumeKeyCountEnabled,
        keepScreenOnEnabled = keepScreenOnEnabled,
        isLoaded = true
    )

    class Factory(
        private val store: TasbihStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TasbihViewModel::class.java)) {
                return TasbihViewModel(store) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
