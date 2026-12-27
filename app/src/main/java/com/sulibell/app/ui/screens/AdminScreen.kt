package com.sulibell.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sulibell.app.data.AdminAppConfigDto
import com.sulibell.app.data.AdminDashboardData
import com.sulibell.app.data.AdminMaintConfigDto
import com.sulibell.app.data.AdminProfileRowDto
import com.sulibell.app.data.AdminRadioTrackDto
import com.sulibell.app.data.LessonDto
import com.sulibell.app.ui.AdminUiState
import com.sulibell.app.ui.AdminViewModel
import com.sulibell.app.ui.LiveTickerState
import com.sulibell.app.ui.MainUiState
import com.sulibell.app.ui.components.MiniBellStatusBar
import com.sulibell.app.ui.components.RoleBadgesRow
import com.sulibell.app.ui.components.SectionTag
import com.sulibell.app.ui.components.SuliBellCard
import com.sulibell.app.ui.components.SuliBellKeyButton
import com.sulibell.app.ui.components.SuliBellLogoBadge
import com.sulibell.app.ui.components.SuliBellPrimaryCtaButton
import com.sulibell.app.ui.theme.LocalSuliBellPalette
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate

private enum class AdminSection(val label: String, val icon: ImageVector) {
    OVERVIEW("Áttekintés", Icons.Rounded.Dashboard),
    DAILY("Napi", Icons.Rounded.EditNote),
    SCHEDULE("Órarend", Icons.Rounded.CalendarMonth),
    MUSIC("Zenegép", Icons.Rounded.MusicNote),
    USERS("Profilok", Icons.Rounded.People),
    SETTINGS("Beállítások", Icons.Rounded.Settings),
    LOG("Napló", Icons.Rounded.History)
}

private val ALL_ROLE_OPTIONS = listOf(
    "owner" to "Tulaj",
    "admin" to "Admin",
    "moderator" to "Mod",
    "dj" to "SuliDJ",
    "tester" to "Tesztelő",
    "teacher" to "Tanár"
)

private val CHANGE_KIND_LABELS = listOf(
    "cancel" to "Elmarad",
    "substitute" to "Helyettesítés",
    "room" to "Teremváltás",
    "info" to "Info"
)

@Composable
fun AdminScreen(
    appState: MainUiState,
    tickerState: State<LiveTickerState>,
    adminState: AdminUiState,
    adminViewModel: AdminViewModel,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    var selectedSection by rememberSaveable { mutableStateOf(AdminSection.OVERVIEW) }

    LaunchedEffect(appState.bundle.schoolId, appState.session.playerId, appState.session.sessionToken, adminState.isAuthenticated) {
        if (!adminState.isAuthenticated && appState.session.isLoggedIn && appState.bundle.schoolId.isNotBlank()) {
            adminViewModel.checkLinkedAdmin(
                schoolId = appState.bundle.schoolId,
                playerId = appState.session.playerId,
                sessionToken = appState.session.sessionToken
            )
        }
    }

    val todayWeekdayMap = appState.session.mySchedule[appState.todayDate.dayOfWeek.value.toString()].orEmpty()
    val personalCurrent = appState.snapshot.currentLesson?.let { todayWeekdayMap[it.position.toString()] }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            MiniBellStatusBar(snapshot = tickerState.value.snapshot, personalCurrent = personalCurrent)
        }

        if (!adminState.isAuthenticated) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AdminAuthCard(
                        adminState = adminState,
                        onStartLogin = adminViewModel::startLogin,
                        onVerifyTwoFa = adminViewModel::verifyTwoFa,
                        onResendTwoFa = adminViewModel::resendTwoFa,
                        onCancelTwoFa = adminViewModel::cancelTwoFa
                    )
                }
            }
            return@Column
        }

        val dash = adminState.dashboard

        // Compact Admin Top Header
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            shape = RoundedCornerShape(14.dp),
            color = pal.panel,
            border = BorderStroke(1.dp, pal.brandAccent.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = pal.brandAccent,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dash?.schoolName ?: "SuliBell Admin",
                        color = pal.fg,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = adminState.adminEmail.ifBlank { "Adminisztráció" },
                        color = pal.muted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { adminViewModel.loadDashboard() },
                    enabled = !adminState.isLoading && !adminState.isBusy,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Frissítés", tint = pal.fg, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = adminViewModel::logout,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Kilépés", tint = pal.lessonAccent, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Section Pills
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 6.dp),
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AdminSection.entries) { section ->
                val selected = section == selectedSection
                val badgeCount = when (section) {
                    AdminSection.MUSIC -> dash?.pendingWishes?.size ?: 0
                    AdminSection.USERS -> dash?.pinResetRequests?.size ?: 0
                    else -> 0
                }
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            selectedSection = section
                            adminViewModel.clearMessages()
                        },
                    shape = CircleShape,
                    color = if (selected) pal.brandAccent.copy(alpha = 0.16f) else pal.keyBg,
                    border = BorderStroke(1.dp, if (selected) pal.brandAccent else pal.line)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = section.icon,
                            contentDescription = null,
                            tint = if (selected) pal.brandAccent else pal.muted,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = section.label,
                            color = if (selected) pal.brandAccent else pal.fg,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                        if (badgeCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = pal.lessonAccent
                            ) {
                                Text(
                                    text = badgeCount.toString(),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Status / Error Banner
        if (adminState.statusMessage != null || adminState.errorMessage != null) {
            val isErr = adminState.errorMessage != null
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                color = (if (isErr) pal.lessonAccent else pal.brandAccent).copy(alpha = 0.14f),
                border = BorderStroke(1.dp, (if (isErr) pal.lessonAccent else pal.brandAccent).copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = adminState.errorMessage ?: adminState.statusMessage.orEmpty(),
                        color = if (isErr) pal.lessonAccent else pal.brandAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Bezárás",
                        tint = pal.muted,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = adminViewModel::clearMessages)
                    )
                }
            }
        }

        if (adminState.isLoading && dash == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = pal.brandAccent)
            }
            return@Column
        }

        if (dash == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                SuliBellKeyButton(onClick = { adminViewModel.loadDashboard() }) {
                    Text("Újratöltés", color = pal.fg, fontWeight = FontWeight.Bold)
                }
            }
            return@Column
        }

        val todayIso = appState.todayDate.toString()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedSection) {
                AdminSection.OVERVIEW -> item {
                    AdminOverviewSection(dash = dash, todayIso = todayIso)
                }
                AdminSection.DAILY -> item {
                    AdminDailySection(dash = dash, todayIso = todayIso, vm = adminViewModel, busy = adminState.isBusy)
                }
                AdminSection.SCHEDULE -> item {
                    AdminScheduleSection(dash = dash, todayIso = todayIso, vm = adminViewModel, busy = adminState.isBusy)
                }
                AdminSection.MUSIC -> item {
                    AdminMusicSection(dash = dash, vm = adminViewModel, busy = adminState.isBusy)
                }
                AdminSection.USERS -> item {
                    AdminUsersSection(dash = dash, vm = adminViewModel, busy = adminState.isBusy)
                }
                AdminSection.SETTINGS -> item {
                    AdminSettingsSection(dash = dash, vm = adminViewModel, busy = adminState.isBusy)
                }
                AdminSection.LOG -> item {
                    AdminAuditLogSection(dash = dash)
                }
            }
        }
    }
}

