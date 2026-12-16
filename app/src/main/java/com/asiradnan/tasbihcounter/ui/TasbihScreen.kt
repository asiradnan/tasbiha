package com.asiradnan.tasbihcounter.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.asiradnan.tasbihcounter.R
import com.asiradnan.tasbihcounter.data.BuiltInDhikr
import com.asiradnan.tasbihcounter.data.DhikrItem
import com.asiradnan.tasbihcounter.data.ThemeMode
import com.asiradnan.tasbihcounter.ui.theme.TasbihCounterTheme
import com.asiradnan.tasbihcounter.util.AppLocaleManager
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

@Composable
fun TasbihScreen(
    uiState: TasbihUiState,
    events: SharedFlow<TasbihEvent>?,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onReset: () -> Unit,
    onUndoReset: (String, Int) -> Unit,
    onSelectDhikr: (String) -> Unit,
    onAddCustomDhikr: (name: String, arabicText: String?, targetCount: Int?) -> Unit,
    onDeleteCustomDhikr: (String) -> Unit,
    onClearHistory: () -> Unit,
    onToggleLeftHand: () -> Unit,
    onCycleThemeMode: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVolumeKeyCount: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onPlayMilestoneSound: () -> Unit,
    modifier: Modifier = Modifier,
    currentLanguageTag: String = "",
    onSelectLanguage: (String) -> Unit = {}
) {
    val hapticFeedback = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val resetMessage = stringResource(R.string.snackbar_counter_reset)
    val undoLabel = stringResource(R.string.action_undo)

    var showAddDhikrDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(events, resetMessage, undoLabel) {
        events?.collect { event ->
            when (event) {
                TasbihEvent.TapHaptic -> {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }

                is TasbihEvent.MilestoneReached -> {
                    if (event.haptic) {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    if (event.sound) {
                        onPlayMilestoneSound()
                    }
                }

                is TasbihEvent.CountReset -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = resetMessage,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onUndoReset(event.dhikrId, event.previousCount)
                    }
                }
            }
        }
    }

    if (showAddDhikrDialog) {
        AddCustomDhikrDialog(
            onDismiss = { showAddDhikrDialog = false },
            onSave = { name, arabic, target ->
                onAddCustomDhikr(name, arabic, target)
                showAddDhikrDialog = false
            }
        )
    }

    if (showHistoryDialog) {
        HistoryDialog(
            todayTotal = uiState.todayTotal(),
            lifetimeTotal = uiState.lifetimeTotal,
            recentHistory = uiState.recentHistory,
            onClearHistory = onClearHistory,
            onDismiss = { showHistoryDialog = false }
        )
    }

    if (showLanguageDialog) {
        LanguageDialog(
            currentLanguageTag = currentLanguageTag,
            onSelectLanguage = { tag ->
                showLanguageDialog = false
                onSelectLanguage(tag)
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TasbihTopBar(
                leftHandEnabled = uiState.leftHandEnabled,
                themeMode = uiState.themeMode,
                hapticsEnabled = uiState.hapticsEnabled,
                soundEnabled = uiState.soundEnabled,
                volumeKeyCountEnabled = uiState.volumeKeyCountEnabled,
                keepScreenOnEnabled = uiState.keepScreenOnEnabled,
                onOpenHistory = { showHistoryDialog = true },
                onOpenLanguage = { showLanguageDialog = true },
                onOpenAbout = { showAboutDialog = true },
                onLeftHandToggle = onToggleLeftHand,
                onCycleThemeMode = onCycleThemeMode,
                onHapticsToggle = onToggleHaptics,
                onSoundToggle = onToggleSound,
                onVolumeKeyCountToggle = onToggleVolumeKeyCount,
                onKeepScreenOnToggle = onToggleKeepScreenOn
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            val useWideLayout = (maxWidth >= 600.dp && maxWidth > maxHeight) ||
                (maxHeight < 500.dp && maxWidth > maxHeight)

            if (useWideLayout) {
                WideTasbihContent(
                    uiState = uiState,
                    availableWidth = maxWidth,
                    availableHeight = maxHeight,
                    onIncrement = onIncrement,
                    onDecrement = onDecrement,
                    onReset = onReset,
                    onSelectDhikr = onSelectDhikr,
                    onOpenAddCustomDhikr = { showAddDhikrDialog = true },
                    onDeleteCustomDhikr = onDeleteCustomDhikr
                )
            } else {
                CompactTasbihContent(
                    uiState = uiState,
                    availableWidth = maxWidth,
                    availableHeight = maxHeight,
                    onIncrement = onIncrement,
                    onDecrement = onDecrement,
                    onReset = onReset,
                    onSelectDhikr = onSelectDhikr,
                    onOpenAddCustomDhikr = { showAddDhikrDialog = true },
                    onDeleteCustomDhikr = onDeleteCustomDhikr
                )
            }
        }
    }
}

@Composable
private fun CompactTasbihContent(
    uiState: TasbihUiState,
    availableWidth: Dp,
    availableHeight: Dp,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onReset: () -> Unit,
    onSelectDhikr: (String) -> Unit,
    onOpenAddCustomDhikr: () -> Unit,
    onDeleteCustomDhikr: (String) -> Unit
) {
    val contentMaxWidth = min(availableWidth, 480.dp)
    val maxButtonByWidth = (contentMaxWidth - 64.dp) * 0.56f
    val maxButtonByHeight = (availableHeight * 0.32f).coerceAtLeast(108.dp)
    val primaryButtonSize = min(maxButtonByWidth, maxButtonByHeight).coerceIn(108.dp, 220.dp)
    val secondaryButtonSize = (primaryButtonSize * 0.55f).coerceIn(64.dp, 128.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Spacer(modifier = Modifier.weight(0.05f))

        DuaDropDown(
            allDhikrs = uiState.allDhikrs,
            selectedDhikr = uiState.selectedDhikr,
            onSelectDhikr = onSelectDhikr,
            onOpenAddCustomDhikr = onOpenAddCustomDhikr,
            onDeleteCustomDhikr = onDeleteCustomDhikr,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        CounterDisplay(
            count = uiState.count,
            arabicText = uiState.selectedDhikr.arabicText,
            targetCount = uiState.targetCount,
            countInCurrentRound = uiState.countInCurrentRound,
            completedRounds = uiState.completedRounds,
            currentProgress = uiState.progressInRound,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.weight(0.22f))

        CounterButtons(
            count = uiState.count,
            leftHandEnabled = uiState.leftHandEnabled,
            primaryButtonSize = primaryButtonSize,
            secondaryButtonSize = secondaryButtonSize,
            onIncrement = onIncrement,
            onDecrement = onDecrement,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.weight(0.12f))

        ResetButton(
            enabled = uiState.count > 0,
            onReset = onReset,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.weight(0.06f))
    }
}

@Composable
private fun WideTasbihContent(
    uiState: TasbihUiState,
    availableWidth: Dp,
    availableHeight: Dp,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onReset: () -> Unit,
    onSelectDhikr: (String) -> Unit,
    onOpenAddCustomDhikr: () -> Unit,
    onDeleteCustomDhikr: (String) -> Unit
) {
    val isShortLandscape = availableHeight < 420.dp
    val halfWidth = (availableWidth - 72.dp) / 2f
    val maxButtonByWidth = (halfWidth - 32.dp) * 0.56f
    val buttonHeightBudget = (availableHeight - 104.dp).coerceAtLeast(96.dp)
    val maxButtonByHeight = buttonHeightBudget * 0.85f
    val primaryButtonSize = min(maxButtonByWidth, maxButtonByHeight).coerceIn(96.dp, 220.dp)
    val secondaryButtonSize = (primaryButtonSize * 0.55f).coerceIn(58.dp, 124.dp)

    val contentDirection = LocalLayoutDirection.current

    // Keep physical left/right pane placement consistent with hand preference even in RTL locales.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .padding(
                    horizontal = 24.dp,
                    vertical = if (isShortLandscape) 8.dp else 16.dp
                )
        ) {
            val displayPane: @Composable () -> Unit = {
                CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(
                            if (isShortLandscape) 10.dp else 16.dp,
                            Alignment.CenterVertically
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        DuaDropDown(
                            allDhikrs = uiState.allDhikrs,
                            selectedDhikr = uiState.selectedDhikr,
                            onSelectDhikr = onSelectDhikr,
                            onOpenAddCustomDhikr = onOpenAddCustomDhikr,
                            onDeleteCustomDhikr = onDeleteCustomDhikr,
                            modifier = Modifier.fillMaxWidth()
                        )
                        CounterDisplay(
                            count = uiState.count,
                            arabicText = uiState.selectedDhikr.arabicText,
                            targetCount = uiState.targetCount,
                            countInCurrentRound = uiState.countInCurrentRound,
                            completedRounds = uiState.completedRounds,
                            currentProgress = uiState.progressInRound,
                            compact = isShortLandscape,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            val controlsPane: @Composable () -> Unit = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(
                        if (isShortLandscape) 12.dp else 24.dp,
                        Alignment.CenterVertically
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    CounterButtons(
                        count = uiState.count,
                        leftHandEnabled = uiState.leftHandEnabled,
                        primaryButtonSize = primaryButtonSize,
                        secondaryButtonSize = secondaryButtonSize,
                        onIncrement = onIncrement,
                        onDecrement = onDecrement,
                        modifier = Modifier.fillMaxWidth()
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                        ResetButton(
                            enabled = uiState.count > 0,
                            onReset = onReset,
                            modifier = Modifier.fillMaxWidth(0.85f)
                        )
                    }
                }
            }

            if (uiState.leftHandEnabled) {
                controlsPane()
                displayPane()
            } else {
                displayPane()
                controlsPane()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasbihTopBar(
    leftHandEnabled: Boolean,
    themeMode: ThemeMode,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    volumeKeyCountEnabled: Boolean,
    keepScreenOnEnabled: Boolean,
    onOpenHistory: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenAbout: () -> Unit,
    onLeftHandToggle: () -> Unit,
    onCycleThemeMode: () -> Unit,
    onHapticsToggle: () -> Unit,
    onSoundToggle: () -> Unit,
    onVolumeKeyCountToggle: () -> Unit,
    onKeepScreenOnToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeModeLabel = when (themeMode) {
        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
        ThemeMode.DARK -> stringResource(R.string.theme_dark)
    }

    CenterAlignedTopAppBar(
        modifier = modifier,
        title = {
            Text(
                text = stringResource(R.string.app_name),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        navigationIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_tasbiha_mark),
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .size(28.dp)
            )
        },
        actions = {
            IconButton(onClick = onOpenHistory) {
                Icon(
                    painter = painterResource(R.drawable.ic_history),
                    contentDescription = stringResource(R.string.cd_history)
                )
            }
            Box {
                var expanded by remember { mutableStateOf(false) }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = stringResource(R.string.cd_settings)
                    )
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.setting_left_hand)) },
                        onClick = onLeftHandToggle,
                        trailingIcon = {
                            Switch(
                                checked = leftHandEnabled,
                                onCheckedChange = { onLeftHandToggle() }
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.setting_theme, themeModeLabel)) },
                        onClick = onCycleThemeMode
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.setting_language)) },
                        onClick = {
                            expanded = false
                            onOpenLanguage()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.setting_haptics)) },
                        onClick = onHapticsToggle,
                        trailingIcon = {
                            Switch(
                                checked = hapticsEnabled,
                                onCheckedChange = { onHapticsToggle() }
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.setting_sound)) },
                        onClick = onSoundToggle,
                        trailingIcon = {
                            Switch(
                                checked = soundEnabled,
                                onCheckedChange = { onSoundToggle() }
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.setting_volume_keys)) },
                        onClick = onVolumeKeyCountToggle,
                        trailingIcon = {
                            Switch(
                                checked = volumeKeyCountEnabled,
                                onCheckedChange = { onVolumeKeyCountToggle() }
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.setting_keep_screen_on)) },
                        onClick = onKeepScreenOnToggle,
                        trailingIcon = {
                            Switch(
                                checked = keepScreenOnEnabled,
                                onCheckedChange = { onKeepScreenOnToggle() }
                            )
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.setting_about)) },
                        onClick = {
                            expanded = false
                            onOpenAbout()
                        }
                    )
                }
            }
        }
    )
}

