package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BellSlot
import com.example.data.CourseEntity
import com.example.data.DateTimeUtils
import com.example.data.LivePeriodStatus
import com.example.data.ProxyNoticeEntity
import com.example.data.ScheduleEntryEntity
import com.example.data.SchoolBellSchedule
import com.example.data.normalizeTeacherNameKey
import com.example.data.resolvePeriodRoman
import com.example.data.resolveScheduleClassName
import com.example.data.resolveScheduleRoom
import com.example.data.resolveScheduleSection
import com.example.data.resolveScheduleSubject
import com.example.data.resolveScheduleTeacher
import com.example.data.timetableClassSortRank
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.HeritageGold
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnSoftEmeraldTint
import com.example.ui.theme.OnSoftGoldTint
import com.example.ui.theme.OnSoftIndigoTint
import com.example.ui.theme.OnSoftMaroonTint
import com.example.ui.theme.OnSoftNavyTint
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.ScholarMaroon
import com.example.ui.theme.SoftEmeraldTint
import com.example.ui.theme.SoftGoldTint
import com.example.ui.theme.SoftIndigoTint
import com.example.ui.theme.SoftMaroonTint
import com.example.ui.theme.SoftNavyTint
import java.util.Calendar

private data class LiveSessionDisplayItem(
    val key: String,
    val periodRoman: String,
    val timeRange: String,
    val className: String,
    val section: String,
    val subject: String,
    val originalTeacher: String,
    val proxySubstitute: String?,
    val proxyNote: String?,
    val isStandaloneProxy: Boolean = false,
)

private fun splitClassSectionSubject(raw: String): Triple<String, String, String> {
    val parts = raw.split("·", "|", "—", "–", "-", "/").map { it.trim() }.filter { it.isNotEmpty() }
    return when {
        parts.size >= 3 -> Triple(parts[0], parts[1], parts.drop(2).joinToString(" · "))
        parts.size == 2 -> Triple(parts[0], "", parts[1])
        parts.size == 1 -> Triple(parts[0], "", "")
        else -> Triple("", "", "")
    }
}

private fun splitRoomClassAndSection(room: String): Pair<String, String> {
    val parts = room.split("·").map { it.trim() }.filter { it.isNotEmpty() }
    return when {
        parts.size >= 2 -> parts[0] to parts.drop(1).joinToString(" · ")
        parts.size == 1 -> parts[0] to ""
        else -> "" to ""
    }
}

private fun entryMatchesNotice(
    entry: ScheduleEntryEntity,
    course: CourseEntity?,
    notice: ProxyNoticeEntity,
): Boolean {
    val teacherRaw = resolveScheduleTeacher(entry, course)
    val teacherParts = teacherRaw.split("/").map { normalizeTeacherNameKey(it) }.filter { it.isNotEmpty() }
    val absentKey = normalizeTeacherNameKey(notice.absentTeacher)
    val courseName = resolveScheduleSubject(entry, course)
    val clsSub = notice.classSectionSubject.trim()
    val entryClass = resolveScheduleClassName(entry, course)
    val entrySection = resolveScheduleSection(entry, course)

    val teacherMatch = absentKey.isNotEmpty() && teacherParts.any { tKey ->
        tKey == absentKey || tKey.contains(absentKey) || absentKey.contains(tKey)
    }

    val classNumRegex = Regex("\\b(6|7|8|9|10|11|12)(th)?\\b", RegexOption.IGNORE_CASE)
    val noticeClassNum = classNumRegex.find(clsSub)?.groupValues?.getOrNull(1)
    val entryClassNum = classNumRegex.find(entryClass)?.groupValues?.getOrNull(1)
    val classMatches = noticeClassNum != null && entryClassNum != null && noticeClassNum == entryClassNum
    val sectionConflict = when {
        noticeClassNum == "9" && clsSub.contains("sec b", ignoreCase = true) && entrySection.contains("Sec A", ignoreCase = true) -> true
        noticeClassNum == "9" && clsSub.contains("sec a", ignoreCase = true) && entrySection.contains("Sec B", ignoreCase = true) -> true
        Regex("\\b9th\\s*b\\b", RegexOption.IGNORE_CASE).containsMatchIn(clsSub) && entrySection.contains("Sec A", ignoreCase = true) -> true
        Regex("\\b9th\\s*a\\b", RegexOption.IGNORE_CASE).containsMatchIn(clsSub) && entrySection.contains("Sec B", ignoreCase = true) -> true
        clsSub.contains("bio", ignoreCase = true) && entrySection.isNotBlank() && !entrySection.contains("bio", ignoreCase = true) -> true
        clsSub.contains("art", ignoreCase = true) && entrySection.isNotBlank() && !entrySection.contains("art", ignoreCase = true) -> true
        Regex("\\bhs\\b|home sci", RegexOption.IGNORE_CASE).containsMatchIn(clsSub) && entrySection.isNotBlank() &&
            !entrySection.contains("hs", ignoreCase = true) && !entrySection.contains("art", ignoreCase = true) -> true
        else -> false
    }

    val subjectMatch = courseName.isNotEmpty() && clsSub.contains(courseName, ignoreCase = true)

    return when {
        sectionConflict -> false
        teacherMatch && classMatches -> true
        teacherMatch && noticeClassNum == null -> true
        classMatches && subjectMatch -> true
        else -> false
    }
}

