package com.asiradnan.tasbihcounter

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.asiradnan.tasbihcounter.data.BuiltInDhikr
import com.asiradnan.tasbihcounter.ui.TasbihScreen
import com.asiradnan.tasbihcounter.ui.TasbihUiState
import com.asiradnan.tasbihcounter.ui.theme.TasbihCounterTheme
import org.junit.Rule
import org.junit.Test

class TasbihScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun incrementDecrementAndResetButtonStates() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val cdDecrement = context.getString(R.string.cd_decrement)
        val cdIncrement = context.getString(R.string.cd_increment)
        val resetLabel = context.getString(R.string.reset_counter)
        val zeroProgress = context.getString(R.string.progress_fraction, 0, 33)
        val twoProgress = context.getString(R.string.progress_fraction, 2, 33)

        var state by mutableStateOf(
            TasbihUiState(
                selectedDhikrId = BuiltInDhikr.SUBHANALLAH_ID,
                counts = mapOf(BuiltInDhikr.SUBHANALLAH_ID to 0),
                isLoaded = true
            )
        )

        composeRule.setContent {
            TasbihCounterTheme(darkTheme = false) {
                TasbihScreen(
                    uiState = state,
                    events = null,
                    onIncrement = {
                        val current = state.count
                        state = state.copy(counts = state.counts + (state.selectedDhikrId to current + 1))
                    },
                    onDecrement = {
                        val current = state.count
                        if (current > 0) {
                            state = state.copy(counts = state.counts + (state.selectedDhikrId to current - 1))
                        }
                    },
                    onReset = {
                        state = state.copy(counts = state.counts + (state.selectedDhikrId to 0))
                    },
                    onUndoReset = { _, _ -> },
                    onSelectDhikr = { id -> state = state.copy(selectedDhikrId = id) },
                    onAddCustomDhikr = { _, _, _ -> },
                    onDeleteCustomDhikr = {},
                    onClearHistory = {},
                    onToggleLeftHand = { state = state.copy(leftHandEnabled = !state.leftHandEnabled) },
                    onCycleThemeMode = {},
                    onToggleHaptics = {},
                    onToggleSound = {},
                    onToggleVolumeKeyCount = {},
                    onToggleKeepScreenOn = {},
                    onPlayMilestoneSound = {}
                )
            }
        }

        // At 0, decrement and reset should be disabled
        composeRule.onNodeWithContentDescription(cdDecrement).assertIsNotEnabled()
        composeRule.onNodeWithText(resetLabel).assertIsNotEnabled()
        composeRule.onNodeWithText(zeroProgress).assertIsDisplayed()

        // Tap increment twice
        composeRule.onNodeWithContentDescription(cdIncrement).performClick()
        composeRule.onNodeWithContentDescription(cdIncrement).performClick()

        composeRule.onNodeWithText("2").assertIsDisplayed()
        composeRule.onNodeWithText(twoProgress).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(cdDecrement).assertIsEnabled()
        composeRule.onNodeWithText(resetLabel).assertIsEnabled()

        // Decrement once
        composeRule.onNodeWithContentDescription(cdDecrement).performClick()
        composeRule.onNodeWithText("1").assertIsDisplayed()

        // Reset back to 0
        composeRule.onNodeWithText(resetLabel).performClick()
        composeRule.onNodeWithText("0").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(cdDecrement).assertIsNotEnabled()
    }
}
