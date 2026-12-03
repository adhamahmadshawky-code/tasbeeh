package com.tasbeeh.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt

private val LocalTasbeehTheme = staticCompositionLocalOf { ThemeRegistry.default }

@Composable
fun TasbeehApp(viewModel: TasbeehViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val theme = ThemeRegistry.resolve(state.selectedThemeId)
    var settingsOpen by remember { mutableStateOf(false) }
    var dhikrManagerOpen by remember { mutableStateOf(false) }
    var focusedDhikrCounter by remember { mutableStateOf<Counter?>(null) }
    var themePickerOpen by remember { mutableStateOf(false) }
    var blackScreenMode by rememberSaveable { mutableStateOf(false) }
    val gradientStart by animateColorAsState(theme.tokens.gradient.first(), tween(220, easing = FastOutSlowInEasing), label = "theme-gradient-start")
    val gradientEnd by animateColorAsState(theme.tokens.gradient.last(), tween(220, easing = FastOutSlowInEasing), label = "theme-gradient-end")
    CompositionLocalProvider(LocalTasbeehTheme provides theme) {
        MaterialTheme(colorScheme = theme.tokens.toColorScheme()) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(gradientStart, gradientEnd)))) {
                if (settingsOpen) SettingsSheet(
                    state,
                    viewModel,
                    { settingsOpen = false },
                    { focusedDhikrCounter = null; dhikrManagerOpen = true },
                    { themePickerOpen = true }
                )
                else Home(
                    state = state,
                    vm = viewModel,
                    openSettings = { settingsOpen = true },
                    openDhikrManager = { counter -> focusedDhikrCounter = counter; dhikrManagerOpen = true },
                    openThemePicker = { themePickerOpen = true },
                    enterBlackScreen = { if (viewModel.canUseBlackScreenMode()) blackScreenMode = true }
                )
                if (dhikrManagerOpen) DhikrManagerDialog(state, viewModel, { dhikrManagerOpen = false }, focusedDhikrCounter)
                if (themePickerOpen) ThemePickerDialog(state, viewModel) { themePickerOpen = false }
                if (blackScreenMode) BlackScreenMode { blackScreenMode = false }
            }
        }
    }
}

@Composable
private fun Home(
    state: TasbeehState,
    vm: TasbeehViewModel,
    openSettings: () -> Unit,
    openDhikrManager: (Counter) -> Unit,
    openThemePicker: () -> Unit,
    enterBlackScreen: () -> Unit
) {
    val colors = LocalTasbeehTheme.current.tokens
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Preserve the approved layout at normal heights; allow access to every control on short windows.
        val shortWindow = maxHeight < 680.dp
        val contentModifier = Modifier.fillMaxSize().then(
            if (shortWindow) Modifier.verticalScroll(rememberScrollState()) else Modifier
        ).padding(horizontal = 24.dp, vertical = 32.dp)
        Column(contentModifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("سَبِّح", color = colors.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Row {
                IconButton(onClick = enterBlackScreen) { Icon(Icons.Default.DarkMode, "وضع الشاشة السوداء", tint = colors.textPrimary) }
                IconButton(onClick = openThemePicker) { Icon(Icons.Default.Palette, "الثيمات", tint = colors.textPrimary) }
                IconButton(onClick = openSettings) { Icon(Icons.Default.Settings, "الإعدادات", tint = colors.textPrimary) }
            }
        }
        Text("استخدم أزرار الصوت للعد", color = colors.textSecondary, fontSize = 13.sp)
        Spacer(Modifier.height(28.dp))
        val primaryDhikr = state.activeDhikrFor(Counter.PRIMARY)
        CounterHeading(primaryDhikr?.name ?: "التسبيح", primaryDhikr?.target, false) { openDhikrManager(Counter.PRIMARY) }
        PrimaryCounter(state.primary, primaryDhikr?.target) { vm.increment(Counter.PRIMARY) }
        Spacer(Modifier.height(28.dp))
        val secondaryDhikr = state.activeDhikrFor(Counter.SECONDARY)
        SecondaryCounter(label = secondaryDhikr?.name ?: "الحمد", count = state.secondary, target = secondaryDhikr?.target, onConfigure = { openDhikrManager(Counter.SECONDARY) }) { vm.increment(Counter.SECONDARY) }
        Spacer(if (shortWindow) Modifier.height(28.dp) else Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ResetButton("إعادة العداد الأول") { vm.reset(Counter.PRIMARY) }
            ResetButton("إعادة العداد الثاني") { vm.reset(Counter.SECONDARY) }
        }
        Spacer(Modifier.height(28.dp))
        Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Box(contentAlignment = Alignment.Center) { AdsManager.TestBanner(Modifier.wrapContentSize()) }
        }
        }
    }
}

