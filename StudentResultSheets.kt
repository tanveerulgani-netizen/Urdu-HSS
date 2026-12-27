package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DirectoryPersonEntity
import com.example.data.StudentResultCalculator
import com.example.data.StudentSubjectResult
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnSoftEmeraldTint
import com.example.ui.theme.SoftEmeraldTint

private val STUDENT_CLASS_CHIPS = listOf("6th", "7th", "8th", "9th", "10th", "11th", "12th")
private val STUDENT_SECTION_CHIPS = listOf("A", "B", "Science", "Arts", "Commerce")
private val COMMON_SUBJECT_CHIPS = listOf("Urdu", "Hindi", "English", "Maths", "Science", "Social Science")

@Composable
fun StudentOrderedEditorFields(
    className: String,
    onClassNameChange: (String) -> Unit,
    section: String,
    onSectionChange: (String) -> Unit,
    name: String,
    onNameChange: (String) -> Unit,
    nameError: String?,
    rollNumber: String,
    onRollNumberChange: (String) -> Unit,
    admissionNumber: String,
    onAdmissionNumberChange: (String) -> Unit,
    fatherName: String,
    onFatherNameChange: (String) -> Unit,
    motherName: String,
    onMotherNameChange: (String) -> Unit,
    samagraId: String,
    onSamagraIdChange: (String) -> Unit,
    apaarId: String,
    onApaarIdChange: (String) -> Unit,
    resultSummary: String,
    onResultSummaryChange: (String) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    subjectResults: List<StudentSubjectResult>,
    onSubjectResultsChange: (List<StudentSubjectResult>) -> Unit,
) {
    // 1. Class
    OutlinedTextField(
        value = className,
        onValueChange = { onClassNameChange(it.take(60)) },
        label = { Text("1. Class (e.g. Class 10th)") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_class_input"),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        STUDENT_CLASS_CHIPS.forEach { cls ->
            val chipLabel = "Class $cls"
            FilterChip(
                selected = className.equals(chipLabel, ignoreCase = true) || className.equals(cls, ignoreCase = true),
                onClick = { onClassNameChange(chipLabel) },
                label = { Text(cls, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("student_class_chip_${cls.lowercase()}"),
            )
        }
    }

    // 2. Section
    OutlinedTextField(
        value = section,
        onValueChange = { onSectionChange(it.take(60)) },
        label = { Text("2. Section (e.g. A, B, Science)") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_section_input"),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        STUDENT_SECTION_CHIPS.forEach { sec ->
            FilterChip(
                selected = section.equals(sec, ignoreCase = true),
                onClick = { onSectionChange(sec) },
                label = { Text(sec, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("student_section_chip_${sec.lowercase()}"),
            )
        }
    }

    // 3. Student Name
    OutlinedTextField(
        value = name,
        onValueChange = { onNameChange(it.take(120)) },
        label = { Text("3. Student Name *") },
        singleLine = true,
        isError = nameError != null,
        supportingText = nameError?.let { msg -> { Text(msg) } },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("person_name_input"),
    )

    // 4. Roll Number
    OutlinedTextField(
        value = rollNumber,
        onValueChange = { onRollNumberChange(it.take(40)) },
        label = { Text("4. Roll Number") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_roll_input"),
    )

    // 5. Admission Number
    OutlinedTextField(
        value = admissionNumber,
        onValueChange = { onAdmissionNumberChange(it.take(40)) },
        label = { Text("5. Admission Number") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_admission_input"),
    )

    // 6. Father's Name
    OutlinedTextField(
        value = fatherName,
        onValueChange = { onFatherNameChange(it.take(120)) },
        label = { Text("6. Father's Name") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_father_input"),
    )

    // 7. Mother's Name
    OutlinedTextField(
        value = motherName,
        onValueChange = { onMotherNameChange(it.take(120)) },
        label = { Text("7. Mother's Name") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_mother_input"),
    )

    // 8. Samagra ID
    OutlinedTextField(
        value = samagraId,
        onValueChange = { onSamagraIdChange(it.take(40)) },
        label = { Text("8. Samagra ID") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_samagra_input"),
    )

    // 9. Apaar ID
    OutlinedTextField(
        value = apaarId,
        onValueChange = { onApaarIdChange(it.take(40)) },
        label = { Text("9. Apaar ID") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_apaar_input"),
    )

    // 10. Result Summary (auto-calculated from Subject-wise Results when marks are entered)
    OutlinedTextField(
        value = resultSummary,
        onValueChange = { onResultSummaryChange(it.take(160)) },
        label = { Text("10. Result (Status / % / Grade)") },
        placeholder = { Text("Auto-calculated from subject marks below") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_result_input"),
    )

    // Optional Contact Mobile (kept for backward compatibility)
    OutlinedTextField(
        value = phone,
        onValueChange = { onPhoneChange(it.take(32)) },
        label = { Text("Parent / Student Mobile (optional)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("person_phone_input"),
    )

    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )

    // Dynamic Subject-wise Results Section
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Subject-wise Results",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Add subjects & marks to auto-calculate Result summary.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(
            onClick = {
                val updated = subjectResults + StudentSubjectResult(subject = "", marksObtained = "", maxMarks = "100", grade = "")
                onSubjectResultsChange(updated)
            },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("student_add_subject_row_button"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add Subject Row", maxLines = 1)
        }
    }

    if (subjectResults.isEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            COMMON_SUBJECT_CHIPS.forEach { subj ->
                FilterChip(
                    selected = false,
                    onClick = {
                        onSubjectResultsChange(
                            subjectResults + StudentSubjectResult(
                                subject = subj,
                                marksObtained = "",
                                maxMarks = "100",
                                grade = "",
                            )
                        )
                    },
                    label = { Text("+ $subj", style = MaterialTheme.typography.labelSmall) },
                )
            }
        }
    } else {
        subjectResults.forEachIndexed { index, row ->
            SubjectResultInputRow(
                index = index,
                row = row,
                onRowChange = { edited ->
                    val nextList = subjectResults.toMutableList()
                    val obt = edited.marksObtained.trim().toDoubleOrNull()
                    val max = edited.maxMarks.trim().toDoubleOrNull()
                    val autoGrade = if (obt != null && max != null && max > 0.0) {
                        StudentResultCalculator.gradeForPercentage((obt / max) * 100.0)
                    } else {
                        edited.grade
                    }
                    val withGrade = if (edited.grade == row.grade && obt != null && max != null && max > 0.0) {
                        edited.copy(grade = autoGrade)
                    } else {
                        edited
                    }
                    nextList[index] = withGrade
                    onSubjectResultsChange(nextList)
                    val summary = StudentResultCalculator.computeSummary(nextList)
                    if (summary.isNotEmpty()) {
                        onResultSummaryChange(summary)
                    }
                },
                onRemove = {
                    val nextList = subjectResults.toMutableList().apply { removeAt(index) }
                    onSubjectResultsChange(nextList)
                    val summary = StudentResultCalculator.computeSummary(nextList)
                    onResultSummaryChange(summary)
                },
            )
        }
    }
}

@Composable
private fun SubjectResultInputRow(
    index: Int,
    row: StudentSubjectResult,
    onRowChange: (StudentSubjectResult) -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subject_result_row_$index"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = row.subject,
                    onValueChange = { onRowChange(row.copy(subject = it.take(80))) },
                    label = { Text("Subject ${index + 1}") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("subject_name_input_$index"),
                )
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("subject_remove_button_$index"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove subject row",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = row.marksObtained,
                    onValueChange = { onRowChange(row.copy(marksObtained = it.take(20))) },
                    label = { Text("Obtained") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("subject_obtained_input_$index"),
                )
                OutlinedTextField(
                    value = row.maxMarks,
                    onValueChange = { onRowChange(row.copy(maxMarks = it.take(20))) },
                    label = { Text("Max Marks") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("subject_max_input_$index"),
                )
                OutlinedTextField(
                    value = row.grade,
                    onValueChange = { onRowChange(row.copy(grade = it.take(12))) },
                    label = { Text("Grade") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.75f)
                        .testTag("subject_grade_input_$index"),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDetailSheet(
    student: DirectoryPersonEntity,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showConfirmDelete by remember { mutableStateOf(false) }

    if (showConfirmDelete) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = { Text("Delete Student?") },
            text = { Text("Remove ${student.name} from the school directory? You can undo from the snackbar.") },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text("Delete")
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Box(modifier = Modifier.padding(8.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOf(student.effectiveClassName, student.effectiveSection)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                            .ifBlank { "Student Record" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Exact 1–10 Ordered Details Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudentDetailRow("1. Class", student.effectiveClassName)
                    StudentDetailRow("2. Section", student.effectiveSection)
                    StudentDetailRow("3. Student Name", student.name)
                    StudentDetailRow("4. Roll Number", student.effectiveRollNumber, mono = true)
                    StudentDetailRow("5. Admission Number", student.admissionNumber, mono = true)
                    StudentDetailRow("6. Father's Name", student.effectiveFatherName)
                    StudentDetailRow("7. Mother's Name", student.motherName)
                    StudentDetailRow("8. Samagra ID", student.samagraId, mono = true)
                    StudentDetailRow("9. Apaar ID", student.apaarId, mono = true)
                    val computedResult = student.resultSummary.ifBlank {
                        StudentResultCalculator.computeSummary(student.subjectResults)
                    }
                    StudentDetailRow("10. Result", computedResult)
                    val mobile = student.mobile.trim().ifBlank { student.phone.trim() }
                    if (mobile.isNotBlank()) {
                        StudentDetailRow("Mobile", mobile, mono = true)
                    }
                }
            }

            // Subject-wise Results Table
            if (student.subjectResults.isNotEmpty()) {
                Text(
                    text = "Subject-wise Results",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    RoundedCornerShape(8.dp),
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Subject", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1.4f))
                            Text("Marks", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(0.9f))
                            Text("Grade", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(0.55f))
                        }
                        Spacer(Modifier.height(4.dp))
                        student.subjectResults.forEachIndexed { idx, row ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = row.subject.ifBlank { "—" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1.4f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val marksText = when {
                                    row.marksObtained.isBlank() -> "—"
                                    row.maxMarks.isBlank() -> row.marksObtained
                                    else -> "${row.marksObtained}/${row.maxMarks}"
                                }
                                Text(
                                    text = marksText,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    modifier = Modifier.weight(0.9f),
                                    maxLines = 1,
                                )
                                Text(
                                    text = row.grade.ifBlank { "—" },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(0.55f),
                                    maxLines = 1,
                                )
                            }
                        }
                        val totalLine = student.resultSummary.ifBlank {
                            StudentResultCalculator.computeSummary(student.subjectResults)
                        }
                        if (totalLine.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                color = SoftEmeraldTint,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = totalLine,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = OnSoftEmeraldTint,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isAdmin) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { showConfirmDelete = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("student_detail_delete_button"),
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete")
                    }
                    Button(
                        onClick = onEdit,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("student_detail_edit_button"),
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit")
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
private fun StudentDetailRow(
    label: String,
    value: String,
    mono: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.95f),
        )
        Text(
            text = value.ifBlank { "—" },
            style = if (mono) {
                MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                )
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
            },
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1.25f),
        )
    }
}