@Composable
fun localizedDhikrName(item: DhikrItem): String = when (item.id) {
    BuiltInDhikr.GENERAL_ID -> stringResource(R.string.dhikr_general)
    BuiltInDhikr.SUBHANALLAH_ID -> stringResource(R.string.dhikr_subhanallah)
    BuiltInDhikr.ALHAMDULILLAH_ID -> stringResource(R.string.dhikr_alhamdulillah)
    BuiltInDhikr.ALLAHUAKBAR_ID -> stringResource(R.string.dhikr_allahuakbar)
    else -> item.name
}

@Composable
fun DuaDropDown(
    allDhikrs: List<DhikrItem>,
    selectedDhikr: DhikrItem,
    onSelectDhikr: (String) -> Unit,
    onOpenAddCustomDhikr: () -> Unit,
    onDeleteCustomDhikr: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedCard(
            border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.secondary),
            shape = MaterialTheme.shapes.medium,
            elevation = CardDefaults.outlinedCardElevation(2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 8.dp, horizontal = 16.dp)
            ) {
                Text(
                    text = localizedDhikrName(selectedDhikr),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_drop_down),
                    contentDescription = stringResource(R.string.cd_select_dhikr),
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            allDhikrs.forEach { item ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = localizedDhikrName(item),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    onClick = {
                        onSelectDhikr(item.id)
                        expanded = false
                    },
                    trailingIcon = if (!item.isBuiltIn) {
                        {
                            IconButton(
                                onClick = {
                                    onDeleteCustomDhikr(item.id)
                                }
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_delete),
                                    contentDescription = stringResource(R.string.cd_delete_dhikr),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        null
                    }
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.add_custom_dhikr),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                onClick = {
                    expanded = false
                    onOpenAddCustomDhikr()
                }
            )
        }
    }
}

