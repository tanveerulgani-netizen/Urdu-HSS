package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DateTimeUtils
import com.example.data.DirectoryPersonEntity
import com.example.data.DirectoryRole
import com.example.data.EventCategory
import com.example.data.PROXY_PERIOD_OPTIONS
import com.example.data.ProxyNoticeEntity
import com.example.data.SchoolEventEntity
import com.example.data.StudentResultCalculator
import com.example.data.StudentSubjectResult
import com.example.data.isProtectedAdminStaff
import com.example.data.normalizeProxyPeriod
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectoryPersonEditorSheet(
    initial: DirectoryPersonEntity?,
    defaultRole: DirectoryRole = DirectoryRole.STAFF,
    onDismiss: () -> Unit,
    onSave: (DirectoryPersonEntity) -> Unit,
    onDelete: ((DirectoryPersonEntity) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var roleType by remember(initial, defaultRole) {
        mutableStateOf(
            if (initial != null) DirectoryRole.fromName(initial.roleType) else defaultRole
        )
    }
    var designationOrClass by remember(initial) { mutableStateOf(initial?.designationOrClass.orEmpty()) }
    var identifier by remember(initial) { mutableStateOf(initial?.identifier.orEmpty()) }
    var subjectOrSection by remember(initial) { mutableStateOf(initial?.subjectOrSection.orEmpty()) }
    var contact by remember(initial) { mutableStateOf(initial?.contact.orEmpty()) }
    var phone by remember(initial) {
        mutableStateOf(initial?.mobile?.ifBlank { initial.phone }.orEmpty())
    }
    // Expanded Student state (backward-compatible with legacy fields)
    var studentClassName by remember(initial) { mutableStateOf(initial?.effectiveClassName.orEmpty()) }
    var studentSection by remember(initial) { mutableStateOf(initial?.effectiveSection.orEmpty()) }
    var studentRollNumber by remember(initial) { mutableStateOf(initial?.effectiveRollNumber.orEmpty()) }
    var studentAdmissionNumber by remember(initial) { mutableStateOf(initial?.admissionNumber.orEmpty()) }
    var studentFatherName by remember(initial) { mutableStateOf(initial?.effectiveFatherName.orEmpty()) }
    var studentMotherName by remember(initial) { mutableStateOf(initial?.motherName.orEmpty()) }
    var studentSamagraId by remember(initial) { mutableStateOf(initial?.samagraId.orEmpty()) }
    var studentApaarId by remember(initial) { mutableStateOf(initial?.apaarId.orEmpty()) }
    var studentResultSummary by remember(initial) { mutableStateOf(initial?.resultSummary.orEmpty()) }
    var studentSubjectResults by remember(initial) {
        mutableStateOf(initial?.subjectResults.orEmpty())
    }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showConfirmDelete by remember { mutableStateOf(false) }

    val canRemoveStaff = initial != null &&
        DirectoryRole.fromName(initial.roleType) == DirectoryRole.STAFF &&
        !isProtectedAdminStaff(initial) &&
        onDelete != null

    if (showConfirmDelete && initial != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = { Text("Remove Staff Member?") },
            text = {
                Text(
                    "Remove ${initial.name}" +
                        (if (initial.identifier.isNotBlank()) " (${initial.identifier})" else "") +
                        " from the staff directory and teacher profiles? This member will not reappear on reload."
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmDelete = false },
                    modifier = Modifier.testTag("person_delete_cancel_button"),
                ) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDelete = false
                        onDelete(initial)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("person_delete_confirm_button"),
                ) {
                    Text("Remove")
                }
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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val isStudent = roleType == DirectoryRole.STUDENT
            Text(
                text = when {
                    initial == null && isStudent -> "Add Student"
                    initial == null -> "Add Staff"
                    isStudent -> "Edit Student"
                    else -> "Edit Staff Record"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DirectoryRole.entries.forEach { role ->
                    FilterChip(
                        selected = roleType == role,
                        onClick = { roleType = role },
                        label = { Text(role.label) },
                        modifier = Modifier.testTag("person_role_${role.name.lowercase()}"),
                    )
                }
            }

            if (isStudent) {
                StudentOrderedEditorFields(
                    className = studentClassName,
                    onClassNameChange = { studentClassName = it },
                    section = studentSection,
                    onSectionChange = { studentSection = it },
                    name = name,
                    onNameChange = {
                        name = it
                        errorText = null
                    },
                    nameError = errorText,
                    rollNumber = studentRollNumber,
                    onRollNumberChange = { studentRollNumber = it },
                    admissionNumber = studentAdmissionNumber,
                    onAdmissionNumberChange = { studentAdmissionNumber = it },
                    fatherName = studentFatherName,
                    onFatherNameChange = { studentFatherName = it },
                    motherName = studentMotherName,
                    onMotherNameChange = { studentMotherName = it },
                    samagraId = studentSamagraId,
                    onSamagraIdChange = { studentSamagraId = it },
                    apaarId = studentApaarId,
                    onApaarIdChange = { studentApaarId = it },
                    resultSummary = studentResultSummary,
                    onResultSummaryChange = { studentResultSummary = it },
                    phone = phone,
                    onPhoneChange = { phone = it },
                    subjectResults = studentSubjectResults,
                    onSubjectResultsChange = { studentSubjectResults = it },
                )
            } else {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(120)
                        errorText = null
                    },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = errorText?.let { msg -> { Text(msg) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("person_name_input"),
                )

                OutlinedTextField(
                    value = designationOrClass,
                    onValueChange = { designationOrClass = it.take(100) },
                    label = { Text("Designation (e.g. Urdu Lecturer)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("person_designation_input"),
                )

                OutlinedTextField(
                    value = subjectOrSection,
                    onValueChange = { subjectOrSection = it.take(100) },
                    label = { Text("Subject / Department") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("person_subject_input"),
                )

                OutlinedTextField(
                    value = identifier,
                    onValueChange = { identifier = it.take(40) },
                    label = { Text("Teacher ID (e.g. 123456 or 12345678)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("person_identifier_input"),
                )

                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it.take(120) },
                    label = { Text("Panel / Room (optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("person_contact_input"),
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(32) },
                    label = { Text("Mobile Number (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("person_phone_input"),
                )
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val trimmed = name.trim()
                        if (trimmed.isEmpty()) {
                            errorText = if (isStudent) "Student name is required." else "Full name is required."
                            return@Button
                        }
                        val cleanedPhone = phone.trim()
                        val cleanedSubjects = studentSubjectResults.filter {
                            it.subject.isNotBlank() || it.marksObtained.isNotBlank()
                        }.map { row ->
                            val obt = row.marksObtained.trim().toDoubleOrNull()
                            val max = row.maxMarks.trim().toDoubleOrNull()
                            val autoGrade = if (row.grade.isBlank() && obt != null && max != null && max > 0.0) {
                                StudentResultCalculator.gradeForPercentage((obt / max) * 100.0)
                            } else {
                                row.grade.trim()
                            }
                            row.copy(
                                subject = row.subject.trim(),
                                marksObtained = row.marksObtained.trim(),
                                maxMarks = row.maxMarks.trim().ifBlank { "100" },
                                grade = autoGrade,
                            )
                        }
                        val computedSummary = studentResultSummary.trim().ifBlank {
                            StudentResultCalculator.computeSummary(cleanedSubjects)
                        }
                        if (isStudent) {
                            onSave(
                                DirectoryPersonEntity(
                                    id = initial?.id.orEmpty(),
                                    name = trimmed,
                                    roleType = roleType.name,
                                    designationOrClass = studentClassName.trim(),
                                    identifier = studentRollNumber.trim().ifBlank { studentAdmissionNumber.trim() },
                                    subjectOrSection = studentSection.trim(),
                                    contact = studentFatherName.trim(),
                                    phone = cleanedPhone,
                                    mobile = cleanedPhone,
                                    className = studentClassName.trim(),
                                    section = studentSection.trim(),
                                    rollNumber = studentRollNumber.trim(),
                                    admissionNumber = studentAdmissionNumber.trim(),
                                    fatherName = studentFatherName.trim(),
                                    motherName = studentMotherName.trim(),
                                    samagraId = studentSamagraId.trim(),
                                    apaarId = studentApaarId.trim(),
                                    resultSummary = computedSummary,
                                    subjectResults = cleanedSubjects,
                                    createdBy = initial?.createdBy.orEmpty(),
                                    createdAt = initial?.createdAt,
                                )
                            )
                        } else {
                            onSave(
                                DirectoryPersonEntity(
                                    id = initial?.id.orEmpty(),
                                    name = trimmed,
                                    roleType = roleType.name,
                                    designationOrClass = designationOrClass.trim(),
                                    identifier = identifier.trim(),
                                    subjectOrSection = subjectOrSection.trim(),
                                    contact = contact.trim(),
                                    phone = cleanedPhone,
                                    mobile = cleanedPhone,
                                    userId = initial?.userId.orEmpty(),
                                    email = initial?.email.orEmpty(),
                                    welcomeText = initial?.welcomeText.orEmpty(),
                                    createdBy = initial?.createdBy.orEmpty(),
                                    createdAt = initial?.createdAt,
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("person_save_button"),
                ) {
                    Text("Save")
                }
            }

            if (canRemoveStaff) {
                OutlinedButton(
                    onClick = { showConfirmDelete = true },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("person_delete_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Remove Staff")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchoolEventEditorSheet(
    initial: SchoolEventEntity?,
    onDismiss: () -> Unit,
    onSave: (SchoolEventEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var category by remember(initial) {
        mutableStateOf(EventCategory.fromName(initial?.category ?: EventCategory.EVENT.name))
    }
    var dateEpochDay by remember(initial) {
        mutableLongStateOf(initial?.dateEpochDay ?: (DateTimeUtils.todayEpochDay() + 1))
    }
    var timeMinutes by remember(initial) {
        mutableIntStateOf(initial?.timeMinutes ?: (10 * 60 + 30))
    }
    var location by remember(initial) { mutableStateOf(initial?.location.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeUtils.epochDayToUtcMillis(dateEpochDay),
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
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (initial == null) "Add School Event" else "Edit Event",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it.take(160)
                    errorText = null
                },
                label = { Text("Event Title *") },
                singleLine = true,
                isError = errorText != null,
                supportingText = errorText?.let { msg -> { Text(msg) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_title_input"),
            )

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EventCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) },
                        modifier = Modifier.testTag("event_cat_${cat.name.lowercase()}"),
                    )
                }
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("event_date_button"),
            ) {
                Icon(imageVector = Icons.Rounded.CalendarMonth, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(DateTimeUtils.formatEpochDay(dateEpochDay, "EEEE, MMM d, yyyy"))
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(imageVector = Icons.Rounded.Schedule, contentDescription = null)
                            Text("Start Time", style = MaterialTheme.typography.labelLarge)
                        }
                        Text(
                            text = DateTimeUtils.formatMinutes(timeMinutes),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(onClick = { timeMinutes = (timeMinutes - 60).coerceAtLeast(0) }) { Text("-1h") }
                        TextButton(onClick = { timeMinutes = (timeMinutes - 15).coerceAtLeast(0) }) { Text("-15m") }
                        TextButton(onClick = { timeMinutes = (timeMinutes + 15).coerceAtMost(1439) }) { Text("+15m") }
                        TextButton(onClick = { timeMinutes = (timeMinutes + 60).coerceAtMost(1439) }) { Text("+1h") }
                    }
                }
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it.take(120) },
                label = { Text("Location (optional)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_location_input"),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(2000) },
                label = { Text("Description (optional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_description_input"),
            )

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val trimmed = title.trim()
                        if (trimmed.isEmpty()) {
                            errorText = "Event title is required."
                            return@Button
                        }
                        onSave(
                            SchoolEventEntity(
                                id = initial?.id.orEmpty(),
                                title = trimmed,
                                description = description.trim(),
                                category = category.name,
                                dateEpochDay = dateEpochDay,
                                timeMinutes = timeMinutes,
                                location = location.trim(),
                                createdBy = initial?.createdBy.orEmpty(),
                                createdAt = initial?.createdAt,
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("event_save_button"),
                ) {
                    Text("Save")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProxyNoticeEditorSheet(
    initial: ProxyNoticeEntity?,
    staffSuggestions: List<String>,
    onDismiss: () -> Unit,
    onSave: (ProxyNoticeEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dateEpochDay by remember(initial) {
        mutableLongStateOf(initial?.dateEpochDay ?: DateTimeUtils.todayEpochDay())
    }
    var periodRoman by remember(initial) {
        mutableStateOf(normalizeProxyPeriod(initial?.periodRoman ?: "I"))
    }
    var absentTeacher by remember(initial) { mutableStateOf(initial?.absentTeacher.orEmpty()) }
    var substituteTeacher by remember(initial) { mutableStateOf(initial?.substituteTeacher.orEmpty()) }
    var classSectionSubject by remember(initial) { mutableStateOf(initial?.classSectionSubject.orEmpty()) }
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeUtils.epochDayToUtcMillis(dateEpochDay),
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
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (initial == null) "Post Proxy Notice" else "Edit Proxy Notice",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("proxy_date_button"),
            ) {
                Icon(imageVector = Icons.Rounded.CalendarMonth, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(DateTimeUtils.formatEpochDay(dateEpochDay, "EEEE, MMM d, yyyy"))
            }

            Text(
                text = "Period (I–VI) *",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Any teacher can be assigned to any period (I–VI), including free periods or off classes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PROXY_PERIOD_OPTIONS.forEach { roman ->
                    FilterChip(
                        selected = periodRoman == roman,
                        onClick = { periodRoman = roman },
                        label = {
                            Text(
                                text = roman,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        },
                        modifier = Modifier.testTag("proxy_period_${roman.lowercase()}"),
                    )
                }
            }

            OutlinedTextField(
                value = absentTeacher,
                onValueChange = {
                    absentTeacher = it.take(120)
                    errorText = null
                },
                label = { Text("Absent Teacher *") },
                placeholder = { Text("Pick from directory or type any name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("proxy_absent_input"),
            )
            if (staffSuggestions.isNotEmpty()) {
                val absentMatches = remember(staffSuggestions, absentTeacher) {
                    val query = absentTeacher.trim()
                    if (query.isEmpty()) staffSuggestions
                    else staffSuggestions.filter { it.contains(query, ignoreCase = true) }
                        .ifEmpty { staffSuggestions }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    absentMatches.forEach { staffName ->
                        FilterChip(
                            selected = absentTeacher.equals(staffName, ignoreCase = true),
                            onClick = {
                                absentTeacher = staffName
                                errorText = null
                            },
                            label = { Text(staffName, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = substituteTeacher,
                onValueChange = {
                    substituteTeacher = it.take(120)
                    errorText = null
                },
                label = { Text("Assigned Substitute Teacher *") },
                placeholder = { Text("Pick from directory or type any name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("proxy_substitute_input"),
            )
            if (staffSuggestions.isNotEmpty()) {
                val substituteMatches = remember(staffSuggestions, substituteTeacher) {
                    val query = substituteTeacher.trim()
                    if (query.isEmpty()) staffSuggestions
                    else staffSuggestions.filter { it.contains(query, ignoreCase = true) }
                        .ifEmpty { staffSuggestions }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    substituteMatches.forEach { staffName ->
                        FilterChip(
                            selected = substituteTeacher.equals(staffName, ignoreCase = true),
                            onClick = {
                                substituteTeacher = staffName
                                errorText = null
                            },
                            label = { Text(staffName, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = classSectionSubject,
                onValueChange = {
                    classSectionSubject = it.take(160)
                    errorText = null
                },
                label = { Text("Class / Section / Subject *") },
                placeholder = { Text("e.g. Class 9th · Sec B · Off / Free") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("proxy_class_input"),
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(500) },
                label = { Text("Note (optional)") },
                placeholder = { Text("e.g. Complete Ch. 4 exercises") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("proxy_note_input"),
            )

            if (errorText != null) {
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val absent = absentTeacher.trim()
                        val substitute = substituteTeacher.trim()
                        val clsSub = classSectionSubject.trim()
                        when {
                            absent.isEmpty() -> errorText = "Absent teacher name is required."
                            substitute.isEmpty() -> errorText = "Assigned substitute teacher is required."
                            clsSub.isEmpty() -> errorText = "Class, section, and subject are required."
                            else -> onSave(
                                ProxyNoticeEntity(
                                    id = initial?.id.orEmpty(),
                                    dateEpochDay = dateEpochDay,
                                    periodRoman = normalizeProxyPeriod(periodRoman),
                                    absentTeacher = absent,
                                    substituteTeacher = substitute,
                                    classSectionSubject = clsSub,
                                    note = note.trim(),
                                    createdBy = initial?.createdBy.orEmpty(),
                                    createdAt = initial?.createdAt,
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("proxy_save_button"),
                ) {
                    Text("Post Notice")
                }
            }
        }
    }
}