@Composable
private fun CounterHeading(label: String, target: Int?, small: Boolean, onConfigure: () -> Unit) {
    val colors = LocalTasbeehTheme.current.tokens
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
        AnimatedContent(
            targetState = label,
            transitionSpec = {
                (fadeIn(tween(150)) + slideInVertically(tween(150)) { it / 8 }) togetherWith
                    (fadeOut(tween(110)) + slideOutVertically(tween(110)) { -it / 8 })
            },
            label = "dhikr-name"
        ) { currentLabel ->
            Text(currentLabel, color = colors.textSecondary, fontSize = if (small) 15.sp else 19.sp, fontWeight = FontWeight.Medium)
        }
        IconButton(onClick = onConfigure, modifier = Modifier.size(if (small) 32.dp else 36.dp)) {
            Icon(Icons.Default.MoreVert, "إعدادات الذكر", tint = colors.textSecondary, modifier = Modifier.size(if (small) 18.dp else 21.dp))
        }
        if (target != null) Text("$target", color = colors.accent, fontSize = if (small) 12.sp else 13.sp)
    }
}

@Composable
private fun PrimaryCounter(count: Int, target: Int?, onCount: () -> Unit) {
    AnimatedCounterNumber(count, target, 112.sp, 122.sp, FontWeight.ExtraBold, Modifier.fillMaxWidth().clickable(onClick = onCount).padding(vertical = 12.dp))
}

@Composable
private fun SecondaryCounter(label: String, count: Int, target: Int?, onConfigure: () -> Unit, onCount: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        CounterHeading(label, target, true, onConfigure)
        AnimatedCounterNumber(count, target, 52.sp, 58.sp, FontWeight.Bold, Modifier.fillMaxWidth().clickable(onClick = onCount).padding(vertical = 4.dp))
    }
}

