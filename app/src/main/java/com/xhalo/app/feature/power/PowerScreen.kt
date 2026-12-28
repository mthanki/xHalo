package com.xhalo.app.feature.power

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xhalo.app.core.battery.BatteryMonitor
import com.xhalo.app.core.battery.BatterySnapshot
import com.xhalo.app.core.data.SettingsRepository
import com.xhalo.app.core.data.WidgetCardType
import com.xhalo.app.core.data.XHaloSettings
import com.xhalo.app.core.ui.BoltGlyph
import com.xhalo.app.core.ui.ChevronLeftGlyph
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private data class PowerSample(
    val watts: Float,
    val currentMa: Float,
    val tempC: Float
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PowerScreen(
    batteryMonitor: BatteryMonitor,
    initialBattery: BatterySnapshot,
    settings: XHaloSettings,
    repository: SettingsRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    var liveSnap by remember { mutableStateOf(initialBattery) }
    val history = remember { mutableStateListOf<PowerSample>() }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch { repository.setLivePowerWidgetEnabled(true) }
            PowerWidgetUpdateService.start(context)
        } else {
            scope.launch { repository.setLivePowerWidgetEnabled(false) }
            Toast.makeText(context, "Notification permission needed for live widget service", Toast.LENGTH_LONG).show()
        }
    }

    // Poll every 1s while dashboard is open so wattage/mA curves feel super alive
    LaunchedEffect(Unit) {
        while (true) {
            val s = batteryMonitor.readSnapshot()
            liveSnap = s
            history.add(PowerSample(s.estimatedWatts, s.currentMa.toFloat(), s.temperatureC))
            if (history.size > 90) history.removeAt(0)
            delay(1_000L)
        }
    }

    // Keep home-screen widget refreshed whenever user checks Power screen
    LaunchedEffect(liveSnap.percent, liveSnap.isCharging) {
        PowerWidgetProvider.updateAll(context)
    }

    val percentAnim by animateFloatAsState(
        targetValue = (liveSnap.percent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(450),
        label = "pwrPct"
    )
    val accentColor = if (liveSnap.isCharging || liveSnap.isFull) cs.tertiary else cs.primary
    val inStandBy = WidgetCardType.BATTERY in settings.enabledCards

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
                        text = "Power & Voltage",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Power Hero Card
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = cs.surfaceContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BoltGlyph(accentColor, Modifier.size(18.dp))
                                Text(
                                    text = liveSnap.statusLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = accentColor
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (liveSnap.isCharging) cs.tertiaryContainer else cs.primaryContainer
                            ) {
                                Text(
                                    text = liveSnap.chargeRateLabel,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (liveSnap.isCharging) cs.onTertiaryContainer else cs.onPrimaryContainer
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = if (liveSnap.estimatedWatts >= 0.2f) {
                                    String.format(Locale.US, "%.2f W", liveSnap.estimatedWatts)
                                } else "0.0 W",
                                style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${liveSnap.percent}%",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.primary
                                )
                                Text(
                                    text = liveSnap.formattedEta ?: when {
                                        liveSnap.isFull -> "Charge complete"
                                        liveSnap.isCharging -> "Net cell input"
                                        else -> "Net cell draw"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { percentAnim },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = accentColor,
                            trackColor = cs.surfaceContainerHighest
                        )
                    }
                }
            }

            // 2x2 Primary Telemetry Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricCard(
                            label = "Voltage",
                            value = if (liveSnap.voltageMv > 0) String.format(Locale.US, "%.3f V", liveSnap.voltageMv / 1000f) else "—",
                            sub = if (liveSnap.voltageMv > 0) "${liveSnap.voltageMv} mV" else "Unavailable",
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            label = "Current",
                            value = if (liveSnap.currentMa > 0) "${liveSnap.currentMa} mA" else "—",
                            sub = if (liveSnap.isCharging) "Charging input" else "Battery draw",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricCard(
                            label = "Temperature",
                            value = liveSnap.formatTemperature(settings.useFahrenheit),
                            sub = when {
                                liveSnap.temperatureC >= 43f -> "Warm — check airflow"
                                liveSnap.temperatureC >= 37f -> "Moderately warm"
                                liveSnap.temperatureC > 0f -> "Cool & safe"
                                else -> "Unavailable"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            label = "Health",
                            value = liveSnap.healthLabel,
                            sub = liveSnap.technology,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Live Rolling History Charts
            item {
                Text(
                    text = "Live Telemetry Graphs",
                    modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary
                )
            }
            item {
                SparklineCard(
                    title = if (liveSnap.isCharging) "Net Charging Input (W)" else "Battery Power Draw (W)",
                    values = history.map { it.watts },
                    latestLabel = String.format(Locale.US, "%.1f W", liveSnap.estimatedWatts),
                    color = cs.primary
                )
            }
            item {
                SparklineCard(
                    title = "Current Flow (mA)",
                    values = history.map { it.currentMa },
                    latestLabel = "${liveSnap.currentMa} mA",
                    color = cs.tertiary
                )
            }
            item {
                SparklineCard(
                    title = "Battery Temperature (${if (settings.useFahrenheit) "°F" else "°C"})",
                    values = history.map { if (settings.useFahrenheit) it.tempC * 9f / 5f + 32f else it.tempC },
                    latestLabel = liveSnap.formatTemperature(settings.useFahrenheit),
                    color = Color(0xFFFFB05A)
                )
            }

            // Home Screen Widget & Details
            item {
                Text(
                    text = "Widget & Hardware Details",
                    modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary
                )
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Home-screen Power widget") },
                            supportingContent = { Text("Tap badge (↻) on widget to refresh instantly, or enable live 3s updates below") },
                            trailingContent = {
                                FilledTonalButton(onClick = {
                                    val mgr = AppWidgetManager.getInstance(context)
                                    val provider = ComponentName(context, PowerWidgetProvider::class.java)
                                    if (mgr.isRequestPinAppWidgetSupported) {
                                        mgr.requestPinAppWidget(provider, null, null)
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Long-press your home screen → Widgets → XHalo Power",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }) {
                                    Text("Pin Widget")
                                }
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outlineVariant)
                        ListItem(
                            modifier = Modifier.clickable {
                                val want = !settings.livePowerWidgetEnabled
                                if (want) {
                                    val needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    if (needsPerm) {
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        scope.launch { repository.setLivePowerWidgetEnabled(true) }
                                        PowerWidgetUpdateService.start(context)
                                    }
                                } else {
                                    scope.launch { repository.setLivePowerWidgetEnabled(false) }
                                    PowerWidgetUpdateService.stop(context)
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Live widget updates (3s)") },
                            supportingContent = { Text("Updates W, mA, V & °C live while screen is on; pauses automatically when screen sleeps") },
                            trailingContent = {
                                Switch(
                                    checked = settings.livePowerWidgetEnabled,
                                    onCheckedChange = { want ->
                                        if (want) {
                                            val needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                            if (needsPerm) {
                                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                scope.launch { repository.setLivePowerWidgetEnabled(true) }
                                                PowerWidgetUpdateService.start(context)
                                            }
                                        } else {
                                            scope.launch { repository.setLivePowerWidgetEnabled(false) }
                                            PowerWidgetUpdateService.stop(context)
                                        }
                                    }
                                )
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outlineVariant)
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Charge counter") },
                            trailingContent = {
                                Text(
                                    text = liveSnap.chargeCounterMah?.let { "$it mAh" } ?: "N/A",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        )
                        if (liveSnap.maxChargingCurrentMa != null || liveSnap.maxChargingVoltageMv != null) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outlineVariant)
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = { Text("Charger negotiated max") },
                                trailingContent = {
                                    val v = liveSnap.maxChargingVoltageMv?.let { String.format(Locale.US, "%.1fV", it / 1000f) } ?: "—"
                                    val a = liveSnap.maxChargingCurrentMa?.let { String.format(Locale.US, "%.1fA", it / 1000f) } ?: "—"
                                    Text(
                                        text = "$v · $a",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Per-Utility Power Settings
            item {
                Text(
                    text = "Power Settings",
                    modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary
                )
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ListItem(
                            modifier = Modifier.clickable {
                                scope.launch { repository.toggleCard(WidgetCardType.BATTERY, !inStandBy) }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Show card in StandBy clock") },
                            supportingContent = { Text("Keep Battery & Power card in Split View stack") },
                            trailingContent = {
                                Switch(
                                    checked = inStandBy,
                                    onCheckedChange = { scope.launch { repository.toggleCard(WidgetCardType.BATTERY, it) } }
                                )
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outlineVariant)
                        ListItem(
                            modifier = Modifier.clickable {
                                scope.launch { repository.setUseFahrenheit(!settings.useFahrenheit) }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Use Fahrenheit (°F)") },
                            supportingContent = { Text("Show temperature in °F on Power screen") },
                            trailingContent = {
                                Switch(
                                    checked = settings.useFahrenheit,
                                    onCheckedChange = { scope.launch { repository.setUseFahrenheit(it) } }
                                )
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outlineVariant)
                        ListItem(
                            modifier = Modifier.clickable {
                                scope.launch { repository.setShowRawBatteryDebug(!settings.showRawBatteryDebug) }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            headlineContent = { Text("Show raw OEM sensor values") },
                            supportingContent = { Text("Displays unnormalized EXTRA_VOLTAGE & CURRENT_NOW") },
                            trailingContent = {
                                Switch(
                                    checked = settings.showRawBatteryDebug,
                                    onCheckedChange = { scope.launch { repository.setShowRawBatteryDebug(it) } }
                                )
                            }
                        )
                        AnimatedVisibility(visible = settings.showRawBatteryDebug) {
                            Text(
                                text = "rawVoltage=${liveSnap.rawVoltage}  ·  rawCurrent=${liveSnap.rawCurrent}  ·  normalized=${liveSnap.voltageMv}mV / ${liveSnap.currentMa}mA",
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SparklineCard(
    title: String,
    values: List<Float>,
    latestLabel: String,
    color: Color
) {
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
                Text(
                    text = latestLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = color
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                val w = size.width
                val h = size.height
                drawLine(
                    color = cs.outlineVariant,
                    start = Offset(0f, h - 1f),
                    end = Offset(w, h - 1f),
                    strokeWidth = 1.dp.toPx()
                )
                if (values.size < 2) {
                    drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(w / 2f, h / 2f))
                    return@Canvas
                }
                val minV = values.minOrNull() ?: 0f
                val maxV = values.maxOrNull() ?: 1f
                val span = (maxV - minV).coerceAtLeast(0.5f)
                val padY = 6.dp.toPx()
                val usableH = (h - padY * 2f).coerceAtLeast(10f)
                val path = Path()
                values.forEachIndexed { idx, v ->
                    val x = (idx.toFloat() / (values.size - 1).coerceAtLeast(1)) * w
                    val y = h - padY - ((v - minV) / span) * usableH
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                val lastX = w
                val lastY = h - padY - ((values.last() - minV) / span) * usableH
                drawCircle(color = color, radius = 3.8.dp.toPx(), center = Offset(lastX, lastY))
            }
        }
    }
}
