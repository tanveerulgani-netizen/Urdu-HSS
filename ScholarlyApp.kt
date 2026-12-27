package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CourseEntity
import com.example.data.DirectoryPersonEntity
import com.example.data.DirectoryRole
import com.example.data.GradeEntity
import com.example.data.HomeworkEntity
import com.example.data.ProxyNoticeEntity
import com.example.data.ScheduleEntryEntity
import com.example.data.SchoolEventEntity
import com.example.data.isProtectedAdminStaff
import com.example.notifications.NotificationHelper
import com.example.notifications.NotificationPreferences
import com.example.notifications.SchoolReminderScheduler
import com.example.ui.components.AccessRolesSheet
import com.example.ui.components.CourseEditorSheet
import com.example.ui.components.DirectoryPersonEditorSheet
import com.example.ui.components.GradeEditorSheet
import com.example.ui.components.HomeworkEditorSheet
import com.example.ui.components.ManageCoursesSheet
import com.example.ui.components.ProxyNoticeEditorSheet
import com.example.ui.components.ScheduleEditorSheet
import com.example.ui.components.SchoolEventEditorSheet
import com.example.ui.components.StudentDetailSheet
import com.example.ui.screens.CourseDetailScreen
import com.example.ui.screens.DirectoryScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.HeritageGold

private sealed interface ActiveSheet {
    data object None : ActiveSheet
    data object Account : ActiveSheet
    data object ManageCourses : ActiveSheet
    data class EditCourse(val course: CourseEntity?) : ActiveSheet
    data class EditHomework(
        val homework: HomeworkEntity?,
        val preselectedCourseId: String? = null,
    ) : ActiveSheet

    data class EditGrade(
        val grade: GradeEntity?,
        val preselectedCourseId: String? = null,
    ) : ActiveSheet

    data class EditSchedule(
        val entry: ScheduleEntryEntity?,
        val preselectedCourseId: String? = null,
    ) : ActiveSheet

    data class EditPerson(
        val person: DirectoryPersonEntity?,
        val defaultRole: DirectoryRole = DirectoryRole.STAFF,
    ) : ActiveSheet
    data class StudentDetail(val student: DirectoryPersonEntity) : ActiveSheet
    data class EditEvent(val event: SchoolEventEntity?) : ActiveSheet
    data class EditProxyNotice(val notice: ProxyNoticeEntity?) : ActiveSheet
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScholarlyApp(
    viewModel: ScholarlyViewModel,
    onSignOut: () -> Unit,
) {
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val state by viewModel.dataState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val directoryFilter by viewModel.directoryFilter.collectAsStateWithLifecycle()
    val directoryQuery by viewModel.directoryQuery.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedDayOfWeek.collectAsStateWithLifecycle()
    val scheduleViewMode by viewModel.scheduleViewMode.collectAsStateWithLifecycle()
    val selectedCourseDetailId by viewModel.selectedCourseDetailId.collectAsStateWithLifecycle()
    val isSyncingProfiles by viewModel.isSyncingProfiles.collectAsStateWithLifecycle()
    val isSyncingTimetable by viewModel.isSyncingTimetable.collectAsStateWithLifecycle()
    val isSendingTestNotification by viewModel.isSendingTestNotification.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    var activeSheet by remember { mutableStateOf<ActiveSheet>(ActiveSheet.None) }
    var pendingTestNotificationAfterPermission by remember { mutableStateOf(false) }
    var localAlertStatus by remember { mutableStateOf(SchoolReminderScheduler.getStatus(context)) }

    val deliverTestNotificationNow: () -> Unit = {
        viewModel.sendTestNotification { title, body, notificationId ->
            NotificationHelper.showLocalNotification(
                context = context,
                notificationKey = notificationId,
                title = title,
                body = body,
            )
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.registerFcmDevice(context)
        SchoolReminderScheduler.syncTimetableAndReschedule(
            context = context,
            scheduleEntries = state.scheduleEntries,
            coursesById = state.coursesById,
        )
        localAlertStatus = SchoolReminderScheduler.getStatus(context)
        if (pendingTestNotificationAfterPermission) {
            pendingTestNotificationAfterPermission = false
            deliverTestNotificationNow()
        } else if (!granted) {
            // Non-blocking: user can still use the app and grant later in settings.
        }
    }

    val onTestNotificationClick: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            pendingTestNotificationAfterPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            deliverTestNotificationNow()
        }
    }

