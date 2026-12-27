package com.sulibell.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.ui.graphics.luminance
import kotlin.math.cos
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sulibell.app.R
import com.sulibell.app.data.LessonDto
import com.sulibell.app.data.MyLessonEntry
import com.sulibell.app.data.PollDto
import com.sulibell.app.data.SupporterDto
import com.sulibell.app.domain.AdventCatalog
import com.sulibell.app.domain.BellPhase
import com.sulibell.app.domain.BellScheduleEngine
import com.sulibell.app.domain.BellSnapshot
import com.sulibell.app.ui.theme.LocalSuliBellPalette
import com.sulibell.app.ui.theme.isChristmasSeason
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.sin

private data class SnowFlakeSpec(
    val xFrac: Float,
    val yOffset: Float,
    val radiusDp: Float,
    val speed: Float,
    val driftAmp: Float,
    val phase: Float
)

@Composable
fun SuliBellBackdrop(
    phase: BellPhase,
    showSnow: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val pal = LocalSuliBellPalette.current
    val glowColor = when (phase) {
        BellPhase.LESSON -> pal.lessonAccent.copy(alpha = 0.14f)
        BellPhase.BREAK -> pal.breakAccent.copy(alpha = 0.14f)
        BellPhase.BEFORE -> pal.beforeAccent.copy(alpha = 0.12f)
        BellPhase.AFTER, BellPhase.CLOSED -> Color.Transparent
    }

    val snowFlakes = remember {
        List(26) { i ->
            SnowFlakeSpec(
                xFrac = ((i * 37 + 13) % 100) / 100f,
                yOffset = ((i * 53 + 7) % 100) / 100f,
                radiusDp = 1.6f + (i % 4) * 0.7f,
                speed = 0.55f + (i % 5) * 0.16f,
                driftAmp = 8f + (i % 3) * 6f,
                phase = i * 0.7f
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(pal.bg)
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val stepPx = 28.dp.toPx()
                    val glowBrush = if (glowColor != Color.Transparent) {
                        Brush.radialGradient(
                            colors = listOf(glowColor, Color.Transparent),
                            center = Offset(size.width * 0.28f, size.height * 0.22f),
                            radius = size.maxDimension * 0.65f
                        )
                    } else null
                    onDrawBehind {
                        var x = 0f
                        while (x < size.width) {
                            drawLine(
                                color = pal.grid,
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 1f
                            )
                            x += stepPx
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawLine(
                                color = pal.grid,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1f
                            )
                            y += stepPx
                        }
                        if (glowBrush != null) {
                            drawRect(brush = glowBrush)
                        }
                    }
                }
        )
        if (showSnow) {
            // The animated value is read only inside the draw lambda, so the
            // snowfall redraws each frame without recomposing the whole screen.
            val transition = rememberInfiniteTransition(label = "snowFall")
            val snowState = transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 12_000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "snowProgress"
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val snowTick = snowState.value
                val flakeColor = if (pal.isDark) Color.White.copy(alpha = 0.42f) else Color(0xFF94A3B8).copy(alpha = 0.45f)
                snowFlakes.forEach { flake ->
                    val yFrac = (flake.yOffset + snowTick * flake.speed) % 1f
                    val py = yFrac * size.height
                    val px = flake.xFrac * size.width + sin((snowTick * 6.283f + flake.phase).toDouble()).toFloat() * flake.driftAmp.dp.toPx()
                    drawCircle(
                        color = flakeColor,
                        radius = flake.radiusDp.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }
        }
        content()
    }
}

@Composable
fun CandyCaneProgressBar(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(9.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(pal.line)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .clip(RoundedCornerShape(999.dp))
        ) {
            val stripeW = 10.dp.toPx()
            var sx = -size.height
            var idx = 0
            while (sx < size.width + size.height) {
                val col = when (idx % 3) {
                    0 -> Color(0xFFE63946)
                    1 -> Color(0xFFF8FAFC)
                    else -> Color(0xFF2ECC71)
                }
                drawLine(
                    color = col,
                    start = Offset(sx, size.height),
                    end = Offset(sx + size.height, 0f),
                    strokeWidth = stripeW
                )
                sx += stripeW
                idx++
            }
        }
    }
}