@Composable
fun CounterDisplay(
    count: Int,
    arabicText: String?,
    targetCount: Int?,
    countInCurrentRound: Int,
    completedRounds: Int,
    currentProgress: Float,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    OutlinedCard(
        modifier = modifier,
        border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.secondary),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.outlinedCardElevation(defaultElevation = 4.dp)
    ) {
        val animatedProgress by animateFloatAsState(
            targetValue = currentProgress.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 250),
            label = "linearProgressAnimation"
        )

        val digitCount = count.toString().length
        val displayFontSize = when {
            compact && digitCount <= 4 -> 52.sp
            compact -> 42.sp
            digitCount <= 4 -> 80.sp
            digitCount == 5 -> 64.sp
            else -> 52.sp
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (compact) 8.dp else 16.dp)
        ) {
            if (!arabicText.isNullOrBlank()) {
                Text(
                    text = arabicText,
                    style = if (compact) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.headlineSmall
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(if (compact) 2.dp else 6.dp))
            }

            AnimatedContent(
                targetState = count,
                transitionSpec = {
                    if (targetState > initialState) {
                        slideInVertically { height -> height } + fadeIn() togetherWith
                            slideOutVertically { height -> -height } + fadeOut()
                    } else {
                        slideInVertically { height -> -height } + fadeIn() togetherWith
                            slideOutVertically { height -> height } + fadeOut()
                    }.using(
                        SizeTransform(clip = true)
                    )
                },
                label = "animatedCounterText"
            ) { targetCountValue ->
                Text(
                    text = targetCountValue.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = displayFontSize,
                        lineHeight = displayFontSize * 1.1f
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
            }

            if (targetCount != null) {
                Spacer(modifier = Modifier.height(if (compact) 6.dp else 12.dp))
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxWidth(0.85f)
                )
                Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))
                val subtitle = if (completedRounds > 0) {
                    stringResource(
                        R.string.progress_fraction_with_rounds,
                        countInCurrentRound,
                        targetCount,
                        completedRounds
                    )
                } else {
                    stringResource(
                        R.string.progress_fraction,
                        countInCurrentRound,
                        targetCount
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CounterButtons(
    count: Int,
    leftHandEnabled: Boolean,
    primaryButtonSize: Dp,
    secondaryButtonSize: Dp,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Physical hand ergonomics must not mirror in RTL locales.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally)
        ) {
            if (leftHandEnabled) {
                IncrementButton(
                    size = primaryButtonSize,
                    onIncrement = onIncrement
                )
                DecrementButton(
                    size = secondaryButtonSize,
                    count = count,
                    onDecrement = onDecrement
                )
            } else {
                DecrementButton(
                    size = secondaryButtonSize,
                    count = count,
                    onDecrement = onDecrement
                )
                IncrementButton(
                    size = primaryButtonSize,
                    onIncrement = onIncrement
                )
            }
        }
    }
}

