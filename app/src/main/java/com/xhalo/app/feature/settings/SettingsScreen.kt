package com.xhalo.app.feature.settings

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.xhalo.app.feature.standby.StandByPromptService
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xhalo.app.core.data.ClockFace
import com.xhalo.app.core.data.IdleStyle
import com.xhalo.app.core.data.IdleTimeout
import com.xhalo.app.core.data.NightModeOption
import com.xhalo.app.core.data.SettingsRepository
import com.xhalo.app.core.data.TapSensitivity
import com.xhalo.app.core.data.XHaloSettings
import com.xhalo.app.core.display.DisplayCapabilities
import com.xhalo.app.core.sensors.AmbientLightMonitor
import com.xhalo.app.core.sensors.TableTapDetector
import com.xhalo.app.core.ui.ArrowDownGlyph
import com.xhalo.app.core.ui.ArrowUpGlyph
import com.xhalo.app.core.ui.ChevronLeftGlyph
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: XHaloSettings,
    repository: SettingsRepository,
    displayCaps: DisplayCapabilities,
    onBack: () -> Unit,
    onLaunchStandBy: () -> Unit,
    onPreviewSunrise: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    var showAutomationGuide by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch { repository.setChargeLandscapeNotificationEnabled(true) }
            StandByPromptService.start(context)
        } else {
            scope.launch { repository.setChargeLandscapeNotificationEnabled(false) }
            Toast.makeText(context, "Notification permission needed for the 1-tap prompt", Toast.LENGTH_LONG).show()
        }
    }

    // Live sensor previews for effortless real-world calibration
    val lightMonitor = remember { AmbientLightMonitor(context, scope) }
    var lastCalibTap by remember { mutableFloatStateOf(0f) }
    var tapHitBanner by remember { mutableStateOf(false) }
    val tapDetector = remember {
        TableTapDetector(context) { peak ->
            lastCalibTap = peak
            tapHitBanner = true
        }
    }

    LaunchedEffect(tapHitBanner) {
        if (tapHitBanner) {
            delay(1_100L)
            tapHitBanner = false
        }
    }
    LaunchedEffect(settings.tapSensitivity, settings.tapThresholdOverride) {
        tapDetector.updateFromSettings(settings.tapSensitivity, settings.tapThresholdOverride)
    }
    LaunchedEffect(settings.nightLuxThreshold) {
        lightMonitor.setThreshold(settings.nightLuxThreshold)
    }

    DisposableEffect(Unit) {
        lightMonitor.start()
        tapDetector.start(initialGraceMs = 250L)
        onDispose {
            lightMonitor.stop()
            tapDetector.stop()
        }
    }

    val liveLux by lightMonitor.ambientLux.collectAsState()
    val liveDelta by tapDetector.liveDelta.collectAsState()
    val livePeak by tapDetector.lastPeakDelta.collectAsState()
    val liveThreshold by tapDetector.currentThreshold.collectAsState()

    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = cs.background,
                    titleContentColor = cs.onBackground
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        ChevronLeftGlyph(cs.onSurface, Modifier.size(22.dp))
                    }
                },
                title = {
                    Text(
                        text = "StandBy Clock",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                },
                actions = {
                    FilledTonalButton(
                        onClick = onLaunchStandBy,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Launch")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Section 1: Display & Faces
            item { SettingsSectionTitle("Display & Faces") }
            item {
                SettingsGroupCard {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = {
                            Text("Panel Refresh Range", fontWeight = FontWeight.Medium)
                        },
                        supportingContent = {
                            Text(displayCaps.recommendation, style = MaterialTheme.typography.bodySmall)
                        },
                        trailingContent = {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = cs.primaryContainer
                            ) {
                                Text(
                                    text = displayCaps.summaryLabel,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onPrimaryContainer
                                )
                            }
                        }
                    )
                    GroupDivider()
                    SwitchListItem(
                        headline = "Auto lowest refresh rate",
                        supporting = "Requests ${displayCaps.minRefreshHz.roundToInt()} Hz inside StandBy (OS may clamp to 60 Hz)",
                        checked = settings.autoLowRefreshRate,
                        onCheckedChange = { scope.launch { repository.setAutoLowRefreshRate(it) } }
                    )
                    GroupDivider()
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Default Split-View face",
                            style = MaterialTheme.typography.bodyLarge,
                            color = cs.onSurface
                        )
                        MaterialSegmentedRow(
                            options = ClockFace.entries,
                            selected = settings.defaultFace,
                            labelOf = { it.label },
                            onSelect = { scope.launch { repository.setDefaultFace(it) } }
                        )
                    }
                    GroupDivider()
                    SwitchListItem(
                        headline = "24-hour format",
                        supporting = "Show 21:05 instead of 9:05 PM",
                        checked = settings.use24Hour,
                        onCheckedChange = { scope.launch { repository.setUse24Hour(it) } }
                    )
                    GroupDivider()
                    SwitchListItem(
                        headline = "Show seconds",
                        supporting = "Automatically hidden in Red Night Mode",
                        checked = settings.showSeconds,
                        onCheckedChange = { scope.launch { repository.setShowSeconds(it) } }
                    )
                    GroupDivider()
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Idle blackout timeout",
                            style = MaterialTheme.typography.bodyLarge,
                            color = cs.onSurface
                        )
                        MaterialSegmentedRow(
                            options = IdleTimeout.entries,
                            selected = settings.idleTimeout,
                            labelOf = { it.label },
                            onSelect = { scope.launch { repository.setIdleTimeout(it) } }
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Idle state appearance",
                            style = MaterialTheme.typography.bodyLarge,
                            color = cs.onSurface
                        )
                        MaterialSegmentedRow(
                            options = IdleStyle.entries,
                            selected = settings.idleStyle,
                            labelOf = { it.label },
                            onSelect = { scope.launch { repository.setIdleStyle(it) } }
                        )
                        Text(
                            text = if (settings.idleStyle == IdleStyle.DIM_CLOCK) {
                                "Keeps the clock faintly readable — tap table or screen to brighten back up."
                            } else {
                                "Fades to pure #000000 at idle brightness — tap table or screen to wake."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Idle brightness (when not tapped)", style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                            Text(
                                text = "${(settings.idleBrightness * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.primary
                            )
                        }
                        Slider(
                            value = settings.idleBrightness,
                            onValueChange = { scope.launch { repository.setIdleBrightness(it) } },
                            valueRange = 0.01f..0.40f
                        )
                    }
                    GroupDivider()
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Active brightness (awake)", style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                            Text(
                                text = "${(settings.activeBrightness * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.primary
                            )
                        }
                        Slider(
                            value = settings.activeBrightness,
                            onValueChange = { scope.launch { repository.setActiveBrightness(it) } },
                            valueRange = 0.08f..1.0f
                        )
                    }
                    GroupDivider()
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Red Night Mode", style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                        MaterialSegmentedRow(
                            options = NightModeOption.entries,
                            selected = settings.nightMode,
                            labelOf = { it.shortLabel },
                            onSelect = { scope.launch { repository.setNightMode(it) } }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Enter below ${settings.nightLuxThreshold.roundToInt()} lux (3s hysteresis)",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = liveLux?.let { "Now: ${it.roundToInt()} lx" } ?: "No ALS",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.primary
                            )
                        }
                        Slider(
                            value = settings.nightLuxThreshold,
                            onValueChange = { scope.launch { repository.setNightLuxThreshold(it) } },
                            valueRange = 2f..40f
                        )
                    }
                }
            }

            // Section 2: Wake & Protection
            item { SettingsSectionTitle("Wake & Protection") }
            item {
                SettingsGroupCard {
                    SwitchListItem(
                        headline = "Tap table to wake",
                        supporting = if (tapDetector.isAvailable) "Accelerometer jerk filter with 500 ms debounce" else "No accelerometer detected",
                        checked = settings.tapTableToWake,
                        onCheckedChange = { scope.launch { repository.setTapTableToWake(it) } }
                    )
                    GroupDivider()
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Tap sensitivity", style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                        MaterialSegmentedRow(
                            options = TapSensitivity.entries,
                            selected = if (settings.tapThresholdOverride == null) settings.tapSensitivity else null,
                            labelOf = { it.label },
                            onSelect = { scope.launch { repository.setTapSensitivity(it) } }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Custom trigger threshold",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.2f", settings.effectiveTapThreshold)} m/s²",
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.primary
                            )
                        }
                        Slider(
                            value = settings.effectiveTapThreshold,
                            onValueChange = { scope.launch { repository.setTapThresholdOverride(it) } },
                            valueRange = 0.04f..0.90f
                        )
                        Text(
                            text = "Real-world tap range (0.04–0.90 m/s² at 100 Hz 3-axis). Lower triggers on softer desk taps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        val maxScale = (liveThreshold * 2.5f).coerceAtLeast(0.6f)
                        val barFraction = (liveDelta / maxScale).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (tapHitBanner) {
                                    "Tap detected! (${String.format(Locale.US, "%.2f", lastCalibTap)} m/s²)"
                                } else {
                                    "Peak: ${String.format(Locale.US, "%.2f", livePeak)} m/s² · Live: ${String.format(Locale.US, "%.2f", liveDelta)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (tapHitBanner) cs.tertiary else cs.onSurfaceVariant
                            )
                            TextButton(onClick = { tapDetector.resetPeak() }) {
                                Text("Clear")
                            }
                        }
                        LinearProgressIndicator(
                            progress = { barFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (tapHitBanner) cs.tertiary else cs.primary,
                            trackColor = cs.surfaceContainerHighest
                        )
                    }
                    GroupDivider()
                    SwitchListItem(
                        headline = "Screen tap to wake",
                        supporting = "First touch during blackout wakes without clicking cards",
                        checked = settings.screenTapToWake,
                        onCheckedChange = { scope.launch { repository.setScreenTapToWake(it) } }
                    )
                    GroupDivider()
                    SwitchListItem(
                        headline = "OLED pixel shifting",
                        supporting = "Gently drifts clock & widgets ±9 px every 65 seconds",
                        checked = settings.pixelShiftEnabled,
                        onCheckedChange = { scope.launch { repository.setPixelShiftEnabled(it) } }
                    )
                    GroupDivider()
                    SwitchListItem(
                        headline = "Keep screen on (vs LCD-safe sleep)",
                        supporting = "Disable on LCD phones to turn off backlight after timeout",
                        checked = settings.keepScreenOn,
                        onCheckedChange = { scope.launch { repository.setKeepScreenOn(it) } }
                    )
                }
            }

            // Section 3: Alarm & Widget Cards
            item { SettingsSectionTitle("Alarm & Widget Cards") }
            item {
                SettingsGroupCard {
                    SwitchListItem(
                        headline = "Show next alarm badge",
                        supporting = "Reads native Clock alarm with zero permissions",
                        checked = settings.showNextAlarmBadge,
                        onCheckedChange = { scope.launch { repository.setShowNextAlarmBadge(it) } }
                    )
                    GroupDivider()
                    SwitchListItem(
                        headline = "Sunrise Wake-Up Glow",
                        supporting = "Soft amber-coral glow before your native alarm rings",
                        checked = settings.sunriseGlowEnabled,
                        onCheckedChange = { scope.launch { repository.setSunriseGlowEnabled(it) } }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val opts = listOf(3, 5, 10, 15)
                            opts.forEachIndexed { index, mins ->
                                SegmentedButton(
                                    selected = settings.sunriseLeadMinutes == mins,
                                    onClick = { scope.launch { repository.setSunriseLeadMinutes(mins) } },
                                    shape = SegmentedButtonDefaults.itemShape(index = index, count = opts.size),
                                    label = { Text("${mins}m", maxLines = 1) }
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = onPreviewSunrise,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Preview Sunrise Glow")
                        }
                    }
                    GroupDivider()
                    SwitchListItem(
                        headline = "Live battery polling (3s)",
                        supporting = "Refreshes W, mA & V every 3 s while StandBy is awake. Turn off after testing to save battery.",
                        checked = settings.standByLiveBatteryPoll,
                        onCheckedChange = { scope.launch { repository.setStandByLiveBatteryPoll(it) } }
                    )
                    GroupDivider()
                    Text(
                        text = "Widget card order",
                        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurfaceVariant
                    )
                    settings.cardOrder.forEachIndexed { idx, card ->
                        val enabled = card in settings.enabledCards
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = {
                                Text(
                                    text = card.label,
                                    color = if (enabled) cs.onSurface else cs.onSurfaceVariant
                                )
                            },
                            supportingContent = {
                                Text(card.subtitle, style = MaterialTheme.typography.bodySmall)
                            },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = { scope.launch { repository.moveCard(card, -1) } },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        ArrowUpGlyph(
                                            if (idx > 0) cs.onSurfaceVariant else cs.outlineVariant,
                                            Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        enabled = idx < settings.cardOrder.lastIndex,
                                        onClick = { scope.launch { repository.moveCard(card, 1) } },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        ArrowDownGlyph(
                                            if (idx < settings.cardOrder.lastIndex) cs.onSurfaceVariant else cs.outlineVariant,
                                            Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(Modifier.size(4.dp))
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { want -> scope.launch { repository.toggleCard(card, want) } }
                                    )
                                }
                            }
                        )
                        if (idx < settings.cardOrder.lastIndex) {
                            GroupDivider()
                        }
                    }
                }
            }

            // Section 4: Automation
            item { SettingsSectionTitle("Automation") }
            item {
                SettingsGroupCard {
                    SwitchListItem(
                        headline = "Charge + Landscape notification",
                        supporting = "Posts a 1-tap notification to launch StandBy whenever charging sideways — even if XHalo is closed",
                        checked = settings.chargeLandscapeNotificationEnabled,
                        onCheckedChange = { want ->
                            if (want) {
                                val needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                if (needsPerm) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    scope.launch { repository.setChargeLandscapeNotificationEnabled(true) }
                                    StandByPromptService.start(context)
                                }
                            } else {
                                scope.launch { repository.setChargeLandscapeNotificationEnabled(false) }
                                StandByPromptService.stop(context)
                            }
                        }
                    )
                    AnimatedVisibility(visible = settings.chargeLandscapeNotificationEnabled) {
                        ListItem(
                            modifier = Modifier.clickable {
                                val test = Intent(context, StandByPromptService::class.java).apply {
                                    action = StandByPromptService.ACTION_TEST_PROMPT
                                }
                                ContextCompat.startForegroundService(context, test)
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Send test 1-tap notification", color = cs.primary) },
                            supportingContent = { Text("Preview the notification right now") },
                            trailingContent = {
                                TextButton(onClick = {
                                    val test = Intent(context, StandByPromptService::class.java).apply {
                                        action = StandByPromptService.ACTION_TEST_PROMPT
                                    }
                                    ContextCompat.startForegroundService(context, test)
                                }) {
                                    Text("Test")
                                }
                            }
                        )
                    }
                    GroupDivider()
                    SwitchListItem(
                        headline = "Auto-launch on Charge + Landscape (in app)",
                        supporting = "When XHalo is open and charging, rotating horizontally launches StandBy automatically",
                        checked = settings.autoLaunchWhileOpenLandscapeCharge,
                        onCheckedChange = { scope.launch { repository.setAutoLaunchWhileOpenLandscapeCharge(it) } }
                    )
                    GroupDivider()
                    SwitchListItem(
                        headline = "Exit StandBy on unplug",
                        supporting = "Closes automatically when charger is disconnected",
                        checked = settings.exitOnUnplug,
                        onCheckedChange = { scope.launch { repository.setExitOnUnplug(it) } }
                    )
                    GroupDivider()
                    ListItem(
                        modifier = Modifier.clickable {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("XHalo StandBy Intent", "com.xhalo.app.ACTION_LAUNCH_STANDBY"))
                            Toast.makeText(context, "Copied intent action!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = { Text("Copy automation intent") },
                        supportingContent = { Text("com.xhalo.app.ACTION_LAUNCH_STANDBY") },
                        trailingContent = {
                            TextButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("XHalo StandBy Intent", "com.xhalo.app.ACTION_LAUNCH_STANDBY"))
                                Toast.makeText(context, "Copied intent action!", Toast.LENGTH_SHORT).show()
                            }) {
                                Text("Copy")
                            }
                        }
                    )
                    GroupDivider()
                    ListItem(
                        modifier = Modifier.clickable { showAutomationGuide = !showAutomationGuide },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = { Text("Routines / Tasker / MacroDroid guide") },
                        trailingContent = {
                            TextButton(onClick = { showAutomationGuide = !showAutomationGuide }) {
                                Text(if (showAutomationGuide) "Hide" else "Show")
                            }
                        }
                    )
                    AnimatedVisibility(visible = showAutomationGuide) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GuideItem(
                                "Samsung Modes & Routines",
                                "IF: Charging + Landscape → THEN: Open XHalo (or intent com.xhalo.app.ACTION_LAUNCH_STANDBY)."
                            )
                            GuideItem(
                                "Tasker / MacroDroid",
                                "Trigger: Power Connected + Landscape → Action: Launch intent com.xhalo.app.ACTION_LAUNCH_STANDBY."
                            )
                            GuideItem(
                                "Quick Settings Tile",
                                "Add the XHalo StandBy tile to your shade for one-tap launch from anywhere."
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(18.dp)) }
        }
    }
}

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 8.dp, top = 6.dp),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun SwitchListItem(
    headline: String,
    supporting: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ListItem(
        modifier = Modifier.clickable { onCheckedChange(!checked) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(headline) },
        supportingContent = { Text(supporting, style = MaterialTheme.typography.bodySmall) },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> MaterialSegmentedRow(
    options: List<T>,
    selected: T?,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                label = {
                    Text(
                        text = labelOf(option),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            )
        }
    }
}

@Composable
private fun GuideItem(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
