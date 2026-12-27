package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CourseGradeSummary
import com.example.data.DateTimeUtils
import com.example.data.GradeCalculator
import com.example.data.GradeCategory
import com.example.data.GradeEntity
import com.example.ui.ScholarlyDataState
import com.example.ui.components.CourseBadgePill
import com.example.ui.components.EmptyStudyState
import com.example.ui.components.SectionHeader
import com.example.ui.components.courseAccentColor
import com.example.ui.theme.MonoMetricStyle

@Composable
fun GradesScreen(
    state: ScholarlyDataState,
    isAdmin: Boolean,
    onOpenCourseDetail: (String) -> Unit,
    onEditGrade: (GradeEntity) -> Unit,
    onDeleteGrade: (GradeEntity) -> Unit,
    onAddCourse: () -> Unit,
    onAddGrade: () -> Unit,
    onLoadSampleSemester: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = state.semesterSummary
    val gpaFraction = ((summary.cumulativeGpa ?: 0.0) / 4.0).toFloat().coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = gpaFraction * 360f,
        animationSpec = tween(durationMillis = 650),
        label = "gpaSweep",
    )

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (!state.isLoading && state.courses.isEmpty()) {
            if (isAdmin) {
                EmptyStudyState(
                    title = "Track your academic progress",
                    message = "Add courses and log exams, quizzes, and projects to calculate weighted grades and your cumulative GPA.",
                    primaryActionLabel = stringResource(R.string.action_add_course),
                    onPrimaryAction = onAddCourse,
                    secondaryActionLabel = stringResource(R.string.action_load_sample),
                    onSecondaryAction = onLoadSampleSemester,
                    modifier = Modifier.padding(top = 24.dp),
                )
            } else {
                Text(
                    text = "No grades published yet.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 48.dp, start = 24.dp, end = 24.dp),
                )
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                val trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f)
                val arcColor = MaterialTheme.colorScheme.primary
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(104.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 10.dp.toPx()
                                val inset = strokeWidth / 2f
                                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                )
                                drawArc(
                                    color = arcColor,
                                    startAngle = -90f,
                                    sweepAngle = animatedSweep,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = GradeCalculator.formatGpa(summary.cumulativeGpa),
                                    style = MonoMetricStyle.copy(
                                        fontSize = MaterialTheme.typography.headlineSmall.fontSize,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = "GPA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Current Standing",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = if (summary.averagePercentage != null) {
                                    "${GradeCalculator.formatPercent(summary.averagePercentage)} weighted avg (${GradeCalculator.percentageToLetter(summary.averagePercentage)})"
                                } else {
                                    "No grades logged yet"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                StatMiniChip(label = "${GradeCalculator.formatNumber(summary.totalCredits)} credits")
                                StatMiniChip(label = "${summary.gradedCourseCount}/${state.courses.size} graded")
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Courses",
                    trailingText = if (isAdmin) "Add course" else null,
                    onTrailingClick = if (isAdmin) onAddCourse else null,
                )
            }

            items(summary.courseSummaries, key = { "grade_course_${it.course.id}" }) { cs ->
                CourseGradeCard(
                    summary = cs,
                    onClick = { onOpenCourseDetail(cs.course.id) },
                )
            }

            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "Recent grades",
                    trailingText = if (isAdmin) "Log grade" else null,
                    onTrailingClick = if (isAdmin) onAddGrade else null,
                )
            }

            if (state.grades.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        enabled = isAdmin,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onAddGrade,
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "No grades logged yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (isAdmin) {
                                    "Tap here or press the + button to record your first assessment score."
                                } else {
                                    "Logged grades will appear here once added by an Admin."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(state.grades.take(15), key = { it.id }) { grade ->
                    val course = state.coursesById[grade.courseId]
                    val accent = courseAccentColor(course)
                    val pct = GradeCalculator.entryPercentage(grade)
                    val category = GradeCategory.fromName(grade.category)

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        enabled = isAdmin,
                        onClick = { onEditGrade(grade) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("grade_row_${grade.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = if (isAdmin) 6.dp else 14.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    CourseBadgePill(code = course?.code ?: "COURSE", accent = accent)
                                    Text(
                                        text = "${category.label} · ${GradeCalculator.formatNumber(grade.weight)}% wt",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = grade.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = DateTimeUtils.formatEpochDay(grade.dateEpochDay, "MMM d, yyyy"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = GradeCalculator.formatPercent(pct),
                                    style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold),
                                    color = accent,
                                )
                                Text(
                                    text = "${GradeCalculator.formatNumber(grade.scoreEarned)}/${GradeCalculator.formatNumber(grade.scoreTotal)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (isAdmin) {
                                IconButton(
                                    onClick = { onDeleteGrade(grade) },
                                    modifier = Modifier.testTag("grade_delete_${grade.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete ${grade.title}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.size(20.dp),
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

@Composable
private fun StatMiniChip(label: String) {
    Surface(
        color = Color.White.copy(alpha = 0.55f),
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun CourseGradeCard(
    summary: CourseGradeSummary,
    onClick: () -> Unit,
) {
    val accent = courseAccentColor(summary.course)
    val fraction = ((summary.percentage ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 500),
        label = "courseBar",
    )

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("course_grade_card_${summary.course.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    CourseBadgePill(code = summary.course.code, accent = accent)
                    Text(
                        text = summary.course.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${GradeCalculator.formatNumber(summary.course.credits)} credits · ${summary.gradeCount} item${if (summary.gradeCount == 1) "" else "s"} · Target ${GradeCalculator.formatNumber(summary.course.targetGrade)}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = summary.letterGrade,
                        style = MaterialTheme.typography.headlineMedium,
                        color = accent,
                    )
                    Text(
                        text = GradeCalculator.formatPercent(summary.percentage),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    contentDescription = "Open ${summary.course.name} details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(14.dp),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFill)
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accent)
                )
            }
        }
    }
}
