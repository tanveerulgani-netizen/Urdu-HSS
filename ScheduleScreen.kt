package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CourseEntity
import com.example.data.DateTimeUtils
import com.example.data.ScheduleEntryEntity
import com.example.data.TIMETABLE_CLASS_FILTERS
import com.example.data.entryMatchesClassFilter
import com.example.data.resolvePeriodRoman
import com.example.data.resolveScheduleRoom
import com.example.data.resolveScheduleSubject
import com.example.data.resolveScheduleTeacher
import com.example.data.timetableClassSortRank
import com.example.ui.ScheduleViewMode
import com.example.ui.ScholarlyDataState
import com.example.ui.components.EmptyStudyState
import com.example.ui.components.courseAccentColor
import com.example.ui.theme.MonoMetricStyle

@Composable
fun ScheduleScreen(
    state: ScholarlyDataState,
    isAdmin: Boolean,
    selectedDayOfWeek: Int,
    viewMode: ScheduleViewMode,
    onSelectDay: (Int) -> Unit,
    onSelectViewMode: (ScheduleViewMode) -> Unit,
    onEditEntry: (ScheduleEntryEntity) -> Unit,
    onDeleteEntry: (ScheduleEntryEntity) -> Unit,
    onAddCourse: () -> Unit,
    onAddClass: () -> Unit,
    onClearTimetable: () -> Unit = {},
    onReplaceTimetableWithDefault: () -> Unit = {},
    onRetryTimetable: () -> Unit = {},
    onSyncTimetable: () -> Unit = {},
    isSyncingTimetable: Boolean = false,
    onLoadSampleSemester: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val todayDay = DateTimeUtils.todayDayOfWeek()
    val nowMinutes = DateTimeUtils.currentTimeMinutes()
    var selectedClassFilter by remember { mutableStateOf("All") }
    var showClearReplaceDialog by remember { mutableStateOf(false) }

    if (showClearReplaceDialog && isAdmin) {
        AlertDialog(
            onDismissRequest = { showClearReplaceDialog = false },
            title = { Text("Clear / Replace Timetable?") },
            text = {
                Text(
                    "Choose whether to remove all timetable sessions completely, or replace them with the default imported school schedule. Staff, students, and notices will not be affected."
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearReplaceDialog = false },
                    modifier = Modifier.testTag("timetable_clear_cancel"),
                ) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showClearReplaceDialog = false
                            onReplaceTimetableWithDefault()
                        },
                        modifier = Modifier.testTag("timetable_replace_default"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Replace Default")
                    }
                    Button(
                        onClick = {
                            showClearReplaceDialog = false
                            onClearTimetable()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier.testTag("timetable_clear_confirm"),
                    ) {
                        Text("Clear All")
                    }
                }
            },
        )
    }

    val filteredAllEntries = remember(state.scheduleEntries, state.coursesById, selectedClassFilter) {
        state.scheduleEntries.filter { entry ->
            val room = resolveScheduleRoom(entry, state.coursesById[entry.courseId])
            entryMatchesClassFilter(room, selectedClassFilter)
        }
    }
    val dayCounts = (1..7).associateWith { day ->
        if (DateTimeUtils.isSunday(day)) 0 else filteredAllEntries.count { it.dayOfWeek == day }
    }
    val isSelectedSunday = DateTimeUtils.isSunday(selectedDayOfWeek)
    val dayEntries = if (isSelectedSunday) {
        emptyList()
    } else {
        filteredAllEntries
            .filter { it.dayOfWeek == selectedDayOfWeek }
            .sortedWith(
                compareBy<ScheduleEntryEntity>(
                    { it.startMinutes },
                    { timetableClassSortRank(resolveScheduleRoom(it, state.coursesById[it.courseId])) },
                )
            )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (!state.isLoading && state.courses.isEmpty() && state.scheduleEntries.isEmpty()) {
            if (isAdmin) {
                EmptyStudyState(
                    title = if (state.isTimetableClearedByUser) "Timetable cleared" else "Your timetable is open",
                    message = state.timetableError
                        ?: "Add your courses first, or sync the built-in school schedule for Monday–Saturday.",
                    primaryActionLabel = if (state.timetableError != null) "Retry" else stringResource(R.string.action_add_course),
                    onPrimaryAction = if (state.timetableError != null) onRetryTimetable else onAddCourse,
                    secondaryActionLabel = if (state.timetableError != null) "Sync Schedule" else "Replace Default",
                    onSecondaryAction = if (state.timetableError != null) onSyncTimetable else onReplaceTimetableWithDefault,
                    modifier = Modifier.padding(top = 24.dp),
                )
            } else {
                Column(
                    modifier = Modifier.padding(top = 48.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = state.timetableError ?: "No schedule published yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (state.timetableError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onRetryTimetable,
                        modifier = Modifier.testTag("schedule_empty_retry"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retry")
                    }
                }
            }
            return@Box
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (viewMode == ScheduleViewMode.DAY) {
                        DateTimeUtils.dayFullLabel(selectedDayOfWeek)
                    } else {
                        "Weekly overview"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.width(156.dp),
                ) {
                    ScheduleViewMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = viewMode == mode,
                            onClick = { onSelectViewMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ScheduleViewMode.entries.size,
                            ),
                            label = { Text(mode.label, maxLines = 1) },
                            modifier = Modifier.testTag("schedule_mode_${mode.name.lowercase()}"),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TIMETABLE_CLASS_FILTERS.forEach { classLabel ->
                    FilterChip(
                        selected = selectedClassFilter == classLabel,
                        onClick = { selectedClassFilter = classLabel },
                        label = { Text(classLabel, maxLines = 1) },
                        modifier = Modifier.testTag("schedule_filter_${classLabel.lowercase().replace(" ", "_")}"),
                    )
                }
                if (isAdmin) {
                    TextButton(
                        onClick = { showClearReplaceDialog = true },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier.testTag("schedule_clear_replace_button"),
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear / Replace", maxLines = 1)
                    }
                }
            }

            if (state.timetableError != null || state.isUsingFallbackTimetable) {
                val isError = state.timetableError != null
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (isError) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isError) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("schedule_diagnostic_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = state.timetableError
                                ?: "Showing built-in Mon–Sat timetable (cloud schedule_entries is currently empty).",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = if (isAdmin && !isError) onSyncTimetable else onRetryTimetable,
                            enabled = !isSyncingTimetable,
                            modifier = Modifier.testTag("schedule_diagnostic_action"),
                        ) {
                            Text(
                                text = when {
                                    isSyncingTimetable -> "Syncing…"
                                    isAdmin && !isError -> "Sync Cloud"
                                    else -> "Retry"
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (viewMode == ScheduleViewMode.DAY) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    (1..7).forEach { day ->
                        val selected = day == selectedDayOfWeek
                        val isToday = day == todayDay
                        val count = dayCounts[day] ?: 0
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = when {
                                selected -> MaterialTheme.colorScheme.primary
                                isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                else -> MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = when {
                                    selected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onSelectDay(day) }
                                .testTag("schedule_day_$day"),
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = DateTimeUtils.dayShortLabel(day).take(3),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                    } else if (count > 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    },
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                if (dayEntries.isEmpty()) {
                    val dayLabel = DateTimeUtils.dayFullLabel(selectedDayOfWeek)
                    val totalAllDays = state.scheduleEntries.count { !DateTimeUtils.isSunday(it.dayOfWeek) }
                    val otherDaysCount = state.scheduleEntries.count {
                        it.dayOfWeek != selectedDayOfWeek && !DateTimeUtils.isSunday(it.dayOfWeek)
                    }
                    val unfilteredDayCount = if (isSelectedSunday) {
                        0
                    } else {
                        state.scheduleEntries.count { it.dayOfWeek == selectedDayOfWeek }
                    }
                    val firstNonEmptyDay = (1..6).firstOrNull { d -> state.scheduleEntries.any { it.dayOfWeek == d } }

                    val emptyTitle = when {
                        isSelectedSunday -> "Sunday · Holiday"
                        selectedClassFilter != "All" && unfilteredDayCount > 0 ->
                            "No $selectedClassFilter classes on $dayLabel"
                        state.isTimetableClearedByUser ->
                            "Timetable is cleared"
                        else -> "Free $dayLabel"
                    }
                    val emptyMessage = when {
                        isSelectedSunday ->
                            "0 periods scheduled on Sunday. Regular classes run Monday to Saturday."
                        state.timetableError != null -> state.timetableError
                        selectedClassFilter != "All" && unfilteredDayCount > 0 ->
                            "$unfilteredDayCount class(es) exist on $dayLabel under other class filters."
                        otherDaysCount > 0 && firstNonEmptyDay != null ->
                            "0 classes scheduled on $dayLabel · $totalAllDays total session(s) scheduled on other days (starting ${DateTimeUtils.dayFullLabel(firstNonEmptyDay)})."
                        state.isTimetableClearedByUser && isAdmin ->
                            "The timetable was cleared. Tap Replace Default to restore the Mon–Sat school schedule."
                        else -> "No classes scheduled on this day."
                    }

                    val primaryLabel = when {
                        isSelectedSunday && firstNonEmptyDay != null ->
                            "View ${DateTimeUtils.dayShortLabel(firstNonEmptyDay)}"
                        isSelectedSunday -> "View Mon"
                        selectedClassFilter != "All" && unfilteredDayCount > 0 -> "Show All"
                        state.timetableError != null -> "Retry"
                        otherDaysCount > 0 && firstNonEmptyDay != null -> "View ${DateTimeUtils.dayShortLabel(firstNonEmptyDay)}"
                        isAdmin && state.isTimetableClearedByUser -> "Replace Default"
                        isAdmin -> stringResource(R.string.action_add_class)
                        else -> "Retry"
                    }
                    val primaryAction: () -> Unit = when {
                        isSelectedSunday -> { { onSelectDay(firstNonEmptyDay ?: 1) } }
                        selectedClassFilter != "All" && unfilteredDayCount > 0 -> { { selectedClassFilter = "All" } }
                        state.timetableError != null -> onRetryTimetable
                        otherDaysCount > 0 && firstNonEmptyDay != null -> { { onSelectDay(firstNonEmptyDay) } }
                        isAdmin && state.isTimetableClearedByUser -> onReplaceTimetableWithDefault
                        isAdmin -> onAddClass
                        else -> onRetryTimetable
                    }

                    EmptyStudyState(
                        title = emptyTitle,
                        message = emptyMessage,
                        primaryActionLabel = primaryLabel,
                        onPrimaryAction = primaryAction,
                        secondaryActionLabel = if (!isSelectedSunday && isAdmin && otherDaysCount > 0 && selectedClassFilter == "All") {
                            stringResource(R.string.action_add_class)
                        } else {
                            null
                        },
                        onSecondaryAction = if (!isSelectedSunday && isAdmin && otherDaysCount > 0 && selectedClassFilter == "All") {
                            onAddClass
                        } else {
                            null
                        },
                        showIllustration = !isSelectedSunday && state.scheduleEntries.isEmpty(),
                        modifier = Modifier.padding(top = 12.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(dayEntries, key = { it.id }) { entry ->
                            val isNow = !DateTimeUtils.isSunday(todayDay) &&
                                selectedDayOfWeek == todayDay &&
                                nowMinutes in entry.startMinutes until entry.endMinutes
                            ScheduleTimelineCard(
                                entry = entry,
                                course = state.coursesById[entry.courseId],
                                isInSession = isNow,
                                canEdit = isAdmin,
                                onClick = { onEditEntry(entry) },
                                onDelete = { onDeleteEntry(entry) },
                            )
                        }
                    }
                }
            } else {
                WeeklyOverviewGrid(
                    entries = filteredAllEntries,
                    coursesById = state.coursesById,
                    todayDay = todayDay,
                    isAdmin = isAdmin,
                    onSelectDay = { day ->
                        onSelectDay(day)
                        onSelectViewMode(ScheduleViewMode.DAY)
                    },
                    onEditEntry = onEditEntry,
                    onDeleteEntry = onDeleteEntry,
                    onAddClass = onAddClass,
                )
            }
        }
    }
}

@Composable
private fun ScheduleTimelineCard(
    entry: ScheduleEntryEntity,
    course: CourseEntity?,
    isInSession: Boolean,
    canEdit: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val accent = courseAccentColor(course)
    val room = resolveScheduleRoom(entry, course)
    val subjectLabel = resolveScheduleSubject(entry, course).ifBlank { "Untitled class" }
    val teacherLabel = resolveScheduleTeacher(entry, course)
    val periodLabel = resolvePeriodRoman(entry.period, course?.code, entry.startMinutes, entry.endMinutes)
        .let { if (it.isNotBlank()) "Period $it" else course?.code ?: "CLASS" }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier
                .width(68.dp)
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = DateTimeUtils.formatMinutes(entry.startMinutes),
                style = MonoMetricStyle.copy(fontWeight = FontWeight.SemiBold),
                color = if (isInSession) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = DateTimeUtils.formatMinutes(entry.endMinutes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .testTag("schedule_card_${entry.id}"),
            shape = MaterialTheme.shapes.medium,
            color = if (isInSession) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(
                width = if (isInSession) 1.5.dp else 1.dp,
                color = if (isInSession) accent else MaterialTheme.colorScheme.outlineVariant,
            ),
            enabled = canEdit,
            onClick = onClick,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(86.dp)
                        .background(accent)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = periodLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                        )
                        Text(
                            text = "· ${DateTimeUtils.formatDuration(entry.startMinutes, entry.endMinutes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (isInSession) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondary,
                                shape = RoundedCornerShape(4.dp),
                            ) {
                                Text(
                                    text = "NOW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = subjectLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (room.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = room,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (teacherLabel.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = teacherLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                if (canEdit) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onClick,
                            modifier = Modifier.testTag("schedule_edit_${entry.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit class session",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("schedule_delete_${entry.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete class session",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyOverviewGrid(
    entries: List<ScheduleEntryEntity>,
    coursesById: Map<String, CourseEntity>,
    todayDay: Int,
    isAdmin: Boolean,
    onSelectDay: (Int) -> Unit,
    onEditEntry: (ScheduleEntryEntity) -> Unit,
    onDeleteEntry: (ScheduleEntryEntity) -> Unit,
    onAddClass: () -> Unit,
) {
    if (entries.isEmpty()) {
        if (isAdmin) {
            EmptyStudyState(
                title = "No classes scheduled",
                message = "Add class sessions to see your Monday–Saturday timetable at a glance.",
                primaryActionLabel = stringResource(R.string.action_add_class),
                onPrimaryAction = onAddClass,
                showIllustration = true,
                modifier = Modifier.padding(top = 12.dp),
            )
        } else {
            Text(
                text = "No weekly classes published yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp),
            )
        }
        return
    }

    val daysToShow = if (entries.any { it.dayOfWeek >= 6 }) (1..7) else (1..5)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                daysToShow.forEach { day ->
                    val isDaySunday = DateTimeUtils.isSunday(day)
                    val dayEntries = if (isDaySunday) {
                        emptyList()
                    } else {
                        entries.filter { it.dayOfWeek == day }.sortedBy { it.startMinutes }
                    }
                    val isToday = day == todayDay
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            1.dp,
                            if (isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier.width(156.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectDay(day) }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = DateTimeUtils.dayShortLabel(day),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${dayEntries.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (dayEntries.isEmpty()) {
                                Text(
                                    text = if (isDaySunday) "Holiday · 0 periods" else "Free day",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            } else {
                                dayEntries.forEach { entry ->
                                    val course = coursesById[entry.courseId]
                                    val accent = courseAccentColor(course)
                                    val room = resolveScheduleRoom(entry, course)
                                    val subjectText = resolveScheduleSubject(entry, course).ifBlank { "Untitled" }
                                    val periodText = resolvePeriodRoman(entry.period, course?.code, entry.startMinutes, entry.endMinutes)
                                        .let { if (it.isNotBlank()) "P-$it" else course?.code ?: "CLASS" }
                                    val teacherText = resolveScheduleTeacher(entry, course)
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = accent.copy(alpha = 0.14f),
                                        enabled = isAdmin,
                                        onClick = { onEditEntry(entry) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("weekly_card_${entry.id}"),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "$periodText · $subjectText",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = accent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = DateTimeUtils.formatMinutes(entry.startMinutes),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                            )
                                            if (room.isNotBlank()) {
                                                Text(
                                                    text = room,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (teacherText.isNotBlank()) {
                                                Text(
                                                    text = teacherText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (isAdmin) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    IconButton(
                                                        onClick = { onEditEntry(entry) },
                                                        modifier = Modifier.testTag("weekly_edit_${entry.id}"),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Edit,
                                                            contentDescription = "Edit $subjectText",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onDeleteEntry(entry) },
                                                        modifier = Modifier.testTag("weekly_delete_${entry.id}"),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.DeleteOutline,
                                                            contentDescription = "Delete $subjectText",
                                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isAdmin) {
                    "Tap any day label to open its detailed timeline, or tap a class block to edit."
                } else {
                    "Tap any day label to view its detailed timeline."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