private fun normalizePeriodRoman(raw: String): String =
    when (raw.trim().uppercase().removePrefix("PERIOD").trim()) {
        "1", "1ST", "I" -> "I"
        "2", "2ND", "II" -> "II"
        "3", "3RD", "III" -> "III"
        "4", "4TH", "IV" -> "IV"
        "5", "5TH", "V" -> "V"
        "6", "6TH", "VI" -> "VI"
        else -> raw.trim().uppercase()
    }

private fun entryBelongsToSlot(
    entry: ScheduleEntryEntity,
    course: CourseEntity?,
    slot: BellSlot,
): Boolean {
    val slotRoman = slot.romanNumeral?.trim().orEmpty()
    if (slotRoman.isEmpty()) return false

    if (entry.period.isNotBlank()) {
        return normalizePeriodRoman(entry.period).equals(slotRoman, ignoreCase = true)
    }

    val overlapsStrictly = entry.startMinutes < slot.endMinutes + 1 && entry.endMinutes > slot.startMinutes
    if (overlapsStrictly) return true

    val resolvedRoman = resolvePeriodRoman(
        explicitPeriod = entry.period,
        courseCode = course?.code,
        startMinutes = entry.startMinutes,
        endMinutes = entry.endMinutes,
    )
    return resolvedRoman.isNotBlank() &&
        normalizePeriodRoman(resolvedRoman).equals(slotRoman, ignoreCase = true)
}

