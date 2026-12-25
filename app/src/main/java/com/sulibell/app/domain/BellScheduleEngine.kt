package com.sulibell.app.domain

import com.sulibell.app.data.AppPreferencesState
import com.sulibell.app.data.CachedSchoolBundle
import com.sulibell.app.data.ClosedDayDto
import com.sulibell.app.data.DayChangeDto
import com.sulibell.app.data.LessonDto
import com.sulibell.app.data.MyLessonEntry
import com.sulibell.app.data.MyScheduleMap
import com.sulibell.app.data.ScheduleDateDto
import com.sulibell.app.data.ScheduleDto
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class BellPhase {
    BEFORE,
    LESSON,
    BREAK,
    AFTER,
    CLOSED
}

enum class BellEventKind {
    BELL_IN,
    BELL_OUT
}

data class BellSnapshot(
    val phase: BellPhase,
    val statusTitle: String,
    val detailText: String,
    val nextBellLabel: String,
    val nextBellEpochMillis: Long?,
    val remainingSeconds: Long,
    val totalSeconds: Long,
    val elapsedSeconds: Long,
    val progress: Float,
    val isSoon: Boolean,
    val currentLesson: LessonDto? = null,
    val nextLesson: LessonDto? = null,
    val transitionKey: String = "",
    val nextSchoolDayLabel: String? = null
)

data class UpcomingBellAlarm(
    val triggerEpochMillis: Long,
    val kind: BellEventKind,
    val lessonLabel: String,
    val timeText: String
)

data class ResolvedDayLesson(
    val lesson: LessonDto,
    val personal: MyLessonEntry?,
    val isCancelled: Boolean,
    val isCurrent: Boolean,
    val isPast: Boolean,
    val isUpNext: Boolean,
    val progress: Float
)

object BellScheduleEngine {

    private val defaultMonThuLessons = listOf(
        LessonDto("def-1", "1. óra", "08:00:00", "08:45:00", 1),
        LessonDto("def-2", "2. óra", "08:55:00", "09:40:00", 2),
        LessonDto("def-3", "3. óra", "09:50:00", "10:35:00", 3),
        LessonDto("def-4", "4. óra", "10:45:00", "11:30:00", 4),
        LessonDto("def-5", "5. óra", "11:40:00", "12:25:00", 5),
        LessonDto("def-6", "6. óra", "12:35:00", "13:20:00", 6),
        LessonDto("def-7", "7. óra", "13:40:00", "14:25:00", 7)
    )

    val defaultSchedules: List<ScheduleDto> = listOf(
        ScheduleDto(
            id = "offline-default-mon-thu",
            name = "Alapértelmezett csengetési rend (H–Cs)",
            weekdays = listOf(1, 2, 3, 4),
            isDefault = true,
            lessons = defaultMonThuLessons
        ),
        ScheduleDto(
            id = "offline-default-fri",
            name = "Pénteki csengetési rend (6 óra)",
            weekdays = listOf(5),
            isDefault = false,
            lessons = defaultMonThuLessons.take(6)
        )
    )

    val shortened35Schedule: ScheduleDto by lazy {
        val starts = listOf(8 * 60, 8 * 60 + 45, 9 * 60 + 30, 10 * 60 + 20, 11 * 60 + 5, 11 * 60 + 50, 12 * 60 + 35)
        val lessons = starts.mapIndexed { idx, sMin ->
            val eMin = sMin + 35
            LessonDto(
                id = "short35-${idx + 1}",
                label = "${idx + 1}. óra",
                startTime = fmtMinutesAsHms(sMin),
                endTime = fmtMinutesAsHms(eMin),
                position = idx + 1
            )
        }
        ScheduleDto(
            id = "preset-short-35",
            name = "Rövidített csengetési rend (35 p)",
            weekdays = listOf(1, 2, 3, 4, 5),
            isDefault = true,
            lessons = lessons
        )
    }

    fun buildCustomSchedule(
        startHM: String,
        lessonMinutes: Int,
        breakMinutes: Int,
        lessonCount: Int = 7
    ): ScheduleDto {
        val lMin = lessonMinutes.coerceIn(15, 90)
        val bMin = breakMinutes.coerceIn(5, 45)
        val parts = startHM.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(6, 14) ?: 8
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        var cursorMin = h * 60 + m
        val lessons = (1..lessonCount).map { pos ->
            val s = cursorMin
            val e = s + lMin
            cursorMin = e + bMin
            LessonDto(
                id = "custom-$pos",
                label = "$pos. óra",
                startTime = fmtMinutesAsHms(s),
                endTime = fmtMinutesAsHms(e),
                position = pos
            )
        }
        return ScheduleDto(
            id = "preset-custom",
            name = "Egyedi rend (${lMin}p / ${bMin}p)",
            weekdays = listOf(1, 2, 3, 4, 5),
            isDefault = true,
            lessons = lessons
        )
    }