/** Visual-only counter feedback. The persisted count remains the sole source of truth. */
@Composable
private fun AnimatedCounterNumber(count: Int, target: Int?, fontSize: androidx.compose.ui.unit.TextUnit, lineHeight: androidx.compose.ui.unit.TextUnit, fontWeight: FontWeight, modifier: Modifier) {
    val colors = LocalTasbeehTheme.current.tokens
    val scale = remember { Animatable(1f) }
    var hasRenderedInitialValue by remember { mutableStateOf(false) }
    LaunchedEffect(count) {
        if (hasRenderedInitialValue) {
            val reachedMilestone = target != null && count > 0 && count % target == 0
            scale.snapTo(if (reachedMilestone) 1.06f else 1.04f)
            scale.animateTo(1f, animationSpec = tween(150, easing = FastOutSlowInEasing))
        } else {
            hasRenderedInitialValue = true
        }
    }
    AnimatedContent(
        targetState = count,
        transitionSpec = {
            (fadeIn(tween(120)) + slideInVertically(tween(120)) { it / 10 }) togetherWith
                (fadeOut(tween(90)) + slideOutVertically(tween(90)) { -it / 10 })
        },
        label = "counter-value",
        modifier = modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }
    ) { currentCount ->
        Text(
            text = if (target == null) currentCount.toString() else "$currentCount / $target",
            color = colors.textPrimary,
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontWeight = fontWeight,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ResetButton(label: String, action: () -> Unit) {
    val colors = LocalTasbeehTheme.current.tokens
    TextButton(onClick = action, colors = ButtonDefaults.textButtonColors(contentColor = colors.textSecondary)) {
        Icon(Icons.Default.Refresh, null, Modifier.size(17.dp)); Spacer(Modifier.width(6.dp)); Text(label)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSheet(state: TasbeehState, vm: TasbeehViewModel, close: () -> Unit, openDhikrManager: () -> Unit, openThemePicker: () -> Unit) {
    val colors = LocalTasbeehTheme.current.tokens
    ModalBottomSheet(onDismissRequest = close, containerColor = colors.surface, contentColor = colors.textPrimary) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp).padding(bottom = 20.dp)) {
            Text("الإعدادات", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Section("التحكم في الأذكار والعدادات")
            SettingsActionRow("إدارة الأذكار", "تعديل الذكر والهدف والعداد") { openDhikrManager() }

            Section("أزرار الصوت")
            SettingSwitch("تفعيل زر رفع الصوت", state.volumeUpEnabled) { vm.update { s -> s.copy(volumeUpEnabled = it) } }
            if (state.volumeUpEnabled) CounterChoice("العداد الذي يعده زر رفع الصوت", state.volumeUpCounter) { c -> vm.update { it.copy(volumeUpCounter = c) } }
            SettingSwitch("تفعيل زر خفض الصوت", state.volumeDownEnabled) { vm.update { s -> s.copy(volumeDownEnabled = it) } }
            if (state.volumeDownEnabled) CounterChoice("العداد الذي يعده زر خفض الصوت", state.volumeDownCounter) { c -> vm.update { it.copy(volumeDownCounter = c) } }

            Section("الاهتزاز والدورة")
            SettingSwitch("تشغيل الاهتزاز", state.vibration.enabled) { enabled ->
                vm.update { it.copy(vibration = it.vibration.copy(enabled = enabled)) }
            }
            if (state.vibration.enabled) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surfaceVariant).padding(horizontal = 14.dp, vertical = 4.dp)) {
                    VibrationSlider(
                        label = "مدة الاهتزاز العادي",
                        value = state.vibration.normalDurationMs.toFloat(),
                        valueText = "${state.vibration.normalDurationMs} مللي ثانية",
                        range = 8f..60f
                    ) { value -> vm.update { it.copy(vibration = it.vibration.copy(normalDurationMs = value.roundToInt().toLong())) } }
                    VibrationSlider(
                        label = "شدة الاهتزاز العادي",
                        value = amplitudePercent(state.vibration.normalAmplitude),
                        valueText = "${amplitudePercent(state.vibration.normalAmplitude).roundToInt()}٪",
                        range = 10f..100f
                    ) { value -> vm.update { it.copy(vibration = it.vibration.copy(normalAmplitude = percentToAmplitude(value))) } }
                    VibrationSlider(
                        label = "مدة اهتزاز اكتمال الدورة",
                        value = state.vibration.milestoneDurationMs.toFloat(),
                        valueText = "${state.vibration.milestoneDurationMs} مللي ثانية",
                        range = 50f..250f
                    ) { value -> vm.update { it.copy(vibration = it.vibration.copy(milestoneDurationMs = value.roundToInt().toLong())) } }
                    VibrationSlider(
                        label = "شدة اهتزاز اكتمال الدورة",
                        value = amplitudePercent(state.vibration.milestoneAmplitude),
                        valueText = "${amplitudePercent(state.vibration.milestoneAmplitude).roundToInt()}٪",
                        range = 10f..100f
                    ) { value -> vm.update { it.copy(vibration = it.vibration.copy(milestoneAmplitude = percentToAmplitude(value))) } }
                }
            }
            Section("المظهر")
            SettingsActionRow("الثيم", ThemeRegistry.resolve(state.selectedThemeId).displayName) { openThemePicker() }
        }
    }
}