private fun buildLiveItemsForSlot(
    slot: BellSlot,
    dayEntries: List<ScheduleEntryEntity>,
    coursesById: Map<String, CourseEntity>,
    slotNotices: List<ProxyNoticeEntity>,
): List<LiveSessionDisplayItem> {
    val overlapping = dayEntries
        .distinctBy { it.id.ifBlank { "${it.courseId}_${it.dayOfWeek}_${it.startMinutes}_${it.room}_${it.subject}" } }
        .filter { entry -> entryBelongsToSlot(entry, coursesById[entry.courseId], slot) }
        .sortedWith(
            compareBy<ScheduleEntryEntity>(
                { timetableClassSortRank(resolveScheduleRoom(it, coursesById[it.courseId])) },
                { it.startMinutes },
            )
        )

    val matchedNoticeIds = mutableSetOf<String>()
    val items = mutableListOf<LiveSessionDisplayItem>()

    overlapping.forEach { entry ->
        val course = coursesById[entry.courseId]
        val matchingNotice = slotNotices.firstOrNull { it.id !in matchedNoticeIds && entryMatchesNotice(entry, course, it) }
        if (matchingNotice != null) matchedNoticeIds.add(matchingNotice.id)

        val (parsedClass, parsedSection, parsedSubject) = matchingNotice
            ?.let { splitClassSectionSubject(it.classSectionSubject) }
            ?: Triple("", "", "")

        val roomClass = resolveScheduleClassName(entry, course)
        val roomSection = resolveScheduleSection(entry, course)
        val classLabel = roomClass.ifBlank { parsedClass.ifBlank { "Scheduled Class" } }
        val sectionLabel = roomSection.ifBlank { parsedSection.ifBlank { "General" } }
        val subjectLabel = resolveScheduleSubject(entry, course)
            .ifBlank { parsedSubject }
            .ifBlank { "Period ${slot.romanNumeral ?: ""}".trim() }
        val periodLabel = resolvePeriodRoman(entry.period, course?.code, entry.startMinutes, entry.endMinutes)
            .ifBlank { slot.romanNumeral ?: "—" }

        val timeLabel = "${DateTimeUtils.formatMinutes(entry.startMinutes)} – ${DateTimeUtils.formatMinutes(entry.endMinutes)}"
        val originalTeacher = resolveScheduleTeacher(entry, course)
            .ifBlank { matchingNotice?.absentTeacher.orEmpty() }

        items.add(
            LiveSessionDisplayItem(
                key = "entry_${entry.id}",
                periodRoman = periodLabel,
                timeRange = timeLabel,
                className = classLabel,
                section = sectionLabel,
                subject = subjectLabel,
                originalTeacher = originalTeacher.ifBlank { "Unassigned" },
                proxySubstitute = matchingNotice?.substituteTeacher?.takeIf { it.isNotBlank() },
                proxyNote = matchingNotice?.note?.takeIf { it.isNotBlank() },
                isStandaloneProxy = false,
            )
        )
    }

    // Include any proxy notices for this period that didn't match a regular timetable entry
    // (e.g. an off class like "9th B — Off" or an unrestricted teacher substitution).
    slotNotices.filterNot { it.id in matchedNoticeIds }.forEach { notice ->
        val (cls, sec, sub) = splitClassSectionSubject(notice.classSectionSubject)
        items.add(
            LiveSessionDisplayItem(
                key = "notice_${notice.id}",
                periodRoman = notice.periodRoman,
                timeRange = slot.timeRangeLabel,
                className = cls.ifBlank { notice.classSectionSubject },
                section = sec.ifBlank { "—" },
                subject = sub.ifBlank { notice.classSectionSubject },
                originalTeacher = notice.absentTeacher.ifBlank { "—" },
                proxySubstitute = notice.substituteTeacher.takeIf { it.isNotBlank() },
                proxyNote = notice.note.takeIf { it.isNotBlank() },
                isStandaloneProxy = true,
            )
        )
    }

    // Highlight proxy-substituted classes first, then sort cleanly by class order and subject
    return items.sortedWith(
        compareBy<LiveSessionDisplayItem>(
            { if (it.proxySubstitute.isNullOrBlank()) 1 else 0 },
            { timetableClassSortRank("${it.className} ${it.section}") },
            { it.subject.lowercase() },
        )
    )
}

