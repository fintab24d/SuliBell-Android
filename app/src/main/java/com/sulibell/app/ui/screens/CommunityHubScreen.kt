package com.sulibell.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sulibell.app.data.SongWishItem
import com.sulibell.app.data.SuliBellThemeId
import com.sulibell.app.domain.AdventCatalog
import com.sulibell.app.domain.AdventDoorItem
import com.sulibell.app.domain.BellPhase
import com.sulibell.app.domain.JukeboxValidator
import com.sulibell.app.domain.RadioCatalog
import com.sulibell.app.domain.normalizePlayerNameKey
import com.sulibell.app.ui.LiveTickerState
import com.sulibell.app.ui.MainUiState
import com.sulibell.app.ui.components.ActivePollCard
import com.sulibell.app.ui.components.HexCicaMascot
import com.sulibell.app.ui.components.HexMood
import com.sulibell.app.ui.components.MiniBellStatusBar
import com.sulibell.app.ui.components.SchoolVibeCard
import com.sulibell.app.ui.components.SectionTag
import com.sulibell.app.ui.components.SuliBellCard
import com.sulibell.app.ui.components.SuliBellKeyButton
import com.sulibell.app.ui.components.SuliBellPrimaryCtaButton
import com.sulibell.app.ui.components.SuliBellSegmentedTabs
import com.sulibell.app.ui.theme.LocalSuliBellPalette
import com.sulibell.app.ui.theme.isAdventCalendarSeason
import com.sulibell.app.ui.theme.isChristmasSeason
import kotlinx.coroutines.delay

