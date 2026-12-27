package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateTimeUtils
import com.example.data.HomeworkEntity
import com.example.ui.HomeworkFilter
import com.example.ui.ScholarlyDataState
import com.example.ui.components.EmptyStudyState
import com.example.ui.components.HomeworkCard
import com.example.ui.components.courseAccentColor

@Composable
fun HomeworkScreen(
    state: ScholarlyDataState,
    isAdmin: Boolean,
    selectedFilter: HomeworkFilter,
    selectedCourseId: String?,
    searchQuery: String,
    onSelectFilter: (HomeworkFilter) -> Unit,
    onSelectCourseFilter: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleHomework: (HomeworkEntity) -> Unit,
    onEditHomework: (HomeworkEntity) -> Unit,
    onDeleteHomework: (HomeworkEntity) -> Unit,
    onAddCourse: () -> Unit,
    onAddHomework: () -> Unit,
    onLoadSampleSemester: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = DateTimeUtils.todayEpochDay()

    val filtered = remember(state.homeworks, selectedFilter, selectedCourseId, searchQuery, state.coursesById) {
        val q = searchQuery.trim().lowercase()
        state.homeworks.filter { hw ->
            val matchesFilter = when (selectedFilter) {
                HomeworkFilter.ALL -> true
                HomeworkFilter.PENDING -> !hw.completed
                HomeworkFilter.DUE_SOON -> !hw.completed && hw.dueDateEpochDay <= today + 3
                HomeworkFilter.COMPLETED -> hw.completed
            }
            val matchesCourse = selectedCourseId == null || hw.courseId == selectedCourseId
            val course = state.coursesById[hw.courseId]
            val matchesQuery = q.isEmpty() ||
                hw.title.lowercase().contains(q) ||
                hw.notes.lowercase().contains(q) ||
                (course?.name?.lowercase()?.contains(q) == true) ||
                (course?.code?.lowercase()?.contains(q) == true)
            matchesFilter && matchesCourse && matchesQuery
        }
    }

    val grouped = remember(filtered, today) {
        buildList<Pair<String, List<HomeworkEntity>>> {
            val overdue = filtered.filter { !it.completed && it.dueDateEpochDay < today }
            val dueToday = filtered.filter { !it.completed && it.dueDateEpochDay == today }
            val dueThisWeek = filtered.filter { !it.completed && it.dueDateEpochDay in (today + 1)..(today + 7) }
            val later = filtered.filter { !it.completed && it.dueDateEpochDay > today + 7 }
            val completed = filtered.filter { it.completed }
            if (overdue.isNotEmpty()) add("Overdue" to overdue)
            if (dueToday.isNotEmpty()) add("Today" to dueToday)
            if (dueThisWeek.isNotEmpty()) add("Next 7 days" to dueThisWeek)
            if (later.isNotEmpty()) add("Later" to later)
            if (completed.isNotEmpty()) add("Completed" to completed)
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (!state.isLoading && state.courses.isEmpty()) {
            if (isAdmin) {
                EmptyStudyState(
                    title = "No courses yet",
                    message = "Add a course first so you can organize homework, quizzes, projects, and exams under it.",
                    primaryActionLabel = stringResource(R.string.action_add_course),
                    onPrimaryAction = onAddCourse,
                    secondaryActionLabel = stringResource(R.string.action_load_sample),
                    onSecondaryAction = onLoadSampleSemester,
                    modifier = Modifier.padding(top = 24.dp),
                )
            } else {
                Text(
                    text = "No assignments published yet.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 48.dp, start = 24.dp, end = 24.dp),
                )
            }
            return@Box
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search assignments or courses") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("homework_search_input"),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HomeworkFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { onSelectFilter(filter) },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.testTag("homework_filter_${filter.name.lowercase()}"),
                        )
                    }
                }

                if (state.courses.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.courses.forEach { course ->
                            val accent = courseAccentColor(course)
                            val selected = selectedCourseId == course.id
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectCourseFilter(course.id) },
                                label = { Text(course.code) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.16f),
                                    selectedLabelColor = accent,
                                ),
                                modifier = Modifier.testTag("homework_course_chip_${course.id}"),
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                if (state.homeworks.isEmpty() && !isAdmin) {
                    Text(
                        text = "No assignments posted yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp),
                    )
                } else {
                    EmptyStudyState(
                        title = if (state.homeworks.isEmpty()) "No homework tracked" else "Nothing matches",
                        message = if (state.homeworks.isEmpty()) {
                            "Tap below to log an assignment, quiz, project, or upcoming exam."
                        } else {
                            "Try clearing your search or switching filters to see other tasks."
                        },
                        primaryActionLabel = if (state.homeworks.isEmpty()) {
                            stringResource(R.string.action_add_homework)
                        } else {
                            "Show all assignments"
                        },
                        onPrimaryAction = {
                            if (state.homeworks.isEmpty()) onAddHomework()
                            else {
                                onSearchQueryChange("")
                                onSelectCourseFilter(null)
                                onSelectFilter(HomeworkFilter.ALL)
                            }
                        },
                        showIllustration = state.homeworks.isEmpty(),
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    grouped.forEach { (heading, sectionItems) ->
                        item(key = "hdr_$heading") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = heading,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (heading == "Overdue") {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onBackground
                                    },
                                )
                                Text(
                                    text = "${sectionItems.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        items(sectionItems, key = { it.id }) { hw ->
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
                    item { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }
}