@Composable private fun Section(text: String) { val colors = LocalTasbeehTheme.current.tokens; Spacer(Modifier.height(26.dp)); HorizontalDivider(color = colors.divider); Spacer(Modifier.height(14.dp)); Text(text, color = colors.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
@Composable private fun SettingSwitch(text: String, checked: Boolean, onChange: (Boolean) -> Unit) { Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) { Text(text, modifier = Modifier.weight(1f)); Switch(checked, onCheckedChange = onChange) } }
@Composable private fun CounterChoice(label: String, value: Counter, select: (Counter) -> Unit) { Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) { Text(label, color = LocalTasbeehTheme.current.tokens.textSecondary, fontSize = 13.sp); Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 7.dp)) { FilterChip(selected = value == Counter.PRIMARY, onClick = { select(Counter.PRIMARY) }, label = { Text("العداد 1") }); FilterChip(selected = value == Counter.SECONDARY, onClick = { select(Counter.SECONDARY) }, label = { Text("العداد 2") }) } } }
@Composable private fun SettingsActionRow(title: String, subtitle: String, action: () -> Unit) { val colors = LocalTasbeehTheme.current.tokens; Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) { Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Medium); Text(subtitle, color = colors.textSecondary, fontSize = 13.sp) }; TextButton(onClick = action) { Text("فتح") } } }
@Composable
private fun VibrationSlider(label: String, value: Float, valueText: String, range: ClosedFloatingPointRange<Float>, update: (Float) -> Unit) {
    val colors = LocalTasbeehTheme.current.tokens
    Column(Modifier.fillMaxWidth().padding(top = 9.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 13.sp)
            Text(valueText, color = colors.textSecondary, fontSize = 12.sp)
        }
        Slider(value = value, onValueChange = update, valueRange = range, modifier = Modifier.fillMaxWidth().height(32.dp))
    }
}

private fun amplitudePercent(amplitude: Int): Float = (amplitude.coerceIn(1, 255) * 100f) / 255f
private fun percentToAmplitude(percent: Float): Int = ((percent.coerceIn(1f, 100f) / 100f) * 255).roundToInt().coerceIn(1, 255)

@Composable
private fun ThemeSelector(
    selectedThemeId: String,
    isThemeAvailable: (ThemeDefinition) -> Boolean,
    onSelect: (String) -> Unit,
    onLockedTheme: (ThemeDefinition) -> Unit
) {
    val colors = LocalTasbeehTheme.current.tokens
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
        ThemeRegistry.all.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { theme ->
                    ThemeChoice(theme, selectedThemeId == theme.id, isThemeAvailable(theme), colors, onSelect, onLockedTheme)
                }
            }
        }
    }
}

@Composable
private fun RowScope.ThemeChoice(
    theme: ThemeDefinition,
    selected: Boolean,
    available: Boolean,
    currentColors: ThemeTokens,
    onSelect: (String) -> Unit,
    onLockedTheme: (ThemeDefinition) -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val borderColor by animateColorAsState(
        targetValue = if (selected) currentColors.accent else currentColors.divider,
        animationSpec = tween(180),
        label = "theme-card-border"
    )
    val cardColor by animateColorAsState(
        targetValue = if (selected) currentColors.surfaceVariant else currentColors.surface,
        animationSpec = tween(180),
        label = "theme-card-surface"
    )
    Column(
        modifier = Modifier
            .weight(1f)
            .height(142.dp)
            .clip(shape)
            .background(cardColor)
            .border(if (selected) 2.dp else 1.dp, borderColor, shape)
            .clickable { if (available) onSelect(theme.id) else onLockedTheme(theme) }
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        ThemePreview(theme, selected, !available, currentColors)
        Column(Modifier.fillMaxWidth()) {
            Text(theme.displayName, color = currentColors.textPrimary, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
            ThemeAccessLabel(theme.access, currentColors)
        }
    }
}

@Composable
private fun ThemePreview(theme: ThemeDefinition, selected: Boolean, locked: Boolean, currentColors: ThemeTokens) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(78.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(Brush.verticalGradient(theme.tokens.gradient))
            .padding(9.dp)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(9.dp))
                .background(theme.tokens.surface.copy(alpha = if (selected) 0.92f else 0.78f))
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.size(20.dp, 4.dp).clip(RoundedCornerShape(50)).background(theme.tokens.accent))
                Box(Modifier.size(28.dp, 4.dp).clip(RoundedCornerShape(50)).background(theme.tokens.textSecondary.copy(alpha = 0.45f)))
            }
            Text("١٢٧", color = theme.tokens.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Box(Modifier.size(44.dp, 4.dp).clip(RoundedCornerShape(50)).background(theme.tokens.secondary.copy(alpha = 0.72f)))
        }
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(tween(140)) + scaleIn(tween(140), initialScale = 0.8f),
            exit = fadeOut(tween(100)) + scaleOut(tween(100), targetScale = 0.8f),
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            Surface(color = currentColors.accent, shape = RoundedCornerShape(50)) {
                Icon(Icons.Default.Check, "الثيم المختار", tint = currentColors.textOnPrimary, modifier = Modifier.padding(5.dp).size(15.dp))
            }
        }
        if (locked) {
            Surface(
                color = currentColors.surface.copy(alpha = 0.84f),
                shape = RoundedCornerShape(50),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Icon(Icons.Default.Lock, "ثيم مقفل", tint = currentColors.accent, modifier = Modifier.padding(7.dp).size(17.dp))
            }
        }
    }
}

