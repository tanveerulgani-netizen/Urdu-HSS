package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CourseEntity
import com.example.data.DateTimeUtils
import com.example.data.GradeCalculator
import com.example.data.HomeworkEntity
import com.example.data.ScheduleEntryEntity
import com.example.ui.ScholarlyDataState
import com.example.ui.components.EmptyStudyState
import com.example.ui.components.HomeworkCard
import com.example.ui.components.MetricPillCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.courseAccentColor
import com.example.ui.theme.MonoMetricStyle

@Composable
fun TodayScreen(
    state: ScholarlyDataState,
    isAdmin: Boolean,
    onToggleHomework: (HomeworkEntity) -> Unit,
    onEditHomework: (HomeworkEntity) -> Unit,
    onDeleteHomework: (HomeworkEntity) -> Unit,
    onOpenHomeworkTab: () -> Unit,
    onOpenScheduleTab: () -> Unit,
    onOpenGradesTab: () -> Unit,
    onOpenCourseDetail: (String) -> Unit,
    onAddCourse: () -> Unit,
    onAddHomework: () -> Unit,
    onLoadSampleSemester: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val todayEpoch = DateTimeUtils.todayEpochDay()
    val todayDayOfWeek = DateTimeUtils.todayDayOfWeek()
    val nowMinutes = DateTimeUtils.currentTimeMinutes()

    val isTodaySunday = DateTimeUtils.isSunday(todayDayOfWeek)
    val todayClasses = if (isTodaySunday) {
        emptyList()
    } else {
        state.scheduleEntries
            .filter { it.dayOfWeek == todayDayOfWeek }
            .sortedBy { it.startMinutes }
    }

    val nextOrCurrentClass = todayClasses.firstOrNull { it.endMinutes >= nowMinutes }
    val pendingHomework = state.homeworks.filter { !it.completed }
    val dueTodayOrOverdue = pendingHomework.count { it.dueDateEpochDay <= todayEpoch }
    val upcomingPreview = pendingHomework.take(5)

    val previewHero = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_today_hero)
    } else {
        null
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = Color(0xFF162B49),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(164.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = R.drawable.img_today_hero,
                            contentDescription = stringResource(R.string.desc_hero_banner),
                            placeholder = previewHero,
                            error = previewHero,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color(0xFF0E1F38).copy(alpha = 0.94f),
                                            0.56f to Color(0xFF162B49).copy(alpha = 0.72f),
                                            1.0f to Color.Transparent,
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = DateTimeUtils.formatTodayHeader().uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFF8F7F3),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = DateTimeUtils.greetingForNow(),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color(0xFFF8F7F3),
                                )
                                Text(
                                    text = when {
                                        state.courses.isEmpty() -> if (isAdmin) "Ready to plan your shared semester" else "Waiting for Admin to add courses"
                                        dueTodayOrOverdue > 0 -> "$dueTodayOrOverdue task${if (dueTodayOrOverdue == 1) "" else "s"} due today or overdue"
                                        isTodaySunday -> "Sunday holiday — no classes scheduled today"
                                        todayClasses.isNotEmpty() -> "${todayClasses.size} class${if (todayClasses.size == 1) "" else "es"} scheduled today"
                                        else -> "Clear schedule today — great day to get ahead"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFE7DFCF),
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                }
            }

            if (state.errorMessage != null) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }

            if (!state.isLoading && state.courses.isEmpty()) {
                item {
                    if (isAdmin) {
                        EmptyStudyState(
                            title = "Build your shared desk",
                            message = "Add courses to share homework deadlines, weighted grades, and weekly class times with all approved members.",
                            primaryActionLabel = stringResource(R.string.action_add_course),
                            onPrimaryAction = onAddCourse,
                            secondaryActionLabel = stringResource(R.string.action_load_sample),
                            onSecondaryAction = onLoadSampleSemester,
                        )
                    } else {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "No courses published yet",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Once an Admin adds courses, homework, schedules, and grades, they will appear here automatically.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricPillCard(
                            label = "Term GPA",
                            value = GradeCalculator.formatGpa(state.semesterSummary.cumulativeGpa),
                            accent = MaterialTheme.colorScheme.primary,
                            subtitle = state.semesterSummary.averagePercentage?.let { GradeCalculator.formatPercent(it) } ?: "No grades yet",
                            modifier = Modifier.weight(1f),
                        )
                        MetricPillCard(
                            label = "Pending",
                            value = pendingHomework.size.toString(),
                            accent = if (dueTodayOrOverdue > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                            subtitle = if (dueTodayOrOverdue > 0) "$dueTodayOrOverdue urgent" else "On track",
                            modifier = Modifier.weight(1f),
                        )
                        MetricPillCard(
                            label = "Classes",
                            value = todayClasses.size.toString(),
                            accent = MaterialTheme.colorScheme.tertiary,
                            subtitle = if (isTodaySunday) "Holiday" else DateTimeUtils.dayShortLabel(todayDayOfWeek),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item {
                    SectionHeader(
                        title = "Today's schedule",
                        trailingText = "Full week",
                        onTrailingClick = onOpenScheduleTab,
                    )
                }

                item {
                    if (nextOrCurrentClass != null) {
                        UpNextClassCard(
                            entry = nextOrCurrentClass,
                            course = state.coursesById[nextOrCurrentClass.courseId],
                            isInSession = nowMinutes in nextOrCurrentClass.startMinutes until nextOrCurrentClass.endMinutes,
                            onClick = {
                                state.coursesById[nextOrCurrentClass.courseId]?.let { onOpenCourseDetail(it.id) }
                            },
                        )
                    } else if (todayClasses.isNotEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onOpenScheduleTab,
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "All classes wrapped for today",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${todayClasses.size} session${if (todayClasses.size == 1) "" else "s"} completed · Tap to preview the week",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onOpenScheduleTab,
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = if (isTodaySunday) {
                                        "Sunday · Holiday"
                                    } else {
                                        "No classes on ${DateTimeUtils.dayFullLabel(todayDayOfWeek)}"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = when {
                                        isTodaySunday -> "No periods or classes are scheduled today."
                                        isAdmin -> "Tap to view or add class times for the week."
                                        else -> "Tap to preview the weekly timetable."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Up next",
                        trailingText = "See all",
                        onTrailingClick = onOpenHomeworkTab,
                    )
                }

                if (upcomingPreview.isEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "All caught up",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = "No pending assignments right now.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                    )
                                }
                                if (isAdmin) {
                                    Button(
                                        onClick = onAddHomework,
                                        modifier = Modifier.testTag("today_empty_add_homework"),
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(upcomingPreview, key = { it.id }) { hw ->
                        HomeworkCard(
                            homework = hw,
                            course = state.coursesById[hw.courseId],
                            canEdit = isAdmin,
                            onToggleCompleted = { onToggleHomework(hw) },
                            onClick = { onEditHomework(hw) },
                            onDelete = if (isAdmin) ({ onDeleteHomework(hw) }) else null,
                        )
                    }
                }

                item {
                    SectionHeader(
                        title = "Course snapshot",
                        trailingText = "Grades",
                        onTrailingClick = onOpenGradesTab,
                    )
                }

                items(state.semesterSummary.courseSummaries, key = { "snap_${it.course.id}" }) { summary ->
                    val accent = courseAccentColor(summary.course)
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        onClick = { onOpenCourseDetail(summary.course.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(accent)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = summary.course.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${summary.course.code} · ${GradeCalculator.formatNumber(summary.course.credits)} cr",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = summary.letterGrade,
                                    style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold),
                                    color = accent,
                                )
                                Text(
                                    text = GradeCalculator.formatPercent(summary.percentage),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpNextClassCard(
    entry: ScheduleEntryEntity,
    course: CourseEntity?,
    isInSession: Boolean,
    onClick: () -> Unit,
) {
    val accent = courseAccentColor(course)
    val room = entry.room.ifBlank { course?.room.orEmpty() }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("up_next_class_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(68.dp),
            ) {
                Text(
                    text = DateTimeUtils.formatMinutes(entry.startMinutes),
                    style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                )
                Text(
                    text = DateTimeUtils.formatDuration(entry.startMinutes, entry.endMinutes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(48.dp)
                    .background(accent.copy(alpha = 0.4f))
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    color = if (isInSession) MaterialTheme.colorScheme.secondary else accent,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = if (isInSession) "NOW IN SESSION" else "UP NEXT",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = course?.name ?: "Class",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (room.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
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
            }
        }
    }
}
