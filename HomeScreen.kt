package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BellSlot
import com.example.data.CourseEntity
import com.example.data.DEFAULT_TEACHER_WELCOME_TEXT
import com.example.data.DateTimeUtils
import com.example.data.EventCategory
import com.example.data.LivePeriodStatus
import com.example.data.ProxyNoticeEntity
import com.example.data.ScheduleEntryEntity
import com.example.data.SchoolBellSchedule
import com.example.data.SchoolEventEntity
import com.example.data.TeacherWelcomeInfo
import com.example.data.proxyPeriodRank
import com.example.ui.ScholarlyDataState
import com.example.ui.components.LiveTimetableSection
import com.example.ui.components.SectionHeader
import com.example.ui.components.courseAccentColor
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.HeritageGold
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnSoftEmeraldTint
import com.example.ui.theme.OnSoftIndigoTint
import com.example.ui.theme.OnSoftNavyTint
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.ScholarMaroon
import com.example.ui.theme.SoftEmeraldTint
import com.example.ui.theme.SoftGoldTint
import com.example.ui.theme.SoftIndigoTint
import com.example.ui.theme.SoftMaroonTint
import com.example.ui.theme.SoftNavyTint
import java.util.Calendar
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    state: ScholarlyDataState,
    isAdmin: Boolean,
    onOpenTimetableTab: () -> Unit,
    onOpenDirectoryTab: () -> Unit,
    onOpenEventsTab: () -> Unit,
    onAddProxyNotice: () -> Unit,
    onEditProxyNotice: (ProxyNoticeEntity) -> Unit,
    onDeleteProxyNotice: (ProxyNoticeEntity) -> Unit,
    onLoadSampleSemester: () -> Unit,
    isSyncingProfiles: Boolean = false,
    isSendingTestNotification: Boolean = false,
    onResyncProfiles: () -> Unit = {},
    onTestNotification: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMillis = current
            val nextTickDelay = (1000L - (current % 1000L)).coerceIn(200L, 1000L)
            delay(nextTickDelay)
        }
    }

    val calendar = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val liveDate = remember(calendar.get(Calendar.DAY_OF_YEAR), calendar.get(Calendar.YEAR)) {
        SchoolBellSchedule.formatLiveDate(calendar)
    }
    val liveClockHms = remember(nowMillis / 1000L) {
        SchoolBellSchedule.formatLiveClockHms(calendar)
    }
    val liveAmPm = remember(calendar.get(Calendar.AM_PM)) {
        SchoolBellSchedule.formatLiveAmPm(calendar)
    }
    val periodStatus = remember(nowMillis / 1000L) {
        SchoolBellSchedule.statusForCalendar(calendar)
    }

    val todayDayOfWeek = remember(calendar.get(Calendar.DAY_OF_YEAR), calendar.get(Calendar.YEAR)) {
        DateTimeUtils.dayOfWeekFromCalendar(calendar)
    }
    val isTodaySunday = DateTimeUtils.isSunday(todayDayOfWeek) || periodStatus is LivePeriodStatus.Holiday
    val todayEpochDay = DateTimeUtils.todayEpochDay()
    val todayClasses = remember(state.scheduleEntries, todayDayOfWeek, isTodaySunday) {
        if (isTodaySunday) {
            emptyList()
        } else {
            state.scheduleEntries
                .filter { it.dayOfWeek == todayDayOfWeek }
                .sortedBy { it.startMinutes }
        }
    }
    val upcomingEvents = remember(state.schoolEvents, todayEpochDay) {
        state.schoolEvents
            .filter { it.dateEpochDay >= todayEpochDay }
            .sortedWith(com.example.data.SCHOOL_EVENT_CHRONOLOGICAL_COMPARATOR)
    }
    val orderedNotices = remember(state.proxyNotices, todayEpochDay) {
        val currentAndUpcoming = state.proxyNotices
            .filter { it.dateEpochDay >= todayEpochDay }
            .sortedWith(compareBy<ProxyNoticeEntity> { it.dateEpochDay }.thenBy { proxyPeriodRank(it.periodRoman) })
        val past = state.proxyNotices
            .filter { it.dateEpochDay < todayEpochDay }
            .sortedWith(compareByDescending<ProxyNoticeEntity> { it.dateEpochDay }.thenBy { proxyPeriodRank(it.periodRoman) })
        currentAndUpcoming + past
    }

    val isEmptyWorkspace = !state.isLoading &&
        state.courses.isEmpty() &&
        state.directoryPeople.isEmpty() &&
        state.schoolEvents.isEmpty() &&
        state.proxyNotices.isEmpty()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .testTag("home_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (state.errorMessage != null) {
                item(key = "home_error") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            // Personalized Teacher Welcome Banner (always visible with safe fallback)
            item(key = "teacher_welcome_banner") {
                TeacherWelcomeBanner(
                    welcome = state.teacherWelcome,
                    isAdmin = isAdmin,
                    isSyncingProfiles = isSyncingProfiles,
                    onResyncProfiles = onResyncProfiles,
                )
            }

            // Live Date & Clock Hero Card
            item(key = "hero_clock") {
                LiveClockHeroCard(
                    liveDate = liveDate,
                    liveClockHms = liveClockHms,
                    liveAmPm = liveAmPm,
                )
            }

            // Current Period Banner — strictly hidden after 4:30 PM (LivePeriodStatus.Hidden)
            if (periodStatus !is LivePeriodStatus.Hidden) {
                item(key = "current_period_banner") {
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        CurrentPeriodBanner(status = periodStatus)
                    }
                }
            }

            // Quick Overview Navigation Metrics
            item(key = "quick_metrics") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickNavMetricCard(
                        icon = Icons.Rounded.Schedule,
                        label = "Classes",
                        value = if (isTodaySunday) "0" else todayClasses.size.toString(),
                        subtitle = if (isTodaySunday) "Holiday" else "Today",
                        accent = RoyalNavy,
                        containerColor = SoftNavyTint,
                        onClick = onOpenTimetableTab,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_metric_timetable"),
                    )
                    QuickNavMetricCard(
                        icon = Icons.Rounded.Groups,
                        label = "People",
                        value = state.directoryPeople.size.toString(),
                        subtitle = "Directory",
                        accent = HeritageGold,
                        containerColor = SoftGoldTint,
                        onClick = onOpenDirectoryTab,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_metric_directory"),
                    )
                    QuickNavMetricCard(
                        icon = Icons.Rounded.Event,
                        label = "Events",
                        value = upcomingEvents.size.toString(),
                        subtitle = "Upcoming",
                        accent = ScholarMaroon,
                        containerColor = SoftMaroonTint,
                        onClick = onOpenEventsTab,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_metric_events"),
                    )
                }
            }

            if (state.isLoading) {
                item(key = "home_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (isEmptyWorkspace && isAdmin) {
                item(key = "admin_empty_prompt") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Welcome to Govt Urdu HSS",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Start by adding timetable subjects, staff & students, and school events—or load sample school data to preview the workspace.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = onLoadSampleSemester,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("home_load_sample_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Load sample school data")
                            }
                        }
                    }
                }
            }

            // Live Substitute / Proxy Notice Board
            item(key = "notice_board_header") {
                NoticeBoardHeader(
                    noticeCount = orderedNotices.size,
                    isAdmin = isAdmin,
                    isSendingTestNotification = isSendingTestNotification,
                    onTestNotification = onTestNotification,
                    onAddNotice = onAddProxyNotice,
                )
            }

            if (orderedNotices.isEmpty()) {
                item(key = "notice_board_empty") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notice_board_empty_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "No substitute or proxy periods posted.",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = if (isAdmin) {
                                    "Post proxy assignments when a teacher is absent. All signed-in staff will see updates immediately."
                                } else {
                                    "Substitute period assignments posted by the Admin appear here in real time."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (isAdmin) {
                                Spacer(Modifier.height(2.dp))
                                Button(
                                    onClick = onAddProxyNotice,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("notice_board_empty_add_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Post proxy notice")
                                }
                            }
                        }
                    }
                }
            } else {
                items(orderedNotices, key = { "proxy_notice_${it.id}" }) { notice ->
                    ProxyNoticeCard(
                        notice = notice,
                        todayEpochDay = todayEpochDay,
                        canEdit = isAdmin,
                        onClick = { if (isAdmin) onEditProxyNotice(notice) },
                        onDelete = if (isAdmin) ({ onDeleteProxyNotice(notice) }) else null,
                    )
                }
            }

            // Live Timetable Section (directly below Notice Board)
            item(key = "live_timetable") {
                LiveTimetableSection(
                    calendar = calendar,
                    periodStatus = periodStatus,
                    todayEpochDay = todayEpochDay,
                    todayDayOfWeek = todayDayOfWeek,
                    scheduleEntries = state.scheduleEntries,
                    coursesById = state.coursesById,
                    proxyNotices = state.proxyNotices,
                    onOpenFullTimetable = onOpenTimetableTab,
                )
            }

            // Daily Bell Schedule Card (below Today's Timetable)
            item(key = "bell_schedule_section") {
                SectionHeader(title = "Daily Bell Schedule")
            }

            item(key = "bell_schedule_card") {
                if (isTodaySunday) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = SoftIndigoTint,
                        border = BorderStroke(1.dp, IndigoAccent.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bell_schedule_holiday_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Weekend,
                                contentDescription = null,
                                tint = IndigoAccent,
                                modifier = Modifier.size(24.dp),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "Sunday · Holiday",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OnSoftIndigoTint,
                                )
                                Text(
                                    text = "0 periods today. Regular bell schedule runs Monday to Saturday.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnSoftIndigoTint.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                } else {
                    val activeSlotId = (periodStatus as? LivePeriodStatus.ActiveSlot)?.slot?.id
                    DailyBellScheduleCard(
                        slots = SchoolBellSchedule.slotsForDay(todayDayOfWeek),
                        activeSlotId = activeSlotId,
                    )
                }
            }

            // Upcoming Events Preview
            item(key = "upcoming_events_header") {
                SectionHeader(
                    title = "Upcoming Events",
                    trailingText = "View all",
                    onTrailingClick = onOpenEventsTab,
                )
            }

            if (upcomingEvents.isEmpty()) {
                item(key = "upcoming_events_empty") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No upcoming events scheduled.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(upcomingEvents.take(3), key = { "home_event_${it.id}" }) { event ->
                    HomeEventPreviewRow(
                        event = event,
                        todayEpochDay = todayEpochDay,
                        onClick = onOpenEventsTab,
                    )
                }
            }
        }
    }
}