    private fun fmtMinutesAsHms(totalMinutes: Int): String {
        val h = (totalMinutes / 60).coerceIn(0, 23)
        val m = (totalMinutes % 60).coerceIn(0, 59)
        return String.format(Locale.US, "%02d:%02d:00", h, m)
    }

    private val huLocale = Locale.forLanguageTag("hu-HU")
    private val weekdayFormatter = DateTimeFormatter.ofPattern("EEEE", huLocale)
    private val dateMonthDayFormatter = DateTimeFormatter.ofPattern("MMM d., EEEE", huLocale)

    fun effectiveSchedules(bundle: CachedSchoolBundle): List<ScheduleDto> {
        return bundle.schedules.takeIf { it.isNotEmpty() } ?: defaultSchedules
    }

    fun resolveScheduleForDate(
        date: LocalDate,
        bundle: CachedSchoolBundle,
        prefs: AppPreferencesState = AppPreferencesState()
    ): ScheduleDto? {
        val weekday = date.dayOfWeek.value
        val mode = prefs.scheduleOverrideMode.trim()
        if (weekday <= 5) {
            when {
                mode == "short_35" -> return shortened35Schedule
                mode == "custom" -> return buildCustomSchedule(
                    startHM = prefs.customStartHourMinute,
                    lessonMinutes = prefs.customLessonMinutes,
                    breakMinutes = prefs.customBreakMinutes
                )
                mode.startsWith("sch:") -> {
                    val targetId = mode.removePrefix("sch:")
                    effectiveSchedules(bundle).firstOrNull { it.id == targetId }?.let { return it }
                }
            }
        }
        return scheduleForDate(date, effectiveSchedules(bundle), bundle.scheduleDates)
    }

    fun hasPersonalEntry(entry: MyLessonEntry?): Boolean {
        return entry != null && (entry.subject.isNotBlank() || entry.room.isNotBlank())
    }

    fun onlyMyLessons(
        lessons: List<LessonDto>,
        weekday: Int,
        mySchedule: MyScheduleMap
    ): List<LessonDto> {
        val weekdayMap = mySchedule[weekday.toString()].orEmpty()
        val mine = lessons.filter { hasPersonalEntry(weekdayMap[it.position.toString()]) }
        return if (mine.isNotEmpty()) mine else lessons
    }

    fun rawLessonsForDate(
        date: LocalDate,
        bundle: CachedSchoolBundle,
        prefs: AppPreferencesState = AppPreferencesState()
    ): List<LessonDto> {
        return resolveScheduleForDate(date, bundle, prefs)?.lessons?.sortedBy { it.position }.orEmpty()
    }

    fun zoneId(bundle: CachedSchoolBundle): ZoneId {
        return runCatching { ZoneId.of(bundle.settings.timezone.ifBlank { "Europe/Budapest" }) }
            .getOrElse { ZoneId.of("Europe/Budapest") }
    }

    fun toSec(timeStr: String): Int {
        val parts = timeStr.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val s = parts.getOrNull(2)?.toIntOrNull() ?: 0
        return h * 3600 + m * 60 + s
    }

    fun fmtHM(timeStr: String): String {
        val parts = timeStr.trim().split(":")
        val h = parts.getOrNull(0)?.padStart(2, '0') ?: "00"
        val m = parts.getOrNull(1)?.padStart(2, '0') ?: "00"
        return "$h:$m"
    }

