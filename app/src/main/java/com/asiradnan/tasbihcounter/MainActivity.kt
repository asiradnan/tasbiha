package com.asiradnan.tasbihcounter

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.asiradnan.tasbihcounter.audio.MilestoneSoundPlayer
import com.asiradnan.tasbihcounter.data.TasbihPreferencesRepository
import com.asiradnan.tasbihcounter.data.ThemeMode
import com.asiradnan.tasbihcounter.ui.TasbihScreen
import com.asiradnan.tasbihcounter.ui.TasbihViewModel
import com.asiradnan.tasbihcounter.ui.theme.TasbihCounterTheme
import com.asiradnan.tasbihcounter.util.AppLocaleManager

class MainActivity : ComponentActivity() {

    private val tasbihViewModel: TasbihViewModel by viewModels {
        TasbihViewModel.Factory(TasbihPreferencesRepository(applicationContext))
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapBaseContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { !tasbihViewModel.uiState.value.isLoaded }
        enableEdgeToEdge()

        setContent {
            val uiState by tasbihViewModel.uiState.collectAsStateWithLifecycle()

            val isDarkTheme = when (uiState.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Keep status & navigation bar icon contrast synced with the in-app theme mode.
            DisposableEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            DisposableEffect(uiState.keepScreenOnEnabled) {
                if (uiState.keepScreenOnEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            val soundPlayer = remember { MilestoneSoundPlayer(applicationContext) }
            DisposableEffect(soundPlayer) {
                onDispose {
                    soundPlayer.release()
                }
            }

            val currentLanguageTag = remember { AppLocaleManager.getCurrentLanguageTag(this@MainActivity) }

            TasbihCounterTheme(darkTheme = isDarkTheme) {
                TasbihScreen(
                    uiState = uiState,
                    events = tasbihViewModel.events,
                    currentLanguageTag = currentLanguageTag,
                    onSelectLanguage = { tag ->
                        AppLocaleManager.setLanguageTag(this@MainActivity, tag)
                    },
                    onIncrement = tasbihViewModel::increment,
                    onDecrement = tasbihViewModel::decrement,
                    onReset = tasbihViewModel::resetCurrent,
                    onUndoReset = tasbihViewModel::undoReset,
                    onSelectDhikr = tasbihViewModel::selectDhikr,
                    onAddCustomDhikr = tasbihViewModel::addCustomDhikr,
                    onDeleteCustomDhikr = tasbihViewModel::deleteCustomDhikr,
                    onClearHistory = tasbihViewModel::clearHistory,
                    onToggleLeftHand = tasbihViewModel::toggleLeftHand,
                    onCycleThemeMode = tasbihViewModel::cycleThemeMode,
                    onToggleHaptics = tasbihViewModel::toggleHaptics,
                    onToggleSound = tasbihViewModel::toggleSound,
                    onToggleVolumeKeyCount = tasbihViewModel::toggleVolumeKeyCount,
                    onToggleKeepScreenOn = tasbihViewModel::toggleKeepScreenOn,
                    onPlayMilestoneSound = soundPlayer::playMilestone
                )
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (tasbihViewModel.uiState.value.volumeKeyCountEnabled) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    tasbihViewModel.increment()
                    return true
                }

                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    tasbihViewModel.decrement()
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (tasbihViewModel.uiState.value.volumeKeyCountEnabled &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }
}