@Composable
fun LiveTimetableSection(
    calendar: Calendar,
    periodStatus: LivePeriodStatus,
    todayEpochDay: Long,
    todayDayOfWeek: Int,
    scheduleEntries: List<ScheduleEntryEntity>,
    coursesById: Map<String, CourseEntity>,
    proxyNotices: List<ProxyNoticeEntity>,
    onOpenFullTimetable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSunday = DateTimeUtils.isSunday(todayDayOfWeek) ||
        DateTimeUtils.isSunday(calendar) ||
        periodStatus is LivePeriodStatus.Holiday
    val activeSlot = if (isSunday) null else (periodStatus as? LivePeriodStatus.ActiveSlot)?.slot
    val isActivePeriod = !isSunday && activeSlot?.romanNumeral != null

    val todayEntries = remember(scheduleEntries, todayDayOfWeek, isSunday) {
        if (isSunday) {
            emptyList()
        } else {
            scheduleEntries.filter { it.dayOfWeek == todayDayOfWeek }.sortedBy { it.startMinutes }
        }
    }
    val todayNotices = remember(proxyNotices, todayEpochDay) {
        proxyNotices.filter { it.dateEpochDay == todayEpochDay }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_timetable_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Live Timetable",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (isActivePeriod) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SoftEmeraldTint,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldAccent)
                            )
                            Text(
                                text = "NOW · ${activeSlot?.romanNumeral}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                ),
                                color = OnSoftEmeraldTint,
                            )
                        }
                    }
                }
            }
            FilledTonalButton(
                onClick = onOpenFullTimetable,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("live_timetable_view_full_button"),
                shape = RoundedCornerShape(50),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Full timetable",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                )
            }
        }

        if (isSunday) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_timetable_holiday_card"),
                shape = RoundedCornerShape(18.dp),
                color = SoftIndigoTint,
                border = BorderStroke(1.dp, IndigoAccent.copy(alpha = 0.3f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = IndigoAccent,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Weekend,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Sunday · Holiday",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = OnSoftIndigoTint,
                            )
                            Text(
                                text = "0 periods scheduled today. Regular classes resume Monday.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnSoftIndigoTint.copy(alpha = 0.85f),
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = onOpenFullTimetable,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("live_timetable_holiday_full_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("View full timetable")
                    }
                }
            }
        } else if (isActivePeriod && activeSlot != null) {
            val activeRoman = activeSlot.romanNumeral.orEmpty()
            val slotNotices = remember(todayNotices, activeRoman) {
                todayNotices.filter { normalizePeriodRoman(it.periodRoman).equals(activeRoman, ignoreCase = true) }
            }
            val liveItems = remember(activeSlot.id, todayEntries, coursesById, slotNotices) {
                buildLiveItemsForSlot(
                    slot = activeSlot,
                    dayEntries = todayEntries,
                    coursesById = coursesById,
                    slotNotices = slotNotices,
                )
            }

            if (liveItems.isEmpty()) {
                // Active period slot right now, no specific class/proxy entry recorded yet
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SoftEmeraldTint,
                    border = BorderStroke(1.5.dp, EmeraldAccent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_timetable_active_empty"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        PeriodRomanBadge(
                            roman = activeRoman,
                            bg = EmeraldAccent,
                            fg = Color.White,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Period $activeRoman (${activeSlot.label})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = OnSoftEmeraldTint,
                            )
                            Text(
                                text = activeSlot.timeRangeLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = EmeraldAccent,
                            )
                            Text(
                                text = "No class entry is mapped to this period yet. Tap Full timetable to review today's schedule.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnSoftEmeraldTint.copy(alpha = 0.82f),
                            )
                        }
                    }
                }
            } else {
                ActivePeriodAllClassesCard(
                    slot = activeSlot,
                    items = liveItems,
                )
            }
        } else {
            // Outside active instructional period slots (before school, assembly, lunch, after school)
            val nextSlotToday = SchoolBellSchedule.nextUpcomingPeriodSlot(calendar)
            val isNextDayPreview = nextSlotToday == null
            val previewSlot = nextSlotToday ?: SchoolBellSchedule.firstPeriodSlot()
            // Skip Sunday (7) when computing next school day preview (Saturday -> Monday).
            val (previewDayOfWeek, previewDayOffset) = if (isNextDayPreview) {
                when (todayDayOfWeek) {
                    6 -> 1 to 2L
                    7 -> 1 to 1L
                    else -> (todayDayOfWeek + 1) to 1L
                }
            } else {
                todayDayOfWeek to 0L
            }
            val previewEpochDay = todayEpochDay + previewDayOffset
            val previewEntries = scheduleEntries
                .filter { it.dayOfWeek == previewDayOfWeek && !DateTimeUtils.isSunday(it.dayOfWeek) }
                .sortedBy { it.startMinutes }
            val previewNotices = proxyNotices.filter {
                it.dateEpochDay == previewEpochDay &&
                    it.periodRoman.equals(previewSlot.romanNumeral, ignoreCase = true)
            }
            val previewItems = buildLiveItemsForSlot(
                slot = previewSlot,
                dayEntries = previewEntries,
                coursesById = coursesById,
                slotNotices = previewNotices,
            )

            OutsidePeriodStatusCard(
                periodStatus = periodStatus,
                previewSlot = previewSlot,
                isNextDayPreview = isNextDayPreview,
                nextDayLabel = DateTimeUtils.dayFullLabel(previewDayOfWeek),
                previewItems = previewItems,
                onOpenFullTimetable = onOpenFullTimetable,
            )
        }

        if (!isSunday) {
            val activeOrPreviewRoman = if (isActivePeriod && activeSlot != null) {
                activeSlot.romanNumeral.orEmpty()
            } else {
                val nextSlotToday = SchoolBellSchedule.nextUpcomingPeriodSlot(calendar)
                if (nextSlotToday != null) nextSlotToday.romanNumeral.orEmpty() else ""
            }
            val otherTodayNotices = todayNotices.filter {
                activeOrPreviewRoman.isBlank() || !it.periodRoman.equals(activeOrPreviewRoman, ignoreCase = true)
            }
            if (otherTodayNotices.isNotEmpty()) {
                TodayOtherProxyNoticesCard(notices = otherTodayNotices)
            }
        }
    }
}

