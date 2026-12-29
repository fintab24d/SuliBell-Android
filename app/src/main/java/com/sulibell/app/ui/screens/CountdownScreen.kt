package com.sulibell.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.sulibell.app.BuildConfig
import com.sulibell.app.data.AnnouncementItem
import com.sulibell.app.data.CountdownDto
import com.sulibell.app.data.SuliBellThemeId
import com.sulibell.app.domain.AdventCatalog
import com.sulibell.app.domain.AdventDoorItem
import com.sulibell.app.domain.AnnouncementMerger
import com.sulibell.app.domain.BellPhase
import com.sulibell.app.domain.BellScheduleEngine
import com.sulibell.app.ui.LiveTickerState
import com.sulibell.app.ui.MainUiState
import com.sulibell.app.ui.components.ActivePollCard
import com.sulibell.app.ui.components.CandyCaneProgressBar
import com.sulibell.app.ui.components.CircularBellRing
import com.sulibell.app.ui.components.DayTimelineStrip
import com.sulibell.app.ui.components.HexCicaMascot
import com.sulibell.app.ui.components.HexMood
import com.sulibell.app.ui.components.SchoolVibeCard
import com.sulibell.app.ui.components.SectionTag
import com.sulibell.app.ui.components.SuliBellBentoHeader
import com.sulibell.app.ui.components.SuliBellCard
import com.sulibell.app.ui.components.SuliBellKeyButton
import com.sulibell.app.ui.components.SuliBellLeftAccentStrip
import com.sulibell.app.ui.components.SupporterTickerBar
import com.sulibell.app.ui.theme.LocalSuliBellPalette
import com.sulibell.app.ui.theme.isAdventCalendarSeason
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private data class UpcomingBellPoint(
    val secOfDay: Int,
    val title: String
)

