package com.sulibell.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sulibell.app.domain.BellScheduleEngine
import com.sulibell.app.domain.ResolvedDayLesson
import com.sulibell.app.ui.MainUiState
import com.sulibell.app.ui.components.MiniBellStatusBar
import com.sulibell.app.ui.components.SectionTag
import com.sulibell.app.ui.components.SuliBellCard
import com.sulibell.app.ui.components.SuliBellKeyButton
import com.sulibell.app.ui.theme.LocalSuliBellPalette
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters

private data class WeekdayTab(val weekday: Int, val label: String)

private val WEEKDAYS = listOf(
    WeekdayTab(1, "Hétfő"),
    WeekdayTab(2, "Kedd"),
    WeekdayTab(3, "Szerda"),
    WeekdayTab(4, "Csütörtök"),
    WeekdayTab(5, "Péntek")
)

@Composable
fun ScheduleScreen(
    state: MainUiState,
    onSavePersonalLesson: (weekday: Int, position: Int, subject: String, room: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSuliBellPalette.current
    val initialWeekday = state.todayDate.dayOfWeek.value.coerceIn(1, 5)
    var selectedWeekday by remember { mutableIntStateOf(initialWeekday) }
    var editingLesson by remember { mutableStateOf<ResolvedDayLesson?>(null) }

    val selectedDate = remember(state.todayDate, selectedWeekday) {
        val monday = state.todayDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        monday.plusDays((selectedWeekday - 1).toLong())
    }
    val selectedIso = selectedDate.toString()
    val closedDay = state.bundle.closedDays.firstOrNull { it.day == selectedIso }
    val dayChanges = remember(state.bundle.changes, selectedIso) {
        state.bundle.changes.filter { it.day == selectedIso }
    }
    val todayWeekdayMap = state.session.mySchedule[state.todayDate.dayOfWeek.value.toString()].orEmpty()
    val personalCurrent = state.snapshot.currentLesson?.let { todayWeekdayMap[it.position.toString()] }
    val (scheduleName, resolvedLessons) = remember(selectedDate, state.nowMillis, state.bundle, state.session.mySchedule) {
        BellScheduleEngine.buildDayScheduleItems(
            date = selectedDate,
            nowMillis = state.nowMillis,
            bundle = state.bundle,
            mySchedule = state.session.mySchedule
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            MiniBellStatusBar(snapshot = state.snapshot, personalCurrent = personalCurrent)
        }

        // Weekday selector full-pill row
        item {
            val onBrand = if (pal.brandAccent.luminance() > 0.42f) Color(0xFF002109) else Color.White
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WEEKDAYS.forEach { tab ->
                    val isSelected = tab.weekday == selectedWeekday
                    val isToday = tab.weekday == state.todayDate.dayOfWeek.value
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { selectedWeekday = tab.weekday },
                        shape = CircleShape,
                        color = if (isSelected) pal.brandAccent else pal.panel,
                        border = if (isSelected) null else BorderStroke(1.dp, pal.line)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isToday && !isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(pal.brandAccent)
                                )
                            }
                            Text(
                                text = tab.label,
                                color = if (isSelected) onBrand else pal.muted,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Closed day notice
        if (closedDay != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = pal.beforeAccent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, pal.beforeAccent.copy(alpha = 0.48f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventBusy,
                            contentDescription = null,
                            tint = pal.beforeAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Mai változás: Tanítási szünet / Zárva",
                                color = pal.beforeAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            if (closedDay.reason.isNotBlank()) {
                                Text(text = closedDay.reason, color = pal.fg, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Day changes
        if (dayChanges.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = pal.beforeAccent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, pal.beforeAccent.copy(alpha = 0.48f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = pal.beforeAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Mai változás",
                                color = pal.beforeAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        dayChanges.forEach { ch ->
                            Text(
                                text = "• ${ch.lessonLabel.ifBlank { "Általános" }}: ${ch.text.ifBlank { ch.kind }}",
                                color = pal.fg,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }

        // Lessons & breaks list (.board)
        if (resolvedLessons.isEmpty()) {
            item {
                SuliBellCard {
                    Text(
                        text = "Erre a napra nincs tanóra rögzítve.",
                        color = pal.muted,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            itemsIndexed(resolvedLessons, key = { _, item -> item.lesson.id }) { idx, item ->
                LessonRowCard(
                    item = item,
                    onClick = { editingLesson = item }
                )

                val nextItem = resolvedLessons.getOrNull(idx + 1)
                if (nextItem != null) {
                    val breakStartSec = BellScheduleEngine.toSec(item.lesson.endTime)
                    val breakEndSec = BellScheduleEngine.toSec(nextItem.lesson.startTime)
                    val breakMinutes = ((breakEndSec - breakStartSec) / 60).coerceAtLeast(0)
                    if (breakMinutes > 0) {
                        val isLunch = item.lesson.position == state.bundle.settings.lunchAfter || breakMinutes >= 20
                        val isBig = !isLunch && breakMinutes >= 15
                        val (breakIcon, breakCol, breakLabel) = when {
                            isLunch -> Triple(Icons.Rounded.Restaurant, pal.brandAccent, "$breakMinutes perc ebédszünet")
                            isBig -> Triple(Icons.Rounded.Notifications, pal.beforeAccent, "$breakMinutes perc nagyszünet")
                            else -> Triple(Icons.Rounded.LocalCafe, pal.breakAccent, "$breakMinutes perc szünet")
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.dp)
                                    .background(pal.line)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = breakIcon,
                                    contentDescription = null,
                                    tint = breakCol,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = breakLabel,
                                    color = breakCol,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.dp)
                                    .background(pal.line)
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "$scheduleName • $selectedIso • Koppints a ceruzára a saját tantárgyhoz",
                    color = pal.muted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }

    editingLesson?.let { target ->
        EditPersonalLessonDialog(
            lessonTitle = target.lesson.label,
            initialSubject = target.personal?.subject.orEmpty(),
            initialRoom = target.personal?.room.orEmpty(),
            onDismiss = { editingLesson = null },
            onSave = { subject, room ->
                onSavePersonalLesson(selectedWeekday, target.lesson.position, subject, room)
                editingLesson = null
            }
        )
    }
}

@Composable
private fun LessonRowCard(
    item: ResolvedDayLesson,
    onClick: () -> Unit
) {
    val pal = LocalSuliBellPalette.current
    val cancelRed = Color(0xFFFF5449)
    val borderColor = when {
        item.isCancelled -> cancelRed.copy(alpha = 0.42f)
        item.isCurrent -> pal.lessonAccent.copy(alpha = 0.72f)
        item.isUpNext -> pal.beforeAccent.copy(alpha = 0.55f)
        else -> pal.line
    }
    val rowAlpha = if (item.isPast && !item.isCurrent) 0.72f else 1f
    val fillStop = item.progress.coerceIn(0.05f, 1f)
    val posLabel = "${item.lesson.position}. óra"
    val subjectText = item.personal?.subject?.takeIf { it.isNotBlank() } ?: item.lesson.label
    val timeRange = "${BellScheduleEngine.fmtHM(item.lesson.startTime)}–${BellScheduleEngine.fmtHM(item.lesson.endTime)}"
    val metaLine = buildString {
        val room = item.personal?.room?.trim().orEmpty()
        if (room.isNotEmpty()) {
            append(room)
            append(" • ")
        }
        append(timeRange)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(rowAlpha)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = pal.panel,
        border = BorderStroke(if (item.isCurrent) 1.3.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .then(
                    if (item.isCurrent) {
                        Modifier.background(
                            Brush.horizontalGradient(
                                0f to pal.lessonAccent.copy(alpha = 0.16f),
                                fillStop to pal.lessonAccent.copy(alpha = 0.08f),
                                (fillStop + 0.01f).coerceAtMost(1f) to Color.Transparent
                            )
                        )
                    } else Modifier
                )
        ) {
            if (item.isCurrent) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(pal.lessonAccent)
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = posLabel,
                    color = when {
                        item.isCancelled -> cancelRed
                        item.isCurrent -> pal.lessonAccent
                        item.isPast -> pal.muted
                        else -> pal.breakAccent
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (item.isCancelled) TextDecoration.LineThrough else TextDecoration.None,
                    modifier = Modifier.width(48.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subjectText,
                        color = if (item.isCancelled) pal.muted else pal.fg,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (item.isCancelled) TextDecoration.LineThrough else TextDecoration.None
                    )
                    Text(
                        text = metaLine,
                        color = pal.muted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (item.isCancelled) TextDecoration.LineThrough else TextDecoration.None
                    )
                }

                when {
                    item.isCurrent -> {
                        Surface(
                            shape = CircleShape,
                            color = pal.lessonAccent.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, pal.lessonAccent.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(pal.lessonAccent)
                                )
                                Text(
                                    text = "MOST",
                                    color = pal.lessonAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    item.isCancelled -> {
                        Surface(
                            shape = CircleShape,
                            color = cancelRed.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, cancelRed.copy(alpha = 0.50f))
                        ) {
                            Text(
                                text = "ELMARAD",
                                color = cancelRed,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    item.isPast -> {
                        Surface(
                            shape = CircleShape,
                            color = pal.keyBg,
                            border = BorderStroke(1.dp, pal.line)
                        ) {
                            Text(
                                text = "VÉGE",
                                color = pal.muted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.size(32.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = pal.keyBg,
                    border = BorderStroke(1.dp, pal.line)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Szerkesztés",
                            tint = pal.muted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditPersonalLessonDialog(
    lessonTitle: String,
    initialSubject: String,
    initialRoom: String,
    onDismiss: () -> Unit,
    onSave: (subject: String, room: String) -> Unit
) {
    var subject by remember { mutableStateOf(initialSubject) }
    var room by remember { mutableStateOf(initialRoom) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$lessonTitle szerkesztése") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Ha beírod a tantárgyat és a termet, az app és a widget is ezt jeleníti meg. Ha „lyukas” vagy „elmarad” szót írsz be, az óra kimarad a visszaszámlálásból.",
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Tantárgy (pl. Matematika)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Terem (pl. 204)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(subject, room) }) {
                Text("Mentés")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Mégse")
            }
        }
    )
}