@Composable
private fun ActivePeriodAllClassesCard(
    slot: BellSlot,
    items: List<LiveSessionDisplayItem>,
) {
    val activeRoman = slot.romanNumeral.orEmpty()
    val proxyCount = items.count { !it.proxySubstitute.isNullOrBlank() }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_timetable_active_period_card"),
        shape = RoundedCornerShape(18.dp),
        color = SoftEmeraldTint.copy(alpha = 0.55f),
        border = BorderStroke(1.5.dp, EmeraldAccent.copy(alpha = 0.42f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Active Period Summary Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PeriodRomanBadge(
                    roman = activeRoman,
                    bg = EmeraldAccent,
                    fg = Color.White,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            color = EmeraldAccent,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "ACTIVE NOW",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    letterSpacing = 0.6.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.3f)),
                        ) {
                            Text(
                                text = "${items.size} ${if (items.size == 1) "Class" else "Classes"}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = OnSoftEmeraldTint,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        if (proxyCount > 0) {
                            Surface(
                                color = ScholarMaroon,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = "$proxyCount Proxy",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "Period $activeRoman · ${slot.label}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FrauncesFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = OnSoftEmeraldTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = EmeraldAccent,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = slot.timeRangeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = EmeraldAccent,
                        )
                    }
                }
            }

            // Full list of every class scheduled in this active period
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items.forEach { item ->
                    ActiveLiveClassRow(item = item)
                }
            }
        }
    }
}