@Composable
private fun ThemeAccessLabel(access: ThemeAccess, colors: ThemeTokens) {
    val label = when (access) {
        ThemeAccess.FREE -> "مجاني"
        ThemeAccess.REWARDED -> "إعلان"
        ThemeAccess.PREMIUM -> "مميز"
    }
    Text(label, color = colors.textSecondary, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemePickerDialog(state: TasbeehState, vm: TasbeehViewModel, close: () -> Unit) {
    val colors = LocalTasbeehTheme.current.tokens
    val selectedTheme = ThemeRegistry.resolve(state.selectedThemeId)
    var lockedTheme by remember { mutableStateOf<ThemeDefinition?>(null) }
    ModalBottomSheet(onDismissRequest = close, containerColor = colors.surface, contentColor = colors.textPrimary) {
        Column(Modifier.fillMaxWidth().heightIn(max = 650.dp).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 28.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("اختيار الثيم", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("الثيم الحالي: ${selectedTheme.displayName}", color = colors.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 3.dp))
                }
                IconButton(onClick = close) { Icon(Icons.Default.Close, "إغلاق", tint = colors.textSecondary) }
            }
            ThemeSelector(state.selectedThemeId, vm::isThemeAvailable, vm::selectTheme) { lockedTheme = it }
        }
    }
    lockedTheme?.let { theme ->
        LockedThemeDialog(
            theme = theme,
            onDismiss = { lockedTheme = null },
            onRewardEarned = {
                vm.unlockRewardedTheme(theme.id)
                vm.selectTheme(theme.id)
                lockedTheme = null
            }
        )
    }
}

@Composable
private fun LockedThemeDialog(theme: ThemeDefinition, onDismiss: () -> Unit, onRewardEarned: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val colors = LocalTasbeehTheme.current.tokens
    var message by remember { mutableStateOf<String?>(null) }
    var rewardInProgress by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!rewardInProgress) onDismiss() },
        icon = { Icon(Icons.Default.Lock, null, tint = colors.accent) },
        title = { Text("افتح ثيم ${theme.displayName}") },
        text = {
            Column {
                Text("شاهد إعلانًا قصيرًا لفتح هذا الثيم نهائيًا على هذا الجهاز.")
                message?.let { Text(it, color = colors.error, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp)) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !rewardInProgress,
                onClick = {
                    rewardInProgress = true
                    message = null
                    AdsManager.showRewarded(
                        context = context,
                        onRewardEarned = { rewardInProgress = false; onRewardEarned() },
                        onDismissedWithoutReward = { rewardInProgress = false; message = "لم يتم فتح الثيم لأن المكافأة لم تكتمل." },
                        onUnavailable = { rewardInProgress = false; message = "الإعلان غير متاح الآن. حاول مرة أخرى بعد قليل." }
                    )
                }
            ) { Text(if (rewardInProgress) "جارٍ التحضير…" else "مشاهدة إعلان") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !rewardInProgress) { Text("إلغاء") } }
    )
}

