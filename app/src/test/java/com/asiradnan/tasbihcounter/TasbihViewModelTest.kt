package com.asiradnan.tasbihcounter

import com.asiradnan.tasbihcounter.data.BuiltInDhikr
import com.asiradnan.tasbihcounter.data.DhikrItem
import com.asiradnan.tasbihcounter.data.StorageCodec
import com.asiradnan.tasbihcounter.data.TasbihPreferences
import com.asiradnan.tasbihcounter.data.TasbihStore
import com.asiradnan.tasbihcounter.data.ThemeMode
import com.asiradnan.tasbihcounter.ui.TasbihEvent
import com.asiradnan.tasbihcounter.ui.TasbihViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TasbihViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun incrementAndDecrement_respectFloorAndUpdateHistory() = runTest {
        val store = FakeTasbihStore()
        val fixedDate = LocalDate.of(2026, 12, 15)
        val viewModel = TasbihViewModel(store) { fixedDate }
        advanceUntilIdle()

        viewModel.decrement()
        assertEquals(0, viewModel.uiState.value.count)

        viewModel.increment()
        viewModel.increment()
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.count)
        assertEquals(2, viewModel.uiState.value.todayTotal("2026-12-15"))
        assertEquals(2L, viewModel.uiState.value.lifetimeTotal)

        viewModel.decrement()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.count)
        assertEquals(1, viewModel.uiState.value.todayTotal("2026-12-15"))
        assertEquals(1L, viewModel.uiState.value.lifetimeTotal)
        assertEquals(1, store.snapshot.counts[BuiltInDhikr.GENERAL_ID])
    }

    @Test
    fun milestoneEmitsAtEveryMultipleOfTarget_andRoundsAdvance() = runTest {
        val store = FakeTasbihStore(
            TasbihPreferences(
                selectedDhikrId = BuiltInDhikr.SUBHANALLAH_ID,
                counts = mapOf(BuiltInDhikr.SUBHANALLAH_ID to 32)
            )
        )
        val viewModel = TasbihViewModel(store) { LocalDate.of(2026, 12, 15) }
        advanceUntilIdle()

        val events = mutableListOf<TasbihEvent>()
        val collectJob = launch { viewModel.events.collect { events.add(it) } }
        advanceUntilIdle()

        viewModel.increment() // 33 -> milestone!
        advanceUntilIdle()

        assertEquals(33, viewModel.uiState.value.count)
        assertEquals(1, viewModel.uiState.value.completedRounds)
        assertEquals(33, viewModel.uiState.value.countInCurrentRound)
        assertEquals(1f, viewModel.uiState.value.progressInRound, 0.001f)
        assertTrue(events.last() is TasbihEvent.MilestoneReached)

        viewModel.increment() // 34 -> round 1 complete, 1/33 in next round
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.completedRounds)
        assertEquals(1, viewModel.uiState.value.countInCurrentRound)
        assertEquals(1f / 33f, viewModel.uiState.value.progressInRound, 0.001f)
        assertTrue(events.last() is TasbihEvent.TapHaptic)

        collectJob.cancel()
    }

    @Test
    fun switchingDhikrPreservesSeparateCounts() = runTest {
        val store = FakeTasbihStore()
        val viewModel = TasbihViewModel(store) { LocalDate.of(2026, 12, 15) }
        advanceUntilIdle()

        viewModel.selectDhikr(BuiltInDhikr.SUBHANALLAH_ID)
        repeat(5) { viewModel.increment() }

        viewModel.selectDhikr(BuiltInDhikr.ALHAMDULILLAH_ID)
        assertEquals(0, viewModel.uiState.value.count)
        repeat(2) { viewModel.increment() }

        viewModel.selectDhikr(BuiltInDhikr.SUBHANALLAH_ID)
        advanceUntilIdle()

        assertEquals(5, viewModel.uiState.value.count)
        assertEquals(2, viewModel.uiState.value.counts[BuiltInDhikr.ALHAMDULILLAH_ID])
    }

    @Test
    fun resetAndUndoRestoresPreviousCount() = runTest {
        val store = FakeTasbihStore(
            TasbihPreferences(
                selectedDhikrId = BuiltInDhikr.ALLAHUAKBAR_ID,
                counts = mapOf(BuiltInDhikr.ALLAHUAKBAR_ID to 18)
            )
        )
        val viewModel = TasbihViewModel(store) { LocalDate.of(2026, 12, 15) }
        advanceUntilIdle()

        val events = mutableListOf<TasbihEvent>()
        val collectJob = launch { viewModel.events.collect { events.add(it) } }
        advanceUntilIdle()

        viewModel.resetCurrent()
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.count)
        val resetEvent = events.last() as TasbihEvent.CountReset
        assertEquals(18, resetEvent.previousCount)

        viewModel.undoReset(resetEvent.dhikrId, resetEvent.previousCount)
        advanceUntilIdle()

        assertEquals(18, viewModel.uiState.value.count)
        assertEquals(18, store.snapshot.counts[BuiltInDhikr.ALLAHUAKBAR_ID])

        collectJob.cancel()
    }

    @Test
    fun addAndDeleteCustomDhikrUpdatesSelectionAndStore() = runTest {
        val store = FakeTasbihStore()
        val viewModel = TasbihViewModel(store) { LocalDate.of(2026, 12, 15) }
        advanceUntilIdle()

        viewModel.addCustomDhikr("Astaghfirullah", "أستغفر الله", 100)
        advanceUntilIdle()

        val added = viewModel.uiState.value.customDhikrs.single()
        assertEquals("Astaghfirullah", added.name)
        assertEquals("أستغفر الله", added.arabicText)
        assertEquals(100, added.targetCount)
        assertEquals(added.id, viewModel.uiState.value.selectedDhikrId)

        viewModel.deleteCustomDhikr(added.id)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.customDhikrs.isEmpty())
        assertEquals(BuiltInDhikr.GENERAL_ID, viewModel.uiState.value.selectedDhikrId)
    }

    @Test
    fun togglesPersistSettings() = runTest {
        val store = FakeTasbihStore()
        val viewModel = TasbihViewModel(store) { LocalDate.of(2026, 12, 15) }
        advanceUntilIdle()

        viewModel.toggleLeftHand()
        viewModel.cycleThemeMode()
        viewModel.toggleHaptics()
        viewModel.toggleSound()
        viewModel.toggleVolumeKeyCount()
        viewModel.toggleKeepScreenOn()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.leftHandEnabled)
        assertEquals(ThemeMode.LIGHT, state.themeMode)
        assertFalse(state.hapticsEnabled)
        assertFalse(state.soundEnabled)
        assertTrue(state.volumeKeyCountEnabled)
        assertTrue(state.keepScreenOnEnabled)
    }

    @Test
    fun storageCodecRoundTripsSpecialCharactersAndHistory() {
        val items = listOf(
            DhikrItem("c1", "La ilaha | illallah", "لَا إِلَٰهَ إِلَّا ٱللَّٰهُ", 100, false),
            DhikrItem("c2", "Salawat\\nExtra", null, null, false)
        )
        val encoded = StorageCodec.encodeCustomDhikrs(items)
        val decoded = StorageCodec.decodeCustomDhikrs(encoded)
        assertEquals(items, decoded)
        assertNull(decoded[1].targetCount)

        val history = mapOf("2026-12-14" to 33, "2026-12-15" to 99)
        val decodedHistory = StorageCodec.decodeDailyHistory(StorageCodec.encodeDailyHistory(history))
        assertEquals(history, decodedHistory)
    }

    private class FakeTasbihStore(
        initial: TasbihPreferences = TasbihPreferences()
    ) : TasbihStore {
        private val flow = MutableStateFlow(initial)
        val snapshot: TasbihPreferences get() = flow.value
        override val preferencesFlow: Flow<TasbihPreferences> = flow

        override suspend fun setCount(dhikrId: String, count: Int) {
            flow.value = flow.value.copy(counts = flow.value.counts + (dhikrId to count))
        }

        override suspend fun removeCount(dhikrId: String) {
            flow.value = flow.value.copy(counts = flow.value.counts - dhikrId)
        }

        override suspend fun setSelectedDhikrId(dhikrId: String) {
            flow.value = flow.value.copy(selectedDhikrId = dhikrId)
        }

        override suspend fun setCustomDhikrs(items: List<DhikrItem>) {
            flow.value = flow.value.copy(customDhikrs = items)
        }

        override suspend fun setHistory(dailyHistory: Map<String, Int>, lifetimeTotal: Long) {
            flow.value = flow.value.copy(dailyHistory = dailyHistory, lifetimeTotal = lifetimeTotal)
        }

        override suspend fun setLeftHandEnabled(enabled: Boolean) {
            flow.value = flow.value.copy(leftHandEnabled = enabled)
        }

        override suspend fun setThemeMode(mode: ThemeMode) {
            flow.value = flow.value.copy(themeMode = mode)
        }

        override suspend fun setHapticsEnabled(enabled: Boolean) {
            flow.value = flow.value.copy(hapticsEnabled = enabled)
        }

        override suspend fun setSoundEnabled(enabled: Boolean) {
            flow.value = flow.value.copy(soundEnabled = enabled)
        }

        override suspend fun setVolumeKeyCountEnabled(enabled: Boolean) {
            flow.value = flow.value.copy(volumeKeyCountEnabled = enabled)
        }

        override suspend fun setKeepScreenOnEnabled(enabled: Boolean) {
            flow.value = flow.value.copy(keepScreenOnEnabled = enabled)
        }
    }
}
