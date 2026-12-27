package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CourseEntity
import com.example.data.DateTimeUtils
import com.example.data.GradeCalculator
import com.example.data.GradeCategory
import com.example.data.GradeEntity
import com.example.data.HomeworkEntity
import com.example.data.ScheduleEntryEntity
import com.example.ui.ScholarlyDataState
import com.example.ui.components.HomeworkCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.courseAccentColor
import com.example.ui.theme.MonoMetricStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailScreen(
    course: CourseEntity,
    state: ScholarlyDataState,
    isAdmin: Boolean,
    onBack: () -> Unit,
    onEditCourse: (CourseEntity) -> Unit,
    onDeleteCourse: (CourseEntity) -> Unit,
    onAddHomeworkForCourse: (String) -> Unit,
    onToggleHomework: (HomeworkEntity) -> Unit,
    onEditHomework: (HomeworkEntity) -> Unit,
    onDeleteHomework: (HomeworkEntity) -> Unit,
    onAddGradeForCourse: (String) -> Unit,
    onEditGrade: (GradeEntity) -> Unit,
    onDeleteGrade: (GradeEntity) -> Unit,
    onAddClassForCourse: (String) -> Unit,
    onEditClass: (ScheduleEntryEntity) -> Unit,
    onDeleteClass: (ScheduleEntryEntity) -> Unit,
) {
    BackHandler(onBack = onBack)

    val accent = courseAccentColor(course)
    val courseGrades = state.grades.filter { it.courseId == course.id }
    val courseHomeworks = state.homeworks.filter { it.courseId == course.id }
    val courseClasses = state.scheduleEntries
        .filter { it.courseId == course.id }
        .sortedWith(compareBy({ it.dayOfWeek }, { it.startMinutes }))
    val gradeSummary = remember(course, courseGrades) {
        GradeCalculator.summarizeCourse(course, courseGrades)
    }

    var confirmDelete by remember { mutableStateOf(false) }
    var nextWeightInput by remember { mutableStateOf("20") }
    var targetInput by remember(course.targetGrade) {
        mutableStateOf(GradeCalculator.formatNumber(course.targetGrade))
    }

    val nextWeight = nextWeightInput.toDoubleOrNull() ?: 0.0
    val targetPercent = targetInput.toDoubleOrNull() ?: course.targetGrade
    val neededScore = GradeCalculator.requiredScoreForTarget(
        currentWeightedPercent = gradeSummary.percentage,
        currentWeightUsed = gradeSummary.totalWeightUsed,
        upcomingWeight = nextWeight,
        targetPercent = targetPercent,
    )

    if (confirmDelete && isAdmin) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${course.code}?") },
            text = {
                Text("This will also remove all homework, grades, and class sessions belonging to ${course.name}.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDeleteCourse(course)
                    },
                    modifier = Modifier.testTag("confirm_delete_course"),
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(course.code, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("course_detail_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    if (isAdmin) {
                        IconButton(
                            onClick = { onEditCourse(course) },
                            modifier = Modifier.testTag("course_detail_edit"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.action_edit),
                            )
                        }
                        IconButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.testTag("course_detail_delete"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = accent,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = course.name,
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "${GradeCalculator.formatNumber(course.credits)} credits · Target ${GradeCalculator.formatNumber(course.targetGrade)}%",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.85f),
                                    )
                                }
                                Surface(
                                    color = Color.White.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = gradeSummary.letterGrade,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = GradeCalculator.formatPercent(gradeSummary.percentage),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.9f),
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                if (course.teacher.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PersonOutline,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = course.teacher,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.9f),
                                        )
                                    }
                                }
                                if (course.room.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = course.room,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.9f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Target Score Estimator (local read-only calculation — available to both Admin & Viewer!)
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "What-if score estimator",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedTextField(
                                    value = targetInput,
                                    onValueChange = { targetInput = it },
                                    label = { Text("Goal %") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = nextWeightInput,
                                    onValueChange = { nextWeightInput = it },
                                    label = { Text("Next weight %") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (neededScore != null) {
                                val message = when {
                                    neededScore > 100.0 -> "You would need ${GradeCalculator.formatPercent(neededScore)} on that assessment (above 100%)."
                                    neededScore <= 0.0 -> "Already locked in above ${GradeCalculator.formatNumber(targetPercent)}%!"
                                    else -> "Need ${GradeCalculator.formatPercent(neededScore)} on the next ${GradeCalculator.formatNumber(nextWeight)}% item to finish at ${GradeCalculator.formatNumber(targetPercent)}%."
                                }
                                Surface(
                                    color = accent.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = message,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Class schedule",
                        trailingText = if (isAdmin) "Add session" else null,
                        onTrailingClick = if (isAdmin) ({ onAddClassForCourse(course.id) }) else null,
                    )
                }
                if (courseClasses.isEmpty()) {
                    item {
                        Text(
                            text = "No weekly class times added yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(courseClasses, key = { "cls_${it.id}" }) { entry ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            enabled = isAdmin,
                            onClick = { onEditClass(entry) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = if (isAdmin) 6.dp else 14.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(accent)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = DateTimeUtils.dayFullLabel(entry.dayOfWeek),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "${DateTimeUtils.formatMinutes(entry.startMinutes)} – ${DateTimeUtils.formatMinutes(entry.endMinutes)} · ${entry.room.ifBlank { course.room.ifBlank { "No room" } }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (isAdmin) {
                                    IconButton(onClick = { onDeleteClass(entry) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete class session",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Grades",
                        trailingText = if (isAdmin) "Log grade" else null,
                        onTrailingClick = if (isAdmin) ({ onAddGradeForCourse(course.id) }) else null,
                    )
                }
                if (courseGrades.isEmpty()) {
                    item {
                        Text(
                            text = "No grades logged for this course yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(courseGrades, key = { "grd_${it.id}" }) { grade ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            enabled = isAdmin,
                            onClick = { onEditGrade(grade) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = if (isAdmin) 6.dp else 14.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = grade.title,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "${GradeCategory.fromName(grade.category).label} · ${GradeCalculator.formatNumber(grade.weight)}% weight · ${DateTimeUtils.formatEpochDay(grade.dateEpochDay)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = GradeCalculator.formatPercent(GradeCalculator.entryPercentage(grade)),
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
                                    IconButton(onClick = { onDeleteGrade(grade) }) {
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

                item {
                    SectionHeader(
                        title = "Assignments",
                        trailingText = if (isAdmin) "Add homework" else null,
                        onTrailingClick = if (isAdmin) ({ onAddHomeworkForCourse(course.id) }) else null,
                    )
                }
                if (courseHomeworks.isEmpty()) {
                    item {
                        Text(
                            text = "No assignments linked to this course yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(courseHomeworks, key = { "hw_${it.id}" }) { hw ->
                        HomeworkCard(
                            homework = hw,
                            course = course,
                            canEdit = isAdmin,
                            onToggleCompleted = { onToggleHomework(hw) },
                            onClick = { onEditHomework(hw) },
                            onDelete = if (isAdmin) ({ onDeleteHomework(hw) }) else null,
                        )
                    }
                }
            }
        }
    }
}