@Composable
private fun TeacherWelcomeBanner(
    welcome: TeacherWelcomeInfo,
    isAdmin: Boolean,
    isSyncingProfiles: Boolean,
    onResyncProfiles: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_welcome_banner"),
        shape = RoundedCornerShape(18.dp),
        color = SoftIndigoTint,
        border = BorderStroke(1.dp, IndigoAccent.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            SoftIndigoTint,
                            SoftNavyTint.copy(alpha = 0.85f),
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = IndigoAccent.copy(alpha = 0.14f),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.WavingHand,
                        contentDescription = null,
                        tint = IndigoAccent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                val greetingName = welcome.name.trim().ifBlank { "Teacher" }
                val bannerSubtitle = welcome.welcomeText.trim().ifBlank { DEFAULT_TEACHER_WELCOME_TEXT }
                Text(
                    text = "Welcome, $greetingName!",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FrauncesFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        lineHeight = 24.sp,
                    ),
                    color = OnSoftIndigoTint,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("home_welcome_greeting"),
                )
                if (welcome.designation.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("home_welcome_designation"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Badge,
                            contentDescription = null,
                            tint = IndigoAccent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = welcome.designation,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = OnSoftIndigoTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (welcome.subjectsTaught.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("home_welcome_subjects"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = EmeraldAccent,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(14.dp),
                        )
                        Text(
                            text = "Subjects: ${welcome.subjectsTaught}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium,
                            ),
                            color = OnSoftEmeraldTint,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    color = Color.White.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, IndigoAccent.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 3.dp)
                        .testTag("home_welcome_subtitle"),
                ) {
                    Text(
                        text = bannerSubtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            lineHeight = 18.sp,
                        ),
                        color = OnSoftNavyTint,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                if (isAdmin) {
                    Spacer(Modifier.height(2.dp))
                    FilledTonalButton(
                        onClick = onResyncProfiles,
                        enabled = !isSyncingProfiles,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White,
                            contentColor = IndigoAccent,
                            disabledContainerColor = Color.White.copy(alpha = 0.7f),
                            disabledContentColor = IndigoAccent.copy(alpha = 0.6f),
                        ),
                        border = BorderStroke(1.dp, IndigoAccent.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_resync_profiles_button"),
                    ) {
                        if (isSyncingProfiles) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = IndigoAccent,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isSyncingProfiles) "Re-syncing…" else "Re-sync Profiles",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveClockHeroCard(
    liveDate: String,
    liveClockHms: String,
    liveAmPm: String,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_today_hero)
    } else {
        null
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_live_clock_card"),
        shape = RoundedCornerShape(22.dp),
        color = RoyalNavy,
        border = BorderStroke(1.dp, IndigoAccent.copy(alpha = 0.25f)),
        shadowElevation = 4.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = R.drawable.img_today_hero,
                contentDescription = stringResource(R.string.desc_hero_banner),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.22f),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                RoyalNavy.copy(alpha = 0.92f),
                                IndigoAccent.copy(alpha = 0.92f),
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFCD34D))
                    )
                    Text(
                        text = stringResource(R.string.school_full_name).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = Color(0xFFFDE68A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Prominent live-updating Date display
                Text(
                    text = liveDate,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FrauncesFontFamily,
                        fontSize = 23.sp,
                        lineHeight = 29.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = Color(0xFFFAF7F1),
                    modifier = Modifier.testTag("home_live_date"),
                )

                // Even larger live-updating Clock (HH:MM:SS) right below
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = liveClockHms,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 46.sp,
                            lineHeight = 50.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1).sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.testTag("home_live_clock"),
                    )
                    Surface(
                        color = HeritageGold,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        Text(
                            text = liveAmPm,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrentPeriodBanner(status: LivePeriodStatus) {
    when (status) {
        LivePeriodStatus.YetToStart -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("period_banner_yet_to_start"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, HeritageGold.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HeritageGold.copy(alpha = 0.18f),
                        modifier = Modifier.size(54.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.HourglassTop,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "CURRENT STATUS",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f),
                        )
                        Text(
                            text = "Yet to Start",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = FrauncesFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "Morning Assembly begins at 10:25 AM",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        is LivePeriodStatus.ActiveSlot -> {
            val slot = status.slot
            val isLunch = slot.id == "lunch_break"
            val containerColor = when {
                isLunch -> SoftMaroonTint
                slot.isBreakOrAssembly -> SoftGoldTint
                else -> SoftEmeraldTint
            }
            val contentColor = when {
                isLunch -> MaterialTheme.colorScheme.onTertiaryContainer
                slot.isBreakOrAssembly -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> OnSoftEmeraldTint
            }
            val accentColor = when {
                isLunch -> ScholarMaroon
                slot.isBreakOrAssembly -> HeritageGold
                else -> EmeraldAccent
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("period_banner_active"),
                shape = RoundedCornerShape(18.dp),
                color = containerColor,
                border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (slot.romanNumeral != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = accentColor,
                                modifier = Modifier.size(72.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = slot.romanNumeral,
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            fontFamily = FrauncesFontFamily,
                                            fontSize = 38.sp,
                                            lineHeight = 40.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        modifier = Modifier.testTag("period_roman_numeral"),
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = accentColor,
                                modifier = Modifier.size(62.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isLunch) Icons.Rounded.Restaurant else Icons.Rounded.Campaign,
                                        contentDescription = slot.label,
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                                Text(
                                    text = if (slot.romanNumeral != null) "CURRENT PERIOD" else "IN SESSION NOW",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 1.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = contentColor.copy(alpha = 0.8f),
                                )
                            }
                            Text(
                                text = slot.label,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = FrauncesFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp,
                                ),
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = slot.timeRangeLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = contentColor.copy(alpha = 0.85f),
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { status.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = accentColor,
                        trackColor = contentColor.copy(alpha = 0.14f),
                    )
                }
            }
        }

        LivePeriodStatus.Holiday -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("period_banner_holiday"),
                shape = RoundedCornerShape(18.dp),
                color = SoftIndigoTint,
                border = BorderStroke(1.dp, IndigoAccent.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = IndigoAccent.copy(alpha = 0.16f),
                        modifier = Modifier.size(54.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Weekend,
                                contentDescription = null,
                                tint = IndigoAccent,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "SUNDAY · HOLIDAY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = IndigoAccent,
                        )
                        Text(
                            text = "Holiday",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = FrauncesFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = OnSoftIndigoTint,
                        )
                        Text(
                            text = "0 periods scheduled today. Regular classes resume Monday.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSoftIndigoTint.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        LivePeriodStatus.Hidden -> Unit
    }
}

@Composable
private fun QuickNavMetricCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    subtitle: String,
    accent: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DailyBellScheduleCard(
    slots: List<BellSlot>,
    activeSlotId: String?,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bell_schedule_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            slots.forEachIndexed { index, slot ->
                val isActive = slot.id == activeSlotId
                val isLunch = slot.id == "lunch_break"
                val idleBadgeBg = when {
                    isLunch -> SoftMaroonTint
                    slot.romanNumeral == null -> SoftGoldTint
                    index % 3 == 0 -> SoftIndigoTint
                    index % 3 == 1 -> SoftNavyTint
                    else -> SoftEmeraldTint
                }
                val idleBadgeFg = when {
                    isLunch -> ScholarMaroon
                    slot.romanNumeral == null -> Color(0xFF78350F)
                    index % 3 == 0 -> OnSoftIndigoTint
                    index % 3 == 1 -> OnSoftNavyTint
                    else -> OnSoftEmeraldTint
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            when {
                                isActive -> SoftEmeraldTint.copy(alpha = 0.72f)
                                isLunch -> SoftMaroonTint.copy(alpha = 0.35f)
                                slot.romanNumeral == null -> SoftGoldTint.copy(alpha = 0.35f)
                                else -> Color.Transparent
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isActive) EmeraldAccent else idleBadgeBg,
                        modifier = Modifier.size(width = 40.dp, height = 32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (slot.romanNumeral != null) {
                                Text(
                                    text = slot.romanNumeral,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = FrauncesFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = if (isActive) Color.White else idleBadgeFg,
                                )
                            } else {
                                Icon(
                                    imageVector = if (isLunch) Icons.Rounded.Restaurant else Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = if (isActive) Color.White else idleBadgeFg,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = slot.label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isActive) OnSoftEmeraldTint else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = slot.timeRangeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (index < slots.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        thickness = 0.75.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeEventPreviewRow(
    event: SchoolEventEntity,
    todayEpochDay: Long,
    onClick: () -> Unit,
) {
    val category = EventCategory.fromName(event.category)
    val badgeColor = eventCategoryColor(category)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = badgeColor.copy(alpha = 0.14f),
                modifier = Modifier.size(width = 50.dp, height = 50.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = DateTimeUtils.formatEpochDay(event.dateEpochDay, "MMM").uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                    )
                    Text(
                        text = DateTimeUtils.formatEpochDay(event.dateEpochDay, "d"),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = badgeColor,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${DateTimeUtils.formatRelativeDueDay(event.dateEpochDay, todayEpochDay)} · ${DateTimeUtils.formatMinutes(event.timeMinutes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (event.location.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp),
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
        }
    }
}

@Composable
private fun HomeClassPreviewRow(
    entry: ScheduleEntryEntity,
    course: CourseEntity?,
    onClick: () -> Unit,
) {
    val accent = courseAccentColor(course)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onClick,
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
                    .width(4.dp)
                    .height(38.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = course?.name ?: "Class",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        entry.room.ifBlank { course?.room?.ifBlank { null } },
                        course?.teacher?.ifBlank { null },
                    ).joinToString(" · ").ifBlank { course?.code ?: "Session" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = DateTimeUtils.formatMinutes(entry.startMinutes),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = accent,
                )
                Text(
                    text = DateTimeUtils.formatMinutes(entry.endMinutes),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun NoticeBoardHeader(
    noticeCount: Int,
    isAdmin: Boolean,
    isSendingTestNotification: Boolean = false,
    onTestNotification: () -> Unit = {},
    onAddNotice: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notice_board_header"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Notice Board",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ScholarMaroon.copy(alpha = 0.14f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(ScholarMaroon)
                        )
                        Text(
                            text = if (noticeCount > 0) "LIVE · $noticeCount" else "LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                            ),
                            color = ScholarMaroon,
                        )
                    }
                }
            }

            if (isAdmin) {
                TextButton(
                    onClick = onAddNotice,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("notice_board_add_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Add",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        if (isAdmin) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "New notices alert all signed-in staff",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalButton(
                    onClick = onTestNotification,
                    enabled = !isSendingTestNotification,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = SoftNavyTint,
                        contentColor = RoyalNavy,
                    ),
                    border = BorderStroke(1.dp, RoyalNavy.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("notice_board_test_notification_button"),
                ) {
                    if (isSendingTestNotification) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = RoyalNavy,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isSendingTestNotification) "Sending…" else stringResource(R.string.action_test_notification),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProxyNoticeCard(
    notice: ProxyNoticeEntity,
    todayEpochDay: Long,
    canEdit: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val isPast = notice.dateEpochDay < todayEpochDay
    val isToday = notice.dateEpochDay == todayEpochDay
    val badgeBg = when {
        isToday -> ScholarMaroon
        isPast -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> RoyalNavy
    }
    val badgeFg = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
    val borderColor = when {
        isToday -> ScholarMaroon.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    val dateLabel = when {
        isToday -> "Today · ${DateTimeUtils.formatEpochDay(notice.dateEpochDay, "MMM d, yyyy")}"
        notice.dateEpochDay == todayEpochDay + 1L -> "Tomorrow · ${DateTimeUtils.formatEpochDay(notice.dateEpochDay, "MMM d, yyyy")}"
        notice.dateEpochDay == todayEpochDay - 1L -> "Yesterday · ${DateTimeUtils.formatEpochDay(notice.dateEpochDay, "MMM d, yyyy")}"
        else -> DateTimeUtils.formatEpochDay(notice.dateEpochDay, "EEE, MMM d, yyyy")
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("proxy_notice_card_${notice.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (isPast) {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(if (isToday) 1.5.dp else 1.dp, borderColor),
        enabled = canEdit,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = if (canEdit && onDelete != null) 4.dp else 14.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Roman Numeral Period Medallion (I–VI)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = badgeBg,
                modifier = Modifier.size(width = 58.dp, height = 64.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "PERIOD",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = badgeFg.copy(alpha = 0.82f),
                    )
                    Text(
                        text = notice.periodRoman,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FrauncesFontFamily,
                            fontSize = 26.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = badgeFg,
                        maxLines = 1,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Date badge + Class / Section / Subject
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = when {
                            isToday -> ScholarMaroon.copy(alpha = 0.12f)
                            isPast -> MaterialTheme.colorScheme.surfaceContainerHigh
                            else -> HeritageGold.copy(alpha = 0.15f)
                        },
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = when {
                                isToday -> ScholarMaroon
                                isPast -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> Color(0xFF6B4705)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }

                Text(
                    text = notice.classSectionSubject,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                // Absent Teacher -> Assigned Substitute Teacher
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonOff,
                                    contentDescription = null,
                                    tint = ScholarMaroon.copy(alpha = 0.85f),
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "ABSENT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        letterSpacing = 0.6.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = ScholarMaroon.copy(alpha = 0.85f),
                                )
                            }
                            Text(
                                text = notice.absentTeacher,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "covered by",
                            tint = HeritageGold,
                            modifier = Modifier.size(18.dp),
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "SUBSTITUTE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    letterSpacing = 0.6.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = notice.substituteTeacher,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (notice.note.isNotBlank()) {
                    Text(
                        text = "Note: ${notice.note}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (canEdit && onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("proxy_notice_delete_${notice.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete Period ${notice.periodRoman} notice",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