@Composable
fun CommunityHubScreen(
    state: MainUiState,
    tickerState: State<LiveTickerState>,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    onRefresh: () -> Unit,
    onVotePoll: (String, Int) -> Unit,
    onSendVibe: (String) -> Unit,
    onPreviewYouTubeTitle: (String, (Result<String>) -> Unit) -> Unit,
    onSubmitSong: (String, String?, String) -> Unit,
    onClearJukeboxFeedback: () -> Unit,
    onRunDjAction: (String, String?, String?, String?, String?) -> Unit,
    onOpenAdventDoor: (Int) -> Unit,
    onApplyTheme: (SuliBellThemeId) -> Unit,
    onAskAi: (String) -> Unit,
    onSendFeedback: (String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    val context = LocalContext.current
    val weekdayMap = state.session.mySchedule[state.todayDate.dayOfWeek.value.toString()].orEmpty()
    val personalCurrent = state.snapshot.currentLesson?.let { weekdayMap[it.position.toString()] }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            MiniBellStatusBar(snapshot = tickerState.value.snapshot, personalCurrent = personalCurrent)
            Spacer(modifier = Modifier.height(10.dp))
            SuliBellSegmentedTabs(
                tabs = listOf("Zenekérés", "Szavazás", "AI & Ötlet"),
                icons = listOf(
                    Icons.Rounded.MusicNote,
                    Icons.Rounded.BarChart,
                    Icons.Rounded.AutoAwesome
                ),
                accent = pal.breakAccent,
                selectedIndex = selectedSubTab,
                onSelect = onSelectSubTab
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedSubTab) {
                0 -> {
                    item {
                        JukeboxTabContent(
                            state = state,
                            onPreviewYouTubeTitle = onPreviewYouTubeTitle,
                            onSubmitSong = onSubmitSong,
                            onClearFeedback = onClearJukeboxFeedback,
                            onRunDjAction = onRunDjAction,
                            onOpenYouTube = { ytId ->
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://youtu.be/$ytId"))
                                runCatching { context.startActivity(intent) }
                            }
                        )
                    }
                }

                1 -> {
                    item {
                        val activePoll = state.interactive.activePoll
                        if (activePoll != null) {
                            ActivePollCard(
                                poll = activePoll,
                                counts = state.interactive.pollCounts,
                                myVote = state.interactive.votedPolls[activePoll.id],
                                onVote = { idx -> onVotePoll(activePoll.id, idx) }
                            )
                        } else {
                            SuliBellCard {
                                SectionTag(text = "Iskolai Szavazás", dotColor = pal.brandAccent)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Most nincs aktív szavazás — amint az admin indít egyet, itt azonnal megjelenik!",
                                    color = pal.muted,
                                    fontSize = 13.sp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                SuliBellKeyButton(onClick = onRefresh) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = pal.brandAccent, modifier = Modifier.size(16.dp))
                                        Text("Frissítés", color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SchoolVibeCard(
                            todayDate = state.todayDate,
                            isHolidayTheme = state.effectiveThemeId.isHoliday,
                            counts = state.interactive.vibeCounts,
                            onSendVibe = onSendVibe
                        )
                    }

                    if (isAdventCalendarSeason(state.todayDate) || state.effectiveThemeId.isHoliday) {
                        item {
                            AdventCalendarCard(
                                state = state,
                                onOpenDoor = onOpenAdventDoor,
                                onApplyTheme = onApplyTheme
                            )
                        }
                    }
                }

                else -> {
                    if (state.bundle.settings.askEnabled) {
                        item {
                            AiAssistantCard(
                                state = state,
                                onAskAi = onAskAi
                            )
                        }
                    }

                    item {
                        FeedbackCard(
                            state = state,
                            onSendFeedback = onSendFeedback,
                            onOpenDiscord = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://discord.gg/uHhbhFB5rC"))
                                runCatching { context.startActivity(intent) }
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JukeboxTabContent(
    state: MainUiState,
    onPreviewYouTubeTitle: (String, (Result<String>) -> Unit) -> Unit,
    onSubmitSong: (String, String?, String) -> Unit,
    onClearFeedback: () -> Unit,
    onRunDjAction: (String, String?, String?, String?, String?) -> Unit,
    onOpenYouTube: (String) -> Unit
) {
    val pal = LocalSuliBellPalette.current
    val isWeekend = state.todayDate.dayOfWeek.value >= 6
    val isChristmas = state.effectiveThemeId.isHoliday || isChristmasSeason(state.todayDate)
    val isDj = state.session.isLoggedIn && state.session.roles.any {
        it.equals("dj", true) || it.equals("admin", true) || it.equals("owner", true)
    }
    val isVip = state.session.vipTier != null
    val canCustomYouTube = isVip || isDj || state.session.roles.any {
        it.equals("owner", true) || it.equals("admin", true) || it.equals("tester", true)
    }

    var showForm by rememberSaveable { mutableStateOf(true) }
    var ytInput by rememberSaveable { mutableStateOf("") }
    var pickedYtId by rememberSaveable { mutableStateOf<String?>(null) }
    var catalogQuery by rememberSaveable { mutableStateOf("") }
    var titlePreview by rememberSaveable { mutableStateOf("") }
    var titleFetching by remember { mutableStateOf(false) }
    var titlePreviewError by remember { mutableStateOf<String?>(null) }
    var guestName by rememberSaveable(state.session.playerName, state.prefs.guestDisplayName) {
        mutableStateOf(
            if (state.session.isLoggedIn) state.session.playerName
            else state.prefs.guestDisplayName
        )
    }

    val catalogTracks = remember(isChristmas, state.bundle.siteAnnouncements) {
        RadioCatalog.buildCatalog(isChristmas, state.bundle.siteAnnouncements)
    }
    val filteredCatalog = remember(catalogTracks, catalogQuery) {
        val q = normalizePlayerNameKey(catalogQuery)
        if (q.isEmpty()) catalogTracks
        else catalogTracks.filter {
            normalizePlayerNameKey(it.title).contains(q) || normalizePlayerNameKey(it.artist).contains(q)
        }
    }

    LaunchedEffect(ytInput, pickedYtId) {
        if (pickedYtId != null) {
            titleFetching = false
            titlePreviewError = null
            return@LaunchedEffect
        }
        if (!canCustomYouTube) {
            titleFetching = false
            titlePreviewError = null
            return@LaunchedEffect
        }
        val parsed = JukeboxValidator.parseYouTubeId(ytInput)
        if (parsed == null) {
            titlePreview = ""
            titlePreviewError = null
            titleFetching = false
            return@LaunchedEffect
        }
        if (titlePreview.isNotBlank()) return@LaunchedEffect
        titleFetching = true
        titlePreviewError = null
        delay(350L)
        onPreviewYouTubeTitle(ytInput) { res ->
            titleFetching = false
            res.onSuccess { titlePreview = it }
                .onFailure { titlePreviewError = it.message }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = pal.breakAccent,
        unfocusedBorderColor = pal.line,
        focusedContainerColor = pal.keyBg,
        unfocusedContainerColor = pal.keyBg,
        disabledContainerColor = pal.keyBg.copy(alpha = 0.7f),
        disabledBorderColor = pal.line,
        focusedTextColor = pal.fg,
        unfocusedTextColor = pal.fg,
        disabledTextColor = pal.fg,
        focusedLabelColor = pal.breakAccent,
        unfocusedLabelColor = pal.muted,
        cursorColor = pal.breakAccent
    )

    val liveSongTitle = state.djNow?.title
        ?: if (state.snapshot.phase == BellPhase.BREAK) state.interactive.approvedSongs.firstOrNull()?.title else null
    val liveSongBy = state.djNow?.by
        ?: if (state.snapshot.phase == BellPhase.BREAK) state.interactive.approvedSongs.firstOrNull()?.by else null

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (liveSongTitle != null) {
            SuliBellCard(accentBorder = pal.breakAccent.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF5449))
                        )
                        Text(
                            text = if (state.djNow != null) "MOST SZÓL (SuliDJ)" else "MOST SZÓL",
                            color = Color(0xFFFF5449),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                    }
                    AnimatedEqualizerBars()
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = pal.keyBg,
                        border = BorderStroke(1.dp, pal.breakAccent.copy(alpha = 0.4f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Album,
                                contentDescription = null,
                                tint = pal.breakAccent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = liveSongTitle,
                            color = pal.fg,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!liveSongBy.isNullOrBlank()) {
                            Text(
                                text = "küldi: $liveSongBy",
                                color = pal.muted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (isDj && state.djNow != null) {
                        SuliBellKeyButton(
                            onClick = { onRunDjAction("clear_now", null, null, null, null) },
                            accent = pal.lessonAccent
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Auto műsor", tint = pal.lessonAccent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        if (isWeekend) {
            SuliBellCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HexCicaMascot(mood = HexMood.RADIO, size = 46.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        SectionTag(text = "Szüneti Zenegép", dotColor = pal.breakAccent)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Hétvégén a zenebeküldés és a szüneti lejátszás szünetel — hétfőn az első szünettel újra indul!",
                            color = pal.muted,
                            fontSize = 13.sp
                        )
                    }
                }
            }
            return@Column
        }

        // Song Request Card
        SuliBellCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        showForm = !showForm
                        onClearFeedback()
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddCircle,
                        contentDescription = null,
                        tint = pal.brandAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "ZENE BEKÜLDÉSE",
                        color = pal.fg,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }
                Icon(
                    imageVector = if (showForm) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showForm) "Bezárás" else "Megnyitás",
                    tint = pal.muted,
                    modifier = Modifier.size(22.dp)
                )
            }

            if (state.jukeboxMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = pal.brandAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, pal.brandAccent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "✅ ${state.jukeboxMessage}",
                        color = pal.fg,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (state.jukeboxError != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = pal.lessonAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, pal.lessonAccent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "⚠️ ${state.jukeboxError}",
                        color = pal.fg,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (showForm) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Válassz a SuliRádió listájából (${catalogTracks.size} dal):",
                    color = pal.muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = catalogQuery,
                    onValueChange = { catalogQuery = it },
                    placeholder = { Text("Keresés előadó vagy cím alapján…", color = pal.muted.copy(alpha = 0.7f)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = pal.keyBg,
                    border = BorderStroke(1.dp, pal.line)
                ) {
                    if (filteredCatalog.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "Nincs találat erre a keresésre.",
                                color = pal.muted,
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) {
                            filteredCatalog.forEachIndexed { idx, track ->
                                val selected = pickedYtId == track.ytId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (selected) pal.breakAccent.copy(alpha = 0.16f) else Color.Transparent
                                        )
                                        .clickable {
                                            pickedYtId = track.ytId
                                            ytInput = "https://youtu.be/${track.ytId}"
                                            titlePreview = track.title
                                            titlePreviewError = null
                                            onClearFeedback()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = track.title,
                                        color = if (selected) pal.breakAccent else pal.fg,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Kiválasztva",
                                            tint = pal.breakAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (idx < filteredCatalog.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(pal.line.copy(alpha = 0.45f))
                                    )
                                }
                            }
                        }
                    }
                }

                if (canCustomYouTube) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Vagy egyedi YouTube link (VIP / DJ)", color = pal.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = ytInput,
                        onValueChange = {
                            ytInput = it
                            pickedYtId = null
                            titlePreview = ""
                            onClearFeedback()
                        },
                        placeholder = { Text("https://youtu.be/...", color = pal.muted.copy(alpha = 0.7f)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "A SuliRádió listájából választhatsz — VIP ranggal egyedi YouTube-linket is kérhetsz.",
                        color = pal.muted,
                        fontSize = 11.sp
                    )
                }

                if (titleFetching) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Cím lekérése a YouTube-ról…", color = pal.muted, fontSize = 12.sp)
                } else if (titlePreview.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = pal.brandAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, pal.brandAccent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = pal.brandAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = titlePreview,
                                color = pal.brandAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else if (titlePreviewError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("⚠️ $titlePreviewError", color = pal.lessonAccent, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Beküldő neve / osztálya", color = pal.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = if (state.session.isLoggedIn) state.session.playerName else guestName,
                    onValueChange = { if (!state.session.isLoggedIn) guestName = it },
                    enabled = !state.session.isLoggedIn,
                    placeholder = { Text("pl. 10.A Dani", color = pal.muted.copy(alpha = 0.7f)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isVip) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = pal.beforeAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, pal.beforeAccent.copy(alpha = 0.40f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = pal.beforeAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "VIP elsőbbség aktív: 2 kívánság/szünet",
                                color = pal.beforeAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                val effectiveName = if (state.session.isLoggedIn) state.session.playerName else guestName
                val hasValidPick = if (canCustomYouTube) {
                    pickedYtId != null || JukeboxValidator.parseYouTubeId(ytInput) != null
                } else {
                    pickedYtId != null
                }
                SuliBellPrimaryCtaButton(
                    text = "Zene beküldése",
                    icon = Icons.AutoMirrored.Rounded.Send,
                    enabled = !state.jukeboxBusy && hasValidPick && effectiveName.trim().length >= 2,
                    onClick = {
                        onSubmitSong(pickedYtId ?: ytInput, titlePreview.ifBlank { null }, effectiveName)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.jukeboxBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color(0xFF002109), strokeWidth = 2.dp)
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = Color(0xFF002109), modifier = Modifier.size(18.dp))
                            Text("Zene beküldése", color = Color(0xFF002109), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // Approved Queue
        SuliBellCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionTag(text = "Mai Várólista (${state.interactive.approvedSongs.size})", dotColor = pal.breakAccent)
                Icon(
                    imageVector = Icons.Rounded.QueueMusic,
                    contentDescription = null,
                    tint = pal.breakAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (state.interactive.approvedSongs.isEmpty()) {
                Text(
                    text = "Még nincs jóváhagyott kívánság mára — küldj be egyet elsőként!",
                    color = pal.muted,
                    fontSize = 13.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.interactive.approvedSongs.forEachIndexed { idx, song ->
                        SongQueueRow(
                            rank = idx + 1,
                            song = song,
                            isDj = isDj,
                            isPending = false,
                            onOpenYouTube = onOpenYouTube,
                            onRunDjAction = onRunDjAction
                        )
                    }
                }
            }
        }

        // Pending Queue
        if (state.interactive.pendingSongs.isNotEmpty()) {
            SuliBellCard {
                SectionTag(text = "Jóváhagyásra vár (${state.interactive.pendingSongs.size})", dotColor = pal.beforeAccent)
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.interactive.pendingSongs.forEachIndexed { idx, song ->
                        SongQueueRow(
                            rank = idx + 1,
                            song = song,
                            isDj = isDj,
                            isPending = true,
                            onOpenYouTube = onOpenYouTube,
                            onRunDjAction = onRunDjAction
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedEqualizerBars() {
    val pal = LocalSuliBellPalette.current
    val transition = rememberInfiniteTransition(label = "eq")
    val barColors = listOf(pal.breakAccent, pal.brandAccent, pal.lessonAccent, pal.breakAccent)
    val durations = listOf(420, 560, 380, 510)
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(18.dp)
    ) {
        for (i in 0 until 4) {
            val frac by transition.animateFloat(
                initialValue = 0.28f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = durations[i]),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "eqBar$i"
            )
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((18f * frac).dp)
                    .clip(CircleShape)
                    .background(barColors[i])
            )
        }
    }
}

@Composable
private fun SongQueueRow(
    rank: Int,
    song: SongWishItem,
    isDj: Boolean,
    isPending: Boolean,
    onOpenYouTube: (String) -> Unit,
    onRunDjAction: (String, String?, String?, String?, String?) -> Unit
) {
    val pal = LocalSuliBellPalette.current
    val rankColor = when {
        song.isVip -> pal.beforeAccent
        rank == 2 -> pal.breakAccent
        else -> pal.muted
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = pal.keyBg.copy(alpha = 0.85f),
        border = BorderStroke(
            width = 1.dp,
            color = if (song.isVip) pal.beforeAccent.copy(alpha = 0.45f) else pal.line
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isPending) "⏳" else "#$rank",
                    color = rankColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (song.isVip) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = pal.beforeAccent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = song.title,
                            color = pal.fg,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val sub = buildString {
                        if (song.by.isNotBlank()) append(song.by)
                        if (song.isVip) {
                            if (isNotEmpty()) append(" • ")
                            append("VIP")
                        }
                    }
                    if (sub.isNotEmpty()) {
                        Text(
                            text = sub,
                            color = if (song.isVip) pal.beforeAccent.copy(alpha = 0.85f) else pal.muted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!song.ytId.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenYouTube(song.ytId) },
                        shape = RoundedCornerShape(8.dp),
                        color = pal.panel,
                        border = BorderStroke(1.dp, pal.line)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Megnyitás YouTube-on",
                                tint = pal.breakAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (isDj) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isPending) {
                        SuliBellKeyButton(
                            onClick = { onRunDjAction("approve_song", song.id, null, null, null) },
                            accent = pal.brandAccent
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = "Elfogad", tint = pal.brandAccent, modifier = Modifier.size(15.dp))
                        }
                    }
                    if (!song.ytId.isNullOrBlank()) {
                        SuliBellKeyButton(
                            onClick = { onRunDjAction("play_now", song.id, song.title, song.ytId, song.by) },
                            accent = pal.breakAccent
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Most szóljon", tint = pal.breakAccent, modifier = Modifier.size(15.dp))
                        }
                    }
                    SuliBellKeyButton(
                        onClick = { onRunDjAction("delete_song", song.id, null, null, null) },
                        accent = pal.lessonAccent
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Törlés", tint = pal.lessonAccent, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AdventCalendarCard(
    state: MainUiState,
    onOpenDoor: (Int) -> Unit,
    onApplyTheme: (SuliBellThemeId) -> Unit
) {
    val pal = LocalSuliBellPalette.current
    val todayIso = state.todayDate.toString()
    val litCandles = AdventCatalog.litAdventCandles(state.todayDate)
    var activeDoor by remember { mutableStateOf<AdventDoorItem?>(null) }

    SuliBellCard(accentBorder = pal.beforeAccent.copy(alpha = 0.5f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SectionTag(text = "🎄 Adventi Kalendárium", dotColor = pal.beforeAccent)
            Text(
                text = "🕯️".repeat(litCandles).ifEmpty { "✨" } + " (${state.prefs.adventOpenedDays.size}/26)",
                color = pal.beforeAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AdventCatalog.DOORS.chunked(4).forEach { rowDoors ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowDoors.forEach { door ->
                        val unlocked = door.date <= todayIso
                        val opened = state.prefs.adventOpenedDays.contains(door.day)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = unlocked) {
                                    onOpenDoor(door.day)
                                    activeDoor = door
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                opened -> pal.brandAccent.copy(alpha = 0.16f)
                                unlocked -> pal.beforeAccent.copy(alpha = 0.12f)
                                else -> pal.fg.copy(alpha = 0.04f)
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    opened -> pal.brandAccent.copy(alpha = 0.6f)
                                    unlocked -> pal.beforeAccent.copy(alpha = 0.55f)
                                    else -> pal.line
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (opened) door.icon else if (unlocked) "🎁" else "🔒",
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = door.shortDate,
                                    color = if (unlocked) pal.fg else pal.muted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    repeat(4 - rowDoors.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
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
private fun AiAssistantCard(
    state: MainUiState,
    onAskAi: (String) -> Unit
) {
    val pal = LocalSuliBellPalette.current
    var query by rememberSaveable { mutableStateOf("") }
    val tips = listOf(
        "Mikor van a következő csengetés?",
        "Mi az ebéd ma?",
        "Mikor lesz a következő szünet?",
        "Elmarad ma valamelyik óra?"
    )

    SuliBellCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HexCicaMascot(
                mood = if (state.askBusy) HexMood.THINK else HexMood.WAVE,
                size = 42.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                SectionTag(text = "SuliBell AI Asszisztens", dotColor = pal.breakAccent)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Kérdezz a csengetésről, ebédről vagy változásokról!", color = pal.muted, fontSize = 12.sp)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (state.askMessages.isEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                tips.forEach { tip ->
                    SuliBellKeyButton(
                        onClick = { onAskAi(tip) },
                        accent = pal.breakAccent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(tip, color = pal.fg, fontSize = 12.sp, textAlign = TextAlign.Start)
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.askMessages.takeLast(8).forEach { msg ->
                    val isUser = msg.role == "user"
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isUser) pal.brandAccent.copy(alpha = 0.16f) else pal.fg.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, if (isUser) pal.brandAccent.copy(alpha = 0.45f) else pal.line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isUser) "Te: ${msg.text}" else msg.text,
                            color = pal.fg,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                if (state.askBusy) {
                    Text("Gondolkodik…", color = pal.muted, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Kérdés…") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = pal.breakAccent,
                    unfocusedBorderColor = pal.line,
                    focusedTextColor = pal.fg,
                    unfocusedTextColor = pal.fg,
                    focusedLabelColor = pal.breakAccent,
                    unfocusedLabelColor = pal.muted
                ),
                modifier = Modifier.weight(1f)
            )
            SuliBellKeyButton(
                onClick = {
                    val q = query.trim()
                    if (q.isNotEmpty()) {
                        onAskAi(q)
                        query = ""
                    }
                },
                enabled = !state.askBusy && query.isNotBlank(),
                accent = pal.breakAccent
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Küldés", tint = pal.breakAccent, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun FeedbackCard(
    state: MainUiState,
    onSendFeedback: (String, String, String, String) -> Unit,
    onOpenDiscord: () -> Unit
) {
    val pal = LocalSuliBellPalette.current
    var kind by rememberSaveable { mutableStateOf("idea") }
    var title by rememberSaveable { mutableStateOf("") }
    var details by rememberSaveable { mutableStateOf("") }
    var by by rememberSaveable(state.session.playerName) { mutableStateOf(state.session.playerName) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = pal.brandAccent,
        unfocusedBorderColor = pal.line,
        focusedTextColor = pal.fg,
        unfocusedTextColor = pal.fg,
        focusedLabelColor = pal.brandAccent,
        unfocusedLabelColor = pal.muted
    )

    SuliBellCard {
        SectionTag(text = "💬 Hibajelentés & Ötletek", dotColor = pal.brandAccent)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Küldd el közvetlenül a SuliBell Discord fórumra, vagy lépj be a szerverre!",
            color = pal.muted,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SuliBellKeyButton(
                onClick = { kind = "idea" },
                selected = kind == "idea",
                accent = pal.brandAccent,
                modifier = Modifier.weight(1f)
            ) {
                Text("💡 Ötlet", color = if (kind == "idea") pal.brandAccent else pal.fg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            SuliBellKeyButton(
                onClick = { kind = "bug" },
                selected = kind == "bug",
                accent = pal.lessonAccent,
                modifier = Modifier.weight(1f)
            ) {
                Text("🐛 Hiba", color = if (kind == "bug") pal.lessonAccent else pal.fg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Rövid cím *") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = details,
            onValueChange = { details = it },
            label = { Text("Részletek *") },
            minLines = 2,
            maxLines = 4,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = by,
            onValueChange = { by = it },
            label = { Text("Neved (opcionális)") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        if (!state.feedbackStatus.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(state.feedbackStatus, color = pal.brandAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SuliBellKeyButton(
                onClick = {
                    onSendFeedback(kind, title, details, by)
                    title = ""
                    details = ""
                },
                enabled = !state.feedbackBusy,
                selected = true,
                accent = pal.brandAccent,
                modifier = Modifier.weight(1f)
            ) {
                Text("Küldés", color = pal.brandAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            SuliBellKeyButton(
                onClick = onOpenDiscord,
                accent = pal.breakAccent
            ) {
                Text("💬 Discord", color = pal.breakAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