    LaunchedEffect(viewModel.currentUserId) {
        NotificationHelper.ensureNotificationChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.registerFcmDevice(context)
        }
        SchoolReminderScheduler.syncTimetableAndReschedule(
            context = context,
            scheduleEntries = state.scheduleEntries,
            coursesById = state.coursesById,
        )
        localAlertStatus = SchoolReminderScheduler.getStatus(context)
    }

    LaunchedEffect(state.scheduleEntries, state.coursesById) {
        if (!state.isLoading) {
            SchoolReminderScheduler.syncTimetableAndReschedule(
                context = context,
                scheduleEntries = state.scheduleEntries,
                coursesById = state.coursesById,
            )
            SchoolReminderScheduler.checkMissedTransitionsOnResume(
                context = context,
                scheduleEntries = state.scheduleEntries,
                coursesById = state.coursesById,
            )
            localAlertStatus = SchoolReminderScheduler.getStatus(context)
        }
    }

    DisposableEffect(lifecycleOwner, state.scheduleEntries, state.coursesById) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                localAlertStatus = SchoolReminderScheduler.getStatus(context)
                SchoolReminderScheduler.syncTimetableAndReschedule(
                    context = context,
                    scheduleEntries = state.scheduleEntries,
                    coursesById = state.coursesById,
                )
                SchoolReminderScheduler.checkMissedTransitionsOnResume(
                    context = context,
                    scheduleEntries = state.scheduleEntries,
                    coursesById = state.coursesById,
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel) {
        viewModel.notificationAlerts.collect { alert ->
            NotificationHelper.showLocalNotification(
                context = context,
                notificationKey = alert.id,
                title = alert.title,
                body = alert.body,
                noticeId = alert.noticeId,
            )
        }
    }

    LaunchedEffect(isAdmin) {
        if (!isAdmin && activeSheet != ActiveSheet.None && activeSheet != ActiveSheet.Account && activeSheet !is ActiveSheet.StudentDetail) {
            activeSheet = ActiveSheet.None
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            when (message) {
                is SnackbarMessage.Info -> {
                    snackbarHostState.showSnackbar(
                        message = message.text,
                        duration = SnackbarDuration.Short,
                    )
                }

                is SnackbarMessage.UndoHomeworkDelete -> {
                    val result = snackbarHostState.showSnackbar(
                        message = message.text,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreHomework(message.homework)
                    }
                }

                is SnackbarMessage.UndoGradeDelete -> {
                    val result = snackbarHostState.showSnackbar(
                        message = message.text,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreGrade(message.grade)
                    }
                }

                is SnackbarMessage.UndoScheduleDelete -> {
                    val result = snackbarHostState.showSnackbar(
                        message = message.text,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreScheduleEntry(message.entry)
                    }
                }

                is SnackbarMessage.UndoPersonDelete -> {
                    val result = snackbarHostState.showSnackbar(
                        message = message.text,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreDirectoryPerson(message.person)
                    }
                }

                is SnackbarMessage.UndoEventDelete -> {
                    val result = snackbarHostState.showSnackbar(
                        message = message.text,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreSchoolEvent(message.event)
                    }
                }

                is SnackbarMessage.UndoNoticeDelete -> {
                    val result = snackbarHostState.showSnackbar(
                        message = message.text,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreProxyNotice(message.notice)
                    }
                }
            }
        }
    }

    when (val sheet = activeSheet) {
        ActiveSheet.None -> Unit
        ActiveSheet.Account -> AccessRolesSheet(
            currentUserEmail = viewModel.currentUserEmail,
            currentUserId = viewModel.currentUserId,
            isAdmin = isAdmin,
            isSendingTestNotification = isSendingTestNotification,
            onTestNotification = onTestNotificationClick,
            localAlertStatus = localAlertStatus,
            onToggleDailyReminders = { enabled ->
                NotificationPreferences.setDailyRemindersEnabled(context, enabled)
                SchoolReminderScheduler.rescheduleAll(context)
                localAlertStatus = SchoolReminderScheduler.getStatus(context)
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !NotificationHelper.hasNotificationPermission(context)
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onTogglePeriodAlerts = { enabled ->
                NotificationPreferences.setPeriodAlertsEnabled(context, enabled)
                SchoolReminderScheduler.syncTimetableAndReschedule(
                    context = context,
                    scheduleEntries = state.scheduleEntries,
                    coursesById = state.coursesById,
                )
                localAlertStatus = SchoolReminderScheduler.getStatus(context)
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !NotificationHelper.hasNotificationPermission(context)
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onOpenNotificationSettings = { SchoolReminderScheduler.openAppNotificationSettings(context) },
            onOpenExactAlarmSettings = { SchoolReminderScheduler.openExactAlarmSettings(context) },
            onDismiss = { activeSheet = ActiveSheet.None },
            onSignOut = {
                SchoolReminderScheduler.cancelAll(context)
                onSignOut()
            },
        )

        ActiveSheet.ManageCourses -> if (isAdmin) {
            ManageCoursesSheet(
                courses = state.courses,
                onDismiss = { activeSheet = ActiveSheet.None },
                onAddCourse = { activeSheet = ActiveSheet.EditCourse(null) },
                onOpenCourse = { viewModel.openCourseDetail(it) },
                onDeleteCourse = { viewModel.deleteCourse(it) },
                onLoadSampleSemester = { viewModel.loadSampleSemester() },
                onClearAllData = { viewModel.clearAllData() },
            )
        }

        is ActiveSheet.EditCourse -> if (isAdmin) {
            CourseEditorSheet(
                initial = sheet.course,
                onDismiss = { activeSheet = ActiveSheet.None },
                onSave = { course ->
                    viewModel.saveCourse(course)
                    activeSheet = ActiveSheet.None
                },
            )
        }

        is ActiveSheet.EditHomework -> if (isAdmin) {
            HomeworkEditorSheet(
                initial = sheet.homework,
                courses = state.courses,
                preselectedCourseId = sheet.preselectedCourseId,
                onDismiss = { activeSheet = ActiveSheet.None },
                onSave = { hw ->
                    viewModel.saveHomework(hw)
                    activeSheet = ActiveSheet.None
                },
            )
        }

        is ActiveSheet.EditGrade -> if (isAdmin) {
            GradeEditorSheet(
                initial = sheet.grade,
                courses = state.courses,
                preselectedCourseId = sheet.preselectedCourseId,
                onDismiss = { activeSheet = ActiveSheet.None },
                onSave = { grade ->
                    viewModel.saveGrade(grade)
                    activeSheet = ActiveSheet.None
                },
            )
        }

        is ActiveSheet.EditSchedule -> if (isAdmin) {
            ScheduleEditorSheet(
                initial = sheet.entry,
                courses = state.courses,
                staffPeople = state.directoryPeople,
                preselectedCourseId = sheet.preselectedCourseId,
                defaultDayOfWeek = selectedDay,
                onDismiss = { activeSheet = ActiveSheet.None },
                onSaveSingle = { entry ->
                    viewModel.saveScheduleEntry(entry)
                    activeSheet = ActiveSheet.None
                },
                onSaveMultipleDays = { courseId, days, start, end, room, subject, period, className, section, teacherName, teacherId ->
                    viewModel.saveScheduleEntriesForDays(
                        courseId = courseId,
                        daysOfWeek = days,
                        startMinutes = start,
                        endMinutes = end,
                        room = room,
                        subject = subject,
                        period = period,
                        className = className,
                        section = section,
                        teacherName = teacherName,
                        teacherId = teacherId,
                    )
                    activeSheet = ActiveSheet.None
                },
            )
        }

        is ActiveSheet.EditPerson -> if (isAdmin) {
            val editablePerson = sheet.person
            DirectoryPersonEditorSheet(
                initial = editablePerson,
                defaultRole = sheet.defaultRole,
                onDismiss = { activeSheet = ActiveSheet.None },
                onSave = { person ->
                    viewModel.saveDirectoryPerson(person)
                    activeSheet = ActiveSheet.None
                },
                onDelete = if (editablePerson != null && !isProtectedAdminStaff(editablePerson)) {
                    { person ->
                        viewModel.deleteDirectoryPerson(person)
                        activeSheet = ActiveSheet.None
                    }
                } else {
                    null
                },
            )
        }

        is ActiveSheet.StudentDetail -> StudentDetailSheet(
            student = sheet.student,
            isAdmin = isAdmin,
            onDismiss = { activeSheet = ActiveSheet.None },
            onEdit = {
                if (isAdmin) {
                    activeSheet = ActiveSheet.EditPerson(sheet.student, DirectoryRole.STUDENT)
                }
            },
            onDelete = {
                if (isAdmin) {
                    viewModel.deleteDirectoryPerson(sheet.student)
                    activeSheet = ActiveSheet.None
                }
            },
        )

        is ActiveSheet.EditEvent -> if (isAdmin) {
            SchoolEventEditorSheet(
                initial = sheet.event,
                onDismiss = { activeSheet = ActiveSheet.None },
                onSave = { event ->
                    viewModel.saveSchoolEvent(event)
                    activeSheet = ActiveSheet.None
                },
            )
        }

        is ActiveSheet.EditProxyNotice -> if (isAdmin) {
            val staffNames = remember(state.directoryPeople) {
                state.directoryPeople
                    .filter { DirectoryRole.fromName(it.roleType) == DirectoryRole.STAFF }
                    .map { it.name.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .sorted()
            }
            ProxyNoticeEditorSheet(
                initial = sheet.notice,
                staffSuggestions = staffNames,
                onDismiss = { activeSheet = ActiveSheet.None },
                onSave = { notice ->
                    viewModel.saveProxyNotice(notice)
                    activeSheet = ActiveSheet.None
                },
            )
        }
    }

    val detailCourse = selectedCourseDetailId?.let { state.coursesById[it] }
    if (detailCourse != null) {
        CourseDetailScreen(
            course = detailCourse,
            state = state,
            isAdmin = isAdmin,
            onBack = { viewModel.closeCourseDetail() },
            onEditCourse = { if (isAdmin) activeSheet = ActiveSheet.EditCourse(it) },
            onDeleteCourse = { if (isAdmin) viewModel.deleteCourse(it) },
            onAddHomeworkForCourse = {
                if (isAdmin) activeSheet = ActiveSheet.EditHomework(null, preselectedCourseId = it)
            },
            onToggleHomework = { if (isAdmin) viewModel.toggleHomeworkCompleted(it) },
            onEditHomework = { if (isAdmin) activeSheet = ActiveSheet.EditHomework(it) },
            onDeleteHomework = { if (isAdmin) viewModel.deleteHomework(it) },
            onAddGradeForCourse = {
                if (isAdmin) activeSheet = ActiveSheet.EditGrade(null, preselectedCourseId = it)
            },
            onEditGrade = { if (isAdmin) activeSheet = ActiveSheet.EditGrade(it) },
            onDeleteGrade = { if (isAdmin) viewModel.deleteGrade(it) },
            onAddClassForCourse = {
                if (isAdmin) activeSheet = ActiveSheet.EditSchedule(null, preselectedCourseId = it)
            },
            onEditClass = { if (isAdmin) activeSheet = ActiveSheet.EditSchedule(it) },
            onDeleteClass = { if (isAdmin) viewModel.deleteScheduleEntry(it) },
        )
        return
    }

    val openPrimaryAddAction: () -> Unit = {
        if (isAdmin) {
            activeSheet = when (selectedTab) {
                MainTab.TIMETABLE -> {
                    if (state.courses.isEmpty()) ActiveSheet.EditCourse(null)
                    else ActiveSheet.EditSchedule(null)
                }

                MainTab.DIRECTORY -> ActiveSheet.EditPerson(
                    person = null,
                    defaultRole = if (directoryFilter == DirectoryFilter.STUDENT) DirectoryRole.STUDENT else DirectoryRole.STAFF,
                )
                MainTab.EVENTS -> ActiveSheet.EditEvent(null)
                MainTab.HOME -> ActiveSheet.EditEvent(null)
            }
        }
    }

    val fabLabel = when (selectedTab) {
        MainTab.TIMETABLE -> if (state.courses.isEmpty()) "Add subject" else "Class"
        MainTab.DIRECTORY -> if (directoryFilter == DirectoryFilter.STUDENT) "Add Student" else "Add member"
        MainTab.EVENTS -> "Add event"
        MainTab.HOME -> "Add event"
    }

    val showFab = isAdmin && selectedTab != MainTab.HOME

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                shadowElevation = 1.dp,
                                border = BorderStroke(1.5.dp, HeritageGold.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("home_school_logo"),
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_school_crest),
                                    contentDescription = stringResource(R.string.desc_school_crest),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(2.dp)
                                        .clip(CircleShape),
                                )
                            }
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = FrauncesFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!isAdmin && useRail) {
                                ReadOnlyPill()
                            }
                        }
                    },
                    actions = {
                        if (isAdmin && (selectedTab == MainTab.TIMETABLE || useRail)) {
                            IconButton(
                                onClick = { activeSheet = ActiveSheet.ManageCourses },
                                modifier = Modifier.testTag("manage_courses_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = stringResource(R.string.action_manage_courses),
                                )
                            }
                        }
                        IconButton(
                            onClick = { activeSheet = ActiveSheet.Account },
                            modifier = Modifier.testTag("account_access_button"),
                        ) {
                            Icon(
                                imageVector = if (isAdmin) Icons.Rounded.AdminPanelSettings else Icons.Rounded.AccountCircle,
                                contentDescription = stringResource(R.string.action_account_access),
                            )
                        }
                        FilledTonalButton(
                            onClick = onSignOut,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            ),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .heightIn(min = 48.dp)
                                .testTag("topbar_logout_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.action_logout),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 0.dp,
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 2,
                                        textAlign = TextAlign.Center,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (showFab) {
                    if (useRail) {
                        FloatingActionButton(
                            onClick = openPrimaryAddAction,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("primary_fab"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = fabLabel)
                        }
                    } else {
                        ExtendedFloatingActionButton(
                            onClick = openPrimaryAddAction,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            text = { Text(fabLabel) },
                            modifier = Modifier.testTag("primary_fab"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ) {
                        Spacer(Modifier.padding(top = 8.dp))
                        MainTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 2,
                                        textAlign = TextAlign.Center,
                                    )
                                },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                }

                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(targetState = selectedTab, label = "tabCrossfade") { tab ->
                        when (tab) {
                            MainTab.HOME -> HomeScreen(
                                state = state,
                                isAdmin = isAdmin,
                                isSyncingProfiles = isSyncingProfiles,
                                isSendingTestNotification = isSendingTestNotification,
                                onResyncProfiles = { if (isAdmin) viewModel.resyncProfiles() },
                                onTestNotification = { if (isAdmin) onTestNotificationClick() },
                                onOpenTimetableTab = { viewModel.selectTab(MainTab.TIMETABLE) },
                                onOpenDirectoryTab = { viewModel.selectTab(MainTab.DIRECTORY) },
                                onOpenEventsTab = { viewModel.selectTab(MainTab.EVENTS) },
                                onAddProxyNotice = { if (isAdmin) activeSheet = ActiveSheet.EditProxyNotice(null) },
                                onEditProxyNotice = { if (isAdmin) activeSheet = ActiveSheet.EditProxyNotice(it) },
                                onDeleteProxyNotice = { if (isAdmin) viewModel.deleteProxyNotice(it) },
                                onLoadSampleSemester = { if (isAdmin) viewModel.loadSampleSemester() },
                            )

                            MainTab.TIMETABLE -> ScheduleScreen(
                                state = state,
                                isAdmin = isAdmin,
                                selectedDayOfWeek = selectedDay,
                                viewMode = scheduleViewMode,
                                isSyncingTimetable = isSyncingTimetable,
                                onSelectDay = { viewModel.selectDayOfWeek(it) },
                                onSelectViewMode = { viewModel.selectScheduleViewMode(it) },
                                onEditEntry = { if (isAdmin) activeSheet = ActiveSheet.EditSchedule(it) },
                                onDeleteEntry = { if (isAdmin) viewModel.deleteScheduleEntry(it) },
                                onAddCourse = { if (isAdmin) activeSheet = ActiveSheet.EditCourse(null) },
                                onAddClass = { if (isAdmin) activeSheet = ActiveSheet.EditSchedule(null) },
                                onClearTimetable = { if (isAdmin) viewModel.clearTimetable() },
                                onReplaceTimetableWithDefault = { if (isAdmin) viewModel.replaceTimetableWithDefault() },
                                onRetryTimetable = { viewModel.retryTimetable() },
                                onSyncTimetable = { viewModel.syncTimetableNow() },
                                onLoadSampleSemester = { if (isAdmin) viewModel.loadSampleSemester() },
                            )

                            MainTab.DIRECTORY -> DirectoryScreen(
                                state = state,
                                isAdmin = isAdmin,
                                selectedFilter = directoryFilter,
                                searchQuery = directoryQuery,
                                onSelectFilter = { viewModel.selectDirectoryFilter(it) },
                                onSearchQueryChange = { viewModel.updateDirectoryQuery(it) },
                                onAddPerson = { if (isAdmin) activeSheet = ActiveSheet.EditPerson(null, DirectoryRole.STAFF) },
                                onAddStaff = { if (isAdmin) activeSheet = ActiveSheet.EditPerson(null, DirectoryRole.STAFF) },
                                onAddStudent = { if (isAdmin) activeSheet = ActiveSheet.EditPerson(null, DirectoryRole.STUDENT) },
                                onEditPerson = { if (isAdmin) activeSheet = ActiveSheet.EditPerson(it, DirectoryRole.fromName(it.roleType)) },
                                onViewStudent = { activeSheet = ActiveSheet.StudentDetail(it) },
                                onDeletePerson = { if (isAdmin) viewModel.deleteDirectoryPerson(it) },
                            )

                            MainTab.EVENTS -> EventsScreen(
                                state = state,
                                isAdmin = isAdmin,
                                onAddEvent = { if (isAdmin) activeSheet = ActiveSheet.EditEvent(null) },
                                onEditEvent = { if (isAdmin) activeSheet = ActiveSheet.EditEvent(it) },
                                onDeleteEvent = { if (isAdmin) viewModel.deleteSchoolEvent(it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadOnlyPill() {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(50),
        modifier = Modifier.testTag("viewer_readonly_badge"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Visibility,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = "Read-only",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
            )
        }
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean): ImageVector = when (tab) {
    MainTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
    MainTab.TIMETABLE -> if (selected) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth
    MainTab.DIRECTORY -> if (selected) Icons.Rounded.Groups else Icons.Outlined.Groups
    MainTab.EVENTS -> if (selected) Icons.Rounded.Event else Icons.Outlined.Event
}
