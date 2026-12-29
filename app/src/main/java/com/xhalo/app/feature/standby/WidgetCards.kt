package com.xhalo.app.feature.standby

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xhalo.app.core.alarm.NextAlarmInfo
import com.xhalo.app.core.battery.BatterySnapshot
import com.xhalo.app.core.ui.AlarmGlyph
import com.xhalo.app.core.ui.BoltGlyph
import com.xhalo.app.core.ui.LocalStandByPalette
import com.xhalo.app.core.ui.PauseGlyph
import com.xhalo.app.core.ui.PlayGlyph
import com.xhalo.app.core.ui.SunGlyph
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
private fun StandByCardContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalStandByPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .background(palette.cardBg)
            .border(1.dp, palette.cardStroke, RoundedCornerShape(28.dp))
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        content()
    }
}

@Composable
fun DateWidgetCard(
    today: LocalDate,
    modifier: Modifier = Modifier
) {
    val palette = LocalStandByPalette.current
    val dayOfWeek = today.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())).uppercase(Locale.getDefault())
    val monthLabel = today.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())).uppercase(Locale.getDefault())
    val weekNum = today.get(WeekFields.ISO.weekOfWeekBasedYear())

    // Build compact month grid (Mon–Sun header + up to 6 rows)
    val firstOfMonth = today.withDayOfMonth(1)
    val leadingBlanks = (firstOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val daysInMonth = today.lengthOfMonth()
    val cells = buildList {
        repeat(leadingBlanks) { add(null) }
        for (d in 1..daysInMonth) add(d)
    }
    val rows = cells.chunked(7)

    StandByCardContainer(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = dayOfWeek,
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.7.sp
                        ),
                        color = palette.accent
                    )
                    Text(
                        text = "$monthLabel · W$weekNum",
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.1.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.mutedText
                    )
                }
                Text(
                    text = today.dayOfMonth.toString(),
                    style = TextStyle(
                        fontSize = 48.sp,
                        lineHeight = 48.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1.8).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = palette.primaryText
                )
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.cardStroke)
            )

            // Compact calendar grid — generously spaced vertically
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { wd ->
                        Text(
                            text = wd,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = palette.mutedText
                        )
                    }
                }
                rows.take(6).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 0 until 7) {
                            val d = week.getOrNull(i)
                            val isToday = d == today.dayOfMonth
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(25.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (d != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (isToday) palette.accent else palette.background.copy(alpha = 0f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = d.toString(),
                                            style = TextStyle(
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isToday) FontWeight.Black else FontWeight.Medium,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = if (isToday) palette.background else palette.secondaryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NextAlarmWidgetCard(
    alarm: NextAlarmInfo?,
    use24Hour: Boolean,
    sunriseEnabled: Boolean,
    sunriseLeadMin: Int,
    onOpenClock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStandByPalette.current

    StandByCardContainer(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AlarmGlyph(palette.accent, Modifier.size(16.dp))
                    Text(
                        text = "NEXT ALARM",
                        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
                        color = palette.accent
                    )
                }
                if (sunriseEnabled && alarm != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.accentSoft)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SunGlyph(palette.accent, Modifier.size(11.dp))
                        Text(
                            text = "${sunriseLeadMin}m glow",
                            style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                            color = palette.accent
                        )
                    }
                }
            }

            if (alarm != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = alarm.formattedTime(use24Hour),
                            style = TextStyle(
                                fontSize = 54.sp,
                                lineHeight = 54.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-2).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.primaryText,
                            maxLines = 1
                        )
                        val mer = alarm.formattedMeridiem(use24Hour)
                        if (mer.isNotEmpty()) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = mer,
                                modifier = Modifier.padding(bottom = 9.dp),
                                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                                color = palette.secondaryText
                            )
                        }
                    }
                    Text(
                        text = "${alarm.formattedDayLabel()} · ${alarm.formattedCountdown()}",
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                        color = palette.secondaryText
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "No alarm set",
                        style = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                        color = palette.primaryText
                    )
                    Text(
                        text = "Native Clock alarms appear here automatically.",
                        style = TextStyle(fontSize = 12.sp),
                        color = palette.mutedText
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.accentSoft)
                    .border(1.dp, palette.accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenClock)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (alarm != null) "Open Native Clock" else "Set an Alarm",
                    style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                    color = palette.accent
                )
                Text(
                    text = "→",
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = palette.accent
                )
            }
        }
    }
}

