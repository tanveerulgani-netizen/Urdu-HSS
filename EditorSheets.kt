package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.data.DirectoryPersonEntity
import com.example.data.DirectoryRole
import com.example.data.GradeCalculator
import com.example.data.GradeCategory
import com.example.data.GradeEntity
import com.example.data.HomeworkEntity
import com.example.data.HomeworkPriority
import com.example.data.HomeworkType
import com.example.data.PROXY_PERIOD_OPTIONS
import com.example.data.ScheduleEntryEntity
import com.example.data.SchoolBellSchedule
import com.example.data.TIMETABLE_CLASS_OPTIONS
import com.example.data.TIMETABLE_SECTION_OPTIONS
import com.example.data.TIMETABLE_SUBJECT_SUGGESTIONS
import com.example.data.formatTimetableClassSection
import com.example.data.resolvePeriodRoman
import com.example.data.resolveScheduleClassName
import com.example.data.resolveScheduleSection
import com.example.data.resolveScheduleSubject
import com.example.data.resolveScheduleTeacher
import com.example.ui.theme.CourseColorOptions
import com.example.ui.theme.MonoMetricStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseEditorSheet(
    initial: CourseEntity?,
    onDismiss: () -> Unit,
    onSave: (CourseEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var code by remember { mutableStateOf(initial?.code.orEmpty()) }
    var teacher by remember { mutableStateOf(initial?.teacher.orEmpty()) }
    var room by remember { mutableStateOf(initial?.room.orEmpty()) }
    var creditsText by remember { mutableStateOf(GradeCalculator.formatNumber(initial?.credits ?: 3.0)) }
    var targetText by remember { mutableStateOf(GradeCalculator.formatNumber(initial?.targetGrade ?: 90.0)) }
    var colorHex by remember { mutableLongStateOf(initial?.colorHex ?: CourseColorOptions.first()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (initial == null) "Add course" else "Edit course",
                style = MaterialTheme.typography.headlineMedium,
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorText = null
                },
                label = { Text("Course name") },
                placeholder = { Text("e.g. Organic Chemistry") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("course_name_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it.uppercase()
                        errorText = null
                    },
                    label = { Text("Code") },
                    placeholder = { Text("CHEM 210") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("course_code_input"),
                )
                OutlinedTextField(
                    value = creditsText,
                    onValueChange = { creditsText = it },
                    label = { Text("Credits") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.75f),
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = { Text("Goal %") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.75f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = teacher,
                    onValueChange = { teacher = it },
                    label = { Text("Instructor") },
                    placeholder = { Text("Optional") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Default room") },
                    placeholder = { Text("Optional") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "Course color",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CourseColorOptions.forEach { hex ->
                    val swatch = Color(hex)
                    val selected = colorHex == hex
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { colorHex = hex },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected color",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        val trimmedName = name.trim()
                        if (trimmedName.isEmpty()) {
                            errorText = "Please enter a course name."
                            return@Button
                        }
                        val derivedCode = code.trim().ifEmpty {
                            trimmedName.take(4).uppercase()
                        }
                        val credits = (creditsText.toDoubleOrNull() ?: 3.0).coerceIn(0.0, 20.0)
                        val target = (targetText.toDoubleOrNull() ?: 90.0).coerceIn(0.0, 100.0)
                        onSave(
                            CourseEntity(
                                id = initial?.id.orEmpty(),
                                name = trimmedName,
                                code = derivedCode,
                                teacher = teacher.trim(),
                                room = room.trim(),
                                credits = credits,
                                targetGrade = target,
                                colorHex = colorHex,
                                createdBy = initial?.createdBy.orEmpty(),
                                createdAt = initial?.createdAt,
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("course_save_button"),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeworkEditorSheet(
    initial: HomeworkEntity?,
    courses: List<CourseEntity>,
    preselectedCourseId: String?,
    onDismiss: () -> Unit,
    onSave: (HomeworkEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var courseId by remember {
        mutableStateOf(initial?.courseId ?: preselectedCourseId ?: courses.firstOrNull()?.id.orEmpty())
    }
    var type by remember {
        mutableStateOf(HomeworkType.fromName(initial?.type ?: HomeworkType.HOMEWORK.name))
    }
    var priority by remember {
        mutableStateOf(HomeworkPriority.fromName(initial?.priority ?: HomeworkPriority.MEDIUM.name))
    }
    var dueEpochDay by remember {
        mutableLongStateOf(initial?.dueDateEpochDay ?: (DateTimeUtils.todayEpochDay() + 1))
    }
    var dueMinutes by remember {
        mutableIntStateOf(initial?.dueTimeMinutes ?: (23 * 60 + 59))
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeUtils.epochDayToUtcMillis(dueEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            dueEpochDay = DateTimeUtils.utcMillisToEpochDay(it)
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (initial == null) "Add homework" else "Edit homework",
                style = MaterialTheme.typography.headlineMedium,
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorText = null
                },
                label = { Text("Title") },
                placeholder = { Text("e.g. Chapter 5 Problem Set") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("homework_title_input"),
            )

            CourseSelectorRow(
                courses = courses,
                selectedCourseId = courseId,
                onSelect = { courseId = it },
            )

            Text("Type", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HomeworkType.entries.forEach { option ->
                    FilterChip(
                        selected = type == option,
                        onClick = { type = option },
                        label = { Text(option.label) },
                    )
                }
            }

            Text("Priority", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeworkPriority.entries.forEach { option ->
                    FilterChip(
                        selected = priority == option,
                        onClick = { priority = option },
                        label = { Text(option.label) },
                    )
                }
            }

            Text("Due date & time", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("homework_date_button"),
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(DateTimeUtils.formatEpochDay(dueEpochDay, "EEE, MMM d"))
                }
                TimeStepper(
                    minutes = dueMinutes,
                    stepMinutes = 30,
                    onMinutesChange = { dueMinutes = it },
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        if (title.trim().isEmpty()) {
                            errorText = "Please enter an assignment title."
                            return@Button
                        }
                        if (courseId.isBlank()) {
                            errorText = "Please select a course."
                            return@Button
                        }
                        onSave(
                            HomeworkEntity(
                                id = initial?.id.orEmpty(),
                                courseId = courseId,
                                title = title.trim(),
                                notes = notes.trim(),
                                dueDateEpochDay = dueEpochDay,
                                dueTimeMinutes = dueMinutes,
                                priority = priority.name,
                                type = type.name,
                                completed = initial?.completed ?: false,
                                createdBy = initial?.createdBy.orEmpty(),
                                createdAt = initial?.createdAt,
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("homework_save_button"),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradeEditorSheet(
    initial: GradeEntity?,
    courses: List<CourseEntity>,
    preselectedCourseId: String?,
    onDismiss: () -> Unit,
    onSave: (GradeEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var courseId by remember {
        mutableStateOf(initial?.courseId ?: preselectedCourseId ?: courses.firstOrNull()?.id.orEmpty())
    }
    var category by remember {
        mutableStateOf(GradeCategory.fromName(initial?.category ?: GradeCategory.EXAM.name))
    }
    var earnedText by remember { mutableStateOf(initial?.let { GradeCalculator.formatNumber(it.scoreEarned) }.orEmpty()) }
    var totalText by remember { mutableStateOf(GradeCalculator.formatNumber(initial?.scoreTotal ?: 100.0)) }
    var weightText by remember { mutableStateOf(GradeCalculator.formatNumber(initial?.weight ?: 15.0)) }
    var dateEpochDay by remember { mutableLongStateOf(initial?.dateEpochDay ?: DateTimeUtils.todayEpochDay()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val earnedVal = earnedText.toDoubleOrNull()
    val totalVal = totalText.toDoubleOrNull()
    val livePct = if (earnedVal != null && totalVal != null && totalVal > 0.0) {
        (earnedVal / totalVal) * 100.0
    } else null

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeUtils.epochDayToUtcMillis(dateEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            dateEpochDay = DateTimeUtils.utcMillisToEpochDay(it)
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (initial == null) "Log grade" else "Edit grade",
                    style = MaterialTheme.typography.headlineMedium,
                )
                if (livePct != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = "${GradeCalculator.formatPercent(livePct)} (${GradeCalculator.percentageToLetter(livePct)})",
                            style = MonoMetricStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorText = null
                },
                label = { Text("Assessment title") },
                placeholder = { Text("e.g. Midterm Exam") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("grade_title_input"),
            )

            CourseSelectorRow(
                courses = courses,
                selectedCourseId = courseId,
                onSelect = { courseId = it },
            )

            Text("Category", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GradeCategory.entries.forEach { option ->
                    FilterChip(
                        selected = category == option,
                        onClick = { category = option },
                        label = { Text(option.label) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = earnedText,
                    onValueChange = {
                        earnedText = it
                        errorText = null
                    },
                    label = { Text("Earned") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("grade_earned_input"),
                )
                OutlinedTextField(
                    value = totalText,
                    onValueChange = {
                        totalText = it
                        errorText = null
                    },
                    label = { Text("Out of") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Weight %") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Date: ${DateTimeUtils.formatEpochDay(dateEpochDay, "EEE, MMM d, yyyy")}")
            }

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        val t = title.trim()
                        val earned = earnedText.toDoubleOrNull()
                        val total = totalText.toDoubleOrNull()
                        val weight = (weightText.toDoubleOrNull() ?: 10.0).coerceAtLeast(0.0)
                        if (t.isEmpty()) {
                            errorText = "Please enter an assessment title."
                            return@Button
                        }
                        if (courseId.isBlank()) {
                            errorText = "Please select a course."
                            return@Button
                        }
                        if (earned == null || earned < 0.0) {
                            errorText = "Enter a valid score earned."
                            return@Button
                        }
                        if (total == null || total <= 0.0) {
                            errorText = "Total points must be greater than zero."
                            return@Button
                        }
                        onSave(
                            GradeEntity(
                                id = initial?.id.orEmpty(),
                                courseId = courseId,
                                title = t,
                                category = category.name,
                                scoreEarned = earned,
                                scoreTotal = total,
                                weight = weight,
                                dateEpochDay = dateEpochDay,
                                createdBy = initial?.createdBy.orEmpty(),
                                createdAt = initial?.createdAt,
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("grade_save_button"),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleEditorSheet(
    initial: ScheduleEntryEntity?,
    courses: List<CourseEntity>,
    staffPeople: List<DirectoryPersonEntity> = emptyList(),
    preselectedCourseId: String?,
    defaultDayOfWeek: Int,
    onDismiss: () -> Unit,
    onSaveSingle: (ScheduleEntryEntity) -> Unit,
    onSaveMultipleDays: (
        courseId: String,
        days: Set<Int>,
        startMinutes: Int,
        endMinutes: Int,
        room: String,
        subject: String,
        period: String,
        className: String,
        section: String,
        teacherName: String,
        teacherId: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialCourse = remember(initial, preselectedCourseId, courses) {
        val targetId = initial?.courseId ?: preselectedCourseId
        courses.firstOrNull { it.id == targetId }
    }
    var courseId by remember(initial, preselectedCourseId, courses) {
        mutableStateOf(initial?.courseId ?: preselectedCourseId ?: courses.firstOrNull()?.id.orEmpty())
    }
    var subject by remember(initial, initialCourse) {
        mutableStateOf(
            if (initial != null) resolveScheduleSubject(initial, initialCourse)
            else initialCourse?.name.orEmpty()
        )
    }
    var period by remember(initial, initialCourse) {
        mutableStateOf(
            if (initial != null) {
                resolvePeriodRoman(initial.period, initialCourse?.code, initial.startMinutes, initial.endMinutes)
            } else {
                "I"
            }
        )
    }
    var className by remember(initial, initialCourse) {
        mutableStateOf(
            if (initial != null) resolveScheduleClassName(initial, initialCourse)
            else initialCourse?.room?.substringBefore("·")?.trim().orEmpty()
        )
    }
    var section by remember(initial, initialCourse) {
        mutableStateOf(
            if (initial != null) resolveScheduleSection(initial, initialCourse)
            else initialCourse?.room?.substringAfter("·", "")?.trim().orEmpty()
        )
    }
    var teacherName by remember(initial, initialCourse) {
        mutableStateOf(
            if (initial != null) resolveScheduleTeacher(initial, initialCourse)
            else initialCourse?.teacher.orEmpty()
        )
    }
    var teacherId by remember(initial) {
        mutableStateOf(initial?.teacherId.orEmpty())
    }
    var selectedDays by remember(initial, defaultDayOfWeek) {
        mutableStateOf(setOf(initial?.dayOfWeek ?: defaultDayOfWeek))
    }
    var startMinutes by remember(initial) {
        mutableIntStateOf(initial?.startMinutes ?: (10 * 60 + 35))
    }
    var endMinutes by remember(initial) {
        mutableIntStateOf(initial?.endMinutes ?: (11 * 60 + 30))
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val subjectSuggestions = remember(courses) {
        (courses.map { it.name.trim() }.filter { it.isNotEmpty() } + TIMETABLE_SUBJECT_SUGGESTIONS)
            .distinctBy { it.lowercase() }
            .take(18)
    }

    val staffOptions = remember(staffPeople) {
        staffPeople
            .filter { DirectoryRole.fromName(it.roleType) == DirectoryRole.STAFF && it.name.isNotBlank() }
            .distinctBy { it.name.trim().lowercase() }
            .sortedBy { it.name.lowercase() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (initial == null) "Add Timetable Entry" else "Edit Timetable Entry",
                style = MaterialTheme.typography.headlineMedium,
            )

            // 1. Subject (free text + quick subject chips)
            OutlinedTextField(
                value = subject,
                onValueChange = {
                    subject = it.take(100)
                    errorText = null
                },
                label = { Text("Subject *") },
                placeholder = { Text("e.g. Urdu, Physics, Maths") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_subject_input"),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                subjectSuggestions.forEach { suggestion ->
                    FilterChip(
                        selected = subject.equals(suggestion, ignoreCase = true),
                        onClick = {
                            subject = suggestion
                            errorText = null
                        },
                        label = { Text(suggestion, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    )
                }
            }

            // 2. Period (I-VI quick chips + custom input)
            Text(
                text = "Period (I–VI or custom)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PROXY_PERIOD_OPTIONS.forEach { roman ->
                    FilterChip(
                        selected = period.equals(roman, ignoreCase = true),
                        onClick = {
                            period = roman
                            SchoolBellSchedule.dailySlots
                                .firstOrNull { it.romanNumeral.equals(roman, ignoreCase = true) }
                                ?.let { slot ->
                                    startMinutes = slot.startMinutes
                                    endMinutes = slot.endMinutes
                                }
                            errorText = null
                        },
                        label = { Text(roman, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                        modifier = Modifier.testTag("schedule_period_${roman.lowercase()}"),
                    )
                }
            }
            OutlinedTextField(
                value = period,
                onValueChange = { period = it.take(24) },
                label = { Text("Period Label (e.g. I, II, Assembly, Extra)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_period_input"),
            )

            // 3. Start Time & End Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Start Time", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TimeStepper(
                        minutes = startMinutes,
                        stepMinutes = 5,
                        onMinutesChange = {
                            startMinutes = it
                            if (endMinutes <= startMinutes) {
                                endMinutes = (startMinutes + 50).coerceAtMost(23 * 60 + 55)
                            }
                            errorText = null
                        },
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("End Time", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TimeStepper(
                        minutes = endMinutes,
                        stepMinutes = 5,
                        onMinutesChange = {
                            endMinutes = it
                            errorText = null
                        },
                    )
                }
            }

            // 4. Class & Section
            OutlinedTextField(
                value = className,
                onValueChange = { className = it.take(60) },
                label = { Text("Class (e.g. 9th, 10th, 12th)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_class_input"),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TIMETABLE_CLASS_OPTIONS.forEach { cls ->
                    FilterChip(
                        selected = className.equals(cls, ignoreCase = true),
                        onClick = { className = cls },
                        label = { Text(cls, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    )
                }
            }

            OutlinedTextField(
                value = section,
                onValueChange = { section = it.take(60) },
                label = { Text("Section (e.g. Sec A, Sec B, Bio, Art)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_section_input"),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TIMETABLE_SECTION_OPTIONS.forEach { sec ->
                    FilterChip(
                        selected = section.equals(sec, ignoreCase = true),
                        onClick = { section = sec },
                        label = { Text(sec, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    )
                }
            }

            // 5. Day of Week
            Text(
                text = if (initial == null) "Day(s) (select one or more)" else "Day of Week",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                (1..7).forEach { day ->
                    val active = day in selectedDays
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            1.dp,
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedDays = if (initial != null) {
                                    setOf(day)
                                } else if (active && selectedDays.size > 1) {
                                    selectedDays - day
                                } else {
                                    selectedDays + day
                                }
                            },
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = DateTimeUtils.daySingleLetter(day),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // 6. Teacher Name & ID
            OutlinedTextField(
                value = teacherName,
                onValueChange = { teacherName = it.take(120) },
                label = { Text("Teacher Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_teacher_name_input"),
            )
            OutlinedTextField(
                value = teacherId,
                onValueChange = { teacherId = it.take(80) },
                label = { Text("Teacher ID (optional)") },
                placeholder = { Text("e.g. az5142, ca7496") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_teacher_id_input"),
            )
            if (staffOptions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    staffOptions.forEach { staff ->
                        val staffId = staff.userId.ifBlank { staff.identifier }
                        FilterChip(
                            selected = teacherName.equals(staff.name, ignoreCase = true),
                            onClick = {
                                teacherName = staff.name
                                teacherId = staffId
                            },
                            label = { Text(staff.name, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        )
                    }
                }
            }

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        val cleanedSubject = subject.trim()
                        if (cleanedSubject.isEmpty()) {
                            errorText = "Subject is required."
                            return@Button
                        }
                        if (endMinutes <= startMinutes) {
                            errorText = "End time must be after start time."
                            return@Button
                        }
                        val formattedRoom = formatTimetableClassSection(className, section)
                        if (initial != null) {
                            onSaveSingle(
                                initial.copy(
                                    courseId = courseId,
                                    dayOfWeek = selectedDays.first(),
                                    startMinutes = startMinutes,
                                    endMinutes = endMinutes,
                                    room = formattedRoom.ifBlank { initial.room },
                                    subject = cleanedSubject,
                                    period = period.trim(),
                                    className = className.trim(),
                                    section = section.trim(),
                                    teacherName = teacherName.trim(),
                                    teacherId = teacherId.trim(),
                                )
                            )
                        } else {
                            onSaveMultipleDays(
                                courseId,
                                selectedDays,
                                startMinutes,
                                endMinutes,
                                formattedRoom,
                                cleanedSubject,
                                period.trim(),
                                className.trim(),
                                section.trim(),
                                teacherName.trim(),
                                teacherId.trim(),
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("schedule_save_button"),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageCoursesSheet(
    courses: List<CourseEntity>,
    onDismiss: () -> Unit,
    onAddCourse: () -> Unit,
    onOpenCourse: (String) -> Unit,
    onDeleteCourse: (CourseEntity) -> Unit,
    onLoadSampleSemester: () -> Unit,
    onClearAllData: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showClearConfirm by remember { mutableStateOf(false) }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear all shared data?") },
            text = { Text("This deletes every course, homework item, grade, and class schedule shared in this workspace.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearAllData()
                        onDismiss()
                    }
                ) {
                    Text("Clear all", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Courses & Data", style = MaterialTheme.typography.headlineMedium)
                Button(
                    onClick = {
                        onDismiss()
                        onAddCourse()
                    },
                    modifier = Modifier.testTag("manage_add_course_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Course")
                }
            }

            if (courses.isEmpty()) {
                Text(
                    text = "No courses added yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                courses.forEach { course ->
                    val accent = courseAccentColor(course)
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        onClick = {
                            onDismiss()
                            onOpenCourse(course.id)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(course.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${course.code} · ${GradeCalculator.formatNumber(course.credits)} credits",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onDeleteCourse(course) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete ${course.name}",
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            OutlinedButton(
                onClick = {
                    onLoadSampleSemester()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("manage_load_sample_button"),
            ) {
                Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_load_sample))
            }

            if (courses.isNotEmpty()) {
                TextButton(
                    onClick = { showClearConfirm = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text("Clear all shared data", color = MaterialTheme.colorScheme.error)
                }
            }

            Text(
                text = stringResource(R.string.shared_sync_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 18.dp),
            )
        }
    }
}

@Composable
private fun CourseSelectorRow(
    courses: List<CourseEntity>,
    selectedCourseId: String,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Course",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            courses.forEach { course ->
                val accent = courseAccentColor(course)
                val selected = course.id == selectedCourseId
                FilterChip(
                    selected = selected,
                    onClick = { onSelect(course.id) },
                    label = { Text(course.code) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun TimeStepper(
    minutes: Int,
    stepMinutes: Int,
    onMinutesChange: (Int) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    onMinutesChange((minutes - stepMinutes).coerceAtLeast(0))
                }
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Earlier", modifier = Modifier.size(18.dp))
            }
            Text(
                text = DateTimeUtils.formatMinutes(minutes),
                style = MonoMetricStyle.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            IconButton(
                onClick = {
                    onMinutesChange((minutes + stepMinutes).coerceAtMost(23 * 60 + 59))
                }
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Later", modifier = Modifier.size(18.dp))
            }
        }
    }
}
