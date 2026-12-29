package com.xhalo.app.feature.standby

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xhalo.app.core.alarm.NextAlarmInfo
import com.xhalo.app.core.battery.BatterySnapshot
import com.xhalo.app.core.data.ClockFace
import com.xhalo.app.core.data.IdleStyle
import com.xhalo.app.core.data.WidgetCardType
import com.xhalo.app.core.data.XHaloSettings
import com.xhalo.app.core.ui.ClockFacesGlyph
import com.xhalo.app.core.ui.CloseGlyph
import com.xhalo.app.core.ui.DimEyeGlyph
import com.xhalo.app.core.ui.LocalStandByPalette
import com.xhalo.app.core.ui.MoonGlyph
import com.xhalo.app.core.ui.NormalStandByPalette
import com.xhalo.app.core.ui.RedNightStandByPalette
import com.xhalo.app.core.ui.SlidersGlyph
import com.xhalo.app.core.ui.StandByPalette
import com.xhalo.app.core.ui.SunGlyph
import com.xhalo.app.core.ui.TapWaveGlyph
import com.xhalo.app.core.ui.XHaloColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StandByScreen(
    settings: XHaloSettings,
    alarm: NextAlarmInfo?,
    battery: BatterySnapshot,
    isRedNight: Boolean,
    isBlackedOut: Boolean,
    lastWakeByTapToken: Int,
    sunrisePreview: Boolean,
    onSelectDefaultFace: (ClockFace) -> Unit,
    onUserInteraction: () -> Unit,
    onWakeFromBlackout: () -> Unit,
    onForceBlackout: () -> Unit,
    onToggleNightOverride: () -> Unit,
    onToggleSunrisePreview: () -> Unit,
    onOpenNativeAlarm: () -> Unit,
    onOpenSettings: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()

    // Live 1s clock ticker
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            val delayMs = 1000L - (System.currentTimeMillis() % 1000L)
            delay(delayMs.coerceIn(50L, 1000L))
        }
    }

    // Focus timer state (lives while StandBy is open)
    var timerState by remember { mutableStateOf(TimerUiState()) }
    LaunchedEffect(timerState.isRunning) {
        if (timerState.isRunning) {
            while (timerState.isRunning && timerState.remainingSeconds > 0) {
                delay(1000L)
                timerState = timerState.let { cur ->
                    if (!cur.isRunning) cur
                    else {
                        val next = (cur.remainingSeconds - 1).coerceAtLeast(0)
                        cur.copy(remainingSeconds = next, isRunning = next > 0, finished = next == 0)
                    }
                }
            }
        }
    }

    // Auto-hiding HUD controls
    var hudVisible by remember { mutableStateOf(false) }
    var hudBump by remember { mutableIntStateOf(0) }
    LaunchedEffect(hudVisible, hudBump, isBlackedOut) {
        if (isBlackedOut) {
            hudVisible = false
        } else if (hudVisible) {
            delay(5_000L)
            hudVisible = false
        }
    }

    // Gentle "Tap wake" confirmation pill
    var showTapWakeHint by remember { mutableStateOf(false) }
    LaunchedEffect(lastWakeByTapToken) {
        if (lastWakeByTapToken > 0) {
            showTapWakeHint = true
            delay(1_800L)
            showTapWakeHint = false
        }
    }

    // OLED burn-in pixel shift (subtle ±9 px Lissajous orbit every 65s)
    var shiftTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(settings.pixelShiftEnabled) {
        if (settings.pixelShiftEnabled) {
            while (true) {
                delay(65_000L)
                shiftTick++
            }
        }
    }
    val shiftX by animateFloatAsState(
        targetValue = if (settings.pixelShiftEnabled) (sin(shiftTick * 0.9) * 9.0).toFloat() else 0f,
        animationSpec = tween(2_200),
        label = "shiftX"
    )
    val shiftY by animateFloatAsState(
        targetValue = if (settings.pixelShiftEnabled) (cos(shiftTick * 1.3) * 7.0).toFloat() else 0f,
        animationSpec = tween(2_200),
        label = "shiftY"
    )

    // Smoothly cross-fade between normal & low-blue-light red night palette
    val targetPalette = if (isRedNight) RedNightStandByPalette else NormalStandByPalette
    val animatedPalette = StandByPalette(
        background = Color.Black,
        cardBg = animateColorAsState(targetPalette.cardBg, tween(650), label = "cardBg").value,
        cardStroke = animateColorAsState(targetPalette.cardStroke, tween(650), label = "cardStroke").value,
        primaryText = animateColorAsState(targetPalette.primaryText, tween(650), label = "primary").value,
        secondaryText = animateColorAsState(targetPalette.secondaryText, tween(650), label = "secondary").value,
        mutedText = animateColorAsState(targetPalette.mutedText, tween(650), label = "muted").value,
        accent = animateColorAsState(targetPalette.accent, tween(650), label = "accent").value,
        accentSoft = animateColorAsState(targetPalette.accentSoft, tween(650), label = "accentSoft").value,
        mintOrAccent = animateColorAsState(targetPalette.mintOrAccent, tween(650), label = "mint").value,
        isRedNight = isRedNight
    )

    // Sunrise Wake-Up Glow progress (real alarm proximity or live preview)
    val realSunrise = if (settings.sunriseGlowEnabled && alarm != null) {
        alarm.sunriseProgress(System.currentTimeMillis(), settings.sunriseLeadMinutes)
    } else 0f
    val sunriseAlpha by animateFloatAsState(
        targetValue = if (sunrisePreview) 0.72f else realSunrise * 0.72f,
        animationSpec = tween(1_200),
        label = "sunriseAlpha"
    )

    // Idle blackout / dim fade alpha — scales smoothly with configurable idleBrightness in Dimmed mode
    val targetIdleOverlay = if (settings.idleStyle == IdleStyle.BLACKOUT) {
        1.0f
    } else {
        val norm = ((settings.idleBrightness - 0.01f) / 0.39f).coerceIn(0f, 1f)
        (0.86f - norm * 0.56f).coerceIn(0.28f, 0.88f)
    }
    val blackoutAlpha by animateFloatAsState(
        targetValue = if (isBlackedOut) targetIdleOverlay else 0f,
        animationSpec = tween(if (isBlackedOut) 650 else 320),
        label = "blackout"
    )

    val faces = ClockFace.entries
    val cards = settings.activeOrderedCards
    val hPagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
    val clockPagerState = rememberPagerState(
        initialPage = faces.indexOf(settings.defaultFace).coerceAtLeast(0),
        pageCount = { faces.size }
    )
    val vPagerState = rememberPagerState(initialPage = 0, pageCount = { cards.size })

    // Persist user's vertically swiped clock face automatically!
    LaunchedEffect(clockPagerState.settledPage) {
        val chosen = faces[clockPagerState.settledPage]
        if (chosen != settings.defaultFace) {
            onSelectDefaultFace(chosen)
        }
    }

    CompositionLocalProvider(LocalStandByPalette provides animatedPalette) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(isBlackedOut) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.pressed }) {
                                if (!isBlackedOut) onUserInteraction()
                            }
                        }
                    }
                }
        ) {
            // Optional warm sunrise radial glow behind clock
            if (sunriseAlpha > 0.01f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    XHaloColors.SunriseGold.copy(alpha = sunriseAlpha * 0.58f),
                                    XHaloColors.SunriseCoral.copy(alpha = sunriseAlpha * 0.34f),
                                    Color.Black
                                ),
                                radius = 920f
                            )
                        )
                )
            }

            // Main StandBy content with safe cutout padding + subtle OLED pixel shift
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .displayCutoutPadding()
                    .graphicsLayer {
                        translationX = shiftX
                        translationY = shiftY
                    }
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) {
                        onUserInteraction()
                        hudVisible = !hudVisible
                        hudBump++
                    }
            ) {
                HorizontalPager(
                    state = hPagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    when (page) {
                        0 -> {
                            // Split View: Left = Vertically swipeable Clock Faces, Right = Vertically swipeable Widget Cards
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 26.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Left half: Vertical dot rail + vertical ClockFace pager
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        repeat(faces.size) { i ->
                                            val selected = clockPagerState.currentPage == i
                                            Box(
                                                Modifier
                                                    .size(width = 4.dp, height = if (selected) 16.dp else 4.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (selected) animatedPalette.accent
                                                        else animatedPalette.mutedText.copy(alpha = 0.45f)
                                                    )
                                            )
                                        }
                                    }

                                    VerticalPager(
                                        state = clockPagerState,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        pageSpacing = 14.dp
                                    ) { faceIdx ->
                                        when (faces[faceIdx]) {
                                            ClockFace.STACKED -> StackedClockFace(
                                                now = now,
                                                use24Hour = settings.use24Hour,
                                                showSeconds = settings.showSeconds,
                                                isFullScreen = false,
                                                alarm = if (settings.showNextAlarmBadge) alarm else null,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            ClockFace.MINIMAL -> MinimalClockFace(
                                                now = now,
                                                use24Hour = settings.use24Hour,
                                                showSeconds = settings.showSeconds,
                                                isFullScreen = false,
                                                alarm = if (settings.showNextAlarmBadge) alarm else null,
                                                battery = battery,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            ClockFace.ANALOG -> AnalogClockFace(
                                                now = now,
                                                use24Hour = settings.use24Hour,
                                                showSeconds = settings.showSeconds,
                                                isFullScreen = false,
                                                alarm = if (settings.showNextAlarmBadge) alarm else null,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }

                                // Right half: Vertical widget cards + dot rail outside card edge
                                Row(
                                    modifier = Modifier
                                        .weight(1.06f)
                                        .fillMaxHeight(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    VerticalPager(
                                        state = vPagerState,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        pageSpacing = 12.dp
                                    ) { cardIdx ->
                                        when (cards[cardIdx]) {
                                            WidgetCardType.DATE -> DateWidgetCard(today = now.toLocalDate())
                                            WidgetCardType.ALARM -> NextAlarmWidgetCard(
                                                alarm = alarm,
                                                use24Hour = settings.use24Hour,
                                                sunriseEnabled = settings.sunriseGlowEnabled,
                                                sunriseLeadMin = settings.sunriseLeadMinutes,
                                                onOpenClock = {
                                                    onUserInteraction()
                                                    onOpenNativeAlarm()
                                                }
                                            )
                                            WidgetCardType.BATTERY -> BatteryWidgetCard(
                                                battery = battery,
                                                livePolling = settings.standByLiveBatteryPoll
                                            )
                                            WidgetCardType.TIMER -> TimerWidgetCard(
                                                timer = timerState,
                                                onSelectPreset = { mins ->
                                                    onUserInteraction()
                                                    timerState = TimerUiState(
                                                        totalSeconds = mins * 60,
                                                        remainingSeconds = mins * 60,
                                                        isRunning = false,
                                                        finished = false
                                                    )
                                                },
                                                onTogglePlayPause = {
                                                    onUserInteraction()
                                                    timerState = when {
                                                        timerState.finished -> timerState.copy(
                                                            remainingSeconds = timerState.totalSeconds,
                                                            isRunning = true,
                                                            finished = false
                                                        )
                                                        else -> timerState.copy(isRunning = !timerState.isRunning)
                                                    }
                                                },
                                                onReset = {
                                                    onUserInteraction()
                                                    timerState = timerState.copy(
                                                        remainingSeconds = timerState.totalSeconds,
                                                        isRunning = false,
                                                        finished = false
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    if (cards.size > 1) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            repeat(cards.size) { i ->
                                                val selected = vPagerState.currentPage == i
                                                Box(
                                                    Modifier
                                                        .size(width = 4.dp, height = if (selected) 16.dp else 4.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (selected) animatedPalette.accent
                                                            else animatedPalette.mutedText.copy(alpha = 0.45f)
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> StackedClockFace(
                            now = now,
                            use24Hour = settings.use24Hour,
                            showSeconds = settings.showSeconds,
                            isFullScreen = true,
                            alarm = if (settings.showNextAlarmBadge) alarm else null,
                            modifier = Modifier.fillMaxSize().padding(vertical = 18.dp)
                        )

                        2 -> MinimalClockFace(
                            now = now,
                            use24Hour = settings.use24Hour,
                            showSeconds = settings.showSeconds,
                            isFullScreen = true,
                            alarm = if (settings.showNextAlarmBadge) alarm else null,
                            battery = battery,
                            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 18.dp)
                        )

                        else -> AnalogClockFace(
                            now = now,
                            use24Hour = settings.use24Hour,
                            showSeconds = settings.showSeconds,
                            isFullScreen = true,
                            alarm = if (settings.showNextAlarmBadge) alarm else null,
                            modifier = Modifier.fillMaxSize().padding(vertical = 14.dp)
                        )
                    }
                }

                // Bottom horizontal page indicator dots
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { i ->
                        val active = hPagerState.currentPage == i
                        Box(
                            Modifier
                                .size(width = if (active) 18.dp else 5.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) animatedPalette.accent.copy(alpha = 0.85f)
                                    else animatedPalette.mutedText.copy(alpha = 0.35f)
                                )
                        )
                    }
                }

                // Subtle tap-table-to-wake confirmation chip
                AnimatedVisibility(
                    visible = showTapWakeHint && !isBlackedOut,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(550)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 18.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(animatedPalette.cardBg.copy(alpha = 0.9f))
                            .border(1.dp, animatedPalette.accent.copy(alpha = 0.4f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TapWaveGlyph(animatedPalette.accent, Modifier.size(14.dp))
                        Text(
                            text = "Tap wake",
                            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                            color = animatedPalette.primaryText
                        )
                    }
                }

                // Spacious top quick-controls bar: large 48dp perfect circle buttons (easy to tap in the dark!)
                AnimatedVisibility(
                    visible = hudVisible && !isBlackedOut,
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(280)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF141821))
                            .border(1.dp, Color(0x40FFFFFF), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HudCircleButton(onClick = onExit) {
                            CloseGlyph(XHaloColors.InkPrimary, Modifier.size(22.dp))
                        }
                        if (hPagerState.currentPage == 0) {
                            HudCircleButton(onClick = {
                                hudBump++
                                onUserInteraction()
                                val nextIdx = (clockPagerState.currentPage + 1) % faces.size
                                scope.launch { clockPagerState.animateScrollToPage(nextIdx) }
                            }) {
                                ClockFacesGlyph(XHaloColors.Amber, Modifier.size(22.dp))
                            }
                        }
                        HudCircleButton(
                            highlighted = isRedNight,
                            highlightColor = Color(0x44FF3B2F),
                            onClick = {
                                hudBump++
                                onUserInteraction()
                                onToggleNightOverride()
                            }
                        ) {
                            MoonGlyph(
                                if (isRedNight) XHaloColors.Ruby else XHaloColors.InkPrimary,
                                Modifier.size(22.dp)
                            )
                        }
                        HudCircleButton(
                            highlighted = sunrisePreview,
                            highlightColor = Color(0x44FFB05A),
                            onClick = {
                                hudBump++
                                onUserInteraction()
                                onToggleSunrisePreview()
                            }
                        ) {
                            SunGlyph(
                                if (sunrisePreview) XHaloColors.SunriseGold else XHaloColors.InkPrimary,
                                Modifier.size(22.dp)
                            )
                        }
                        HudCircleButton(onClick = {
                            hudVisible = false
                            onForceBlackout()
                        }) {
                            DimEyeGlyph(XHaloColors.InkPrimary, Modifier.size(22.dp))
                        }
                        HudCircleButton(onClick = {
                            hudVisible = false
                            onOpenSettings()
                        }) {
                            SlidersGlyph(XHaloColors.InkPrimary, Modifier.size(22.dp))
                        }
                    }
                }
            }

            // Idle blackout / dim overlay — swallows first tap to brighten/wake cleanly without clicking cards underneath
            if (blackoutAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = blackoutAlpha))
                        .then(
                            if (isBlackedOut && settings.screenTapToWake) {
                                Modifier.clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() },
                                    onClick = onWakeFromBlackout
                                )
                            } else {
                                Modifier
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun HudCircleButton(
    highlighted: Boolean = false,
    highlightColor: Color = Color(0x38FF8A3D),
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (highlighted) highlightColor else Color(0x1EFFFFFF))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