@Composable
fun BatteryWidgetCard(
    battery: BatterySnapshot,
    livePolling: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalStandByPalette.current
    val ringColor = if (battery.isCharging || battery.isFull) palette.mintOrAccent else palette.accent
    val animatedFraction by animateFloatAsState(
        targetValue = (battery.percent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "battArc"
    )

    StandByCardContainer(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (livePolling) "POWER · 3S" else "POWER",
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
                    color = ringColor
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ringColor.copy(alpha = 0.14f))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (battery.isCharging) {
                        BoltGlyph(ringColor, Modifier.size(11.dp))
                    }
                    Text(
                        text = battery.statusLabel,
                        style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = ringColor
                    )
                }
            }

            // Central charge gauge + %
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(modifier = Modifier.size(102.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 9.dp.toPx()
                        val pad = stroke / 2f
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(
                            color = palette.cardStroke,
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = 135f,
                            sweepAngle = 270f * animatedFraction,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${battery.percent}%",
                            style = TextStyle(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.primaryText
                        )
                        if (battery.isCharging) {
                            BoltGlyph(ringColor, Modifier.size(13.dp))
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (battery.estimatedWatts >= 0.2f) {
                            String.format(Locale.US, "%.1f W", battery.estimatedWatts)
                        } else {
                            "Standby"
                        },
                        style = TextStyle(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.primaryText
                    )
                    Text(
                        text = battery.formattedEta ?: when {
                            battery.isFull -> "Charge complete"
                            battery.isCharging && battery.estimatedWatts >= 15f -> "Fast charging"
                            battery.isCharging -> "Charging steadily"
                            battery.isPlugged -> "Connected to power"
                            else -> "Discharging"
                        },
                        style = TextStyle(fontSize = 12.sp, fontFeatureSettings = "tnum"),
                        color = palette.secondaryText
                    )
                }
            }

            // Bottom telemetry chips
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TelemetryChip(
                    label = "TEMP",
                    value = if (battery.temperatureC > 0f) String.format(Locale.US, "%.1f°C", battery.temperatureC) else "—",
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "VOLT",
                    value = if (battery.voltageMv > 0) String.format(Locale.US, "%.2fV", battery.voltageMv / 1000f) else "—",
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    label = "CURR",
                    value = if (battery.currentMa > 0) "${battery.currentMa}mA" else "—",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TelemetryChip(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalStandByPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.background.copy(alpha = 0.55f))
            .border(1.dp, palette.cardStroke, RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
            color = palette.mutedText
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
            color = palette.primaryText,
            maxLines = 1
        )
    }
}

data class TimerUiState(
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val finished: Boolean = false
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f else (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)

    val formatted: String
        get() {
            val m = remainingSeconds / 60
            val s = remainingSeconds % 60
            return String.format(Locale.US, "%02d:%02d", m, s)
        }
}

@Composable
fun TimerWidgetCard(
    timer: TimerUiState,
    onSelectPreset: (minutes: Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStandByPalette.current
    val ringProgress by animateFloatAsState(timer.progress, tween(300), label = "timerRing")
    val ringColor = if (timer.finished) palette.mintOrAccent else palette.accent

    StandByCardContainer(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (timer.finished) "TIMER DONE" else "FOCUS TIMER",
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
                    color = ringColor
                )
                Text(
                    text = "Reset",
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onReset)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = palette.mutedText
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.size(106.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 8.dp.toPx()
                        val pad = stroke / 2f
                        drawArc(
                            color = palette.cardStroke,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(stroke)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * ringProgress,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = timer.formatted,
                        style = TextStyle(
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Black,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.primaryText
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f).padding(start = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(ringColor)
                            .clickable(onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        if (timer.isRunning) {
                            PauseGlyph(palette.background, Modifier.size(22.dp))
                        } else {
                            PlayGlyph(palette.background, Modifier.size(22.dp))
                        }
                    }
                    Text(
                        text = when {
                            timer.finished -> "Tap to restart"
                            timer.isRunning -> "Running"
                            else -> "Tap to start"
                        },
                        style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                        color = palette.secondaryText
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf(5, 15, 25, 45).forEach { mins ->
                    val active = timer.totalSeconds == mins * 60
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (active) palette.accentSoft else palette.background.copy(alpha = 0.55f))
                            .border(
                                1.dp,
                                if (active) palette.accent.copy(alpha = 0.55f) else palette.cardStroke,
                                RoundedCornerShape(11.dp)
                            )
                            .clickable { onSelectPreset(mins) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${mins}m",
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (active) palette.accent else palette.secondaryText
                        )
                    }
                }
            }
        }
    }
}