@Composable
private fun AdminAuthCard(
    adminState: AdminUiState,
    onStartLogin: (String, String) -> Unit,
    onVerifyTwoFa: (String) -> Unit,
    onResendTwoFa: () -> Unit,
    onCancelTwoFa: () -> Unit
) {
    val pal = LocalSuliBellPalette.current
    val linked = adminState.linkedInfo
    var useManual by remember { mutableStateOf(false) }
    var emailInput by remember(linked?.email) { mutableStateOf(linked?.email.orEmpty()) }
    var passwordInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }

    val fieldColors = adminFieldColors()

    SuliBellCard(accentBorder = pal.brandAccent.copy(alpha = 0.45f)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SuliBellLogoBadge(size = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SuliBell Admin",
                    color = pal.fg,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Védett admin belépés e-mailes 2FA ellenőrzéssel",
                    color = pal.muted,
                    fontSize = 11.sp
                )
            }
            Icon(Icons.Rounded.Security, contentDescription = null, tint = pal.brandAccent)
        }

        Spacer(modifier = Modifier.height(14.dp))

        val challenge = adminState.twoFaChallenge
        if (challenge != null) {
            Text(
                text = "6 jegyű ellenőrző kód elküldve ide: ${challenge.maskedEmail}",
                color = pal.fg,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = otpInput,
                onValueChange = { otpInput = it.filter(Char::isDigit).take(6) },
                label = { Text("6 jegyű 2FA e-mail kód") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SuliBellPrimaryCtaButton(
                    text = "Megerősítés",
                    enabled = !adminState.isBusy && otpInput.length == 6,
                    onClick = { onVerifyTwoFa(otpInput) },
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onResendTwoFa, enabled = !adminState.isBusy) {
                    Text("Újraküldés")
                }
                TextButton(onClick = onCancelTwoFa, enabled = !adminState.isBusy) {
                    Text("Mégse")
                }
            }
        } else {
            val showQuick = linked?.hasLinkedAdmin == true && !linked.email.isNullOrBlank() && !useManual
            if (showQuick) {
                Text(
                    text = "Kapcsolt profil: ${linked?.profileName.orEmpty()} (${linked?.email.orEmpty()})",
                    color = pal.brandAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Admin e-mail cím") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            OutlinedTextField(
                value = passwordInput,
                onValueChange = { passwordInput = it },
                label = { Text("Admin jelszó") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SuliBellPrimaryCtaButton(
                    text = if (adminState.isBusy) "Küldés..." else "2FA kód kérése",
                    enabled = !adminState.isBusy && passwordInput.isNotBlank() && (showQuick || emailInput.isNotBlank()),
                    onClick = {
                        val targetEmail = if (showQuick) linked?.email.orEmpty() else emailInput
                        onStartLogin(targetEmail, passwordInput)
                    },
                    modifier = Modifier.weight(1f)
                )
                if (linked?.hasLinkedAdmin == true) {
                    TextButton(onClick = { useManual = !useManual }) {
                        Text(if (showQuick) "Más fiók" else "Gyorsbelépés", fontSize = 12.sp)
                    }
                }
            }
        }

        adminState.errorMessage?.let {
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = it, color = pal.lessonAccent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        adminState.statusMessage?.let {
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = it, color = pal.brandAccent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun AdminOverviewSection(dash: AdminDashboardData, todayIso: String) {
    val pal = LocalSuliBellPalette.current
    val todayChangesCount = dash.changes.count { it.day == todayIso }
    val todayVisits = dash.visitStats.filter { it.day == todayIso }.sumOf { it.views }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminStatTile("Mai változások", "$todayChangesCount db", pal.beforeAccent, Modifier.weight(1f))
            AdminStatTile("Függő zenék", "${dash.pendingWishes.size} db", pal.breakAccent, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminStatTile("PIN kérelmek", "${dash.pinResetRequests.size} db", pal.lessonAccent, Modifier.weight(1f))
            AdminStatTile("Push feliratkozók", dash.pushSubCount?.toString() ?: "—", pal.brandAccent, Modifier.weight(1f))
        }

        SuliBellCard {
            SectionTag(text = "Látogatottság (utolsó 14 nap)", dotColor = pal.brandAccent)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Mai megtekintések: $todayVisits",
                color = pal.fg,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            val grouped = dash.visitStats.groupBy { it.day }.entries.sortedByDescending { it.key }.take(10)
            if (grouped.isEmpty()) {
                Text("Még nincs látogatottsági adat.", color = pal.muted, fontSize = 12.sp)
            } else {
                grouped.forEach { (day, rows) ->
                    val views = rows.sumOf { it.views }
                    val uniq = rows.filter { it.path != "/display" }.sumOf { it.uniqueVisitors }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(day, color = pal.muted, fontSize = 12.sp)
                        Text("$views megtekintés • $uniq egyedi", color = pal.fg, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    val pal = LocalSuliBellPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = pal.panel,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, color = pal.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, color = accent, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminDailySection(
    dash: AdminDashboardData,
    todayIso: String,
    vm: AdminViewModel,
    busy: Boolean
) {
    val pal = LocalSuliBellPalette.current
    val fc = adminFieldColors()

    // Changes
    var chgDay by remember { mutableStateOf(todayIso) }
    var chgKind by remember { mutableStateOf("cancel") }
    var chgLesson by remember { mutableStateOf("") }
    var chgText by remember { mutableStateOf("") }

    // Menu
    var menuDay by remember { mutableStateOf(todayIso) }
    var menuText by remember { mutableStateOf(dash.menus.firstOrNull { it.day == todayIso }?.text.orEmpty()) }

    // Announcements
    var annText by remember { mutableStateOf("") }
    var annUntil by remember { mutableStateOf("") }

    // Alert Banner & Push
    var alertText by remember(dash.settingsJson) { mutableStateOf(dash.settingString("alert_text")) }
    var alertActive by remember(dash.settingsJson) { mutableStateOf(dash.settingBoolean("alert_active")) }
    var pushTitle by remember { mutableStateOf("SuliBell értesítés") }
    var pushBody by remember { mutableStateOf("") }

    // Polls
    var pollQ by remember { mutableStateOf("") }
    var pollOpt1 by remember { mutableStateOf("") }
    var pollOpt2 by remember { mutableStateOf("") }
    var pollOpt3 by remember { mutableStateOf("") }
    var pollOpt4 by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Mai változások
        SuliBellCard {
            SectionTag(text = "Mai változások", dotColor = pal.beforeAccent)
            Spacer(modifier = Modifier.height(8.dp))
            dash.changes.take(12).forEach { c ->
                AdminListRow(
                    title = "${c.day} • ${CHANGE_KIND_LABELS.firstOrNull { it.first == c.kind }?.second ?: c.kind} ${c.lessonLabel}",
                    subtitle = c.text,
                    onDelete = { vm.deleteChange(c.id) }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CHANGE_KIND_LABELS.forEach { (id, label) ->
                    SmallChoiceChip(label, chgKind == id) { chgKind = id }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = chgDay, onValueChange = { chgDay = it }, label = { Text("Dátum") },
                    singleLine = true, colors = fc, modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = chgLesson, onValueChange = { chgLesson = it }, label = { Text("Óra (pl. 3. óra)") },
                    singleLine = true, colors = fc, modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = chgText, onValueChange = { chgText = it }, label = { Text("Megjegyzés") },
                singleLine = true, colors = fc, modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            SuliBellPrimaryCtaButton(
                text = "Változás hozzáadása",
                enabled = !busy && chgText.isNotBlank(),
                onClick = {
                    vm.addChange(chgDay, chgKind, chgLesson, chgText)
                    chgLesson = ""; chgText = ""
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Étlap
        SuliBellCard {
            SectionTag(text = "Étlap", dotColor = pal.breakAccent)
            Spacer(modifier = Modifier.height(8.dp))
            dash.menus.take(7).forEach { m ->
                AdminListRow(title = m.day, subtitle = m.text, onDelete = { vm.deleteMenu(m.id) })
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = menuDay, onValueChange = { menuDay = it }, label = { Text("Dátum (ÉÉÉÉ-HH-NN)") }, singleLine = true, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = menuText, onValueChange = { menuText = it }, label = { Text("Menü szövege") }, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            SuliBellPrimaryCtaButton(
                text = "Étlap mentése",
                enabled = !busy && menuText.isNotBlank(),
                onClick = { vm.upsertMenu(menuDay, menuText) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Közlemények
        SuliBellCard {
            SectionTag(text = "Közlemények", dotColor = pal.brandAccent)
            Spacer(modifier = Modifier.height(8.dp))
            dash.normalAnnouncements.forEach { n ->
                AdminListRow(
                    title = n.text,
                    subtitle = n.activeUntil?.let { "Meddig: $it" } ?: "Visszavonásig",
                    onDelete = { vm.deleteAnnouncement(n.id) }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = annText, onValueChange = { annText = it }, label = { Text("Új közlemény") }, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = annUntil, onValueChange = { annUntil = it }, label = { Text("Meddig (opcionális, ÉÉÉÉ-HH-NN)") }, singleLine = true, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            SuliBellPrimaryCtaButton(
                text = "Közzététel",
                enabled = !busy && annText.isNotBlank(),
                onClick = {
                    vm.addAnnouncement(annText, annUntil.ifBlank { null })
                    annText = ""; annUntil = ""
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Kiemelt üzenetsáv + Push
        SuliBellCard {
            SectionTag(text = "Kiemelt üzenetsáv és Push", dotColor = pal.lessonAccent)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = alertText, onValueChange = { alertText = it }, label = { Text("Kiemelt szöveg") }, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            AdminSwitchRow("Megjelenítés teljes képernyőn", alertActive) { alertActive = it }
            Spacer(modifier = Modifier.height(8.dp))
            SuliBellKeyButton(
                onClick = {
                    vm.updateSettings(
                        buildJsonObject {
                            put("alert_text", JsonPrimitive(alertText))
                            put("alert_active", JsonPrimitive(alertActive))
                        },
                        "Kiemelt üzenetsáv mentve."
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Üzenetsáv mentése", color = pal.fg, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(value = pushTitle, onValueChange = { pushTitle = it }, label = { Text("Push cím") }, singleLine = true, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = pushBody, onValueChange = { pushBody = it }, label = { Text("Push üzenet") }, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            SuliBellPrimaryCtaButton(
                text = "Push küldése",
                icon = Icons.Rounded.NotificationsActive,
                enabled = !busy && pushBody.isNotBlank(),
                onClick = {
                    vm.sendPush(pushTitle, pushBody)
                    pushBody = ""
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Szavazások
        SuliBellCard {
            SectionTag(text = "Szavazások", dotColor = pal.brandAccent)
            Spacer(modifier = Modifier.height(8.dp))
            dash.polls.forEach { p ->
                val counts = dash.pollCounts[p.id].orEmpty()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = pal.keyBg,
                    border = BorderStroke(1.dp, if (p.active) pal.brandAccent.copy(alpha = 0.5f) else pal.line)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "${p.question} (${if (p.active) "aktív" else "lezárt"})",
                            color = pal.fg,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        p.options.forEachIndexed { idx, opt ->
                            Text("• $opt: ${counts.getOrNull(idx) ?: 0} szavazat", color = pal.muted, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallChoiceChip(if (p.active) "Lezárás" else "Újraaktiválás", p.active) {
                                vm.setPollActive(p.id, !p.active)
                            }
                            SmallChoiceChip("Törlés", false, tint = pal.lessonAccent) {
                                vm.deletePoll(p.id)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = pollQ, onValueChange = { pollQ = it }, label = { Text("Új kérdés") }, singleLine = true, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = pollOpt1, onValueChange = { pollOpt1 = it }, label = { Text("1. opció") }, singleLine = true, colors = fc, modifier = Modifier.weight(1f))
                OutlinedTextField(value = pollOpt2, onValueChange = { pollOpt2 = it }, label = { Text("2. opció") }, singleLine = true, colors = fc, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = pollOpt3, onValueChange = { pollOpt3 = it }, label = { Text("3. (opc.)") }, singleLine = true, colors = fc, modifier = Modifier.weight(1f))
                OutlinedTextField(value = pollOpt4, onValueChange = { pollOpt4 = it }, label = { Text("4. (opc.)") }, singleLine = true, colors = fc, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            val validOpts = listOf(pollOpt1, pollOpt2, pollOpt3, pollOpt4).map { it.trim() }.filter { it.isNotEmpty() }
            SuliBellPrimaryCtaButton(
                text = "Új szavazás indítása",
                enabled = !busy && pollQ.isNotBlank() && validOpts.size >= 2,
                onClick = {
                    vm.createPoll(pollQ, validOpts)
                    pollQ = ""; pollOpt1 = ""; pollOpt2 = ""; pollOpt3 = ""; pollOpt4 = ""
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminScheduleSection(
    dash: AdminDashboardData,
    todayIso: String,
    vm: AdminViewModel,
    busy: Boolean
) {
    val pal = LocalSuliBellPalette.current
    val fc = adminFieldColors()

    var selectedScheduleId by remember(dash.schedules) {
        mutableStateOf(dash.schedules.firstOrNull { it.isDefault }?.id ?: dash.schedules.firstOrNull()?.id.orEmpty())
    }
    val curSchedule = dash.schedules.firstOrNull { it.id == selectedScheduleId } ?: dash.schedules.firstOrNull()
    var newScheduleName by remember { mutableStateOf("") }
    var editingLesson by remember { mutableStateOf<LessonDto?>(null) }

    var sdDay by remember { mutableStateOf(todayIso) }
    var closedDay by remember { mutableStateOf(todayIso) }
    var closedReason by remember { mutableStateOf("") }
    var cdTitle by remember { mutableStateOf("") }
    var cdDate by remember { mutableStateOf(todayIso) }
    var cdTime by remember { mutableStateOf("08:00") }
    var yearStart by remember(dash.settingsJson) { mutableStateOf(dash.settingString("year_start")) }
    var yearEnd by remember(dash.settingsJson) { mutableStateOf(dash.settingString("year_end")) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Csengetési rendek
        SuliBellCard {
            SectionTag(text = "Csengetési rendek", dotColor = pal.brandAccent)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                dash.schedules.forEach { s ->
                    SmallChoiceChip(if (s.isDefault) "★ ${s.name}" else s.name, s.id == curSchedule?.id) {
                        selectedScheduleId = s.id
                    }
                }
            }
            if (curSchedule != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!curSchedule.isDefault) {
                        SmallChoiceChip("Alapértelmezetté tétel", true) { vm.setDefaultSchedule(curSchedule.id) }
                    }
                    if (dash.schedules.size > 1) {
                        SmallChoiceChip("Rend törlése", false, tint = pal.lessonAccent) { vm.deleteSchedule(curSchedule.id) }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                val sorted = curSchedule.lessons.sortedBy { it.position }
                sorted.forEach { lesson ->
                    AdminListRow(
                        title = "${lesson.label} (${lesson.startTime.take(5)}–${lesson.endTime.take(5)})",
                        subtitle = null,
                        onEdit = { editingLesson = lesson },
                        onDelete = { vm.deleteLesson(lesson.id) }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                SuliBellKeyButton(
                    onClick = {
                        val nextPos = (sorted.maxOfOrNull { it.position } ?: 0) + 1
                        vm.addLesson(curSchedule.id, "$nextPos. óra", "08:00", "08:45", nextPos)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = pal.brandAccent, modifier = Modifier.size(16.dp))
                        Text("Új óra hozzáadása", color = pal.fg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = newScheduleName, onValueChange = { newScheduleName = it }, label = { Text("Új rend neve") }, singleLine = true, colors = fc, modifier = Modifier.weight(1f))
                SuliBellKeyButton(onClick = {
                    vm.createSchedule(newScheduleName)
                    newScheduleName = ""
                }) {
                    Text("Létrehoz", color = pal.brandAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Különleges napok
        SuliBellCard {
            SectionTag(text = "Különleges napok", dotColor = pal.beforeAccent)
            Spacer(modifier = Modifier.height(8.dp))
            dash.scheduleDates.take(10).forEach { sd ->
                val name = dash.schedules.firstOrNull { it.id == sd.scheduleId }?.name ?: sd.scheduleId
                AdminListRow(title = sd.day, subtitle = name, onDelete = { vm.deleteScheduleDate(sd.id) })
            }
            if (curSchedule != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = sdDay, onValueChange = { sdDay = it }, label = { Text("Dátum (ÉÉÉÉ-HH-NN)") }, singleLine = true, colors = fc, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                SuliBellKeyButton(
                    onClick = { vm.upsertScheduleDate(sdDay, curSchedule.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("„${curSchedule.name}” beállítása erre a napra", color = pal.fg, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }

        // Tanítás nélküli napok
        SuliBellCard {
            SectionTag(text = "Tanítás nélküli napok", dotColor = pal.lessonAccent)
            Spacer(modifier = Modifier.height(8.dp))
            dash.closedDays.take(12).forEach { cd ->
                AdminListRow(title = cd.day, subtitle = cd.reason, onDelete = { vm.deleteClosedDay(cd.id) })
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = closedDay, onValueChange = { closedDay = it }, label = { Text("Dátum") }, singleLine = true, colors = fc, modifier = Modifier.weight(1f))
                OutlinedTextField(value = closedReason, onValueChange = { closedReason = it }, label = { Text("Indok") }, singleLine = true, colors = fc, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            SuliBellPrimaryCtaButton(
                text = "Szünnap mentése",
                enabled = !busy && closedDay.isNotBlank(),
                onClick = {
                    vm.upsertClosedDay(closedDay, closedReason.ifBlank { "Tanítási szünet" })
                    closedReason = ""
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Visszaszámlálók
        SuliBellCard {
            SectionTag(text = "Visszaszámlálók", dotColor = pal.breakAccent)
            Spacer(modifier = Modifier.height(8.dp))
            dash.countdowns.forEach { c ->
                AdminListRow(title = c.title, subtitle = "${c.targetDate} ${c.targetTime.take(5)}", onDelete = { vm.deleteCountdown(c.id) })
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = cdTitle, onValueChange = { cdTitle = it }, label = { Text("Esemény címe") }, singleLine = true, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = cdDate, onValueChange = { cdDate = it }, label = { Text("Dátum") }, singleLine = true, colors = fc, modifier = Modifier.weight(1f))
                OutlinedTextField(value = cdTime, onValueChange = { cdTime = it }, label = { Text("Idő (ÓÓ:PP)") }, singleLine = true, colors = fc, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            SuliBellPrimaryCtaButton(
                text = "Visszaszámláló hozzáadása",
                enabled = !busy && cdTitle.isNotBlank() && cdDate.isNotBlank(),
                onClick = {
                    vm.addCountdown(cdTitle, "other", cdDate, cdTime)
                    cdTitle = ""
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Tanév határai
        SuliBellCard {
            SectionTag(text = "Tanév határai", dotColor = pal.brandAccent)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = yearStart, onValueChange = { yearStart = it }, label = { Text("Kezdet") }, singleLine = true, colors = fc, modifier = Modifier.weight(1f))
                OutlinedTextField(value = yearEnd, onValueChange = { yearEnd = it }, label = { Text("Vége") }, singleLine = true, colors = fc, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            SuliBellKeyButton(
                onClick = {
                    vm.updateSettings(
                        buildJsonObject {
                            put("year_start", JsonPrimitive(yearStart.trim()))
                            put("year_end", JsonPrimitive(yearEnd.trim()))
                        },
                        "Tanév határai mentve."
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Tanév mentése", color = pal.fg, fontWeight = FontWeight.Bold)
            }
        }
    }

    editingLesson?.let { lesson ->
        var lbl by remember(lesson.id) { mutableStateOf(lesson.label) }
        var st by remember(lesson.id) { mutableStateOf(lesson.startTime.take(5)) }
        var en by remember(lesson.id) { mutableStateOf(lesson.endTime.take(5)) }
        AlertDialog(
            onDismissRequest = { editingLesson = null },
            containerColor = pal.panel,
            title = { Text("Óra szerkesztése", color = pal.fg, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = lbl, onValueChange = { lbl = it }, label = { Text("Megnevezés") }, singleLine = true, colors = fc)
                    OutlinedTextField(value = st, onValueChange = { st = it }, label = { Text("Kezdés (ÓÓ:PP)") }, singleLine = true, colors = fc)
                    OutlinedTextField(value = en, onValueChange = { en = it }, label = { Text("Vége (ÓÓ:PP)") }, singleLine = true, colors = fc)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.updateLesson(lesson.id, lbl, st, en)
                    editingLesson = null
                }) { Text("Mentés", color = pal.brandAccent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { editingLesson = null }) { Text("Mégse") }
            }
        )
    }
}

@Composable
private fun AdminMusicSection(
    dash: AdminDashboardData,
    vm: AdminViewModel,
    busy: Boolean
) {
    val pal = LocalSuliBellPalette.current
    val context = LocalContext.current
    val fc = adminFieldColors()
    var newRadioTitle by remember { mutableStateOf("") }
    var newRadioYt by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SuliBellCard {
            SectionTag(text = "Zenegép beállítások", dotColor = pal.breakAccent)
            Spacer(modifier = Modifier.height(8.dp))
            AdminSwitchRow(
                "Szüneti zenelejátszó engedélyezése",
                dash.settingBoolean("break_videos", true)
            ) { checked ->
                vm.updateSettings(buildJsonObject { put("break_videos", JsonPrimitive(checked)) })
            }
            if (dash.djNowTitle != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Most szól: ${dash.djNowTitle}", color = pal.breakAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    SmallChoiceChip("Auto műsor", true, icon = Icons.Rounded.Stop) { vm.clearDjNow() }
                }
            }
        }

        // Jóváhagyásra váró
        SuliBellCard(accentBorder = if (dash.pendingWishes.isNotEmpty()) pal.beforeAccent.copy(alpha = 0.55f) else pal.line) {
            SectionTag(text = "Jóváhagyásra váró (${dash.pendingWishes.size} db)", dotColor = pal.beforeAccent)
            Spacer(modifier = Modifier.height(8.dp))
            if (dash.pendingWishes.isEmpty()) {
                Text("Nincs jóváhagyásra váró zene.", color = pal.muted, fontSize = 12.sp)
            } else {
                dash.pendingWishes.forEach { w ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = pal.keyBg,
                        border = BorderStroke(1.dp, pal.line)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "${w.title}${if (w.isVip) " ★ VIP" else ""}",
                                color = pal.fg,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text("${w.requester ?: "Névtelen"} • ${w.day}", color = pal.muted, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SmallChoiceChip("Elfogadás", true, icon = Icons.Rounded.Check) {
                                    vm.approveSong(w.songId)
                                }
                                if (!w.ytId.isNullOrBlank()) {
                                    SmallChoiceChip("YT", false, icon = Icons.AutoMirrored.Rounded.OpenInNew) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://youtu.be/${w.ytId}")))
                                        }
                                    }
                                }
                                SmallChoiceChip("Elutasítás", false, tint = pal.lessonAccent, icon = Icons.Rounded.Delete) {
                                    vm.deleteSong(w.songId)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Elfogadott sor
        SuliBellCard {
            SectionTag(text = "Elfogadott szüneti sor (${dash.approvedWishes.size} db)", dotColor = pal.brandAccent)
            Spacer(modifier = Modifier.height(8.dp))
            if (dash.approvedWishes.isEmpty()) {
                Text("Nincs elfogadott szüneti zene.", color = pal.muted, fontSize = 12.sp)
            } else {
                dash.approvedWishes.take(25).forEach { w ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = pal.keyBg,
                        border = BorderStroke(1.dp, pal.line)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(w.title, color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${w.requester ?: "Névtelen"} • ${w.votes} szavazat", color = pal.muted, fontSize = 11.sp)
                            }
                            if (!w.ytId.isNullOrBlank()) {
                                IconButton(
                                    onClick = { vm.playSongNow(w.title, w.ytId, w.requester.orEmpty()) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Lejátszás", tint = pal.brandAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(
                                onClick = { vm.deleteSong(w.songId) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Törlés", tint = pal.lessonAccent, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }
        }

        // SuliRádió lista
        SuliBellCard {
            SectionTag(text = "SuliRádió egyedi lista (${dash.radioTracks.size})", dotColor = pal.breakAccent)
            Spacer(modifier = Modifier.height(8.dp))
            dash.radioTracks.forEachIndexed { idx, track ->
                AdminListRow(
                    title = track.title,
                    subtitle = "YouTube ID: ${track.ytId}",
                    onDelete = {
                        vm.saveRadioTracks(dash.radioTracks.filterIndexed { i, _ -> i != idx })
                    }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = newRadioTitle, onValueChange = { newRadioTitle = it }, label = { Text("Dal címe") }, singleLine = true, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = newRadioYt, onValueChange = { newRadioYt = it }, label = { Text("YouTube ID (11 karakter)") }, singleLine = true, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            SuliBellPrimaryCtaButton(
                text = "Hozzáadás a SuliRádióhoz",
                enabled = !busy && newRadioTitle.isNotBlank() && newRadioYt.isNotBlank(),
                onClick = {
                    val cleanYt = newRadioYt.trim().take(11)
                    vm.saveRadioTracks(dash.radioTracks + AdminRadioTrackDto(newRadioTitle.trim(), cleanYt))
                    newRadioTitle = ""; newRadioYt = ""
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUsersSection(
    dash: AdminDashboardData,
    vm: AdminViewModel,
    busy: Boolean
) {
    val pal = LocalSuliBellPalette.current
    val fc = adminFieldColors()
    var searchQuery by remember { mutableStateOf("") }
    var editingProfile by remember { mutableStateOf<AdminProfileRowDto?>(null) }
    var bannedDraft by remember(dash.bannedWords) { mutableStateOf(dash.bannedWords.joinToString(", ")) }

    val filteredProfiles = remember(dash.profiles, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) dash.profiles.take(40)
        else dash.profiles.filter { it.playerName.lowercase().contains(q) }.take(40)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // PIN kérelmek
        if (dash.pinResetRequests.isNotEmpty()) {
            SuliBellCard(accentBorder = pal.lessonAccent.copy(alpha = 0.55f)) {
                SectionTag(text = "Elfelejtett PIN kérelmek (${dash.pinResetRequests.size})", dotColor = pal.lessonAccent)
                Spacer(modifier = Modifier.height(8.dp))
                dash.pinResetRequests.forEach { req ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = pal.keyBg,
                        border = BorderStroke(1.dp, pal.line)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(req.playerName, color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            if (!req.note.isNullOrBlank()) {
                                Text(req.note, color = pal.muted, fontSize = 11.sp)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SmallChoiceChip("PIN nullázás", true, icon = Icons.Rounded.LockReset) {
                                    vm.resetPlayerPin(req.playerId)
                                }
                                SmallChoiceChip("Elutasítás", false, tint = pal.lessonAccent) {
                                    vm.dismissPinReset(req.id)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Profilok keresővel
        SuliBellCard {
            SectionTag(text = "Játékosprofilok (${dash.profiles.size})", dotColor = pal.brandAccent)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Keresés név vagy osztály alapján") },
                singleLine = true,
                colors = fc,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            filteredProfiles.forEach { p ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clickable { editingProfile = p },
                    shape = RoundedCornerShape(10.dp),
                    color = pal.keyBg,
                    border = BorderStroke(1.dp, pal.line)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.playerName, color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            if (p.roles.isNotEmpty() || p.vipTier != null) {
                                Spacer(modifier = Modifier.height(3.dp))
                                RoleBadgesRow(roles = p.roles, vipTier = p.vipTier)
                            }
                        }
                        Text(if (p.hasPin) "PIN ✓" else "Nincs PIN", color = pal.muted, fontSize = 11.sp)
                    }
                }
            }
        }

        // AutoMod tiltott szavak
        SuliBellCard {
            SectionTag(text = "AutoMod tiltott szavak", dotColor = pal.beforeAccent)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = bannedDraft,
                onValueChange = { bannedDraft = it },
                label = { Text("Vesszővel elválasztva") },
                colors = fc,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            SuliBellPrimaryCtaButton(
                text = "Tiltott szavak mentése",
                enabled = !busy,
                onClick = {
                    val list = bannedDraft.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    vm.saveBannedWords(list)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    editingProfile?.let { p ->
        var selectedRoles by remember(p.playerId) { mutableStateOf(p.roles.toSet()) }
        var selectedVip by remember(p.playerId) { mutableStateOf(p.vipTier) }
        var twoFaEmail by remember(p.playerId) { mutableStateOf(p.twoFaEmail.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingProfile = null },
            containerColor = pal.panel,
            title = { Text(p.playerName, color = pal.fg, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Rangok", color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ALL_ROLE_OPTIONS.forEach { (id, label) ->
                            val active = selectedRoles.contains(id)
                            SmallChoiceChip(label, active) {
                                selectedRoles = if (active) selectedRoles - id else selectedRoles + id
                            }
                        }
                    }
                    Text("VIP szint", color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallChoiceChip("Nincs", selectedVip == null) { selectedVip = null }
                        SmallChoiceChip("VIP", selectedVip == "standard") { selectedVip = "standard" }
                        SmallChoiceChip("Top VIP", selectedVip == "top") { selectedVip = "top" }
                    }
                    OutlinedTextField(
                        value = twoFaEmail,
                        onValueChange = { twoFaEmail = it },
                        label = { Text("2FA e-mail cím") },
                        singleLine = true,
                        colors = fc,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallChoiceChip("PIN nullázás", false, tint = pal.beforeAccent) {
                            vm.resetPlayerPin(p.playerId)
                            editingProfile = null
                        }
                        SmallChoiceChip("Profil törlése", false, tint = pal.lessonAccent) {
                            vm.deletePlayerProfile(p.playerId)
                            editingProfile = null
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (selectedRoles != p.roles.toSet()) vm.setPlayerRoles(p.playerId, selectedRoles.toList())
                    if (selectedVip != p.vipTier) vm.setPlayerVip(p.playerId, selectedVip)
                    if (twoFaEmail.trim() != p.twoFaEmail.orEmpty()) vm.setProfile2faEmail(p.playerId, twoFaEmail)
                    editingProfile = null
                }) { Text("Mentés", color = pal.brandAccent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { editingProfile = null }) { Text("Mégse") }
            }
        )
    }
}

@Composable
private fun AdminSettingsSection(
    dash: AdminDashboardData,
    vm: AdminViewModel,
    busy: Boolean
) {
    val pal = LocalSuliBellPalette.current
    val fc = adminFieldColors()

    var schoolName by remember(dash.schoolName) { mutableStateOf(dash.schoolName) }
    var siteVersion by remember(dash.settingsJson) { mutableStateOf(dash.settingString("site_version")) }
    var versionNote by remember(dash.settingsJson) { mutableStateOf(dash.settingString("version_note")) }

    var maintActive by remember(dash.maintConfig) { mutableStateOf(dash.maintConfig.active) }
    var maintMsg by remember(dash.maintConfig) { mutableStateOf(dash.maintConfig.message) }
    var maintUntil by remember(dash.maintConfig) { mutableStateOf(dash.maintConfig.until) }

    var appVersion by remember(dash.appConfig) { mutableStateOf(dash.appConfig.latestVersion) }
    var appUrl by remember(dash.appConfig) { mutableStateOf(dash.appConfig.apkUrl) }
    var appNotes by remember(dash.appConfig) { mutableStateOf(dash.appConfig.releaseNotes) }
    var appBanner by remember(dash.appConfig) { mutableStateOf(dash.appConfig.inAppBannerEnabled) }
    var appBannerText by remember(dash.appConfig) { mutableStateOf(dash.appConfig.inAppBannerText) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SuliBellCard {
            SectionTag(text = "Általános beállítások", dotColor = pal.brandAccent)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = schoolName, onValueChange = { schoolName = it }, label = { Text("Iskola neve") }, singleLine = true, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            SuliBellKeyButton(onClick = { vm.updateSchoolName(schoolName) }, modifier = Modifier.fillMaxWidth()) {
                Text("Név mentése", color = pal.fg, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = siteVersion, onValueChange = { siteVersion = it }, label = { Text("Oldal verzió") }, singleLine = true, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = versionNote, onValueChange = { versionNote = it }, label = { Text("Verzió melletti rövid közlemény") }, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            SuliBellPrimaryCtaButton(
                text = "Verzió adatok mentése",
                enabled = !busy,
                onClick = {
                    vm.updateSettings(
                        buildJsonObject {
                            put("site_version", JsonPrimitive(siteVersion.trim()))
                            put("version_note", JsonPrimitive(versionNote.trim()))
                        },
                        "Verzió adatok mentve."
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            AdminSwitchRow("Csengőhang (web)", dash.settingBoolean("sound_enabled", true)) {
                vm.updateSettings(buildJsonObject { put("sound_enabled", JsonPrimitive(it)) })
            }
            AdminSwitchRow("AI asszisztens (Ask)", dash.settingBoolean("ask_enabled", true)) {
                vm.updateSettings(buildJsonObject { put("ask_enabled", JsonPrimitive(it)) })
            }
            AdminSwitchRow("Pihenő mód", dash.settingBoolean("rest_mode", false)) {
                vm.updateSettings(buildJsonObject { put("rest_mode", JsonPrimitive(it)) })
            }
            AdminSwitchRow("Időjárás kijelzés", dash.settingBoolean("weather_enabled", true)) {
                vm.updateSettings(buildJsonObject { put("weather_enabled", JsonPrimitive(it)) })
            }
        }

        // Karbantartás
        SuliBellCard {
            SectionTag(text = "Karbantartás képernyő", dotColor = pal.lessonAccent)
            Spacer(modifier = Modifier.height(8.dp))
            AdminSwitchRow("Karbantartási mód aktív", maintActive) { maintActive = it }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = maintMsg, onValueChange = { maintMsg = it }, label = { Text("Üzenet") }, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = maintUntil, onValueChange = { maintUntil = it }, label = { Text("Várható befejezés") }, singleLine = true, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            SuliBellPrimaryCtaButton(
                text = "Karbantartás mentése",
                enabled = !busy,
                onClick = { vm.saveMaintConfig(AdminMaintConfigDto(maintActive, maintMsg, maintUntil)) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Android kiadás
        SuliBellCard {
            SectionTag(text = "Android app kiadás", dotColor = pal.breakAccent)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = appVersion, onValueChange = { appVersion = it }, label = { Text("Legfrissebb verzió") }, singleLine = true, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = appUrl, onValueChange = { appUrl = it }, label = { Text("APK letöltési URL") }, singleLine = true, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = appNotes, onValueChange = { appNotes = it }, label = { Text("Kiadási megjegyzés") }, colors = fc, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            AdminSwitchRow("Üzenetsáv az appban", appBanner) { appBanner = it }
            if (appBanner) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(value = appBannerText, onValueChange = { appBannerText = it }, label = { Text("Üzenetsáv szövege") }, colors = fc, modifier = Modifier.fillMaxWidth())
            }
            Spacer(modifier = Modifier.height(8.dp))
            SuliBellPrimaryCtaButton(
                text = "App beállítások mentése",
                enabled = !busy,
                onClick = {
                    vm.saveAppConfig(
                        dash.appConfig.copy(
                            latestVersion = appVersion.trim(),
                            apkUrl = appUrl.trim(),
                            releaseNotes = appNotes.trim(),
                            inAppBannerEnabled = appBanner,
                            inAppBannerText = appBannerText.trim()
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AdminAuditLogSection(dash: AdminDashboardData) {
    val pal = LocalSuliBellPalette.current
    val tableNames = mapOf(
        "schools" to "Iskola",
        "settings" to "Beállítások",
        "schedules" to "Csengetési rend",
        "lessons" to "Óra",
        "closed_days" to "Tanítás nélküli nap",
        "countdowns" to "Visszaszámláló",
        "announcements" to "Közlemény",
        "schedule_dates" to "Különleges nap",
        "changes" to "Változás",
        "menus" to "Étlap",
        "polls" to "Szavazás",
        "jukebox_songs" to "Zenegép"
    )
    val actionNames = mapOf(
        "INSERT" to "létrehozás",
        "UPDATE" to "módosítás",
        "DELETE" to "törlés"
    )

    SuliBellCard {
        SectionTag(text = "Módosítási napló (utolsó ${dash.auditLogs.size})", dotColor = pal.muted)
        Spacer(modifier = Modifier.height(8.dp))
        if (dash.auditLogs.isEmpty()) {
            Text("Nincs naplóbejegyzés.", color = pal.muted, fontSize = 12.sp)
        } else {
            dash.auditLogs.forEach { entry ->
                val data = entry.newData ?: entry.oldData
                val label = listOf("title", "name", "label", "text", "reason", "day")
                    .firstNotNullOfOrNull { k -> data?.get(k)?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } }
                    .orEmpty()
                    .take(60)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                ) {
                    Text(
                        text = "${tableNames[entry.tableName] ?: entry.tableName} • ${actionNames[entry.action] ?: entry.action}",
                        color = pal.fg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (label.isNotEmpty()) {
                        Text(label, color = pal.muted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    entry.createdAt?.let {
                        Text(it.take(16).replace('T', ' '), color = pal.muted.copy(alpha = 0.7f), fontSize = 10.sp)
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(pal.line.copy(alpha = 0.45f)))
            }
        }
    }
}

@Composable
private fun AdminListRow(
    title: String,
    subtitle: String?,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val pal = LocalSuliBellPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = pal.muted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (onEdit != null) {
            IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.EditNote, contentDescription = "Szerkesztés", tint = pal.brandAccent, modifier = Modifier.size(18.dp))
            }
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Delete, contentDescription = "Törlés", tint = pal.lessonAccent, modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
private fun AdminSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val pal = LocalSuliBellPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = pal.fg, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF002109),
                checkedTrackColor = pal.brandAccent
            )
        )
    }
}

@Composable
private fun SmallChoiceChip(
    label: String,
    selected: Boolean,
    tint: Color? = null,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val pal = LocalSuliBellPalette.current
    val accent = tint ?: pal.brandAccent
    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) accent.copy(alpha = 0.16f) else pal.keyBg,
        border = BorderStroke(1.dp, if (selected) accent else pal.line)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = if (selected) accent else pal.fg, modifier = Modifier.size(13.dp))
            }
            Text(
                text = label,
                color = tint ?: if (selected) accent else pal.fg,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun adminFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalSuliBellPalette.current.brandAccent,
    unfocusedBorderColor = LocalSuliBellPalette.current.line,
    focusedContainerColor = LocalSuliBellPalette.current.keyBg,
    unfocusedContainerColor = LocalSuliBellPalette.current.keyBg,
    focusedTextColor = LocalSuliBellPalette.current.fg,
    unfocusedTextColor = LocalSuliBellPalette.current.fg,
    focusedLabelColor = LocalSuliBellPalette.current.brandAccent,
    unfocusedLabelColor = LocalSuliBellPalette.current.muted,
    cursorColor = LocalSuliBellPalette.current.brandAccent
)