@Composable
fun DecrementButton(
    size: Dp,
    count: Int,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = remember { Animatable(1f) }
    val coroutineScope = rememberCoroutineScope()

    Button(
        onClick = {
            onDecrement()
            coroutineScope.launch {
                scale.animateTo(
                    targetValue = 0.94f,
                    animationSpec = tween(durationMillis = 80, easing = LinearEasing)
                )
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 80, easing = LinearEasing)
                )
            }
        },
        modifier = modifier
            .size(size)
            .scale(scale.value),
        shape = CircleShape,
        enabled = count > 0,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary
        )
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_remove),
            contentDescription = stringResource(R.string.cd_decrement),
            modifier = Modifier.fillMaxSize(0.7f)
        )
    }
}

@Composable
fun IncrementButton(
    size: Dp,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = remember { Animatable(1f) }
    val coroutineScope = rememberCoroutineScope()

    Button(
        onClick = {
            onIncrement()
            coroutineScope.launch {
                scale.animateTo(
                    targetValue = 0.94f,
                    animationSpec = tween(durationMillis = 80, easing = LinearEasing)
                )
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 80, easing = LinearEasing)
                )
            }
        },
        modifier = modifier
            .size(size)
            .scale(scale.value),
        shape = CircleShape
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_add),
            contentDescription = stringResource(R.string.cd_increment),
            modifier = Modifier.fillMaxSize(0.7f)
        )
    }
}