@Composable
fun SuliBellCard(
    modifier: Modifier = Modifier,
    accentBorder: Color? = null,
    topStripeColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = LocalSuliBellPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = pal.panel,
        border = BorderStroke(1.dp, accentBorder ?: pal.line)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (topStripeColor != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .background(topStripeColor)
                )
            }
            Column(
                modifier = Modifier.padding(16.dp),
                content = content
            )
        }
    }
}

@Composable
fun SuliBellLeftAccentStrip(
    accent: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.26f))
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                content = content
            )
        }
    }
}

@Composable
fun SuliBellKeyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    accent: Color = LocalSuliBellPalette.current.brandAccent,
    content: @Composable () -> Unit
) {
    val pal = LocalSuliBellPalette.current
    val borderCol = if (selected) accent else pal.edge
    val bgCol = if (selected) accent.copy(alpha = 0.16f) else pal.keyBg
    val lipCol = if (selected) accent.copy(alpha = 0.45f) else pal.line

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(lipCol)
            .padding(bottom = 2.5.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgCol)
            .border(1.dp, borderCol, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun SuliBellPrimaryCtaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    accent: Color = LocalSuliBellPalette.current.brandAccent,
    content: (@Composable () -> Unit)? = null
) {
    val onPrimary = if (accent.luminance() > 0.42f) Color(0xFF002109) else Color.White
    val lipCol = lerp(accent, Color.Black, 0.48f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(lipCol.copy(alpha = if (enabled) 0.9f else 0.4f))
            .padding(bottom = 2.5.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = if (enabled) 1f else 0.5f))
            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (content != null) {
            content()
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = text,
                    color = onPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SuliBellSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<ImageVector?> = emptyList(),
    accent: Color = LocalSuliBellPalette.current.brandAccent
) {
    val pal = LocalSuliBellPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = pal.panel,
        border = BorderStroke(1.dp, pal.line)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                val tabIcon = icons.getOrNull(idx)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(idx) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) accent.copy(alpha = 0.15f) else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.50f)) else null
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (tabIcon != null) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = null,
                                tint = if (selected) accent else pal.muted,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = label,
                            color = if (selected) accent else pal.muted,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionTag(
    text: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text.uppercase(),
            color = pal.muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.6.sp
        )
    }
}

@Composable
fun SuliBellLogoBadge(
    size: Dp = 40.dp,
    accent: Color = LocalSuliBellPalette.current.brandAccent,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(12.dp),
        color = pal.keyBg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f))
    ) {
        Box(
            modifier = Modifier.padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.sulibell_logo),
                contentDescription = "SuliBell logó",
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun SuliBellBentoHeader(
    schoolName: String,
    dateLabel: String,
    clockText: String,
    isOffline: Boolean,
    isSyncing: Boolean,
    isHoliday: Boolean = false,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    val badgeAccent = if (isHoliday) Color(0xFF2ECC71) else pal.brandAccent
    val colonDim = (clockText.lastOrNull()?.digitToIntOrNull() ?: 0) % 2 == 1
    SuliBellCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                modifier = Modifier.weight(1f)
            ) {
                SuliBellLogoBadge(size = 40.dp, accent = badgeAccent)
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "SuliBell",
                            style = TextStyle(
                                color = pal.fg,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.3.sp,
                                shadow = if (pal.isDark) {
                                    Shadow(
                                        color = badgeAccent.copy(alpha = 0.45f),
                                        blurRadius = 12f
                                    )
                                } else null
                            )
                        )
                        if (isHoliday) {
                            Icon(
                                imageVector = Icons.Rounded.Park,
                                contentDescription = null,
                                tint = Color(0xFF2ECC71),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        if (isOffline) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = pal.beforeAccent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, pal.beforeAccent.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        tint = pal.beforeAccent,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Offline",
                                        color = pal.beforeAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = if (schoolName.isNotBlank() && !schoolName.equals("SuliBell", ignoreCase = true)) {
                            "$schoolName • $dateLabel"
                        } else {
                            dateLabel
                        },
                        color = pal.muted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !isSyncing, onClick = onRefresh),
                shape = RoundedCornerShape(12.dp),
                color = pal.keyBg,
                border = BorderStroke(1.dp, pal.line)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = pal.brandAccent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Frissítés",
                            tint = pal.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            NeonGlassClockBox(clockText = clockText, colonDim = colonDim)
        }
    }
}

