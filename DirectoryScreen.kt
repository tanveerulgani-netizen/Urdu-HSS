package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DirectoryPersonEntity
import com.example.data.DirectoryRole
import com.example.data.StudentResultCalculator
import com.example.data.isProtectedAdminStaff
import com.example.ui.DirectoryFilter
import com.example.ui.ScholarlyDataState
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.HeritageGold
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnSoftEmeraldTint
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.ScholarMaroon
import com.example.ui.theme.SoftEmeraldTint

@Composable
fun DirectoryScreen(
    state: ScholarlyDataState,
    isAdmin: Boolean,
    selectedFilter: DirectoryFilter,
    searchQuery: String,
    onSelectFilter: (DirectoryFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddPerson: () -> Unit,
    onAddStaff: () -> Unit = onAddPerson,
    onAddStudent: () -> Unit = onAddPerson,
    onEditPerson: (DirectoryPersonEntity) -> Unit,
    onViewStudent: (DirectoryPersonEntity) -> Unit = onEditPerson,
    onDeletePerson: (DirectoryPersonEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingStaffDelete by remember { mutableStateOf<DirectoryPersonEntity?>(null) }

    pendingStaffDelete?.let { staff ->
        AlertDialog(
            onDismissRequest = { pendingStaffDelete = null },
            title = { Text("Remove Staff Member?") },
            text = {
                Text(
                    "Remove ${staff.name}" +
                        (if (staff.identifier.isNotBlank()) " (${staff.identifier})" else "") +
                        " from the staff directory and teacher profiles? This member will not reappear on reload."
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingStaffDelete = null },
                    modifier = Modifier.testTag("staff_delete_cancel_button"),
                ) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingStaffDelete = null
                        onDeletePerson(staff)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("staff_delete_confirm_button"),
                ) {
                    Text("Remove")
                }
            },
        )
    }
    val staffCount = remember(state.directoryPeople) {
        state.directoryPeople.count { DirectoryRole.fromName(it.roleType) == DirectoryRole.STAFF }
    }
    val studentCount = remember(state.directoryPeople) {
        state.directoryPeople.count { DirectoryRole.fromName(it.roleType) == DirectoryRole.STUDENT }
    }

    val filtered = remember(state.directoryPeople, selectedFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        state.directoryPeople.filter { person ->
            val role = DirectoryRole.fromName(person.roleType)
            val roleMatches = when (selectedFilter) {
                DirectoryFilter.ALL -> true
                DirectoryFilter.STAFF -> role == DirectoryRole.STAFF
                DirectoryFilter.STUDENT -> role == DirectoryRole.STUDENT
            }
            val queryMatches = q.isEmpty() ||
                person.name.lowercase().contains(q) ||
                person.designationOrClass.lowercase().contains(q) ||
                person.identifier.lowercase().contains(q) ||
                person.subjectOrSection.lowercase().contains(q) ||
                person.mobile.lowercase().contains(q) ||
                person.phone.lowercase().contains(q) ||
                person.contact.lowercase().contains(q) ||
                person.className.lowercase().contains(q) ||
                person.section.lowercase().contains(q) ||
                person.rollNumber.lowercase().contains(q) ||
                person.admissionNumber.lowercase().contains(q) ||
                person.fatherName.lowercase().contains(q) ||
                person.motherName.lowercase().contains(q) ||
                person.samagraId.lowercase().contains(q) ||
                person.apaarId.lowercase().contains(q) ||
                person.resultSummary.lowercase().contains(q)
            roleMatches && queryMatches
        }.sortedWith(compareBy<DirectoryPersonEntity> { it.roleType }.thenBy { it.name.lowercase() })
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search name, ID, class, or subject") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search directory",
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.testTag("directory_clear_search"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear search",
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("directory_search_input"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DirectoryFilter.entries.forEach { filter ->
                    val count = when (filter) {
                        DirectoryFilter.ALL -> state.directoryPeople.size
                        DirectoryFilter.STAFF -> staffCount
                        DirectoryFilter.STUDENT -> studentCount
                    }
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { onSelectFilter(filter) },
                        label = { Text("${filter.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("directory_filter_${filter.name.lowercase()}"),
                    )
                }
            }

            if (isAdmin) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalButton(
                        onClick = onAddStaff,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("directory_add_staff_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Add Staff",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                        )
                    }
                    FilledTonalButton(
                        onClick = onAddStudent,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("directory_add_student_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Add Student",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = "$staffCount staff · $studentCount student${if (studentCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            if (filtered.isEmpty()) {
                val emptyStudentsTab = selectedFilter == DirectoryFilter.STUDENT && studentCount == 0 && searchQuery.isBlank()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = when {
                            emptyStudentsTab -> "No students added yet."
                            state.directoryPeople.isEmpty() -> "No staff or student records yet."
                            else -> "No matching records found."
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isAdmin) {
                            if (emptyStudentsTab) {
                                "Tap Add Student to record name, class, section, roll number, and parent/mobile."
                            } else {
                                "Add teachers and students to keep the school directory updated for all signed-in staff."
                            }
                        } else {
                            "Directory records added by the Admin will appear here automatically."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isAdmin && (state.directoryPeople.isEmpty() || emptyStudentsTab)) {
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = if (emptyStudentsTab) onAddStudent else onAddPerson,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("directory_empty_add_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(if (emptyStudentsTab) "Add Student" else "Add staff or student")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("directory_list"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { person ->
                        val role = DirectoryRole.fromName(person.roleType)
                        val protectedAdmin = isProtectedAdminStaff(person)
                        DirectoryPersonCard(
                            person = person,
                            canEdit = isAdmin,
                            isProtectedAdmin = protectedAdmin,
                            onClick = {
                                if (role == DirectoryRole.STUDENT) {
                                    onViewStudent(person)
                                } else if (isAdmin) {
                                    onEditPerson(person)
                                }
                            },
                            onEditClick = { if (isAdmin) onEditPerson(person) },
                            onDelete = when {
                                !isAdmin || protectedAdmin -> null
                                role == DirectoryRole.STAFF -> ({ pendingStaffDelete = person })
                                else -> ({ onDeletePerson(person) })
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectoryPersonCard(
    person: DirectoryPersonEntity,
    canEdit: Boolean,
    isProtectedAdmin: Boolean,
    onClick: () -> Unit,
    onEditClick: () -> Unit = onClick,
    onDelete: (() -> Unit)?,
) {
    val role = DirectoryRole.fromName(person.roleType)
    val accent = if (role == DirectoryRole.STAFF) RoyalNavy else ScholarMaroon
    val pillContainer = if (role == DirectoryRole.STAFF) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.tertiaryContainer
    }
    val pillContent = if (role == DirectoryRole.STAFF) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onTertiaryContainer
    }

    val initials = remember(person.name) {
        person.name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .map { it.first().uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifEmpty { "?" }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("directory_card_${person.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        enabled = canEdit || role == DirectoryRole.STUDENT,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = pillContainer,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = role.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = pillContent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    if (person.identifier.isNotBlank()) {
                        Surface(
                            color = HeritageGold.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Badge,
                                    contentDescription = null,
                                    tint = HeritageGold,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = person.identifier,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = HeritageGold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = person.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                val studentClassLine = if (role == DirectoryRole.STUDENT) {
                    listOf(person.effectiveClassName, person.effectiveSection)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                } else {
                    person.designationOrClass
                }

                if (studentClassLine.isNotBlank()) {
                    Text(
                        text = studentClassLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (role == DirectoryRole.STUDENT) {
                    val parentBits = listOfNotNull(
                        person.effectiveFatherName.takeIf { it.isNotBlank() }?.let { "Father: $it" },
                        person.motherName.takeIf { it.isNotBlank() }?.let { "Mother: $it" },
                    ).joinToString(" · ")
                    if (parentBits.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = parentBits,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    val idBits = listOfNotNull(
                        person.admissionNumber.takeIf { it.isNotBlank() }?.let { "Adm: $it" },
                        person.samagraId.takeIf { it.isNotBlank() }?.let { "Samagra: $it" },
                        person.apaarId.takeIf { it.isNotBlank() }?.let { "Apaar: $it" },
                    ).joinToString(" · ")
                    if (idBits.isNotBlank()) {
                        Text(
                            text = idBits,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    val studentResult = person.resultSummary.ifBlank {
                        StudentResultCalculator.computeSummary(person.subjectResults)
                    }
                    if (studentResult.isNotBlank() || person.subjectResults.isNotEmpty()) {
                        val isPass = studentResult.startsWith("Pass", ignoreCase = true)
                        Surface(
                            color = if (isPass) SoftEmeraldTint else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                if (isPass) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldAccent,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                                Text(
                                    text = buildString {
                                        if (studentResult.isNotBlank()) append(studentResult)
                                        if (person.subjectResults.isNotEmpty()) {
                                            if (isNotEmpty()) append(" · ")
                                            append("${person.subjectResults.size} subj")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isPass) OnSoftEmeraldTint else MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                } else {
                    if (person.subjectOrSection.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = person.subjectOrSection,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                val context = LocalContext.current
                val mobileNumber = person.mobile.trim().ifBlank { person.phone.trim() }

                if (role != DirectoryRole.STUDENT && person.contact.isNotBlank() && person.contact.trim() != mobileNumber) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Workspaces,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = person.contact,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (mobileNumber.isNotBlank()) {
                    val dialDigits = remember(mobileNumber) {
                        mobileNumber.filter { it.isDigit() || it == '+' }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = dialDigits.isNotEmpty()) {
                                runCatching {
                                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialDigits"))
                                    context.startActivity(dialIntent)
                                }
                            }
                            .testTag("directory_phone_${person.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Call ${person.name}",
                                tint = RoyalNavy,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = mobileNumber,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = RoyalNavy,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (canEdit) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.testTag("directory_edit_${person.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit ${person.name}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    if (isProtectedAdmin) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .testTag("directory_admin_protected_${person.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "Protected Admin account",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "Admin",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    } else if (onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("directory_delete_${person.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = if (role == DirectoryRole.STAFF) "Remove ${person.name}" else "Delete ${person.name}",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