    fun fmtCountdown(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun scheduleForDate(
        date: LocalDate,
        schedules: List<ScheduleDto>,
        scheduleDates: List<ScheduleDateDto>
    ): ScheduleDto? {
        val iso = date.toString()
        val overrideId = scheduleDates.firstOrNull { it.day == iso }?.scheduleId
        if (!overrideId.isNullOrBlank()) {
            schedules.firstOrNull { it.id == overrideId }?.let { return it }
        }
        val weekday = date.dayOfWeek.value // 1 = Mon .. 7 = Sun
        return schedules.firstOrNull { it.weekdays.contains(weekday) }
            ?: if (weekday <= 5) schedules.firstOrNull { it.isDefault } else null
    }

    private fun isFreePersonalEntry(entry: MyLessonEntry?): Boolean {
        val subj = entry?.subject?.trim().orEmpty()
        if (subj.isEmpty()) return false
        return Regex("(lyukas|elmarad|nincs\\s*óra|szabad)", RegexOption.IGNORE_CASE).containsMatchIn(subj)
    }

    private fun changeMatchesLesson(change: DayChangeDto, lesson: LessonDto, maxPos: Int): Boolean {
        val lbl = change.lessonLabel.trim().lowercase(huLocale)
        val txt = change.text.trim().lowercase(huLocale)
        val combined = "$lbl ${if (change.kind == "cancel") txt else ""}".trim()
        if (lbl.isEmpty() && txt.isEmpty()) return false

        if (Regex("\\b(minden|összes|egész\\s*nap)\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined)) return true
        if (lbl.isNotEmpty() && lbl == lesson.label.trim().lowercase(huLocale)) return true
        if (maxPos > 0 && lesson.position == maxPos && Regex("\\butolsó\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined)) return true
        if (lesson.position == 1 && Regex("\\belső\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined)) return true

        val src = lbl.ifEmpty { txt }
        val rangeRegex = Regex("(\\d+)\\s*\\.?\\s*[-–—]\\s*(\\d+)")
        rangeRegex.findAll(src).forEach { match ->
            val a = match.groupValues[1].toIntOrNull() ?: return@forEach
            val b = match.groupValues[2].toIntOrNull() ?: return@forEach
            if (lesson.position in minOf(a, b)..maxOf(a, b)) return true
        }

        val cleaned = rangeRegex.replace(src, " ")
        val numRegex = Regex("\\b(\\d+)\\b")
        numRegex.findAll(cleaned).forEach { match ->
            val n = match.groupValues[1].toIntOrNull() ?: return@forEach
            if (n == lesson.position) return true
        }
        return false
    }

    fun isLessonCancelled(
        lesson: LessonDto,
        dayChanges: List<DayChangeDto>,
        personal: MyLessonEntry?,
        maxPos: Int
    ): Boolean {
        if (isFreePersonalEntry(personal)) return true
        return dayChanges.any { c ->
            val isCancel = c.kind == "cancel" ||
                Regex("\\belmarad\\b", RegexOption.IGNORE_CASE).containsMatchIn(c.text) ||
                Regex("\\belmarad\\b", RegexOption.IGNORE_CASE).containsMatchIn(c.lessonLabel)
            isCancel && changeMatchesLesson(c, lesson, maxPos)
        }
    }

    private fun instantFor(date: LocalDate, secOfDay: Int, zone: ZoneId): Long {
        val time = LocalTime.ofSecondOfDay(secOfDay.coerceIn(0, 86399).toLong())
        return ZonedDateTime.of(date, time, zone).toInstant().toEpochMilli()
    }

    fun nextSchoolDay(
        fromDate: LocalDate,
        schedules: List<ScheduleDto>,
        closedDays: List<ClosedDayDto>,
        scheduleDates: List<ScheduleDateDto>
    ): Pair<LocalDate, ScheduleDto>? {
        for (i in 1..60) {
            val d = fromDate.plusDays(i.toLong())
            val iso = d.toString()
            if (closedDays.any { it.day == iso }) continue
            val sch = scheduleForDate(d, schedules, scheduleDates)
            if (sch != null && sch.lessons.isNotEmpty()) {
                return d to sch
            }
        }
        return null
    }

    fun schoolDaysBetween(
        fromDate: LocalDate,
        toDate: LocalDate,
        bundle: CachedSchoolBundle
    ): Int {
        if (toDate.isBefore(fromDate)) return 0
        val schedules = effectiveSchedules(bundle)
        var count = 0
        var d = fromDate
        var guard = 0
        while (!d.isAfter(toDate) && guard < 800) {
            val iso = d.toString()
            val sch = scheduleForDate(d, schedules, bundle.scheduleDates)
            if (sch != null && sch.lessons.isNotEmpty() && bundle.closedDays.none { it.day == iso }) {
                count++
            }
            d = d.plusDays(1)
            guard++
        }
        return count
    }

    fun computeSnapshot(
        nowMillis: Long,
        bundle: CachedSchoolBundle,
        mySchedule: MyScheduleMap = emptyMap(),
        prefs: AppPreferencesState = AppPreferencesState()
    ): BellSnapshot {
        val zone = zoneId(bundle)
        val zdt = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val today = zdt.toLocalDate()
        val todayIso = today.toString()
        val weekday = today.dayOfWeek.value
        val secs = zdt.toLocalTime().toSecondOfDay()

        val schedules = effectiveSchedules(bundle)
        val closedEntry = bundle.closedDays.firstOrNull { it.day == todayIso }
        val schedule = resolveScheduleForDate(today, bundle, prefs)
        val dayChanges = bundle.changes.filter { it.day == todayIso }
        val allLessons = onlyMyLessons(
            schedule?.lessons?.sortedBy { it.position }.orEmpty(),
            weekday,
            mySchedule
        )
        val maxPos = allLessons.maxOfOrNull { it.position } ?: 0

        val weekdayMap = mySchedule[weekday.toString()].orEmpty()
        val activeLessons = allLessons.filter { lesson ->
            val personal = weekdayMap[lesson.position.toString()]
            !isLessonCancelled(lesson, dayChanges, personal, maxPos)
        }

        fun nextSchoolHint(): String? {
            val next = nextSchoolDay(today, schedules, bundle.closedDays, bundle.scheduleDates) ?: return null
            val firstLesson = next.second.lessons.minByOrNull { it.position } ?: return null
            val dayName = next.first.format(weekdayFormatter).replaceFirstChar { it.titlecase(huLocale) }
            return "Következő: $dayName ${fmtHM(firstLesson.startTime)}"
        }

        if (closedEntry != null || schedule == null || activeLessons.isEmpty()) {
            val reason = when {
                closedEntry != null && closedEntry.reason.isNotBlank() -> closedEntry.reason
                weekday >= 6 -> "Hétvége — nincs tanítás"
                else -> "Ma nincs tanítás"
            }
            val nextHint = nextSchoolHint()
            return BellSnapshot(
                phase = BellPhase.CLOSED,
                statusTitle = "Nincs tanítás",
                detailText = reason,
                nextBellLabel = nextHint ?: "Szabadidő",
                nextBellEpochMillis = null,
                remainingSeconds = 0L,
                totalSeconds = 0L,
                elapsedSeconds = 0L,
                progress = 0f,
                isSoon = false,
                transitionKey = "closed-$todayIso",
                nextSchoolDayLabel = nextHint
            )
        }

        val first = activeLessons.first()
        val firstStart = toSec(first.startTime)
        if (secs < firstStart) {
            val rem = (firstStart - secs).toLong()
            val total = firstStart.toLong().coerceAtLeast(1L)
            val personalNext = weekdayMap[first.position.toString()]
            val nextTitle = personalNext?.subject?.takeIf { it.isNotBlank() } ?: first.label
            return BellSnapshot(
                phase = BellPhase.BEFORE,
                statusTitle = "Tanítás előtt",
                detailText = "Első óra: $nextTitle",
                nextBellLabel = "Becsengetés: ${fmtHM(first.startTime)}",
                nextBellEpochMillis = instantFor(today, firstStart, zone),
                remainingSeconds = rem,
                totalSeconds = total,
                elapsedSeconds = secs.toLong(),
                progress = (secs.toFloat() / total.toFloat()).coerceIn(0f, 1f),
                isSoon = rem <= 60L,
                nextLesson = first,
                transitionKey = "before-${first.id}"
            )
        }

        for (i in activeLessons.indices) {
            val cur = activeLessons[i]
            val s = toSec(cur.startTime)
            val e = toSec(cur.endTime)
            if (secs in s until e) {
                val rem = (e - secs).toLong()
                val total = (e - s).toLong().coerceAtLeast(1L)
                val elapsed = (secs - s).toLong()
                val personalCur = weekdayMap[cur.position.toString()]
                val detail = buildString {
                    val subj = personalCur?.subject?.trim().orEmpty()
                    val room = personalCur?.room?.trim().orEmpty()
                    if (subj.isNotEmpty()) append(subj) else append("${fmtHM(cur.startTime)} – ${fmtHM(cur.endTime)}")
                    if (room.isNotEmpty()) append(" • $room")
                }
                return BellSnapshot(
                    phase = BellPhase.LESSON,
                    statusTitle = cur.label,
                    detailText = detail,
                    nextBellLabel = "Kicsengetés: ${fmtHM(cur.endTime)}",
                    nextBellEpochMillis = instantFor(today, e, zone),
                    remainingSeconds = rem,
                    totalSeconds = total,
                    elapsedSeconds = elapsed,
                    progress = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f),
                    isSoon = rem <= 60L,
                    currentLesson = cur,
                    nextLesson = activeLessons.getOrNull(i + 1),
                    transitionKey = "lesson-${cur.id}"
                )
            }

            val next = activeLessons.getOrNull(i + 1)
            if (next != null) {
                val nextStart = toSec(next.startTime)
                if (secs in e until nextStart) {
                    val rem = (nextStart - secs).toLong()
                    val total = (nextStart - e).toLong().coerceAtLeast(1L)
                    val elapsed = (secs - e).toLong()
                    val personalNext = weekdayMap[next.position.toString()]
                    val nextSubj = personalNext?.subject?.trim().orEmpty()
                    val room = personalNext?.room?.trim().orEmpty()
                    val detail = buildString {
                        append("Következik: ")
                        append(if (nextSubj.isNotEmpty()) "$nextSubj (${next.label})" else next.label)
                        if (room.isNotEmpty()) append(" • $room")
                    }
                    return BellSnapshot(
                        phase = BellPhase.BREAK,
                        statusTitle = "Szünet",
                        detailText = detail,
                        nextBellLabel = "Becsengetés: ${fmtHM(next.startTime)}",
                        nextBellEpochMillis = instantFor(today, nextStart, zone),
                        remainingSeconds = rem,
                        totalSeconds = total,
                        elapsedSeconds = elapsed,
                        progress = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f),
                        isSoon = rem <= 60L,
                        nextLesson = next,
                        transitionKey = "break-${next.id}"
                    )
                }
            }
        }

        val lastEnd = toSec(activeLessons.last().endTime)
        val nextHint = nextSchoolHint()
        return BellSnapshot(
            phase = BellPhase.AFTER,
            statusTitle = "Tanítás vége",
            detailText = "Szabadidő — véget értek a mai órák",
            nextBellLabel = nextHint ?: "Szabadidő",
            nextBellEpochMillis = null,
            remainingSeconds = 0L,
            totalSeconds = 0L,
            elapsedSeconds = (secs - lastEnd).toLong().coerceAtLeast(0L),
            progress = 1f,
            isSoon = false,
            transitionKey = "after-$todayIso",
            nextSchoolDayLabel = nextHint
        )
    }

    fun buildDayScheduleItems(
        date: LocalDate,
        nowMillis: Long,
        bundle: CachedSchoolBundle,
        mySchedule: MyScheduleMap = emptyMap(),
        prefs: AppPreferencesState = AppPreferencesState()
    ): Pair<String, List<ResolvedDayLesson>> {
        val zone = zoneId(bundle)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val nowSecs = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalTime().toSecondOfDay()
        val isToday = date == today

        val schedule = resolveScheduleForDate(date, bundle, prefs)
            ?: return ("Nincs csengetési rend" to emptyList())

        val dayIso = date.toString()
        val weekday = date.dayOfWeek.value
        val dayChanges = bundle.changes.filter { it.day == dayIso }
        val sorted = onlyMyLessons(schedule.lessons.sortedBy { it.position }, weekday, mySchedule)
        val maxPos = sorted.maxOfOrNull { it.position } ?: 0
        val weekdayMap = mySchedule[weekday.toString()].orEmpty()

        val activeList = sorted.filter { l ->
            !isLessonCancelled(l, dayChanges, weekdayMap[l.position.toString()], maxPos)
        }
        val upNextId = if (isToday) {
            activeList.firstOrNull { toSec(it.startTime) > nowSecs }?.id
        } else null

        val items = sorted.map { lesson ->
            val personal = weekdayMap[lesson.position.toString()]
            val cancelled = isLessonCancelled(lesson, dayChanges, personal, maxPos)
            val s = toSec(lesson.startTime)
            val e = toSec(lesson.endTime)
            val isCurrent = isToday && !cancelled && nowSecs in s until e
            val isPast = isToday && (nowSecs >= e || cancelled)
            val progress = when {
                !isToday -> 0f
                nowSecs >= e -> 1f
                nowSecs <= s -> 0f
                else -> ((nowSecs - s).toFloat() / (e - s).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            }
            ResolvedDayLesson(
                lesson = lesson,
                personal = personal,
                isCancelled = cancelled,
                isCurrent = isCurrent,
                isPast = isPast,
                isUpNext = lesson.id == upNextId,
                progress = progress
            )
        }
        return (schedule.name.ifBlank { date.format(dateMonthDayFormatter) } to items)
    }

    fun nextUpcomingBellForAlarm(
        nowMillis: Long,
        bundle: CachedSchoolBundle,
        mySchedule: MyScheduleMap = emptyMap(),
        prefs: AppPreferencesState = AppPreferencesState()
    ): UpcomingBellAlarm? {
        val zone = zoneId(bundle)
        val zdt = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val today = zdt.toLocalDate()

        for (offset in 0..30) {
            val d = today.plusDays(offset.toLong())
            val iso = d.toString()
            if (bundle.closedDays.any { it.day == iso }) continue
            val sch = resolveScheduleForDate(d, bundle, prefs) ?: continue
            val dayChanges = bundle.changes.filter { it.day == iso }
            val sorted = onlyMyLessons(sch.lessons.sortedBy { it.position }, d.dayOfWeek.value, mySchedule)
            val maxPos = sorted.maxOfOrNull { it.position } ?: 0
            val weekdayMap = mySchedule[d.dayOfWeek.value.toString()].orEmpty()
            val active = sorted.filter { !isLessonCancelled(it, dayChanges, weekdayMap[it.position.toString()], maxPos) }
            if (active.isEmpty()) continue

            val candidates = mutableListOf<UpcomingBellAlarm>()
            for (lesson in active) {
                val startMillis = instantFor(d, toSec(lesson.startTime), zone)
                val endMillis = instantFor(d, toSec(lesson.endTime), zone)
                val customLabel = weekdayMap[lesson.position.toString()]?.subject?.trim()
                    ?.takeIf { it.isNotEmpty() } ?: lesson.label
                if (startMillis > nowMillis + 500L) {
                    candidates.add(
                        UpcomingBellAlarm(
                            triggerEpochMillis = startMillis,
                            kind = BellEventKind.BELL_IN,
                            lessonLabel = customLabel,
                            timeText = fmtHM(lesson.startTime)
                        )
                    )
                }
                if (endMillis > nowMillis + 500L) {
                    candidates.add(
                        UpcomingBellAlarm(
                            triggerEpochMillis = endMillis,
                            kind = BellEventKind.BELL_OUT,
                            lessonLabel = customLabel,
                            timeText = fmtMinutesSafeHm(lesson.endTime)
                        )
                    )
                }
            }
            val earliest = candidates.minByOrNull { it.triggerEpochMillis }
            if (earliest != null) return earliest
        }
        return null
    }

    fun nextUpcomingBellInForAlarm(
        nowMillis: Long,
        bundle: CachedSchoolBundle,
        mySchedule: MyScheduleMap = emptyMap(),
        prefs: AppPreferencesState = AppPreferencesState()
    ): UpcomingBellAlarm? {
        val zone = zoneId(bundle)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()

        for (offset in 0..30) {
            val d = today.plusDays(offset.toLong())
            val iso = d.toString()
            if (bundle.closedDays.any { it.day == iso }) continue
            val sch = resolveScheduleForDate(d, bundle, prefs) ?: continue
            val dayChanges = bundle.changes.filter { it.day == iso }
            val sorted = onlyMyLessons(sch.lessons.sortedBy { it.position }, d.dayOfWeek.value, mySchedule)
            val maxPos = sorted.maxOfOrNull { it.position } ?: 0
            val weekdayMap = mySchedule[d.dayOfWeek.value.toString()].orEmpty()
            val active = sorted.filter { !isLessonCancelled(it, dayChanges, weekdayMap[it.position.toString()], maxPos) }
            for (lesson in active) {
                val startMillis = instantFor(d, toSec(lesson.startTime), zone)
                if (startMillis > nowMillis + 500L) {
                    val customLabel = weekdayMap[lesson.position.toString()]?.subject?.trim()
                        ?.takeIf { it.isNotEmpty() } ?: lesson.label
                    return UpcomingBellAlarm(
                        triggerEpochMillis = startMillis,
                        kind = BellEventKind.BELL_IN,
                        lessonLabel = customLabel,
                        timeText = fmtHM(lesson.startTime)
                    )
                }
            }
        }
        return null
    }

    private fun fmtMinutesSafeHm(timeStr: String): String = fmtHM(timeStr)
}