@Composable
fun MiniBellStatusBar(
    snapshot: BellSnapshot,
    personalCurrent: MyLessonEntry? = null,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    val accent = when (snapshot.phase) {
        BellPhase.LESSON -> pal.lessonAccent
        BellPhase.BREAK -> pal.breakAccent
        BellPhase.BEFORE -> pal.beforeAccent
        BellPhase.AFTER, BellPhase.CLOSED -> pal.muted
    }
    val topLine = if (snapshot.phase == BellPhase.LESSON && !personalCurrent?.subject.isNullOrBlank()) {
        "${snapshot.statusTitle} • ${personalCurrent!!.subject.trim()}"
    } else {
        snapshot.statusTitle
    }
    val subLine = if (snapshot.phase == BellPhase.LESSON && !personalCurrent?.room.isNullOrBlank()) {
        "${personalCurrent!!.room.trim()} • ${snapshot.nextBellLabel}"
    } else {
        snapshot.nextBellLabel
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = pal.panel,
        border = BorderStroke(1.dp, pal.line)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(32.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = topLine,
                    color = pal.fg,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subLine,
                    color = pal.muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (snapshot.remainingSeconds > 0L) {
                val pillInk = if (pal.isDark) lerp(Color.White, accent, 0.25f) else lerp(Color.Black, accent, 0.55f)
                val pillBorder = Brush.horizontalGradient(
                    listOf(accent.copy(alpha = 0.75f), pal.breakAccent.copy(alpha = 0.65f))
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pal.keyBg.copy(alpha = 0.90f))
                        .border(1.2.dp, pillBorder, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = BellScheduleEngine.fmtCountdown(snapshot.remainingSeconds),
                        style = TextStyle(
                            color = pillInk,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.SansSerif,
                            fontFeatureSettings = "tnum",
                            shadow = Shadow(
                                color = accent.copy(alpha = if (pal.isDark) 0.85f else 0.35f),
                                blurRadius = 10f
                            )
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun NeonDigits(
    text: String,
    neonColor: Color = LocalSuliBellPalette.current.tileFg,
    fontSize: TextUnit,
    digitSlotWidth: Dp,
    colonSlotWidth: Dp,
    isSoon: Boolean = false,
    colonDim: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    val dc = if (isSoon) pal.lessonAccent else neonColor
    val coreInk = if (pal.isDark) lerp(Color.White, dc, 0.30f) else lerp(Color.Black, dc, 0.55f)
    val colonAlpha = if (colonDim) 0.42f else 0.92f

    // Pulse is applied in the draw phase (graphicsLayer) so digits don't recompose every frame.
    val soonAlpha = 1f
    val soonPulseState = if (isSoon) {
        val pulse = rememberInfiniteTransition(label = "neonSoon")
        pulse.animateFloat(
            initialValue = 1f,
            targetValue = 0.55f,
            animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
            label = "soonPulse"
        )
    } else null

    Row(
        modifier = if (soonPulseState != null) {
            modifier.graphicsLayer { alpha = soonPulseState.value }
        } else modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        text.forEachIndexed { idx, ch ->
            if (ch == ':') {
                Box(
                    modifier = Modifier.width(colonSlotWidth),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ":",
                        style = TextStyle(
                            color = dc.copy(alpha = colonAlpha),
                            fontSize = fontSize,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.SansSerif,
                            shadow = Shadow(
                                color = dc.copy(alpha = if (pal.isDark) 0.75f * colonAlpha else 0.35f * colonAlpha),
                                blurRadius = if (fontSize.value >= 30f) 18f else 10f
                            )
                        )
                    )
                }
            } else {
                Box(
                    modifier = Modifier.width(digitSlotWidth),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = ch,
                        transitionSpec = {
                            (slideInVertically(tween(220)) { -it / 4 } + fadeIn(tween(200))) togetherWith fadeOut(tween(120))
                        },
                        label = "neonDigit_$idx"
                    ) { targetChar ->
                        Text(
                            text = targetChar.toString(),
                            style = TextStyle(
                                color = coreInk.copy(alpha = soonAlpha),
                                fontSize = fontSize,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.SansSerif,
                                fontFeatureSettings = "tnum",
                                shadow = Shadow(
                                    color = dc.copy(alpha = (if (pal.isDark) 0.95f else 0.45f) * soonAlpha),
                                    blurRadius = if (fontSize.value >= 30f) 24f else 14f
                                )
                            )
                        )
                    }
                }
            }
        }
    }
}

private val NEON_HUE_STOPS = listOf(
    Color(0xFF2DE2FF),
    Color(0xFF8A5CFF),
    Color(0xFFFF3FB8),
    Color(0xFFFFB02E),
    Color(0xFF39FF7A),
    Color(0xFF2DE2FF)
)

@Composable
fun NeonGlassClockBox(
    clockText: String,
    colonDim: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    val secValue = clockText.takeLast(2).toIntOrNull() ?: 0
    val frac = (secValue % 30) / 30f
    val scaled = frac * (NEON_HUE_STOPS.size - 1)
    val seg = scaled.toInt().coerceIn(0, NEON_HUE_STOPS.size - 2)
    val dc = lerp(NEON_HUE_STOPS[seg], NEON_HUE_STOPS[seg + 1], scaled - seg)
    val borderBrush = if (pal.isDark) {
        Brush.horizontalGradient(
            listOf(
                dc.copy(alpha = 0.78f),
                Color(0xFFA855F7).copy(alpha = 0.75f)
            )
        )
    } else {
        Brush.horizontalGradient(listOf(dc.copy(alpha = 0.65f), pal.brandAccent.copy(alpha = 0.65f)))
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        if (pal.isDark) pal.keyBg.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.94f),
                        if (pal.isDark) pal.panel.copy(alpha = 0.95f) else dc.copy(alpha = 0.08f)
                    )
                )
            )
            .border(1.2.dp, borderBrush, CircleShape)
            .padding(horizontal = 20.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        NeonDigits(
            text = clockText,
            neonColor = dc,
            fontSize = 26.sp,
            digitSlotWidth = 16.dp,
            colonSlotWidth = 8.dp,
            colonDim = colonDim
        )
    }
}

@Composable
fun CircularBellRing(
    snapshot: BellSnapshot,
    personalCurrent: MyLessonEntry? = null,
    size: Dp = 286.dp,
    displayRemainingSeconds: Long? = null,
    displayProgress: Float? = null,
    displayCaption: String? = null,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    val accent = when (snapshot.phase) {
        BellPhase.LESSON -> pal.lessonAccent
        BellPhase.BREAK -> pal.breakAccent
        BellPhase.BEFORE -> pal.beforeAccent
        BellPhase.AFTER, BellPhase.CLOSED -> pal.muted
    }
    val effectiveRemaining = displayRemainingSeconds ?: snapshot.remainingSeconds
    val effectiveProgress = (displayProgress ?: snapshot.progress).coerceIn(0f, 1f)
    val ringTitle = if (snapshot.phase == BellPhase.LESSON && !personalCurrent?.subject.isNullOrBlank()) {
        personalCurrent!!.subject.trim()
    } else {
        snapshot.statusTitle
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 11.dp.toPx()
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerRadius = this.size.minDimension / 2f - 2.dp.toPx()
            val arcInset = strokePx / 2f + 15.dp.toPx()
            val arcSize = Size(this.size.width - arcInset * 2, this.size.height - arcInset * 2)
            val arcTopLeft = Offset(arcInset, arcInset)

            // 60 explicit radial ticks matching Stitch CircularBellRing
            val gradStops = pal.ledGradient.ifEmpty { listOf(accent, accent) }
            for (i in 0 until 60) {
                val frac = i / 60f
                val scaled = frac * (gradStops.size - 1).coerceAtLeast(1)
                val seg = scaled.toInt().coerceIn(0, (gradStops.size - 2).coerceAtLeast(0))
                val tickCol = if (gradStops.size >= 2) {
                    lerp(gradStops[seg], gradStops[seg + 1], scaled - seg)
                } else {
                    gradStops.first()
                }
                val isMajor = i % 5 == 0
                val tickLen = if (isMajor) 9.dp.toPx() else 5.5.dp.toPx()
                val tickStroke = if (isMajor) 2.1.dp.toPx() else 1.25.dp.toPx()
                val tickAlpha = if (isMajor) 0.78f else 0.36f
                val rad = Math.toRadians((-90.0 + i * 6.0))
                val cosA = cos(rad).toFloat()
                val sinA = sin(rad).toFloat()
                val start = Offset(
                    center.x + (outerRadius - tickLen) * cosA,
                    center.y + (outerRadius - tickLen) * sinA
                )
                val end = Offset(
                    center.x + outerRadius * cosA,
                    center.y + outerRadius * sinA
                )
                drawLine(
                    color = tickCol.copy(alpha = tickAlpha),
                    start = start,
                    end = end,
                    strokeWidth = tickStroke,
                    cap = StrokeCap.Round
                )
            }

            // Base track
            drawArc(
                color = if (pal.isDark) pal.keyBg else pal.line,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active glowing progress arc
            if (snapshot.phase == BellPhase.LESSON || snapshot.phase == BellPhase.BREAK || snapshot.phase == BellPhase.BEFORE) {
                val sweep = effectiveProgress * 360f
                if (pal.isDark) {
                    drawArc(
                        color = accent.copy(alpha = 0.26f),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx + 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = ringTitle,
                color = accent,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (snapshot.phase == BellPhase.LESSON) {
                val roomText = personalCurrent?.room?.trim().orEmpty()
                val pillText = if (roomText.isNotEmpty()) {
                    "📍 ${snapshot.statusTitle} • $roomText"
                } else {
                    snapshot.statusTitle
                }
                Surface(
                    shape = CircleShape,
                    color = pal.breakAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, pal.breakAccent.copy(alpha = 0.42f))
                ) {
                    Text(
                        text = pillText,
                        color = pal.breakAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            if (snapshot.phase == BellPhase.CLOSED || snapshot.phase == BellPhase.AFTER) {
                Text(
                    text = if (snapshot.phase == BellPhase.AFTER) "Szabadidő" else "Ma nincs tanítás",
                    color = pal.fg,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = snapshot.detailText,
                    color = pal.muted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                val countdownStr = BellScheduleEngine.fmtCountdown(effectiveRemaining)
                val isLong = effectiveRemaining >= 3600L
                NeonDigits(
                    text = countdownStr,
                    neonColor = accent,
                    fontSize = if (isLong) 34.sp else 44.sp,
                    digitSlotWidth = if (isLong) 21.dp else 27.dp,
                    colonSlotWidth = if (isLong) 10.dp else 13.dp,
                    isSoon = snapshot.isSoon && displayRemainingSeconds == null,
                    colonDim = (effectiveRemaining % 2L) == 1L
                )
                val pct = (effectiveProgress * 100).toInt().coerceIn(0, 100)
                val captionText = displayCaption ?: when {
                    snapshot.isSoon -> "Hamarosan csengetés! • $pct%"
                    snapshot.phase == BellPhase.BEFORE -> "az első csengetésig"
                    snapshot.phase == BellPhase.LESSON -> "a kicsengetésig • $pct%"
                    else -> "a becsengetésig • $pct%"
                }
                Text(
                    text = captionText,
                    color = if (snapshot.isSoon && displayCaption == null) accent else pal.muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun DayTimelineStrip(
    lessons: List<LessonDto>,
    nowSecondsOfDay: Int,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    if (lessons.isEmpty()) return
    val sorted = remember(lessons) { lessons.sortedBy { it.position } }
    val activeIdx = sorted.indexOfFirst {
        nowSecondsOfDay in BellScheduleEngine.toSec(it.startTime) until BellScheduleEngine.toSec(it.endTime)
    }
    val completedOrCurrent = if (activeIdx >= 0) activeIdx + 1 else sorted.count {
        BellScheduleEngine.toSec(it.endTime) <= nowSecondsOfDay
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MAI ÓRAREND",
                color = pal.muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Text(
                text = "$completedOrCurrent / ${sorted.size}",
                color = pal.brandAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            sorted.forEach { lesson ->
                val s = BellScheduleEngine.toSec(lesson.startTime)
                val e = BellScheduleEngine.toSec(lesson.endTime)
                when {
                    nowSecondsOfDay >= e -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(9.dp)
                                .clip(CircleShape)
                                .background(pal.brandAccent.copy(alpha = 0.82f))
                        )
                    }
                    nowSecondsOfDay in s until e -> {
                        val frac = ((nowSecondsOfDay - s).toFloat() / (e - s).coerceAtLeast(1).toFloat()).coerceIn(0.06f, 1f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(9.dp)
                                .clip(CircleShape)
                                .background(pal.keyBg)
                                .border(1.dp, pal.lessonAccent.copy(alpha = 0.65f), CircleShape)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(frac)
                                    .clip(CircleShape)
                                    .background(pal.lessonAccent)
                            )
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(9.dp)
                                .clip(CircleShape)
                                .background(pal.keyBg)
                                .border(1.dp, pal.line, CircleShape)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = BellScheduleEngine.fmtHM(sorted.first().startTime), color = pal.muted, fontSize = 11.sp)
            Text(text = "${sorted.size} tanóra", color = pal.muted, fontSize = 11.sp)
            Text(text = BellScheduleEngine.fmtHM(sorted.last().endTime), color = pal.muted, fontSize = 11.sp)
        }
    }
}

data class SuliBellNavItem(
    val label: String,
    val icon: ImageVector
)

@Composable
fun SuliBellBottomNav(
    items: List<SuliBellNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        shape = CircleShape,
        color = pal.panel.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, pal.line),
        shadowElevation = 14.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEachIndexed { idx, item ->
                val selected = idx == selectedIndex
                val isCompactNav = items.size > 5
                val pillModifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .then(
                        if (selected) {
                            Modifier
                                .background(pal.brandAccent.copy(alpha = 0.16f))
                                .border(1.dp, pal.brandAccent.copy(alpha = 0.45f), CircleShape)
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onSelect(idx) }
                    .padding(vertical = 8.dp, horizontal = if (isCompactNav) 2.dp else 4.dp)

                Column(
                    modifier = pillModifier,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (selected) pal.brandAccent else pal.muted,
                        modifier = Modifier.size(if (isCompactNav) 18.dp else 20.dp)
                    )
                    Text(
                        text = item.label,
                        color = if (selected) pal.brandAccent else pal.muted,
                        fontSize = if (isCompactNav) 9.sp else 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoleBadgesRow(
    roles: List<String>,
    vipTier: String? = null,
    modifier: Modifier = Modifier
) {
    if (roles.isEmpty() && vipTier == null) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (vipTier == "top") {
            RoleChip("👑 Top VIP", Color(0xFFFFD700))
        } else if (vipTier == "standard") {
            RoleChip("💚 VIP", Color(0xFF39FF7A))
        }
        roles.forEach { role ->
            val (label, color) = when (role.lowercase()) {
                "owner" -> "👑 Tulaj" to Color(0xFFFBBF24)
                "admin" -> "🛡️ Admin" to Color(0xFFF43F5E)
                "mod" -> "⚔️ Mod" to Color(0xFF38BDF8)
                "dj" -> "🎧 DJ" to Color(0xFF39FF7A)
                "og" -> "🔥 OG" to Color(0xFFFB923C)
                "tester" -> "🧪 Tesztelő" to Color(0xFF2DD4BF)
                else -> role to Color(0xFF9CA6CC)
            }
            RoleChip(label, color)
        }
    }
}

@Composable
private fun RoleChip(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun SupporterTickerBar(
    supporters: List<SupporterDto>,
    modifier: Modifier = Modifier
) {
    val withMessages = remember(supporters) {
        supporters.filter { !it.message.isNullOrBlank() }
    }
    if (withMessages.isEmpty()) return
    val pal = LocalSuliBellPalette.current
    var idx by remember(withMessages.size) { mutableIntStateOf(0) }

    LaunchedEffect(withMessages.size) {
        if (withMessages.size <= 1) return@LaunchedEffect
        while (true) {
            delay(8000L)
            idx = (idx + 1) % withMessages.size
        }
    }

    val current = withMessages[idx % withMessages.size]
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = pal.brandAccent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, pal.brandAccent.copy(alpha = 0.35f))
    ) {
        AnimatedContent(
            targetState = current,
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
            label = "supporterTicker"
        ) { item ->
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = if (item.isTopTier) "👑" else "💚", fontSize = 15.sp)
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = item.name,
                            color = pal.fg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!item.className.isNullOrBlank()) {
                            Text(
                                text = item.className,
                                color = pal.brandAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Text(
                        text = "„${item.message.orEmpty().trim()}”",
                        color = pal.muted,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}


@Composable
fun ActivePollCard(
    poll: PollDto,
    counts: List<Int>,
    myVote: Int?,
    onVote: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    val optColors = listOf(pal.brandAccent, pal.breakAccent, pal.beforeAccent, pal.lessonAccent)
    val total = counts.sum()
    val maxVotes = counts.maxOrNull() ?: 0

    SuliBellCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SectionTag(text = "Iskolai Szavazás", dotColor = pal.brandAccent)
            Icon(
                imageVector = Icons.Rounded.HowToVote,
                contentDescription = null,
                tint = pal.brandAccent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = poll.question,
            color = pal.fg,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            poll.options.forEachIndexed { idx, opt ->
                val accent = optColors[idx % optColors.size]
                if (myVote != null) {
                    val c = counts.getOrElse(idx) { 0 }
                    val pct = if (total > 0) ((c.toFloat() / total.toFloat()) * 100f).toInt() else 0
                    val isLeader = c == maxVotes && maxVotes > 0
                    val isMine = myVote == idx
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(RoundedCornerShape(12.dp))
                            .background(pal.keyBg)
                            .border(
                                width = if (isMine || isLeader) 1.3.dp else 1.dp,
                                color = if (isMine) accent else if (isLeader) accent.copy(alpha = 0.55f) else pal.line,
                                shape = RoundedCornerShape(12.dp)
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                                .background(accent.copy(alpha = if (isLeader) 0.20f else 0.14f))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isMine) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = opt,
                                    color = pal.fg,
                                    fontSize = 13.sp,
                                    fontWeight = if (isMine || isLeader) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                            Text(
                                text = "$pct%",
                                color = accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                } else {
                    SuliBellKeyButton(
                        onClick = { onVote(idx) },
                        accent = accent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = opt,
                            color = pal.fg,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        if (myVote != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "$total szavazat • Köszönjük a voksod!",
                color = pal.muted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun SchoolVibeCard(
    todayDate: LocalDate,
    isHolidayTheme: Boolean,
    counts: Map<String, Int>,
    onSendVibe: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    val haptic = LocalHapticFeedback.current
    val festive = isHolidayTheme || isChristmasSeason(todayDate)
    val vibes = if (festive) AdventCatalog.CHRISTMAS_VIBES else AdventCatalog.STANDARD_VIBES
    val totalVibes = counts.values.sum()

    SuliBellCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SectionTag(
                text = if (festive) "Ünnepi Suli-hangulat" else "Napi Suli-hangulat",
                dotColor = pal.lessonAccent
            )
            Text(
                text = "$totalVibes reakció",
                color = pal.muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            vibes.chunked(2).forEach { rowVibes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowVibes.forEach { item ->
                        val count = counts[item.id] ?: 0
                        SuliBellKeyButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSendVibe(item.id)
                            },
                            accent = item.color,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(text = item.emoji, fontSize = 15.sp)
                                    Text(
                                        text = item.label,
                                        color = pal.fg,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "($count)",
                                    color = item.color,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (rowVibes.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
