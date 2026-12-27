package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateTimeUtils
import com.example.data.EventCategory
import com.example.data.SCHOOL_EVENT_CHRONOLOGICAL_COMPARATOR
import com.example.data.SchoolEventEntity
import com.example.ui.ScholarlyDataState
import com.example.ui.components.SectionHeader
import com.example.ui.theme.HeritageGold
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.ScholarMaroon

fun eventCategoryColor(category: EventCategory): Color = when (category) {
    EventCategory.EVENT -> RoyalNavy
    EventCategory.EXAM -> ScholarMaroon
    EventCategory.HOLIDAY -> HeritageGold
    EventCategory.MEETING -> Color(0xFF2C5F8A)
    EventCategory.NOTICE -> Color(0xFF5B4A7D)
}

@Composable
fun EventsScreen(
    state: ScholarlyDataState,
    isAdmin: Boolean,
    onAddEvent: () -> Unit,
    onEditEvent: (SchoolEventEntity) -> Unit,
    onDeleteEvent: (SchoolEventEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = DateTimeUtils.todayEpochDay()
    val upcomingEvents = remember(state.schoolEvents, today) {
        state.schoolEvents
            .filter { it.dateEpochDay >= today }
            .sortedWith(SCHOOL_EVENT_CHRONOLOGICAL_COMPARATOR)
    }
    val pastEvents = remember(state.schoolEvents, today) {
        state.schoolEvents
            .filter { it.dateEpochDay < today }
            .sortedWith(SCHOOL_EVENT_CHRONOLOGICAL_COMPARATOR)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (state.schoolEvents.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 24.dp, vertical = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(64.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Event,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
                Text(
                    text = "No school events published yet",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (isAdmin) {
                        "Publish assemblies, exams, holidays, meetings, and notices for all teachers to see."
                    } else {
                        "Upcoming school events and notices published by the Admin will appear here."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isAdmin) {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onAddEvent,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("events_empty_add_button"),
                    ) {
                        Text("Add school event")
                    }
                }
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .testTag("events_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (upcomingEvents.isNotEmpty()) {
                item(key = "upcoming_header") {
                    SectionHeader(
                        title = "Upcoming",
                        trailingText = "${upcomingEvents.size} scheduled",
                    )
                }
                items(upcomingEvents, key = { "up_${it.id}" }) { event ->
                    SchoolEventCard(
                        event = event,
                        todayEpochDay = today,
                        isPast = false,
                        canEdit = isAdmin,
                        onClick = { if (isAdmin) onEditEvent(event) },
                        onDelete = if (isAdmin) ({ onDeleteEvent(event) }) else null,
                    )
                }
            }

            if (pastEvents.isNotEmpty()) {
                item(key = "past_header") {
                    Spacer(Modifier.height(4.dp))
                    SectionHeader(
                        title = "Past",
                        trailingText = "${pastEvents.size} completed",
                    )
                }
                items(pastEvents, key = { "past_${it.id}" }) { event ->
                    SchoolEventCard(
                        event = event,
                        todayEpochDay = today,
                        isPast = true,
                        canEdit = isAdmin,
                        onClick = { if (isAdmin) onEditEvent(event) },
                        onDelete = if (isAdmin) ({ onDeleteEvent(event) }) else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun SchoolEventCard(
    event: SchoolEventEntity,
    todayEpochDay: Long,
    isPast: Boolean,
    canEdit: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val category = EventCategory.fromName(event.category)
    val accent = eventCategoryColor(category)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("event_card_${event.id}"),
        shape = MaterialTheme.shapes.medium,
        color = if (isPast) {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        enabled = canEdit,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isPast) MaterialTheme.colorScheme.surfaceContainerHigh else accent.copy(alpha = 0.14f),
                modifier = Modifier.size(width = 56.dp, height = 60.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = DateTimeUtils.formatEpochDay(event.dateEpochDay, "MMM").uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else accent,
                    )
                    Text(
                        text = DateTimeUtils.formatEpochDay(event.dateEpochDay, "d"),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else accent,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Surface(
                    color = accent.copy(alpha = if (isPast) 0.10f else 0.14f),
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }

                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (event.description.isNotBlank()) {
                    Text(
                        text = event.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "${DateTimeUtils.formatRelativeDueDay(event.dateEpochDay, todayEpochDay)} · ${DateTimeUtils.formatMinutes(event.timeMinutes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (event.location.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = event.location,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (onDelete != null && canEdit) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("event_delete_${event.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete ${event.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