@Composable
fun ResetButton(
    enabled: Boolean,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onReset,
        enabled = enabled,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_reset),
            contentDescription = null,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = stringResource(R.string.reset_counter),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCustomDhikrDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, arabicText: String?, targetCount: Int?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var arabicText by remember { mutableStateOf("") }
    var selectedTargetPreset by remember { mutableStateOf<Int?>(33) }
    var customTargetText by remember { mutableStateOf("") }

    val targetPresets: List<Int?> = listOf(33, 34, 99, 100, null)
    val resolvedTarget = customTargetText.toIntOrNull()?.takeIf { it > 0 } ?: selectedTargetPreset

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.dialog_add_dhikr_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(text = stringResource(R.string.field_dhikr_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = arabicText,
                    onValueChange = { arabicText = it },
                    label = { Text(text = stringResource(R.string.field_dhikr_arabic)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.label_target_count),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    targetPresets.forEach { preset ->
                        val isSelected = customTargetText.isBlank() && selectedTargetPreset == preset
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedTargetPreset = preset
                                customTargetText = ""
                            },
                            label = {
                                Text(
                                    text = preset?.toString()
                                        ?: stringResource(R.string.target_unlimited)
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = customTargetText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() } && input.length <= 5) {
                            customTargetText = input
                        }
                    },
                    label = { Text(text = stringResource(R.string.field_custom_target)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        name.trim(),
                        arabicText.trim().takeIf { it.isNotEmpty() },
                        resolvedTarget
                    )
                }
            ) {
                Text(text = stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun HistoryDialog(
    todayTotal: Int,
    lifetimeTotal: Long,
    recentHistory: List<com.asiradnan.tasbihcounter.data.DailyHistoryEntry>,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.history_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatCard(
                        label = stringResource(R.string.history_today),
                        value = todayTotal.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        label = stringResource(R.string.history_lifetime),
                        value = lifetimeTotal.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (recentHistory.isEmpty()) {
                    Text(
                        text = stringResource(R.string.history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = stringResource(R.string.history_recent_days),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        recentHistory.forEach { entry ->
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = entry.dateIso,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = entry.count.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_close))
            }
        },
        dismissButton = if (lifetimeTotal > 0L || recentHistory.isNotEmpty()) {
            {
                TextButton(onClick = onClearHistory) {
                    Text(
                        text = stringResource(R.string.history_clear),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        } else {
            null
        }
    )
}

@Composable
private fun LanguageDialog(
    currentLanguageTag: String,
    onSelectLanguage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val systemLabel = stringResource(R.string.language_system)
    val options = remember(systemLabel) {
        listOf("" to systemLabel) + AppLocaleManager.supportedLanguages.map { it.tag to it.nativeName }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.dialog_language_title)) },
        text = {
            Column {
                options.forEach { (tag, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectLanguage(tag) }
                            .padding(vertical = 6.dp)
                    ) {
                        RadioButton(
                            selected = currentLanguageTag == tag,
                            onClick = { onSelectLanguage(tag) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
private fun AboutDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val versionName = remember(context) {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.0"
        } catch (_: Exception) {
            "2.0"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_tasbiha_mark),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = stringResource(R.string.app_name))
                Text(
                    text = stringResource(R.string.about_version, versionName),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.about_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            try {
                                uriHandler.openUri("https://tasbiha.asiradnan.com")
                            } catch (_: Exception) {
                                // Ignore if no browser is available
                            }
                        }
                    ) {
                        Text(text = stringResource(R.string.about_website))
                    }
                    OutlinedButton(
                        onClick = {
                            try {
                                uriHandler.openUri("https://asiradnan.com")
                            } catch (_: Exception) {
                                // Ignore if no browser is available
                            }
                        }
                    ) {
                        Text(text = stringResource(R.string.about_developer))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(widthDp = 360, heightDp = 640)
@Composable
private fun PreviewCompactScreen() {
    TasbihCounterTheme(darkTheme = false) {
        TasbihScreen(
            uiState = TasbihUiState(
                selectedDhikrId = BuiltInDhikr.SUBHANALLAH_ID,
                counts = mapOf(BuiltInDhikr.SUBHANALLAH_ID to 12),
                isLoaded = true
            ),
            events = null,
            onIncrement = {},
            onDecrement = {},
            onReset = {},
            onUndoReset = { _, _ -> },
            onSelectDhikr = {},
            onAddCustomDhikr = { _, _, _ -> },
            onDeleteCustomDhikr = {},
            onClearHistory = {},
            onToggleLeftHand = {},
            onCycleThemeMode = {},
            onToggleHaptics = {},
            onToggleSound = {},
            onToggleVolumeKeyCount = {},
            onToggleKeepScreenOn = {},
            onPlayMilestoneSound = {}
        )
    }
}
