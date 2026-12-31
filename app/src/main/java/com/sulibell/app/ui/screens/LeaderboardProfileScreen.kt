package com.sulibell.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sulibell.app.data.ArenaLeaderRowDto
import com.sulibell.app.data.SupporterDto
import com.sulibell.app.domain.rankProfileSuggestions
import com.sulibell.app.ui.LiveTickerState
import com.sulibell.app.ui.MainUiState
import com.sulibell.app.ui.components.HexCicaMascot
import com.sulibell.app.ui.components.HexMood
import com.sulibell.app.ui.components.MiniBellStatusBar
import com.sulibell.app.ui.components.RoleBadgesRow
import com.sulibell.app.ui.components.SuliBellCard
import com.sulibell.app.ui.components.SuliBellKeyButton
import com.sulibell.app.ui.components.SuliBellLogoBadge
import com.sulibell.app.ui.components.SuliBellPrimaryCtaButton
import com.sulibell.app.ui.components.SuliBellSegmentedTabs
import com.sulibell.app.ui.theme.LocalSuliBellPalette
import java.text.NumberFormat
import java.util.Locale

private enum class ArenaModeTab(val id: String, val label: String, val shortTitle: String) {
    REFLEX("reflex", "⚡ Reflex", "REFLEX"),
    QUIZ("quiz", "🧠 Villámkvíz", "VILLÁMKVÍZ"),
    SNAKE("snake", "🐍 Snake", "SNAKE")
}