@Composable
private fun ActiveLiveClassRow(item: LiveSessionDisplayItem) {
    val hasProxy = !item.proxySubstitute.isNullOrBlank()
    val accent = if (hasProxy) ScholarMaroon else EmeraldAccent
    val classDisplay = if (item.section.isNotBlank() && item.section != "General" && item.section != "—") {
        "${item.className} · ${item.section}"
    } else {
        item.className
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_timetable_card_${item.key}"),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(
            width = if (hasProxy) 1.5.dp else 1.dp,
            color = if (hasProxy) ScholarMaroon.copy(alpha = 0.4f) else EmeraldAccent.copy(alpha = 0.22f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Class badge + Subject + optional Proxy badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (hasProxy) SoftMaroonTint else SoftNavyTint,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Class,
                            contentDescription = null,
                            tint = if (hasProxy) ScholarMaroon else RoyalNavy,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = classDisplay,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (hasProxy) OnSoftMaroonTint else OnSoftNavyTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                if (hasProxy) {
                    Surface(
                        color = HeritageGold,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = if (item.isStandaloneProxy) "EXTRA / PROXY" else "PROXY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    letterSpacing = 0.5.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // Subject name
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MenuBook,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = item.subject,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Teacher name (with clear proxy substitution display when applicable)
            if (hasProxy) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonOff,
                        contentDescription = null,
                        tint = ScholarMaroon,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = item.originalTeacher,
                        style = MaterialTheme.typography.bodySmall.copy(
                            textDecoration = TextDecoration.LineThrough,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "substituted by",
                        tint = HeritageGold,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = item.proxySubstitute.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = RoyalNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (!item.proxyNote.isNullOrBlank()) {
                    Text(
                        text = "Proxy note: ${item.proxyNote}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSoftMaroonTint.copy(alpha = 0.85f),
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = item.originalTeacher,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun OutsidePeriodStatusCard(
    periodStatus: LivePeriodStatus,
    previewSlot: BellSlot,
    isNextDayPreview: Boolean,
    nextDayLabel: String,
    previewItems: List<LiveSessionDisplayItem>,
    onOpenFullTimetable: () -> Unit,
) {
    val activeBreakSlot = (periodStatus as? LivePeriodStatus.ActiveSlot)?.slot
    val isLunch = activeBreakSlot?.id == "lunch_break"
    val isAssembly = activeBreakSlot?.id == "morning_assembly" || activeBreakSlot?.id == "closing_assembly"

    val (statusTitle, statusSubtitle, statusIcon, containerBg, accentColor, contentColor) = when {
        periodStatus is LivePeriodStatus.YetToStart -> StatusVisual(
            title = "School hasn't started yet",
            subtitle = "Morning Assembly starts at 10:25 AM, followed by Period I at 10:35 AM.",
            icon = Icons.Rounded.HourglassTop,
            containerBg = SoftGoldTint,
            accentColor = HeritageGold,
            contentColor = OnSoftGoldTint,
        )
        isLunch -> StatusVisual(
            title = "Lunch Break in progress",
            subtitle = "No active teaching period right now (${activeBreakSlot?.timeRangeLabel.orEmpty()}).",
            icon = Icons.Rounded.Restaurant,
            containerBg = SoftMaroonTint,
            accentColor = ScholarMaroon,
            contentColor = OnSoftMaroonTint,
        )
        isAssembly -> StatusVisual(
            title = "${activeBreakSlot?.label ?: "Assembly"} in progress",
            subtitle = activeBreakSlot?.timeRangeLabel.orEmpty(),
            icon = Icons.Rounded.Campaign,
            containerBg = SoftGoldTint,
            accentColor = HeritageGold,
            contentColor = OnSoftGoldTint,
        )
        else -> StatusVisual(
            title = "Outside active school periods",
            subtitle = "All scheduled periods for today have finished. Preview the next session below.",
            icon = Icons.Rounded.WbTwilight,
            containerBg = SoftIndigoTint,
            accentColor = IndigoAccent,
            contentColor = OnSoftIndigoTint,
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_timetable_outside_card"),
        shape = RoundedCornerShape(18.dp),
        color = containerBg,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = contentColor,
                    )
                    Text(
                        text = statusSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.85f),
                    )
                }
            }

            // Next upcoming period preview
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SoftNavyTint,
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = previewSlot.romanNumeral ?: "I",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = FrauncesFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = OnSoftNavyTint,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isNextDayPreview) "NEXT SCHOOL DAY · $nextDayLabel".uppercase() else "UP NEXT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = RoyalNavy,
                            )
                            Text(
                                text = "Period ${previewSlot.romanNumeral ?: "I"} · ${previewSlot.label}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = previewSlot.timeRangeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    val previewLimit = 4
                    val proxyPreviewItems = previewItems.filter { !it.proxySubstitute.isNullOrBlank() }
                    val regularPreviewItems = previewItems.filter { it.proxySubstitute.isNullOrBlank() }
                    val visiblePreviewItems = proxyPreviewItems + regularPreviewItems.take((previewLimit - proxyPreviewItems.size).coerceAtLeast(0))
                    val hiddenCount = (previewItems.size - visiblePreviewItems.size).coerceAtLeast(0)
                    visiblePreviewItems.forEach { nextItem ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${nextItem.subject} · ${nextItem.className}" +
                                            if (nextItem.section.isNotBlank() && nextItem.section != "General" && nextItem.section != "—") {
                                                " (${nextItem.section})"
                                            } else {
                                                ""
                                            },
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (!nextItem.proxySubstitute.isNullOrBlank()) {
                                            "Proxy: ${nextItem.proxySubstitute} (for ${nextItem.originalTeacher})"
                                        } else {
                                            nextItem.originalTeacher
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (!nextItem.proxySubstitute.isNullOrBlank()) ScholarMaroon else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (!nextItem.proxySubstitute.isNullOrBlank()) {
                                    Surface(
                                        color = ScholarMaroon,
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = if (nextItem.isStandaloneProxy) "EXTRA" else "PROXY",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (hiddenCount > 0) {
                        Text(
                            text = "+$hiddenCount more classes scheduled for Period ${previewSlot.romanNumeral ?: "I"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalNavy,
                            modifier = Modifier.padding(top = 2.dp, start = 2.dp),
                        )
                    }
                }
            }

            FilledTonalButton(
                onClick = onOpenFullTimetable,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("live_timetable_outside_full_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("View full timetable")
            }
        }
    }
}

private data class StatusVisual(
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val containerBg: Color,
    val accentColor: Color,
    val contentColor: Color,
)

@Composable
private fun PeriodRomanBadge(
    roman: String,
    bg: Color,
    fg: Color,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = Modifier.size(width = 58.dp, height = 64.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "PERIOD",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = fg.copy(alpha = 0.85f),
            )
            Text(
                text = roman,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FrauncesFontFamily,
                    fontSize = 26.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TodayOtherProxyNoticesCard(
    notices: List<ProxyNoticeEntity>,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SoftMaroonTint.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, ScholarMaroon.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_timetable_other_proxies"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = null,
                    tint = ScholarMaroon,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Other Proxy Notices Today (${notices.size})",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = OnSoftMaroonTint,
                )
            }
            notices.sortedBy { com.example.data.proxyPeriodRank(it.periodRoman) }.forEach { notice ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, ScholarMaroon.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ScholarMaroon,
                        ) {
                            Text(
                                text = notice.periodRoman,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = notice.classSectionSubject,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${notice.substituteTeacher} for ${notice.absentTeacher}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ScholarMaroon,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