private fun ThemeTokens.toColorScheme() = darkColorScheme(
    primary = primary,
    onPrimary = textOnPrimary,
    secondary = secondary,
    onSecondary = textOnPrimary,
    background = background,
    onBackground = textPrimary,
    surface = surface,
    onSurface = textPrimary,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = textSecondary,
    error = error
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DhikrManagerDialog(state: TasbeehState, vm: TasbeehViewModel, close: () -> Unit, focusedCounter: Counter? = null) {
    val colors = LocalTasbeehTheme.current.tokens
    val context = androidx.compose.ui.platform.LocalContext.current
    var editing by remember { mutableStateOf<Dhikr?>(null) }
    var adding by remember { mutableStateOf(false) }
    var pickerCounter by remember { mutableStateOf<Counter?>(null) }
    var deleting by remember { mutableStateOf<Dhikr?>(null) }
    val counters = focusedCounter?.let(::listOf) ?: listOf(Counter.PRIMARY, Counter.SECONDARY)

    ModalBottomSheet(onDismissRequest = close, containerColor = colors.surface, contentColor = colors.textPrimary) {
        Column(Modifier.fillMaxWidth().heightIn(max = 650.dp).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 28.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("إدارة الأذكار", fontSize = 25.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = close) { Icon(Icons.Default.Close, "إغلاق", tint = colors.textSecondary) }
            }
            Text(if (focusedCounter == null) "اختر الذكر النشط لكل عداد أو عدّل هدفه." else "إعداد الذكر النشط لهذا العداد.", color = colors.textSecondary, fontSize = 13.sp)
            counters.forEach { counter ->
                DhikrCounterSection(
                    counter = counter,
                    activeDhikr = state.activeDhikrFor(counter),
                    onChoose = { pickerCounter = counter },
                    onEdit = { editing = it },
                    onDelete = { deleting = it }
                )
            }
            OutlinedButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) { Text("إضافة ذكر جديد") }
        }
    }

    pickerCounter?.let { counter ->
        DhikrPickerSheet(
            counter = counter,
            dhikrs = state.dhikrs.filter { it.counter == counter },
            activeDhikrId = state.activeDhikrFor(counter)?.id,
            onSelect = { id -> vm.selectActiveDhikr(counter, id); pickerCounter = null },
            onDismiss = { pickerCounter = null }
        )
    }
    val requestDhikrReward: ((() -> Unit), (String) -> Unit) -> Unit = { onReward, onFailure ->
        AdsManager.showRewarded(
            context = context,
            onRewardEarned = onReward,
            onDismissedWithoutReward = { onFailure("لم يتم حفظ الذكر لأن المكافأة لم تكتمل.") },
            onUnavailable = { onFailure("الإعلان غير متاح الآن. حاول مرة أخرى بعد قليل.") }
        )
    }
    if (adding) DhikrEditorDialog(onDismiss = { adding = false }, suggestedCounter = focusedCounter, requestReward = requestDhikrReward) { name, target, counter ->
        if (vm.addDhikr(name, target, counter)) adding = false
    }
    editing?.let { dhikr ->
        DhikrEditorDialog(dhikr, onDismiss = { editing = null }, requestReward = requestDhikrReward) { name, target, counter ->
            if (vm.updateDhikr(dhikr.id, name, target, counter)) editing = null
        }
    }
    deleting?.let { dhikr ->
        DeleteDhikrDialog(dhikr, onDismiss = { deleting = null }) { vm.deleteDhikr(dhikr.id); deleting = null }
    }
}