@Composable
fun LeaderboardProfileScreen(
    state: MainUiState,
    tickerState: State<LiveTickerState>,
    onLoginWithPin: (name: String, pin: String) -> Unit,
    onRegisterProfile: (name: String, pin: String) -> Unit,
    onVerifyTwoFa: (code: String, newPin: String?) -> Unit,
    onCancelTwoFa: () -> Unit,
    onResendTwoFa: () -> Unit,
    onRequestPinReset: (name: String) -> Unit,
    onRedeemVipCode: (code: String) -> Unit,
    onLogout: () -> Unit,
    onOpenPapirkosar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    var selectedMode by remember { mutableStateOf(ArenaModeTab.REFLEX) }
    var showVipDialog by remember { mutableStateOf(false) }

    val directoryById = remember(state.community.directory) {
        state.community.directory.associateBy { it.playerId }
    }
    val weeklyChamp = remember(state.community.champions) {
        state.community.champions.firstOrNull { it.period == "prev_week" && it.rank == 1 }
    }
    val monthlyChamp = remember(state.community.champions) {
        state.community.champions.firstOrNull { it.period == "prev_month" && it.rank == 1 }
    }
    val filteredBoard = remember(state.community.leaderboard, selectedMode) {
        state.community.leaderboard
            .filter { it.mode == selectedMode.id }
            .sortedByDescending { it.score }
            .take(15)
    }
    val topClass = remember(state.community.supporters) {
        val counts = mutableMapOf<String, Pair<String, Int>>()
        state.community.supporters.forEach { s ->
            val raw = s.className?.trim().orEmpty()
            if (raw.isNotEmpty()) {
                val key = raw.uppercase().replace(Regex("\\s+"), "")
                val cur = counts[key]
                counts[key] = if (cur != null) cur.first to (cur.second + 1) else raw.uppercase() to 1
            }
        }
        counts.values.maxByOrNull { it.second }
    }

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

        // Player Profile Card
        item {
            PlayerProfileSection(
                state = state,
                onLoginWithPin = onLoginWithPin,
                onRegisterProfile = onRegisterProfile,
                onVerifyTwoFa = onVerifyTwoFa,
                onCancelTwoFa = onCancelTwoFa,
                onResendTwoFa = onResendTwoFa,
                onRequestPinReset = onRequestPinReset,
                onOpenVipDialog = { showVipDialog = true },
                onLogout = onLogout
            )
        }

        // Papírkosár v1.0 launch card
        item {
            SuliBellCard(accentBorder = pal.brandAccent.copy(alpha = 0.4f)) {
                Text(
                    text = "JÁTÉKOK • PAPÍRKOSÁR",
                    color = pal.brandAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Egykezes tantermi dobálós játék, ami offline is működik. Vár a Széria, az Időfutam és a Napi szél játékmód saját toplistával.",
                    color = pal.muted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                SuliBellPrimaryCtaButton(
                    text = "Papírkosár indítása",
                    icon = Icons.Rounded.SportsEsports,
                    onClick = onOpenPapirkosar,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 2-Column Champions Showcase
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChampionMiniCard(
                    title = "HETI BAJNOK",
                    icon = Icons.Rounded.EmojiEvents,
                    name = weeklyChamp?.playerName ?: "Még nyitott",
                    subtitle = weeklyChamp?.let { "${it.wins} győzelem • ${formatScore(it.totalScore)} p" },
                    accent = pal.beforeAccent,
                    modifier = Modifier.weight(1f)
                )
                ChampionMiniCard(
                    title = "HAVI BAJNOK",
                    icon = Icons.Rounded.WorkspacePremium,
                    name = monthlyChamp?.playerName ?: "Még nyitott",
                    subtitle = monthlyChamp?.let { "${it.wins} győzelem • ${formatScore(it.totalScore)} p" },
                    accent = pal.breakAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3-way Segmented Game Mode Tabs
        item {
            val modeTabs = ArenaModeTab.entries
            SuliBellSegmentedTabs(
                tabs = modeTabs.map { it.label },
                selectedIndex = modeTabs.indexOf(selectedMode),
                onSelect = { idx -> selectedMode = modeTabs[idx] },
                accent = pal.brandAccent
            )
        }

        // Unified NAPI TOP 10 Bento Card
        item {
            SuliBellCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "NAPI TOP 10 • ${selectedMode.shortTitle}",
                        color = pal.muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = "Élő",
                        color = pal.brandAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                if (filteredBoard.isEmpty()) {
                    Text(
                        text = "Ma még nincs rögzített pontszám ebben a játékmódban.",
                        color = pal.muted,
                        fontSize = 13.sp
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        filteredBoard.forEachIndexed { idx, row ->
                            val dirEntry = directoryById[row.playerId]
                            LeaderboardRowCard(
                                rank = idx + 1,
                                row = row,
                                roles = dirEntry?.roles.orEmpty(),
                                vipTier = dirEntry?.vipTier,
                                isMe = state.session.playerId.isNotBlank() && row.playerId == state.session.playerId
                            )
                        }
                    }
                }
            }
        }

        // Supporters Wall & Top Class (.sup-top-class)
        if (state.community.supporters.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = pal.brandAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Támogatók fala",
                        color = pal.fg,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            topClass?.let { (clsName, count) ->
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.56f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFFFFD700).copy(alpha = 0.16f),
                                            pal.brandAccent.copy(alpha = 0.12f)
                                        )
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(text = "🏆", fontSize = 22.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LEGTÁMOGATÓBB OSZTÁLY",
                                    color = pal.muted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = clsName,
                                    color = Color(0xFFFDE047),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = pal.brandAccent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, pal.brandAccent.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "$count támogatás",
                                    color = pal.brandAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            itemsIndexed(state.community.supporters.take(20), key = { _, s -> s.id }) { _, sup ->
                SupporterCard(supporter = sup)
            }
        }
    }

    if (showVipDialog) {
        VipRedeemDialog(
            onDismiss = { showVipDialog = false },
            onRedeem = { code ->
                onRedeemVipCode(code)
                showVipDialog = false
            }
        )
    }
}

@Composable
private fun PlayerProfileSection(
    state: MainUiState,
    onLoginWithPin: (String, String) -> Unit,
    onRegisterProfile: (String, String) -> Unit,
    onVerifyTwoFa: (String, String?) -> Unit,
    onCancelTwoFa: () -> Unit,
    onResendTwoFa: () -> Unit,
    onRequestPinReset: (String) -> Unit,
    onOpenVipDialog: () -> Unit,
    onLogout: () -> Unit
) {
    val pal = LocalSuliBellPalette.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var nameInput by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }
    var twoFaCode by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var showSuggestions by remember { mutableStateOf(false) }
    val pinFocusRequester = remember { FocusRequester() }

    val suggestions = remember(tabIndex, nameInput, state.community.directory) {
        if (tabIndex == 0 && nameInput.isNotBlank()) {
            rankProfileSuggestions(nameInput, state.community.directory, 5)
        } else {
            emptyList()
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = pal.brandAccent,
        unfocusedBorderColor = pal.line,
        focusedContainerColor = pal.keyBg,
        unfocusedContainerColor = pal.keyBg,
        focusedTextColor = pal.fg,
        unfocusedTextColor = pal.fg,
        focusedLabelColor = pal.brandAccent,
        unfocusedLabelColor = pal.muted,
        cursorColor = pal.brandAccent
    )

    SuliBellCard(accentBorder = if (state.session.isLoggedIn) pal.brandAccent.copy(alpha = 0.45f) else pal.line) {
        if (state.session.isLoggedIn) {
            val badgeText = extractClassOrInitials(state.session.playerName)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        color = pal.brandAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.5.dp, pal.brandAccent)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = badgeText,
                                color = pal.brandAccent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.session.playerName,
                            color = pal.fg,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        RoleBadgesRow(roles = state.session.roles, vipTier = state.session.vipTier)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = pal.breakAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, pal.breakAccent.copy(alpha = 0.42f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = pal.breakAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Szinkron",
                                color = pal.breakAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onLogout),
                        shape = RoundedCornerShape(10.dp),
                        color = pal.keyBg,
                        border = BorderStroke(1.dp, pal.line)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Kilépés",
                                tint = pal.lessonAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            SuliBellKeyButton(
                onClick = onOpenVipDialog,
                selected = true,
                accent = pal.breakAccent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Diamond,
                        contentDescription = null,
                        tint = pal.breakAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("VIP kód beváltása", color = pal.breakAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        } else if (state.twoFaPending != null) {
            val pending = state.twoFaPending
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = pal.breakAccent
                )
                Text(
                    text = "Kétlépcsős ellenőrzés (2FA)",
                    color = pal.breakAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Elküldtünk egy 6 jegyű kódot a(z) ${pending.maskedEmail} címre (${pending.playerName}).",
                color = pal.muted,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = twoFaCode,
                onValueChange = { twoFaCode = it.filter(Char::isDigit).take(6) },
                label = { Text("6 jegyű e-mail kód") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            if (pending.needsPinUpgrade) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPinInput,
                    onValueChange = { newPinInput = it.filter(Char::isDigit).take(6) },
                    label = { Text("Új 6 jegyű PIN-kód") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SuliBellPrimaryCtaButton(
                    text = "Megerősítés",
                    enabled = !state.authBusy,
                    onClick = {
                        onVerifyTwoFa(
                            twoFaCode,
                            if (pending.needsPinUpgrade) newPinInput else null
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onResendTwoFa, enabled = !state.authBusy) {
                    Text("Újraküldés")
                }
                TextButton(onClick = onCancelTwoFa, enabled = !state.authBusy) {
                    Text("Mégse")
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SuliBellLogoBadge(size = 38.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SuliBell Játékosprofil",
                        color = pal.fg,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Szinkronizált órarend, VIP rangok és Aréna",
                        color = pal.muted,
                        fontSize = 11.sp
                    )
                }
                HexCicaMascot(mood = HexMood.WAVE, size = 44.dp)
            }
            Spacer(modifier = Modifier.height(10.dp))
            SuliBellSegmentedTabs(
                tabs = listOf("PIN belépés", "Új profil"),
                selectedIndex = tabIndex,
                onSelect = {
                    tabIndex = it
                    showSuggestions = it == 0 && nameInput.isNotBlank()
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = nameInput,
                onValueChange = {
                    nameInput = it
                    showSuggestions = tabIndex == 0 && it.isNotBlank()
                },
                label = { Text("Osztály és név (pl. 10.A Kis Péter)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            if (tabIndex == 0 && showSuggestions && suggestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = pal.panel,
                    border = BorderStroke(1.dp, pal.brandAccent.copy(alpha = 0.42f)),
                    shadowElevation = 6.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        suggestions.forEachIndexed { idx, entry ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        nameInput = entry.playerName
                                        showSuggestions = false
                                        pinFocusRequester.requestFocus()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = entry.playerName,
                                    color = pal.fg,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (entry.roles.isNotEmpty() || entry.vipTier != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    RoleBadgesRow(roles = entry.roles, vipTier = entry.vipTier)
                                }
                            }
                            if (idx < suggestions.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(pal.line.copy(alpha = 0.6f))
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = pinInput,
                onValueChange = { pinInput = it.filter(Char::isDigit).take(6) },
                label = { Text("PIN-kód (4 vagy 6 számjegy)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(pinFocusRequester)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SuliBellPrimaryCtaButton(
                    text = if (tabIndex == 0) "Belépés" else "Profil mentése",
                    enabled = !state.authBusy,
                    onClick = {
                        if (tabIndex == 0) onLoginWithPin(nameInput, pinInput)
                        else onRegisterProfile(nameInput, pinInput)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    if (state.authBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF002109))
                    } else {
                        Text(
                            text = if (tabIndex == 0) "Belépés" else "Profil mentése",
                            color = Color(0xFF002109),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                }
                if (tabIndex == 0) {
                    TextButton(
                        onClick = { onRequestPinReset(nameInput) },
                        enabled = !state.authBusy && nameInput.isNotBlank()
                    ) {
                        Text("Elfelejtett PIN", fontSize = 12.sp)
                    }
                }
            }
        }

        state.authError?.let { err ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = err, color = pal.lessonAccent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        state.authMessage?.let { msg ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = msg, color = pal.brandAccent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ChampionMiniCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    name: String,
    subtitle: String?,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = pal.panel,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = title,
                    color = accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = name,
                color = pal.fg,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = pal.muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LeaderboardRowCard(
    rank: Int,
    row: ArenaLeaderRowDto,
    roles: List<String>,
    vipTier: String?,
    isMe: Boolean
) {
    val pal = LocalSuliBellPalette.current
    val bgColor = when {
        rank == 1 -> pal.beforeAccent.copy(alpha = 0.14f)
        rank == 2 -> pal.keyBg
        rank == 3 -> pal.lessonAccent.copy(alpha = 0.11f)
        isMe -> pal.brandAccent.copy(alpha = 0.12f)
        else -> pal.keyBg.copy(alpha = 0.72f)
    }
    val borderColor = when {
        isMe -> pal.brandAccent
        rank == 1 -> pal.beforeAccent.copy(alpha = 0.60f)
        rank == 2 -> pal.muted.copy(alpha = 0.55f)
        rank == 3 -> pal.lessonAccent.copy(alpha = 0.50f)
        else -> pal.line
    }
    val rankColor = when (rank) {
        1 -> pal.beforeAccent
        2 -> pal.fg
        3 -> pal.lessonAccent
        else -> pal.muted
    }
    val scoreColor = when (rank) {
        1 -> pal.beforeAccent
        2 -> pal.brandAccent
        3 -> pal.lessonAccent
        else -> pal.breakAccent
    }
    val roleLine = buildString {
        if (vipTier == "top") append("Top VIP")
        else if (vipTier == "standard") append("VIP")
        val prettyRoles = roles.take(2).map { r ->
            when (r.lowercase()) {
                "owner" -> "Tulaj"
                "admin" -> "Admin"
                "mod" -> "Mod"
                "dj" -> "DJ"
                "og" -> "OG"
                "tester" -> "Tesztelő"
                else -> r
            }
        }
        if (prettyRoles.isNotEmpty()) {
            if (isNotEmpty()) append(" • ")
            append(prettyRoles.joinToString(" • "))
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(if (rank <= 3 || isMe) 1.2.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "#$rank",
                    fontSize = if (rank <= 3) 14.sp else 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = rankColor
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.playerName,
                        color = if (isMe) pal.brandAccent else pal.fg,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (roleLine.isNotEmpty()) {
                        Text(
                            text = roleLine,
                            color = pal.muted,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Text(
                text = "${formatScore(row.score)} p",
                color = scoreColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

private fun formatScore(score: Number): String =
    NumberFormat.getIntegerInstance(Locale.forLanguageTag("hu-HU")).format(score)

private fun extractClassOrInitials(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return "SB"
    val classMatch = Regex("""\b(\d{1,2})\s*\.?\s*([A-Za-z])\b""").find(trimmed)
    if (classMatch != null) {
        return "${classMatch.groupValues[1]}${classMatch.groupValues[2].uppercase()}"
    }
    val parts = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
    return if (parts.size >= 2) {
        "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
    } else {
        trimmed.take(2).uppercase()
    }
}

@Composable
private fun SupporterCard(supporter: SupporterDto) {
    val pal = LocalSuliBellPalette.current
    val accent = if (supporter.isTopTier) Color(0xFFFFD700) else pal.brandAccent
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (supporter.isTopTier) Color.Transparent else pal.panel,
        border = BorderStroke(1.dp, accent.copy(alpha = if (supporter.isTopTier) 0.58f else 0.38f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (supporter.isTopTier) {
                        Modifier.background(
                            Brush.linearGradient(
                                listOf(Color(0xFFFFD700).copy(alpha = 0.12f), pal.panel)
                            )
                        )
                    } else Modifier
                )
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = if (supporter.isTopTier) "👑" else "💚", fontSize = 16.sp)
                Text(text = supporter.name, color = pal.fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                if (!supporter.className.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f))
                    ) {
                        Text(
                            text = supporter.className,
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (!supporter.message.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(5.dp))
                Text(text = "„${supporter.message.trim()}”", color = pal.muted, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun VipRedeemDialog(
    onDismiss: () -> Unit,
    onRedeem: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("VIP kód beváltása") },
        text = {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text("VIP kód") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onRedeem(code) }) { Text("Beváltás") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Mégse") }
        }
    )
}
