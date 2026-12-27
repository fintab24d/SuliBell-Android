package com.sulibell.app.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sulibell.app.BuildConfig
import com.sulibell.app.data.AlertMode
import com.sulibell.app.data.SuliBellThemeId
import com.sulibell.app.domain.BellPhase
import com.sulibell.app.domain.BellScheduleEngine
import com.sulibell.app.notifications.BellAlarmScheduler
import com.sulibell.app.ui.LiveTickerState
import com.sulibell.app.ui.MainUiState
import com.sulibell.app.ui.components.MiniBellStatusBar
import com.sulibell.app.ui.components.SectionTag
import com.sulibell.app.ui.components.SuliBellCard
import com.sulibell.app.ui.components.SuliBellKeyButton
import com.sulibell.app.ui.components.SuliBellLogoBadge
import com.sulibell.app.ui.components.SuliBellPrimaryCtaButton
import com.sulibell.app.ui.theme.LocalSuliBellPalette
import com.sulibell.app.ui.theme.paletteForTheme
import com.sulibell.app.widget.SuliBellWidgetProvider

@Composable
fun SettingsScreen(
    state: MainUiState,
    tickerState: State<LiveTickerState>,
    onToggleNotifications: (Boolean) -> Unit,
    onSelectLeadMinutes: (Int) -> Unit,
    onSelectAlertMode: (AlertMode) -> Unit,
    onToggleInAppHaptics: (Boolean) -> Unit,
    onToggleOngoingNotification: (Boolean) -> Unit,
    onToggleMuteReminder: (Boolean) -> Unit,
    onSelectMuteReminderLeadMinutes: (Int) -> Unit,
    onSelectTheme: (SuliBellThemeId) -> Unit,
    onToggleHolidayAutoTheme: (Boolean) -> Unit,
    onToggleSnowEffect: (Boolean) -> Unit,
    onToggleSantaFrame: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenAdmin: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    val context = LocalContext.current
    val exactAlarmAllowed = BellAlarmScheduler.canScheduleExact(context)
    val hasVipOrTester = state.session.vipTier != null ||
        state.session.roles.any { it.equals("tester", ignoreCase = true) || it.equals("owner", ignoreCase = true) }

    val todayWeekdayMap = state.session.mySchedule[state.todayDate.dayOfWeek.value.toString()].orEmpty()
    val personalCurrent = state.snapshot.currentLesson?.let { todayWeekdayMap[it.position.toString()] }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MiniBellStatusBar(snapshot = tickerState.value.snapshot, personalCurrent = personalCurrent)
        }

        item {
            Text(
                text = "Opciók & Megjelenés",
                color = pal.fg,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Értesítések, rezgés, témák és kezdőképernyő widget",
                color = pal.muted,
                fontSize = 12.sp
            )
        }

        // Pre-bell notifications
        item {
            SuliBellCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = pal.brandAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    SectionTag(text = "Csengetés előtti értesítések", dotColor = pal.brandAccent)
                }
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Értesítés csengetés előtt", color = pal.fg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("Helyi időzítéssel, internet nélkül is működik", color = pal.muted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = state.prefs.notificationsEnabled,
                        onCheckedChange = onToggleNotifications,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = pal.brandAccent)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Mennyivel előtte jelezzen?", color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 2, 5).forEach { mins ->
                        val selected = state.prefs.leadMinutes == mins
                        SuliBellKeyButton(
                            onClick = { onSelectLeadMinutes(mins) },
                            selected = selected,
                            accent = pal.brandAccent,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "$mins perc",
                                color = if (selected) pal.brandAccent else pal.fg,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Jelzés módja", color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modes = listOf(
                        Triple(AlertMode.SOUND_AND_VIBRATION, Icons.AutoMirrored.Rounded.VolumeUp, "Hang + Rezgés"),
                        Triple(AlertMode.VIBRATION_ONLY, Icons.Rounded.Vibration, "Csak rezgés"),
                        Triple(AlertMode.SILENT, Icons.Rounded.NotificationsOff, "Néma")
                    )
                    modes.forEach { (mode, icon, label) ->
                        val selected = state.prefs.alertMode == mode
                        SuliBellKeyButton(
                            onClick = { onSelectAlertMode(mode) },
                            selected = selected,
                            accent = pal.breakAccent,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) pal.breakAccent else pal.muted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label,
                                    color = if (selected) pal.breakAccent else pal.fg,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !exactAlarmAllowed) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SuliBellKeyButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        },
                        accent = pal.beforeAccent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = pal.beforeAccent, modifier = Modifier.size(16.dp))
                            Text("Pontos riasztások engedélyezése", color = pal.beforeAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                SuliBellKeyButton(
                    onClick = onSendTestNotification,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Teszt értesítés küldése", color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(thickness = 1.dp, color = pal.line)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Élő értesítési sáv visszaszámláló", color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Csak iskolaidőben mutatja az állapotjelzőben a hátralévő időt", color = pal.muted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = state.prefs.ongoingNotificationEnabled,
                        onCheckedChange = onToggleOngoingNotification,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = pal.breakAccent)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Óra előtti telefonnémítás emlékeztető", color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("„Némítsd le a telefont!” jelzés becsengetés előtt", color = pal.muted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = state.prefs.muteReminderEnabled,
                        onCheckedChange = onToggleMuteReminder,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = pal.beforeAccent)
                    )
                }

                if (state.prefs.muteReminderEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1, 2).forEach { mins ->
                            val selected = state.prefs.muteReminderLeadMinutes == mins
                            SuliBellKeyButton(
                                onClick = { onSelectMuteReminderLeadMinutes(mins) },
                                selected = selected,
                                accent = pal.beforeAccent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "$mins perccel óra előtt",
                                    color = if (selected) pal.beforeAccent else pal.fg,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // In-app bell haptics
        item {
            SuliBellCard {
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
                        Icon(Icons.Rounded.Vibration, contentDescription = null, tint = pal.lessonAccent)
                        Column {
                            Text("Rezgés csengetéskor (appban)", color = pal.fg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Finom haptikus visszajelzés óra- és szünetváltáskor", color = pal.muted, fontSize = 11.sp)
                        }
                    }
                    Switch(
                        checked = state.prefs.inAppBellHaptics,
                        onCheckedChange = onToggleInAppHaptics,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = pal.lessonAccent)
                    )
                }
            }
        }

        // Theme selector with Holiday, Standard & VIP groups
        item {
            val holidayThemes = listOf(
                SuliBellThemeId.CHRISTMAS,
                SuliBellThemeId.CHRISTMAS_LIGHT,
                SuliBellThemeId.AURORA,
                SuliBellThemeId.GINGERBREAD
            )
            val standardThemes = listOf(
                SuliBellThemeId.NEON_DARK,
                SuliBellThemeId.LIGHT
            )
            val vipThemes = listOf(
                SuliBellThemeId.CYBERPUNK_PURPLE,
                SuliBellThemeId.BLOOD_RED,
                SuliBellThemeId.OLED_BLACK,
                SuliBellThemeId.GOLD_VIP
            )

            SuliBellCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = pal.breakAccent, modifier = Modifier.size(18.dp))
                    SectionTag(text = "Megjelenés & Témák", dotColor = pal.breakAccent)
                }
                Spacer(modifier = Modifier.height(10.dp))

                Text("🎄 Ünnepi témák", color = pal.beforeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                ThemeChipFlowGrid(
                    themes = holidayThemes,
                    activeThemeId = state.effectiveThemeId,
                    hasVipOrTester = hasVipOrTester,
                    onSelectTheme = onSelectTheme
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("🎨 Alap témák", color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                ThemeChipFlowGrid(
                    themes = standardThemes,
                    activeThemeId = state.effectiveThemeId,
                    hasVipOrTester = hasVipOrTester,
                    onSelectTheme = onSelectTheme
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("👑 VIP Extra témák", color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                ThemeChipFlowGrid(
                    themes = vipThemes,
                    activeThemeId = state.effectiveThemeId,
                    hasVipOrTester = hasVipOrTester,
                    onSelectTheme = onSelectTheme
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(thickness = 1.dp, color = pal.line)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Automatikus karácsonyi téma", color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Nov. 29. – dec. 26. között automatikus ünnepi skin", color = pal.muted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = state.prefs.holidayAutoTheme,
                        onCheckedChange = onToggleHolidayAutoTheme,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = pal.beforeAccent)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("❄️ Téli hóesés háttéreffekt", color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Finom, akkukímélő hóesés ünnepi témáknál", color = pal.muted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = state.prefs.snowEffectEnabled,
                        onCheckedChange = onToggleSnowEffect,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = pal.breakAccent)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("🎉 Mikulás-keret és cukorpálca sáv", color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Piros-arany keret és csíkos haladásjelző", color = pal.muted, fontSize = 11.sp)
                    }
                    Switch(
                        checked = state.prefs.santaFrameEnabled,
                        onCheckedChange = onToggleSantaFrame,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = pal.lessonAccent)
                    )
                }
            }
        }

        // Widget Preview & Sync
        item {
            val phaseAccent = when (state.snapshot.phase) {
                BellPhase.LESSON -> pal.lessonAccent
                BellPhase.BREAK -> pal.breakAccent
                BellPhase.BEFORE -> pal.beforeAccent
                else -> pal.line
            }
            val widgetTimerText = if (state.snapshot.remainingSeconds > 0L) {
                BellScheduleEngine.fmtCountdown(state.snapshot.remainingSeconds)
            } else {
                "✓"
            }

            SuliBellCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Widgets, contentDescription = null, tint = pal.beforeAccent, modifier = Modifier.size(18.dp))
                    SectionTag(text = "Főképernyő Widget & Szinkron", dotColor = pal.beforeAccent)
                }
                Spacer(modifier = Modifier.height(10.dp))

                // 4x2 Live Widget Preview
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = pal.bg,
                    border = BorderStroke(1.dp, phaseAccent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(pal.brandAccent)
                                )
                                Text(
                                    text = "SULIBELL 4×2",
                                    color = pal.brandAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = state.snapshot.statusTitle,
                                color = pal.fg,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = state.snapshot.nextBellLabel,
                                color = pal.muted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = pal.keyBg,
                            border = BorderStroke(1.dp, pal.line)
                        ) {
                            Text(
                                text = widgetTimerText,
                                color = pal.fg,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SuliBellPrimaryCtaButton(
                        text = "Widget kitűzése",
                        icon = Icons.Rounded.PushPin,
                        onClick = {
                            val appWidgetManager = AppWidgetManager.getInstance(context)
                            val provider = ComponentName(context, SuliBellWidgetProvider::class.java)
                            if (appWidgetManager.isRequestPinAppWidgetSupported) {
                                appWidgetManager.requestPinAppWidget(provider, null, null)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SuliBellKeyButton(
                        onClick = onSyncNow,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, tint = pal.fg, modifier = Modifier.size(16.dp))
                            Text("Szinkronizálás", color = pal.fg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                SuliBellKeyButton(
                    onClick = onOpenAdmin,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = pal.brandAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "Adminisztráció megnyitása",
                            color = pal.fg,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    SuliBellLogoBadge(size = 32.dp)
                    Spacer(modifier = Modifier.size(10.dp))
                    Column {
                        Text(
                            text = "SuliBell Android v${BuildConfig.VERSION_NAME}",
                            color = pal.fg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Élő szinkron aktív • sulibell.com",
                            color = pal.muted,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeChipFlowGrid(
    themes: List<SuliBellThemeId>,
    activeThemeId: SuliBellThemeId,
    hasVipOrTester: Boolean,
    onSelectTheme: (SuliBellThemeId) -> Unit
) {
    val pal = LocalSuliBellPalette.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        themes.forEach { theme ->
            val unlocked = !theme.requiresVip || hasVipOrTester
            val selected = activeThemeId == theme
            val swatch = paletteForTheme(theme).brandAccent
            Surface(
                modifier = Modifier
                    .alpha(if (unlocked) 1f else 0.45f)
                    .clip(CircleShape)
                    .clickable(enabled = unlocked) { onSelectTheme(theme) },
                shape = CircleShape,
                color = if (selected) swatch.copy(alpha = 0.16f) else pal.keyBg,
                border = BorderStroke(1.dp, if (selected) swatch else pal.line)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(swatch)
                    )
                    Text(
                        text = if (unlocked) theme.displayName else "${theme.displayName} (VIP)",
                        color = if (selected) swatch else pal.fg,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