@Composable
fun CountdownScreen(
    state: MainUiState,
    tickerState: State<LiveTickerState>,
    onRefresh: () -> Unit,
    onVotePoll: (String, Int) -> Unit,
    onSendVibe: (String) -> Unit,
    onOpenAdventDoor: (Int) -> Unit,
    onApplyTheme: (SuliBellThemeId) -> Unit,
    onResetScheduleOverride: () -> Unit,
    onOpenCommunityTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val bannerPrefs = remember(context) {
        context.getSharedPreferences("sulibell_banner_prefs", android.content.Context.MODE_PRIVATE)
    }
    var dismissedBannerText by remember {
        mutableStateOf(bannerPrefs.getString("dismissed_info_banner", "").orEmpty())
    }
    val huLocale = remember { Locale.forLanguageTag("hu-HU") }
    val zone = remember(state.bundle) { BellScheduleEngine.zoneId(state.bundle) }
    val dateLabel = remember(state.todayDate) {
        state.todayDate.format(DateTimeFormatter.ofPattern("MMMM d., EEEE", huLocale))
            .replaceFirstChar { it.titlecase(huLocale) }
    }
    var countdownTargetMode by rememberSaveable { mutableIntStateOf(0) } // 0=Csengőig, 1=Köv. szünet, 2=Mai nap vége

    val weekdayMap = state.session.mySchedule[state.todayDate.dayOfWeek.value.toString()].orEmpty()
    val personalCurrent = state.snapshot.currentLesson?.let { weekdayMap[it.position.toString()] }

    val todaySchedule = remember(state.todayDate, state.bundle, state.prefs) {
        BellScheduleEngine.resolveScheduleForDate(
            date = state.todayDate,
            bundle = state.bundle,
            prefs = state.prefs
        )
    }
    val sortedLessons = remember(todaySchedule, state.todayDate, state.session.mySchedule) {
        val raw = todaySchedule?.lessons?.sortedBy { it.position }.orEmpty()
        BellScheduleEngine.onlyMyLessons(raw, state.todayDate.dayOfWeek.value, state.session.mySchedule)
    }
    val dayChanges = remember(state.bundle.changes, state.todayDate) {
        val iso = state.todayDate.toString()
        state.bundle.changes.filter { it.day == iso }
    }
    val activeLessons = remember(sortedLessons, dayChanges, weekdayMap) {
        val maxPos = sortedLessons.maxOfOrNull { it.position } ?: 0
        sortedLessons.filter { l ->
            !BellScheduleEngine.isLessonCancelled(l, dayChanges, weekdayMap[l.position.toString()], maxPos)
        }
    }

    val upcomingBellPoints = remember(activeLessons, state.nowSecondsOfDay, weekdayMap) {
        activeLessons.flatMap { l ->
            val customSubj = weekdayMap[l.position.toString()]?.subject?.trim().orEmpty()
            val lbl = if (customSubj.isNotEmpty()) "$customSubj (${l.label})" else l.label
            listOf(
                UpcomingBellPoint(BellScheduleEngine.toSec(l.startTime), "$lbl kezdete"),
                UpcomingBellPoint(BellScheduleEngine.toSec(l.endTime), "$lbl vége")
            )
        }
            .filter { it.secOfDay > state.nowSecondsOfDay }
            .sortedBy { it.secOfDay }
            .take(4)
    }

    val todayMenu = remember(state.todayDate, state.bundle.menus) {
        val iso = state.todayDate.toString()
        state.bundle.menus.firstOrNull { it.day == iso }
    }
    val upcomingCountdowns = remember(state.bundle.countdowns, state.todayDate) {
        val iso = state.todayDate.toString()
        state.bundle.countdowns
            .filter { it.targetDate >= iso }
            .sortedBy { it.targetDate }
            .take(6)
    }

    val yearProgress = remember(state.bundle.settings.yearStart, state.bundle.settings.yearEnd, state.todayDate) {
        val ys = state.bundle.settings.yearStart
        val ye = state.bundle.settings.yearEnd
        if (ys.isNullOrBlank() || ye.isNullOrBlank()) null
        else runCatching {
            val dStart = LocalDate.parse(ys)
            val dEnd = LocalDate.parse(ye)
            val total = ChronoUnit.DAYS.between(dStart, dEnd).coerceAtLeast(1)
            val done = ChronoUnit.DAYS.between(dStart, state.todayDate).coerceIn(0, total)
            val pct = ((done.toFloat() / total.toFloat()) * 100f).toInt().coerceIn(0, 100)
            val leftDays = BellScheduleEngine.schoolDaysBetween(state.todayDate, dEnd, state.bundle)
            pct to leftDays
        }.getOrNull()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Bento Header (.bento-hdr) with real SuliBell logo & live HH:MM neon clock
        item {
            val ticker = tickerState.value
            SuliBellBentoHeader(
                schoolName = state.bundle.schoolName,
                dateLabel = dateLabel,
                clockText = ticker.clockText,
                isOffline = state.isOffline || state.bundle.isFromCacheOnly,
                isSyncing = state.isSyncing,
                isHoliday = state.effectiveThemeId.isHoliday,
                onRefresh = onRefresh
            )
        }

        if (state.isOffline) {
            item {
                val lastSyncHm = remember(state.bundle.lastSyncedAtMillis, zone) {
                    if (state.bundle.lastSyncedAtMillis <= 0L) null
                    else Instant.ofEpochMilli(state.bundle.lastSyncedAtMillis)
                        .atZone(zone)
                        .toLocalTime()
                        .format(DateTimeFormatter.ofPattern("HH:mm"))
                }
                SuliBellCard(accentBorder = pal.beforeAccent.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HexCicaMascot(mood = HexMood.THINK, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Offline mód — helyi gyorsítótárból fut",
                                color = pal.beforeAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (lastSyncHm != null) "Utolsó frissítés: $lastSyncHm" else "Alapértelmezett órarend aktív",
                                color = pal.muted,
                                fontSize = 11.sp
                            )
                        }
                        SuliBellKeyButton(onClick = onRefresh, accent = pal.beforeAccent) {
                            Text("Újra", color = pal.beforeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (state.prefs.scheduleOverrideMode != "auto") {
            item {
                val modeTitle = when (state.prefs.scheduleOverrideMode) {
                    "short_35" -> "Rövidített csengetési rend (35 p)"
                    "custom" -> "Egyedi csengetési rend (${state.prefs.customLessonMinutes}p / ${state.prefs.customBreakMinutes}p)"
                    else -> todaySchedule?.name?.ifBlank { "Egyéni rend" } ?: "Egyéni rend"
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = pal.breakAccent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, pal.breakAccent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "⏱️ Aktív rend: $modeTitle",
                            color = pal.breakAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Vissza: Auto",
                            color = pal.brandAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.clickable(onClick = onResetScheduleOverride)
                        )
                    }
                }
            }
        }

        if (state.maintState?.main == true) {
            item {
                SuliBellCard(accentBorder = pal.beforeAccent) {
                    SectionTag(text = "Karbantartás", dotColor = pal.beforeAccent)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = state.maintState.text,
                        color = pal.fg,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 2. Urgent admin alert banner (.alertbox style)
        if (state.bundle.settings.alertActive && state.bundle.settings.alertText.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = pal.beforeAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.8.dp, pal.beforeAccent)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = pal.beforeAccent
                        )
                        Text(
                            text = state.bundle.settings.alertText,
                            color = pal.fg,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 2b. Remote App Banner / Update Prompt (__APP_CONFIG__:)
        val appCfg = state.remoteAppConfig
        val hasUpdate = appCfg.status == "live" &&
            AnnouncementMerger.isVersionOlder(BuildConfig.VERSION_NAME, appCfg.latestVersion)
        val isBannerUpdateNotice = AnnouncementMerger.isUpdateRelatedBannerText(appCfg.inAppBannerText)
        val showInfoBanner = appCfg.inAppBannerEnabled &&
            appCfg.inAppBannerText.isNotBlank() &&
            !isBannerUpdateNotice &&
            dismissedBannerText != appCfg.inAppBannerText
        if (hasUpdate || showInfoBanner) {
            item {
                val accent = if (hasUpdate && appCfg.forceUpdate) pal.lessonAccent else pal.breakAccent
                SuliBellCard(accentBorder = accent.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SectionTag(
                            text = if (hasUpdate) "Frissítés elérhető (v${appCfg.latestVersion})" else "Alkalmazás információ",
                            dotColor = accent
                        )
                        if (!hasUpdate && showInfoBanner) {
                            Text(
                                text = "✕",
                                color = pal.muted,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        dismissedBannerText = appCfg.inAppBannerText
                                        bannerPrefs.edit()
                                            .putString("dismissed_info_banner", appCfg.inAppBannerText)
                                            .apply()
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (appCfg.inAppBannerEnabled && appCfg.inAppBannerText.isNotBlank() && (hasUpdate || showInfoBanner)) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = appCfg.inAppBannerText,
                            color = pal.fg,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (hasUpdate) {
                        if (appCfg.releaseNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = appCfg.releaseNotes,
                                color = pal.muted,
                                fontSize = 13.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        val downloadUrl = if (appCfg.apkUrl.startsWith("https://")) {
                            appCfg.apkUrl
                        } else {
                            "https://github.com/fintab24d/SuliBell-Android/releases/latest"
                        }
                        SuliBellKeyButton(
                            onClick = { runCatching { uriHandler.openUri(downloadUrl) } },
                            accent = accent
                        ) {
                            Text(
                                text = "Letöltés (v${appCfg.latestVersion})",
                                color = accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 3. Hero Countdown Card (.now + .next + .strip + .stats)
        item {
            val ticker = tickerState.value
            val liveSnap = ticker.snapshot
            val liveSecs = ticker.nowSecondsOfDay
            val livePersonal = liveSnap.currentLesson?.let { weekdayMap[it.position.toString()] }
            val phaseColor = when (liveSnap.phase) {
                BellPhase.LESSON -> pal.lessonAccent
                BellPhase.BREAK -> pal.breakAccent
                BellPhase.BEFORE -> pal.beforeAccent
                else -> pal.muted
            }
            val heroBorder = when {
                state.effectiveThemeId.isHoliday && state.prefs.santaFrameEnabled -> Color(0xFFFFD166).copy(alpha = 0.72f)
                liveSnap.phase == BellPhase.LESSON -> pal.lessonAccent.copy(alpha = 0.45f)
                liveSnap.phase == BellPhase.BREAK -> pal.breakAccent.copy(alpha = 0.45f)
                liveSnap.phase == BellPhase.BEFORE -> pal.beforeAccent.copy(alpha = 0.42f)
                else -> pal.line
            }
            SuliBellCard(accentBorder = heroBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SectionTag(text = "Most", dotColor = phaseColor)
                    liveSnap.currentLesson?.let { cur ->
                        Text(
                            text = "${BellScheduleEngine.fmtHM(cur.startTime)} – ${BellScheduleEngine.fmtHM(cur.endTime)}",
                            color = pal.muted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                // Compute optional Countdown Target Switcher display (0=Csengőig, 1=Köv. szünet, 2=Mai nap vége)
                var overrideRem: Long? = null
                var overrideProg: Float? = null
                var overrideCaption: String? = null
                if ((liveSnap.phase == BellPhase.LESSON || liveSnap.phase == BellPhase.BREAK) && activeLessons.isNotEmpty()) {
                    when (countdownTargetMode) {
                        1 -> {
                            val nextBreakIdx = activeLessons.indexOfFirst { BellScheduleEngine.toSec(it.endTime) > liveSecs }
                            if (nextBreakIdx >= 0 && nextBreakIdx + 1 < activeLessons.size) {
                                val breakStart = BellScheduleEngine.toSec(activeLessons[nextBreakIdx].endTime)
                                val breakEnd = BellScheduleEngine.toSec(activeLessons[nextBreakIdx + 1].startTime)
                                val breakMins = ((breakEnd - breakStart) / 60).coerceAtLeast(1)
                                overrideRem = (breakStart - liveSecs).toLong().coerceAtLeast(0L)
                                val spanStart = if (liveSnap.phase == BellPhase.LESSON) {
                                    BellScheduleEngine.toSec(activeLessons[nextBreakIdx].startTime)
                                } else {
                                    liveSnap.currentLesson?.let { BellScheduleEngine.toSec(it.endTime) } ?: (breakStart - 45 * 60)
                                }
                                val span = (breakStart - spanStart).coerceAtLeast(1)
                                overrideProg = ((liveSecs - spanStart).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                                val kind = if (breakMins >= 20) "ebédszünetig" else if (breakMins >= 15) "nagyszünetig" else "szünetig"
                                overrideCaption = "a $breakMins perces $kind • ${(overrideProg * 100).toInt()}%"
                            } else {
                                overrideRem = 0L
                                overrideProg = 1f
                                overrideCaption = "Nincs több szünet ma"
                            }
                        }
                        2 -> {
                            val firstStart = BellScheduleEngine.toSec(activeLessons.first().startTime)
                            val lastEnd = BellScheduleEngine.toSec(activeLessons.last().endTime)
                            val rem = (lastEnd - liveSecs).toLong().coerceAtLeast(0L)
                            val daySpan = (lastEnd - firstStart).coerceAtLeast(1)
                            val prog = ((liveSecs - firstStart).toFloat() / daySpan.toFloat()).coerceIn(0f, 1f)
                            overrideRem = rem
                            overrideProg = prog
                            overrideCaption = "a mai tanítás végéig • ${(prog * 100).toInt()}%"
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularBellRing(
                        snapshot = liveSnap,
                        personalCurrent = livePersonal,
                        displayRemainingSeconds = overrideRem,
                        displayProgress = overrideProg,
                        displayCaption = overrideCaption
                    )
                }

                if (liveSnap.phase == BellPhase.LESSON || liveSnap.phase == BellPhase.BREAK) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val modes = listOf("Csengőig", "Köv. szünet", "Mai nap vége")
                        modes.forEachIndexed { idx, label ->
                            val selected = countdownTargetMode == idx
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .clickable { countdownTargetMode = idx },
                                shape = CircleShape,
                                color = if (selected) phaseColor.copy(alpha = 0.16f) else pal.keyBg,
                                border = BorderStroke(1.dp, if (selected) phaseColor.copy(alpha = 0.65f) else pal.line)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) phaseColor else pal.muted,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (state.effectiveThemeId.isHoliday &&
                    (liveSnap.phase == BellPhase.LESSON || liveSnap.phase == BellPhase.BREAK || liveSnap.phase == BellPhase.BEFORE)
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val barLabel = when (liveSnap.phase) {
                        BellPhase.LESSON -> "ÓRA HALADÁS"
                        BellPhase.BREAK -> "SZÜNET HALADÁS"
                        else -> "KEZDÉS ELŐTT"
                    }
                    val pct = (liveSnap.progress * 100).toInt().coerceIn(0, 100)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = barLabel,
                            color = pal.beforeAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "$pct%",
                            color = pal.beforeAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(pal.keyBg)
                            .border(1.dp, pal.beforeAccent.copy(alpha = 0.35f), CircleShape)
                            .padding(2.dp)
                    ) {
                        CandyCaneProgressBar(progress = liveSnap.progress)
                    }
                }

                if (liveSnap.phase == BellPhase.AFTER || liveSnap.phase == BellPhase.CLOSED) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = pal.keyBg.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, pal.line)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HexCicaMascot(mood = HexMood.SLEEP, size = 56.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (liveSnap.phase == BellPhase.AFTER) "Véget értek a mai órák!" else "Pihenőnap — nincs tanítás",
                                    color = pal.fg,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = liveSnap.nextSchoolDayLabel ?: liveSnap.detailText,
                                    color = pal.muted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // .next / .nextday strip
                val stripAccent = if (liveSnap.phase == BellPhase.AFTER || liveSnap.phase == BellPhase.CLOSED) {
                    pal.lessonAccent
                } else {
                    pal.beforeAccent
                }
                SuliBellLeftAccentStrip(accent = stripAccent) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = stripAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = liveSnap.nextBellLabel,
                                color = pal.fg,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (liveSnap.detailText.isNotBlank() &&
                                liveSnap.phase != BellPhase.AFTER &&
                                liveSnap.phase != BellPhase.CLOSED
                            ) {
                                Text(
                                    text = liveSnap.detailText,
                                    color = pal.muted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                if (sortedLessons.isNotEmpty() && state.snapshot.phase != BellPhase.CLOSED) {
                    Spacer(modifier = Modifier.height(14.dp))
                    DayTimelineStrip(
                        lessons = sortedLessons,
                        nowSecondsOfDay = state.nowSecondsOfDay
                    )
                }

                // 2x2 Bento Stats Grid (.hero-stats .stats)
                if (activeLessons.isNotEmpty() && state.snapshot.phase != BellPhase.CLOSED) {
                    Spacer(modifier = Modifier.height(14.dp))
                    val doneCount = activeLessons.count { BellScheduleEngine.toSec(it.endTime) <= state.nowSecondsOfDay }
                    val leftSecs = activeLessons.sumOf { l ->
                        val s = BellScheduleEngine.toSec(l.startTime)
                        val e = BellScheduleEngine.toSec(l.endTime)
                        (e - maxOf(s, state.nowSecondsOfDay)).coerceAtLeast(0)
                    }
                    val firstStart = BellScheduleEngine.toSec(activeLessons.first().startTime)
                    val lastEnd = BellScheduleEngine.toSec(activeLessons.last().endTime)
                    val dayPct = (((state.nowSecondsOfDay - firstStart).toFloat() / (lastEnd - firstStart).coerceAtLeast(1)) * 100f)
                        .toInt().coerceIn(0, 100)
                    val nextBreakIdx = activeLessons.indexOfFirst { i ->
                        BellScheduleEngine.toSec(i.endTime) > state.nowSecondsOfDay
                    }
                    val nextBreakMinutes = if (nextBreakIdx >= 0 && nextBreakIdx + 1 < activeLessons.size) {
                        ((BellScheduleEngine.toSec(activeLessons[nextBreakIdx + 1].startTime) -
                            BellScheduleEngine.toSec(activeLessons[nextBreakIdx].endTime)) / 60).coerceAtLeast(0)
                    } else null

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatMiniTile(
                            value = "$doneCount/${activeLessons.size} óra kész",
                            label = "Teljesítve",
                            labelColor = pal.brandAccent,
                            modifier = Modifier.weight(1f)
                        )
                        val lh = leftSecs / 3600
                        val lm = (leftSecs % 3600) / 60
                        StatMiniTile(
                            value = if (lh > 0) "$lh ó $lm p van hátra" else "$lm p van hátra",
                            label = "Tanítás vége: ${BellScheduleEngine.fmtHM(activeLessons.last().endTime)}",
                            labelColor = pal.muted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatMiniTile(
                            value = "$dayPct% a napból",
                            label = "Napi haladás",
                            labelColor = pal.breakAccent,
                            modifier = Modifier.weight(1f)
                        )
                        StatMiniTile(
                            value = if (nextBreakMinutes != null) "$nextBreakMinutes perc köv. szünet" else "—",
                            label = if (nextBreakMinutes != null) {
                                "${BellScheduleEngine.fmtHM(activeLessons[nextBreakIdx].endTime)}-kor"
                            } else {
                                "Nincs több szünet"
                            },
                            labelColor = pal.beforeAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // .yearbar rainbow progress
                if (yearProgress != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Tanév haladása: ${yearProgress.first}% • még ${yearProgress.second} tanítási nap",
                        color = pal.muted,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(pal.line)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(yearProgress.first / 100f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(pal.ledGradient))
                        )
                    }
                }
            }
        }

        // 3b. Active Poll (shown directly on main screen when active)
        state.interactive.activePoll?.let { activePoll ->
            item {
                ActivePollCard(
                    poll = activePoll,
                    counts = state.interactive.pollCounts,
                    myVote = state.interactive.votedPolls[activePoll.id],
                    onVote = { idx -> onVotePoll(activePoll.id, idx) }
                )
            }
        }

        // 3c. Quick Jukebox & Advent strip
        item {
            val nextSong = state.interactive.approvedSongs.firstOrNull()
            val jukeboxAccent = if (state.effectiveThemeId.isHoliday) pal.brandAccent else pal.breakAccent
            val senderLine = when {
                state.djNow != null && !state.djNow.by.isNullOrBlank() -> "küldi: ${state.djNow.by}"
                nextSong != null && nextSong.by.isNotBlank() -> "küldi: ${nextSong.by}"
                else -> null
            }
            SuliBellCard(accentBorder = jukeboxAccent.copy(alpha = 0.38f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (state.snapshot.phase == BellPhase.BREAK || state.djNow != null) {
                        HexCicaMascot(mood = HexMood.RADIO, size = 34.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        SectionTag(text = "🎵 Szüneti Zenegép", dotColor = jukeboxAccent)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                state.djNow != null -> "Most szól: ${state.djNow.title}"
                                nextSong != null -> "Következő: ${nextSong.title}"
                                else -> "Küldj be zenét a következő szünetre!"
                            },
                            color = pal.fg,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (senderLine != null) {
                            Text(
                                text = senderLine,
                                color = pal.muted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    SuliBellKeyButton(
                        onClick = { onOpenCommunityTab(0) },
                        accent = jukeboxAccent
                    ) {
                        Text("Zenekérés →", color = jukeboxAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (isAdventCalendarSeason(state.todayDate) || state.effectiveThemeId.isHoliday) {
            item {
                HomeAdventPreviewCard(
                    state = state,
                    onOpenDoor = onOpenAdventDoor,
                    onApplyTheme = onApplyTheme,
                    onOpenFullCalendar = { onOpenCommunityTab(1) }
                )
            }
        }

        // 3d. Daily School Vibe
        item {
            SchoolVibeCard(
                todayDate = state.todayDate,
                isHolidayTheme = state.effectiveThemeId.isHoliday,
                counts = state.interactive.vibeCounts,
                onSendVibe = onSendVibe
            )
        }

        // 4. Upcoming Bells card (.bells)
        if (upcomingBellPoints.isNotEmpty()) {
            item {
                SuliBellCard {
                    SectionTag(text = "Következő csengetések", dotColor = pal.breakAccent)
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        upcomingBellPoints.forEachIndexed { idx, pt ->
                            val hm = String.format(Locale.US, "%02d:%02d", pt.secOfDay / 3600, (pt.secOfDay % 3600) / 60)
                            val minsAway = ((pt.secOfDay - state.nowSecondsOfDay) + 59) / 60
                            val awayText = if (minsAway < 120) "$minsAway perc múlva" else "${minsAway / 60} ó ${minsAway % 60} p múlva"
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = pal.fg.copy(alpha = 0.05f),
                                border = if (idx == 0) BorderStroke(1.dp, pal.brandAccent.copy(alpha = 0.45f)) else null
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = hm,
                                        color = pal.fg,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = pt.title,
                                        color = pal.muted,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = awayText,
                                        color = pal.breakAccent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Supporter ticker
        if (state.community.supporters.isNotEmpty()) {
            item {
                SupporterTickerBar(supporters = state.community.supporters)
            }
        }

        // 6. Today's canteen menu
        if (todayMenu != null && todayMenu.text.isNotBlank()) {
            item {
                SuliBellCard(accentBorder = pal.brandAccent.copy(alpha = 0.45f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = pal.brandAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        SectionTag(text = "Mai menü", dotColor = pal.brandAccent)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = todayMenu.text.trim(),
                        color = pal.fg,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // 7. Announcements (.notice)
        if (state.announcements.isNotEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = pal.beforeAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Közlemények",
                        color = pal.fg,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            items(state.announcements, key = { it.id }) { note ->
                AnnouncementCard(note = note)
            }
        }

        // 8. Countdowns (.ev with 4dp top accent stripe)
        if (upcomingCountdowns.isNotEmpty()) {
            item {
                Text(
                    text = "Közelgő visszaszámlálók",
                    color = pal.fg,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            items(upcomingCountdowns, key = { it.id }) { item ->
                CountdownEventCard(
                    countdown = item,
                    today = state.todayDate,
                    nowMillis = state.nowMillis,
                    zone = zone,
                    schoolDaysLeft = BellScheduleEngine.schoolDaysBetween(
                        fromDate = state.todayDate,
                        toDate = runCatching { LocalDate.parse(item.targetDate) }.getOrDefault(state.todayDate),
                        bundle = state.bundle
                    )
                )
            }
        }
    }
}

@Composable
private fun StatMiniTile(
    value: String,
    label: String,
    labelColor: Color = LocalSuliBellPalette.current.muted,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = pal.keyBg.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, pal.line)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = value,
                color = pal.fg,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = labelColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeAdventPreviewCard(
    state: MainUiState,
    onOpenDoor: (Int) -> Unit,
    onApplyTheme: (SuliBellThemeId) -> Unit,
    onOpenFullCalendar: () -> Unit
) {
    val pal = LocalSuliBellPalette.current
    val todayIso = state.todayDate.toString()
    val litCandles = AdventCatalog.litAdventCandles(state.todayDate)
    var activeDoor by remember { mutableStateOf<AdventDoorItem?>(null) }

    val doors = AdventCatalog.DOORS
    val todayIdx = doors.indexOfFirst { it.date == todayIso }.let { idx ->
        if (idx >= 0) idx else doors.indexOfLast { it.date <= todayIso }.coerceAtLeast(0)
    }
    val startIdx = (todayIdx - 2).coerceIn(0, (doors.size - 4).coerceAtLeast(0))
    val windowDoors = doors.subList(startIdx, (startIdx + 4).coerceAtMost(doors.size))
    val focusDoor = doors.getOrNull(todayIdx)

    SuliBellCard(accentBorder = pal.beforeAccent.copy(alpha = 0.48f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SectionTag(
                text = "🎄 Adventi Kalendárium (${state.prefs.adventOpenedDays.size}/26)",
                dotColor = pal.beforeAccent
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                for (c in 1..4) {
                    val lit = c <= litCandles
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(if (lit) 5.dp else 3.dp)
                                .clip(CircleShape)
                                .background(if (lit) Color(0xFFFFD166) else pal.line)
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(11.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (lit) Color(0xFFE63946) else pal.keyBg)
                                .border(0.6.dp, if (lit) Color(0xFFFFD166) else pal.line, RoundedCornerShape(2.dp))
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            windowDoors.forEach { door ->
                val isToday = door.date == todayIso
                val unlocked = door.date <= todayIso
                val opened = state.prefs.adventOpenedDays.contains(door.day)
                val bgCol = when {
                    isToday -> Color(0xFFE63946).copy(alpha = 0.22f)
                    opened -> pal.brandAccent.copy(alpha = 0.14f)
                    unlocked -> pal.beforeAccent.copy(alpha = 0.12f)
                    else -> pal.keyBg
                }
                val borderCol = when {
                    isToday -> Color(0xFFFFD166)
                    opened -> pal.brandAccent.copy(alpha = 0.55f)
                    unlocked -> pal.beforeAccent.copy(alpha = 0.45f)
                    else -> pal.line
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = unlocked) {
                            onOpenDoor(door.day)
                            activeDoor = door
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = bgCol,
                    border = BorderStroke(if (isToday) 1.5.dp else 1.dp, borderCol)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = when {
                                opened -> door.icon
                                unlocked -> "🎁"
                                else -> "🔒"
                            },
                            fontSize = 16.sp
                        )
                        Text(
                            text = when {
                                isToday -> "${door.day}. MA"
                                opened -> "${door.day} ✓"
                                else -> "${door.day}"
                            },
                            color = if (isToday) Color(0xFFFFD166) else if (unlocked) pal.fg else pal.muted,
                            fontSize = 10.sp,
                            fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (focusDoor != null && state.prefs.adventOpenedDays.contains(focusDoor.day)) {
                    "${focusDoor.icon} ${focusDoor.title}"
                } else {
                    "Koppints a mai ablakra a meglepetésért!"
                },
                color = pal.muted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Összes →",
                color = pal.beforeAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onOpenFullCalendar)
            )
        }
    }

    activeDoor?.let { door ->
        AlertDialog(
            onDismissRequest = { activeDoor = null },
            containerColor = pal.panelElevated,
            title = {
                Text(
                    text = "${door.icon} ${door.title}",
                    color = pal.fg,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(door.category, color = pal.beforeAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(door.body, color = pal.fg, fontSize = 14.sp)
                }
            },
            confirmButton = {
                if (door.themeToApply != null) {
                    TextButton(onClick = {
                        onApplyTheme(door.themeToApply)
                        activeDoor = null
                    }) {
                        Text("Téma kipróbálása", color = pal.brandAccent, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDoor = null }) {
                    Text("Bezárás", color = pal.muted)
                }
            }
        )
    }
}

@Composable
private fun AnnouncementCard(note: AnnouncementItem) {
    val pal = LocalSuliBellPalette.current
    SuliBellCard {
        SuliBellLeftAccentStrip(accent = pal.beforeAccent) {
            if (!note.author.isNullOrBlank() || note.isFromDiscord) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = pal.beforeAccent.copy(alpha = 0.16f),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = if (note.isFromDiscord) "Discord • ${note.author ?: "Közlemény"}" else note.author.orEmpty(),
                        color = pal.beforeAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            if (note.text.isNotBlank()) {
                Text(
                    text = note.text,
                    color = pal.fg,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }
        note.images.forEach { url ->
            Spacer(modifier = Modifier.height(10.dp))
            AsyncImage(
                model = url,
                contentDescription = "Közlemény kép",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(pal.panelElevated)
            )
        }
    }
}

@Composable
private fun CountdownEventCard(
    countdown: CountdownDto,
    today: LocalDate,
    nowMillis: Long,
    zone: ZoneId,
    schoolDaysLeft: Int
) {
    val pal = LocalSuliBellPalette.current
    val (emoji, accent) = when (countdown.kind) {
        "summer" -> "☀️" to Color(0xFFD4FF3A)
        "autumn" -> "🍂" to Color(0xFFFFB347)
        "winter" -> "❄️" to Color(0xFF5CF0FF)
        "spring" -> "🌷" to Color(0xFF39FF7A)
        "holiday" -> "✨" to Color(0xFFFFD166)
        else -> "🎒" to Color(0xFF9DFFBD)
    }
    val targetDate = runCatching { LocalDate.parse(countdown.targetDate) }.getOrDefault(today)
    val targetTime = runCatching {
        LocalTime.parse(countdown.targetTime.take(5))
    }.getOrDefault(LocalTime.MIDNIGHT)
    val targetMillis = ZonedDateTime.of(targetDate, targetTime, zone).toInstant().toEpochMilli()
    val diffHours = ((targetMillis - nowMillis).coerceAtLeast(0L) / 3_600_000L)
    val days = ChronoUnit.DAYS.between(today, targetDate).coerceAtLeast(0L)

    SuliBellCard(
        accentBorder = accent.copy(alpha = 0.45f),
        topStripeColor = accent
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(text = emoji, fontSize = 24.sp)
                Column {
                    Text(
                        text = countdown.title,
                        color = pal.fg,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${countdown.targetDate} • $schoolDaysLeft tanítási nap",
                        color = pal.muted,
                        fontSize = 12.sp
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (days > 0) "$days nap" else "$diffHours óra",
                    color = accent,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
