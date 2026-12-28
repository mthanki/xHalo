package com.xhalo.app.feature.standby

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xhalo.app.core.alarm.NextAlarmInfo
import com.xhalo.app.core.battery.BatterySnapshot
import com.xhalo.app.core.ui.AlarmGlyph
import com.xhalo.app.core.ui.BoltGlyph
import com.xhalo.app.core.ui.LocalStandByPalette
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun StackedClockFace(
    now: LocalDateTime,
    use24Hour: Boolean,
    showSeconds: Boolean,
    isFullScreen: Boolean,
    alarm: NextAlarmInfo?,
    modifier: Modifier = Modifier
) {
    val palette = LocalStandByPalette.current
    val hourValue = if (use24Hour) now.hour else {
        val h = now.hour % 12
        if (h == 0) 12 else h
    }
    val hourStr = hourValue.toString().padStart(2, '0')
    val minStr = now.minute.toString().padStart(2, '0')
    val secStr = now.second.toString().padStart(2, '0')
    val meridiem = if (use24Hour) "" else if (now.hour < 12) "AM" else "PM"
    val dateLine = now.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())).uppercase(Locale.getDefault())

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val w = maxWidth.value
        val h = maxHeight.value
        if (isFullScreen) {
            // Monumental edge-to-edge split stacked digits in landscape
            val digitSp = min(h * 0.56f, w * 0.34f).sp
            val lineHeightSp = digitSp * 0.84f
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = hourStr,
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Black,
                            fontSize = digitSp,
                            lineHeight = lineHeightSp,
                            letterSpacing = (-4).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.primaryText,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val colonAlpha by animateFloatAsState(
                        targetValue = if (now.second % 2 == 0) 0.92f else 0.45f,
                        animationSpec = tween(420),
                        label = "colon"
                    )
                    Box(
                        Modifier
                            .size((digitSp.value * 0.085f).dp)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = colonAlpha))
                    )
                    Spacer(Modifier.height((digitSp.value * 0.16f).dp))
                    Box(
                        Modifier
                            .size((digitSp.value * 0.085f).dp)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = colonAlpha))
                    )
                }
                Column(
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = minStr,
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Black,
                            fontSize = digitSp,
                            lineHeight = lineHeightSp,
                            letterSpacing = (-4).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.accent,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            // Subtle bottom metadata strip
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = dateLine,
                    style = TextStyle(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        letterSpacing = 1.6.sp
                    ),
                    color = palette.secondaryText
                )
                if (meridiem.isNotEmpty()) {
                    MetaDot(palette.mutedText)
                    Text(
                        text = meridiem,
                        style = TextStyle(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.4.sp
                        ),
                        color = palette.accent
                    )
                }
                if (showSeconds && !palette.isRedNight) {
                    MetaDot(palette.mutedText)
                    Text(
                        text = secStr,
                        style = TextStyle(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            letterSpacing = 1.2.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.mutedText
                    )
                }
                if (alarm != null) {
                    MetaDot(palette.mutedText)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        AlarmGlyph(color = palette.secondaryText, modifier = Modifier.size(13.dp))
                        Text(
                            text = "${alarm.formattedTime(use24Hour)} ${alarm.formattedMeridiem(use24Hour)}".trim(),
                            style = TextStyle(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.secondaryText
                        )
                    }
                }
            }
        } else {
            // Compact vertical stacked HH / MM for split view half — meridiem tucked cleanly beside digits
            val digitSp = min(h * 0.46f, w * 0.50f).sp
            val lineHeightSp = digitSp * 0.87f
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = hourStr,
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Black,
                            fontSize = digitSp,
                            lineHeight = lineHeightSp,
                            letterSpacing = (-3.5).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.primaryText,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = minStr,
                        style = TextStyle(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Black,
                            fontSize = digitSp,
                            lineHeight = lineHeightSp,
                            letterSpacing = (-3.5).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.accent,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (meridiem.isNotEmpty() || (showSeconds && !palette.isRedNight)) {
                    Column(
                        modifier = Modifier.padding(start = 8.dp),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (meridiem.isNotEmpty()) {
                            Text(
                                text = meridiem,
                                style = TextStyle(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    letterSpacing = 1.2.sp
                                ),
                                color = palette.secondaryText
                            )
                        }
                        if (showSeconds && !palette.isRedNight) {
                            Text(
                                text = secStr,
                                style = TextStyle(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = palette.mutedText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MinimalClockFace(
    now: LocalDateTime,
    use24Hour: Boolean,
    showSeconds: Boolean,
    isFullScreen: Boolean,
    alarm: NextAlarmInfo?,
    battery: BatterySnapshot,
    modifier: Modifier = Modifier
) {
    val palette = LocalStandByPalette.current
    val hourValue = if (use24Hour) now.hour else {
        val h = now.hour % 12
        if (h == 0) 12 else h
    }
    val timeMain = if (use24Hour) {
        "${hourValue.toString().padStart(2, '0')}:${now.minute.toString().padStart(2, '0')}"
    } else {
        "$hourValue:${now.minute.toString().padStart(2, '0')}"
    }
    val secStr = now.second.toString().padStart(2, '0')
    val meridiem = if (use24Hour) "" else if (now.hour < 12) "AM" else "PM"
    val dateLine = now.format(
        DateTimeFormatter.ofPattern(if (isFullScreen) "EEEE, MMMM d" else "EEE, MMM d", Locale.getDefault())
    ).uppercase(Locale.getDefault())

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val w = maxWidth.value
        val h = maxHeight.value
        val mainSp = if (isFullScreen) {
            min(h * 0.56f, w * (if (showSeconds && !palette.isRedNight) 0.21f else 0.27f)).sp
        } else {
            min(h * 0.36f, w * 0.30f).sp
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = dateLine,
                style = TextStyle(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isFullScreen) 13.sp else 11.sp,
                    letterSpacing = 2.0.sp
                ),
                color = palette.accent,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(if (isFullScreen) 6.dp else 4.dp))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center) {
                Text(
                    text = timeMain,
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Light,
                        fontSize = mainSp,
                        lineHeight = mainSp * 0.94f,
                        letterSpacing = (-3).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = palette.primaryText,
                    maxLines = 1,
                    softWrap = false
                )
                if ((showSeconds && !palette.isRedNight) || meridiem.isNotEmpty()) {
                    Column(
                        modifier = Modifier.padding(
                            start = if (isFullScreen) 10.dp else 6.dp,
                            bottom = if (isFullScreen) 24.dp else 10.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (showSeconds && !palette.isRedNight) {
                            Text(
                                text = secStr,
                                style = TextStyle(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = if (isFullScreen) (mainSp.value * 0.24f).sp else 18.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = palette.secondaryText
                            )
                        }
                        if (meridiem.isNotEmpty()) {
                            Text(
                                text = meridiem,
                                style = TextStyle(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isFullScreen) 14.sp else 11.sp,
                                    letterSpacing = 1.4.sp
                                ),
                                color = palette.mutedText
                            )
                        }
                    }
                }
            }

            if (isFullScreen) {
                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (alarm != null) {
                        StatusChip(palette.cardBg, palette.cardStroke) {
                            AlarmGlyph(palette.accent, Modifier.size(13.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${alarm.formattedTime(use24Hour)} ${alarm.formattedMeridiem(use24Hour)} · ${alarm.formattedCountdown()}".trim(),
                                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                                color = palette.secondaryText
                            )
                        }
                    }
                    StatusChip(palette.cardBg, palette.cardStroke) {
                        if (battery.isCharging) {
                            BoltGlyph(palette.mintOrAccent, Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = "${battery.percent}%${if (battery.isPlugged) " · ${battery.plugSource.label}" else ""}",
                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                            color = palette.secondaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AnalogClockFace(
    now: LocalDateTime,
    use24Hour: Boolean,
    showSeconds: Boolean,
    isFullScreen: Boolean,
    alarm: NextAlarmInfo?,
    modifier: Modifier = Modifier
) {
    val palette = LocalStandByPalette.current
    val hourAngle = ((now.hour % 12) + now.minute / 60f) * 30f
    val minuteAngle = (now.minute + now.second / 60f) * 6f
    val secondAngle = now.second * 6f

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val dialSize = (min(maxWidth.value, maxHeight.value) * if (isFullScreen) 0.86f else 0.90f).dp
        Box(
            modifier = Modifier
                .size(dialSize)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            // Subtle inner date & alarm complications tucked cleanly in the 6 o'clock and 12 o'clock quadrants
            val complicationSize = (dialSize.value * 0.049f).coerceIn(11f, 15f).sp
            Column(
                modifier = Modifier
                    .fillMaxHeight(0.60f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (alarm != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(top = (dialSize.value * 0.08f).dp)
                    ) {
                        AlarmGlyph(palette.accent, Modifier.size(12.dp))
                        Text(
                            text = alarm.formattedTime(use24Hour),
                            style = TextStyle(
                                fontSize = complicationSize,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.primaryText.copy(alpha = 0.78f)
                        )
                    }
                } else {
                    Spacer(Modifier.height(12.dp))
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = (dialSize.value * 0.06f).dp)
                ) {
                    Text(
                        text = now.format(DateTimeFormatter.ofPattern("EEE d", Locale.getDefault())).uppercase(Locale.getDefault()),
                        style = TextStyle(
                            fontSize = (dialSize.value * 0.048f).coerceIn(11f, 14f).sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.primaryText.copy(alpha = 0.78f)
                    )
                }
            }

            // Dial canvas (ticks, subtle bezel, sculpted hands)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = center
                val r = size.minDimension * 0.46f

                // Soft ambient dial backing — very low contrast for OLED safety
                drawCircle(
                    color = palette.cardBg.copy(alpha = 0.72f),
                    radius = r * 1.03f,
                    center = c
                )
                drawCircle(
                    color = palette.cardStroke,
                    radius = r * 1.03f,
                    center = c,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // 60 tick marks
                for (i in 0 until 60) {
                    val isHour = i % 5 == 0
                    val isCardinal = i % 15 == 0
                    val angleRad = Math.toRadians((i * 6 - 90).toDouble())
                    val innerR = when {
                        isCardinal -> r * 0.80f
                        isHour -> r * 0.84f
                        else -> r * 0.90f
                    }
                    val outerR = r * 0.95f
                    val tickColor = when {
                        isCardinal -> palette.primaryText
                        isHour -> palette.secondaryText
                        else -> palette.mutedText.copy(alpha = 0.65f)
                    }
                    val tickWidth = when {
                        isCardinal -> 3.2.dp.toPx()
                        isHour -> 2.1.dp.toPx()
                        else -> 1.1.dp.toPx()
                    }
                    drawLine(
                        color = tickColor,
                        start = Offset(
                            c.x + (cos(angleRad) * innerR).toFloat(),
                            c.y + (sin(angleRad) * innerR).toFloat()
                        ),
                        end = Offset(
                            c.x + (cos(angleRad) * outerR).toFloat(),
                            c.y + (sin(angleRad) * outerR).toFloat()
                        ),
                        strokeWidth = tickWidth,
                        cap = StrokeCap.Round
                    )
                }

                // Hour hand — sculpted tapered blade
                rotate(degrees = hourAngle, pivot = c) {
                    val handW = (size.minDimension * 0.026f).coerceAtLeast(4f)
                    val path = Path().apply {
                        moveTo(c.x - handW * 0.7f, c.y + r * 0.09f)
                        lineTo(c.x - handW * 0.45f, c.y - r * 0.46f)
                        lineTo(c.x, c.y - r * 0.54f)
                        lineTo(c.x + handW * 0.45f, c.y - r * 0.46f)
                        lineTo(c.x + handW * 0.7f, c.y + r * 0.09f)
                        close()
                    }
                    drawPath(path, color = palette.primaryText)
                }

                // Minute hand — long refined blade
                rotate(degrees = minuteAngle, pivot = c) {
                    val handW = (size.minDimension * 0.019f).coerceAtLeast(3f)
                    val path = Path().apply {
                        moveTo(c.x - handW * 0.65f, c.y + r * 0.12f)
                        lineTo(c.x - handW * 0.35f, c.y - r * 0.70f)
                        lineTo(c.x, c.y - r * 0.79f)
                        lineTo(c.x + handW * 0.35f, c.y - r * 0.70f)
                        lineTo(c.x + handW * 0.65f, c.y + r * 0.12f)
                        close()
                    }
                    drawPath(path, color = palette.primaryText.copy(alpha = 0.94f))
                }

                // Second hand — accent needle with counterweight (hidden in night mode if seconds off)
                if (showSeconds || !palette.isRedNight) {
                    rotate(degrees = secondAngle, pivot = c) {
                        drawLine(
                            color = palette.accent,
                            start = Offset(c.x, c.y + r * 0.18f),
                            end = Offset(c.x, c.y - r * 0.84f),
                            strokeWidth = 1.9.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Center pinion
                drawCircle(color = palette.accent, radius = 5.dp.toPx(), center = c)
                drawCircle(color = palette.background, radius = 2.dp.toPx(), center = c)
            }
        }
    }
}

@Composable
private fun MetaDot(color: Color) {
    Box(
        Modifier
            .size(3.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun StatusChip(
    bg: Color,
    stroke: Color,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}