@Composable
private fun DhikrCounterSection(counter: Counter, activeDhikr: Dhikr?, onChoose: () -> Unit, onEdit: (Dhikr) -> Unit, onDelete: (Dhikr) -> Unit) {
    val colors = LocalTasbeehTheme.current.tokens
    val counterName = if (counter == Counter.PRIMARY) "العداد الأول" else "العداد الثاني"
    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        Text(counterName, color = colors.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().padding(top = 9.dp)) {
            Column(Modifier.padding(16.dp)) {
                if (activeDhikr == null) {
                    Text("لا يوجد ذكر محدد", color = colors.textSecondary)
                    TextButton(onClick = onChoose, modifier = Modifier.padding(top = 4.dp)) { Text("اختيار ذكر") }
                } else {
                    Text(activeDhikr.name, color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("الهدف ${activeDhikr.target}", color = colors.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 12.dp)) {
                        TextButton(onClick = { onEdit(activeDhikr) }) { Text("تعديل") }
                        TextButton(onClick = onChoose) { Text("اختيار ذكر") }
                        TextButton(onClick = { onDelete(activeDhikr) }, colors = ButtonDefaults.textButtonColors(contentColor = colors.error)) { Text("حذف") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DhikrPickerSheet(counter: Counter, dhikrs: List<Dhikr>, activeDhikrId: String?, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    val colors = LocalTasbeehTheme.current.tokens
    val counterName = if (counter == Counter.PRIMARY) "العداد الأول" else "العداد الثاني"
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface, contentColor = colors.textPrimary) {
        Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 28.dp)) {
            Text("اختيار ذكر للـ$counterName", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            if (dhikrs.isEmpty()) Text("لا توجد أذكار متاحة لهذا العداد.", color = colors.textSecondary, modifier = Modifier.padding(top = 18.dp))
            dhikrs.forEach { dhikr ->
                val selected = dhikr.id == activeDhikrId
                Surface(
                    color = if (selected) colors.surfaceVariant else colors.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(14.dp)).clickable { onSelect(dhikr.id) }
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(dhikr.name, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            Text("الهدف ${dhikr.target}", color = colors.textSecondary, fontSize = 13.sp)
                        }
                        if (selected) Icon(Icons.Default.Check, "الذكر المختار", tint = colors.accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeleteDhikrDialog(dhikr: Dhikr, onDismiss: () -> Unit, confirm: () -> Unit) {
    val colors = LocalTasbeehTheme.current.tokens
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("حذف الذكر؟") },
        text = { Text("هل أنت متأكد أنك تريد حذف «${dhikr.name}»؟") },
        confirmButton = { TextButton(onClick = confirm, colors = ButtonDefaults.textButtonColors(contentColor = colors.error)) { Text("حذف") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DhikrEditorDialog(
    existing: Dhikr? = null,
    onDismiss: () -> Unit,
    suggestedCounter: Counter? = null,
    requestReward: ((() -> Unit), (String) -> Unit) -> Unit,
    save: (String, Int, Counter) -> Unit
) {
    val colors = LocalTasbeehTheme.current.tokens
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var counter by remember(existing?.id) { mutableStateOf(existing?.counter ?: suggestedCounter ?: Counter.PRIMARY) }
    var customTarget by remember(existing?.id) { mutableStateOf(existing?.target?.let { it !in listOf(33, 99, 100) } ?: false) }
    var targetText by remember(existing?.id) { mutableStateOf((existing?.target ?: 33).toString()) }
    val target = targetText.toIntOrNull()
    val valid = name.trim().isNotEmpty() && target != null && target > 0
    var rewardInProgress by remember { mutableStateOf(false) }
    var rewardMessage by remember { mutableStateOf<String?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface, contentColor = colors.textPrimary) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 28.dp)) {
            Text(if (existing == null) "إضافة ذكر جديد" else "تعديل الذكر", fontSize = 23.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نص الذكر") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 18.dp))
            Text("الهدف", color = colors.accent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                listOf(33, 99, 100).forEach { number ->
                    FilterChip(selected = !customTarget && target == number, onClick = { targetText = number.toString(); customTarget = false }, label = { Text(number.toString()) })
                }
                FilterChip(selected = customTarget, onClick = { customTarget = true }, label = { Text("مخصص") })
            }
            if (customTarget) OutlinedTextField(
                value = targetText,
                onValueChange = { targetText = it.filter(Char::isDigit) },
                label = { Text("رقم الهدف") },
                singleLine = true,
                isError = target == null || target <= 0,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            )
            Text("العداد", color = colors.accent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                FilterChip(selected = counter == Counter.PRIMARY, onClick = { counter = Counter.PRIMARY }, label = { Text("العداد الأول") })
                FilterChip(selected = counter == Counter.SECONDARY, onClick = { counter = Counter.SECONDARY }, label = { Text("العداد الثاني") })
            }
            rewardMessage?.let { Text(it, color = colors.error, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp)) }
            Button(
                onClick = {
                    if (valid && !rewardInProgress) {
                        rewardInProgress = true
                        rewardMessage = null
                        requestReward(
                            {
                                rewardInProgress = false
                                save(name, target!!, counter)
                            },
                            { message -> rewardInProgress = false; rewardMessage = message }
                        )
                    }
                },
                enabled = valid && !rewardInProgress,
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
            ) { Text(if (rewardInProgress) "جارٍ التحضير…" else "حفظ بعد مشاهدة إعلان") }
            TextButton(onClick = onDismiss, enabled = !rewardInProgress, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp)) { Text("إلغاء") }
        }
    }
}
