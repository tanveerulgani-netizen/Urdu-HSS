package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.auth.extractNormalizedUserId
import com.example.data.CourseEntity
import com.example.data.DateTimeUtils
import com.example.data.DirectoryPersonEntity
import com.example.data.DirectoryRole
import com.example.data.GradeCalculator
import com.example.data.GradeEntity
import com.example.data.HomeworkEntity
import com.example.data.LEGACY_SAMPLE_TEACHER_NAME
import com.example.data.NotificationQueueItem
import com.example.data.OFFICIAL_TIMETABLE_COURSES
import com.example.data.OFFICIAL_TIMETABLE_ENTRIES
import com.example.data.ProxyNoticeEntity
import com.example.data.SCHOOL_EVENT_CHRONOLOGICAL_COMPARATOR
import com.example.data.SCHOOL_TEACHER_DIRECTORY_PEOPLE
import com.example.data.ScheduleEntryEntity
import com.example.data.ScholarlyRepository
import com.example.data.SchoolEventEntity
import com.example.data.SemesterGpaSummary
import com.example.data.TeacherProfileEntity
import com.example.data.TeacherWelcomeInfo
import com.example.data.findRosterTeacher
import com.example.data.isConfiguredPrimaryAdmin
import com.example.data.isProtectedAdminStaff
import com.example.data.mergeDirectoryWithRoster
import com.example.notifications.NotificationHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainTab(val label: String) {
    HOME("Home"),
    TIMETABLE("Timetable"),
    DIRECTORY("Staff & Student"),
    EVENTS("Events"),
}

enum class DirectoryFilter(val label: String) {
    ALL("All"),
    STAFF("Staff"),
    STUDENT("Students"),
}

enum class HomeworkFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    DUE_SOON("Due soon"),
    COMPLETED("Done"),
}

enum class ScheduleViewMode(val label: String) {
    DAY("Day"),
    WEEK("Week"),
}

sealed interface SnackbarMessage {
    val text: String

    data class Info(override val text: String) : SnackbarMessage
    data class UndoHomeworkDelete(
        override val text: String,
        val homework: HomeworkEntity,
    ) : SnackbarMessage

    data class UndoGradeDelete(
        override val text: String,
        val grade: GradeEntity,
    ) : SnackbarMessage

    data class UndoScheduleDelete(
        override val text: String,
        val entry: ScheduleEntryEntity,
    ) : SnackbarMessage

    data class UndoPersonDelete(
        override val text: String,
        val person: DirectoryPersonEntity,
    ) : SnackbarMessage

    data class UndoEventDelete(
        override val text: String,
        val event: SchoolEventEntity,
    ) : SnackbarMessage

    data class UndoNoticeDelete(
        override val text: String,
        val notice: ProxyNoticeEntity,
    ) : SnackbarMessage
}

data class ScholarlyDataState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val timetableError: String? = null,
    val isUsingFallbackTimetable: Boolean = false,
    val isTimetableClearedByUser: Boolean = false,
    val courses: List<CourseEntity> = emptyList(),
    val homeworks: List<HomeworkEntity> = emptyList(),
    val grades: List<GradeEntity> = emptyList(),
    val scheduleEntries: List<ScheduleEntryEntity> = emptyList(),
    val isTodaySunday: Boolean = DateTimeUtils.isTodaySunday(),
    val directoryPeople: List<DirectoryPersonEntity> = emptyList(),
    val schoolEvents: List<SchoolEventEntity> = emptyList(),
    val proxyNotices: List<ProxyNoticeEntity> = emptyList(),
    val coursesById: Map<String, CourseEntity> = emptyMap(),
    val teacherWelcome: TeacherWelcomeInfo = TeacherWelcomeInfo(),
    val semesterSummary: SemesterGpaSummary = SemesterGpaSummary(
        cumulativeGpa = null,
        averagePercentage = null,
        totalCredits = 0.0,
        gradedCredits = 0.0,
        gradedCourseCount = 0,
        courseSummaries = emptyList(),
    ),
)

class ScholarlyViewModel(
    private val repository: ScholarlyRepository,
    val currentUserId: String,
    val currentUserEmail: String,
) : ViewModel() {

    private fun <T> Flow<T>.unwrapFirestoreError(tag: String, fallback: String): Flow<Result<T>> =
        map<T, Result<T>> { Result.success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "$tag stream error", rootError)
                emit(Result.failure(rootError.let { if (it.message.isNullOrBlank()) RuntimeException(fallback, it) else it }))
            }

    private val normalizedEmail: String = currentUserEmail.trim().lowercase()
    private val normalizedUserId: String = extractNormalizedUserId(currentUserEmail)

    private val isPrimaryAdmin: Boolean = isConfiguredPrimaryAdmin(currentUserId, currentUserEmail)

    val isAdmin: StateFlow<Boolean> =
        repository.observeIsAdmin(currentUserId, currentUserEmail)
            .unwrapFirestoreError("admin", "Unable to verify admin permission.")
            .map { result -> result.getOrDefault(isPrimaryAdmin) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = isPrimaryAdmin,
            )

    private val serverRefreshedProfile = MutableStateFlow<TeacherProfileEntity?>(null)

    private val _isSyncingProfiles = MutableStateFlow(false)
    val isSyncingProfiles: StateFlow<Boolean> = _isSyncingProfiles.asStateFlow()

    private val teacherProfileFlow: Flow<TeacherProfileEntity?> = combine(
        repository.observeTeacherProfile(currentUserId, normalizedUserId),
        serverRefreshedProfile,
    ) { liveProfile, serverProfile ->
        val validLive = liveProfile?.takeIf { isProfileStrictlyOwned(it, normalizedUserId, normalizedEmail) }
        val validServer = serverProfile?.takeIf { isProfileStrictlyOwned(it, normalizedUserId, normalizedEmail) }
        when {
            validLive != null && validLive.name.ifBlank { validLive.displayName }.isNotBlank() -> validLive
            validServer != null -> validServer
            else -> validLive
        }
    }

    private val _isTimetableCleared = MutableStateFlow(repository.isTimetableCleared())
    private val _timetableRetryTrigger = MutableStateFlow(0)
    private val _isSyncingTimetable = MutableStateFlow(false)
    val isSyncingTimetable: StateFlow<Boolean> = _isSyncingTimetable.asStateFlow()

    private fun formatTimetableStreamError(collection: String, error: Throwable): String {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return when (fsError?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Permission denied reading $collection. Publish firestore.rules and try again."
            FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                "Firestore index or setup required for $collection."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Cannot reach Firestore for $collection. Check your connection and retry."
            else -> error.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Unable to load $collection from Firestore."
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val academicStateFlow = _timetableRetryTrigger.flatMapLatest {
        combine(
            repository.observeCourses(currentUserId).unwrapFirestoreError("courses", "Failed to load subjects"),
            repository.observeHomeworks(currentUserId).unwrapFirestoreError("homeworks", "Failed to load homework"),
            repository.observeGrades(currentUserId).unwrapFirestoreError("grades", "Failed to load grades"),
            repository.observeScheduleEntries(currentUserId).unwrapFirestoreError("schedule", "Failed to load timetable"),
            _isTimetableCleared,
        ) { coursesRes, homeworksRes, gradesRes, scheduleRes, timetableCleared ->
            val rawCoursesError = coursesRes.exceptionOrNull()
            val rawScheduleError = scheduleRes.exceptionOrNull()
            val timetableError = when {
                rawScheduleError != null -> formatTimetableStreamError("schedule_entries", rawScheduleError)
                rawCoursesError != null -> formatTimetableStreamError("courses", rawCoursesError)
                else -> null
            }
            val firstError = rawCoursesError
                ?: homeworksRes.exceptionOrNull()
                ?: gradesRes.exceptionOrNull()
                ?: rawScheduleError

            val rawCourses = coursesRes.getOrDefault(emptyList())
            val rawEntries = scheduleRes.getOrDefault(emptyList())
            val hasCloudEntries = rawEntries.isNotEmpty()
            val shouldUseFallback = !timetableCleared && !hasCloudEntries

            // Never wipe real Firestore courses/entries: keep cloud docs first and only fall back
            // to built-in schedule_entries when cloud schedule_entries is empty (or errored) and
            // the Admin has not explicitly cleared the timetable.
            val effectiveCourses = when {
                timetableCleared -> rawCourses
                rawCourses.isEmpty() -> OFFICIAL_TIMETABLE_COURSES
                else -> (rawCourses + OFFICIAL_TIMETABLE_COURSES).distinctBy { it.id }
            }
            val effectiveEntries = when {
                timetableCleared -> rawEntries
                hasCloudEntries -> rawEntries
                else -> OFFICIAL_TIMETABLE_ENTRIES
            }.filterNot { DateTimeUtils.isSunday(it.dayOfWeek) }
            ScholarlyDataState(
                isLoading = false,
                errorMessage = firstError?.message,
                timetableError = timetableError,
                isUsingFallbackTimetable = shouldUseFallback,
                isTimetableClearedByUser = timetableCleared,
                courses = effectiveCourses,
                homeworks = homeworksRes.getOrDefault(emptyList()),
                grades = gradesRes.getOrDefault(emptyList()),
                scheduleEntries = effectiveEntries,
                isTodaySunday = DateTimeUtils.isTodaySunday(),
                coursesById = effectiveCourses.associateBy { it.id },
                semesterSummary = GradeCalculator.summarizeSemester(effectiveCourses, gradesRes.getOrDefault(emptyList())),
            )
        }
    }

    private val _locallyArchivedStaffIds = MutableStateFlow(repository.getLocallyArchivedStaffIds())

    private val directoryAndEventsFlow = combine(
        repository.observeDirectoryPeople(currentUserId).unwrapFirestoreError("directory", "Failed to load directory"),
        repository.observeSchoolEvents(currentUserId).unwrapFirestoreError("events", "Failed to load events"),
        repository.observeProxyNotices(currentUserId).unwrapFirestoreError("proxy_notices", "Failed to load notice board"),
        _locallyArchivedStaffIds,
    ) { peopleRes, eventsRes, noticesRes, archivedIds ->
        val firestorePeople = peopleRes.getOrDefault(emptyList())
        val mergedPeople = mergeDirectoryWithRoster(firestorePeople, locallyArchivedIds = archivedIds)
        Triple(mergedPeople, eventsRes, noticesRes)
    }

    val dataState: StateFlow<ScholarlyDataState> = combine(
        academicStateFlow,
        directoryAndEventsFlow,
        teacherProfileFlow,
    ) { academic, dirEventsNotices, teacherProfile ->
        val (mergedPeople, eventsRes, noticesRes) = dirEventsNotices
        val combinedError = academic.errorMessage
            ?: eventsRes.exceptionOrNull()?.message
            ?: noticesRes.exceptionOrNull()?.message
        val welcomeInfo = resolveTeacherWelcome(
            normalizedUserId = normalizedUserId,
            normalizedEmail = normalizedEmail,
            profile = teacherProfile,
            directoryPeople = mergedPeople,
        )
        academic.copy(
            isLoading = false,
            errorMessage = combinedError,
            directoryPeople = mergedPeople,
            schoolEvents = eventsRes.getOrDefault(emptyList())
                .sortedWith(SCHOOL_EVENT_CHRONOLOGICAL_COMPARATOR),
            proxyNotices = noticesRes.getOrDefault(emptyList()),
            teacherWelcome = welcomeInfo,
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = run {
                val initialPeople = mergeDirectoryWithRoster(
                    firestorePeople = emptyList(),
                    locallyArchivedIds = _locallyArchivedStaffIds.value,
                )
                ScholarlyDataState(
                    isLoading = true,
                    directoryPeople = initialPeople,
                    teacherWelcome = resolveTeacherWelcome(
                        normalizedUserId = normalizedUserId,
                        normalizedEmail = normalizedEmail,
                        profile = null,
                        directoryPeople = initialPeople,
                    ),
                )
            },
        )

    private var hasAttemptedRosterSync = false
    private val sessionStartedAtMillis = System.currentTimeMillis()
    private val _notificationAlerts = MutableSharedFlow<NotificationQueueItem>(extraBufferCapacity = 8)
    val notificationAlerts: SharedFlow<NotificationQueueItem> = _notificationAlerts.asSharedFlow()

    private val _isSendingTestNotification = MutableStateFlow(false)
    val isSendingTestNotification: StateFlow<Boolean> = _isSendingTestNotification.asStateFlow()

    private var hasBaselineNotificationSnapshot = false

    init {
        viewModelScope.launch {
            refreshOwnProfileFromServer()
        }
        viewModelScope.launch {
            repository.observeNotificationQueue(currentUserId).collect { items ->
                if (!hasBaselineNotificationSnapshot) {
                    hasBaselineNotificationSnapshot = true
                    items.forEach { item ->
                        if (item.id.isNotBlank()) repository.markNotificationSeen(item.id)
                    }
                    return@collect
                }
                val seenIds = repository.getSeenNotificationIds()
                items
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                    .forEach { item ->
                        if (item.id.isBlank() || item.id in seenIds) return@forEach
                        val createdMillis = item.createdAt?.toDate()?.time ?: sessionStartedAtMillis
                        if (createdMillis >= sessionStartedAtMillis - 60_000L) {
                            repository.markNotificationSeen(item.id)
                            _notificationAlerts.emit(item)
                        } else {
                            repository.markNotificationSeen(item.id)
                        }
                    }
            }
        }
        viewModelScope.launch {
            isAdmin.collect { admin ->
                if (admin && !hasAttemptedRosterSync) {
                    hasAttemptedRosterSync = true
                    var totalUpdates = 0
                    repository.syncTeacherRoster()
                        .onSuccess { count -> totalUpdates += count }
                        .onFailure { error ->
                            Log.w(TAG, "Teacher roster sync skipped: ${error.message}")
                        }
                    repository.syncOfficialTimetable()
                        .onSuccess { count -> totalUpdates += count }
                        .onFailure { error ->
                            Log.w(TAG, "Timetable sync skipped: ${error.message}")
                        }
                    refreshOwnProfileFromServer()
                    if (totalUpdates > 0) {
                        _snackbarEvents.emit(
                            SnackbarMessage.Info("Synced school roster & timetable ($totalUpdates updated)")
                        )
                    }
                }
            }
        }
    }

    private suspend fun refreshOwnProfileFromServer() {
        val fetched = repository.fetchTeacherProfileFromServer(currentUserId, normalizedUserId)
        if (fetched != null && isProfileStrictlyOwned(fetched, normalizedUserId, normalizedEmail)) {
            serverRefreshedProfile.value = fetched
        }
    }

    /**
     * Manual Admin-only action that bypasses stale caches and re-syncs CSV/Firestore
     * `teacher_profiles`, `directory_people`, and timetable records without wiping
     * custom `welcomeText` or `welcomeMessage`.
     */
    fun retryTimetable() {
        _timetableRetryTrigger.value += 1
    }

    fun syncTimetableNow() {
        if (_isSyncingTimetable.value) return
        if (!isAdmin.value) {
            retryTimetable()
            return
        }
        viewModelScope.launch {
            _isSyncingTimetable.value = true
            try {
                repository.syncOfficialTimetable()
                    .onSuccess { count ->
                        _isTimetableCleared.value = repository.isTimetableCleared()
                        retryTimetable()
                        val msg = if (count > 0) {
                            "Synced $count missing timetable record(s)"
                        } else {
                            "Timetable is already synced with Firestore"
                        }
                        _snackbarEvents.emit(SnackbarMessage.Info(msg))
                    }
                    .onFailure { error ->
                        retryTimetable()
                        val msg = error.localizedMessage ?: "Failed to sync timetable"
                        _snackbarEvents.emit(SnackbarMessage.Info(msg))
                    }
            } finally {
                _isSyncingTimetable.value = false
            }
        }
    }

    fun resyncProfiles() {
        if (!isAdmin.value || _isSyncingProfiles.value) return
        viewModelScope.launch {
            _isSyncingProfiles.value = true
            try {
                var profileError: String? = null
                var timetableError: String? = null
                var totalUpdated = 0
                repository.syncTeacherRoster(forceRefresh = true)
                    .onSuccess { count -> totalUpdated += count }
                    .onFailure { error ->
                        profileError = error.localizedMessage ?: "Failed to re-sync teacher profiles"
                    }
                repository.syncOfficialTimetable()
                    .onSuccess { count -> totalUpdated += count }
                    .onFailure { error ->
                        timetableError = error.localizedMessage ?: "Failed to re-sync timetable"
                    }
                refreshOwnProfileFromServer()
                retryTimetable()
                val message = when {
                    profileError != null && timetableError != null ->
                        "Resync blocked: $profileError · $timetableError"
                    profileError != null && totalUpdated > 0 ->
                        "Updated $totalUpdated record(s); profile warning: $profileError"
                    profileError != null -> profileError!!
                    timetableError != null && totalUpdated > 0 ->
                        "Profiles re-synced ($totalUpdated updated); timetable warning: $timetableError"
                    timetableError != null -> timetableError!!
                    totalUpdated > 0 -> "Profiles & timetable re-synced ($totalUpdated updated)"
                    else -> "Profiles & timetable are already up to date"
                }
                _snackbarEvents.emit(SnackbarMessage.Info(message))
            } finally {
                _isSyncingProfiles.value = false
            }
        }
    }

    private fun isProfileStrictlyOwned(
        profile: TeacherProfileEntity,
        normalizedUserId: String,
        normalizedEmail: String,
    ): Boolean {
        val expectedId = normalizedUserId.trim().lowercase()
        if (expectedId.isEmpty()) return false
        if (!profile.id.trim().equals(expectedId, ignoreCase = true)) return false
        val docUserId = profile.userId.trim()
        if (docUserId.isNotEmpty() && !docUserId.equals(expectedId, ignoreCase = true)) return false
        val docEmail = profile.email.trim()
        if (docEmail.isNotEmpty() && normalizedEmail.isNotEmpty() && !docEmail.equals(normalizedEmail, ignoreCase = true)) {
            return false
        }
        return true
    }

    private fun resolveTeacherWelcome(
        normalizedUserId: String,
        normalizedEmail: String,
        profile: TeacherProfileEntity?,
        directoryPeople: List<DirectoryPersonEntity>,
    ): TeacherWelcomeInfo {
        val ownedProfile = profile?.takeIf { isProfileStrictlyOwned(it, normalizedUserId, normalizedEmail) }

        val matchingPerson = directoryPeople
            .filterNot { it.name.trim().equals(LEGACY_SAMPLE_TEACHER_NAME, ignoreCase = true) }
            .sortedBy { if (DirectoryRole.fromName(it.roleType) == DirectoryRole.STAFF) 0 else 1 }
            .firstOrNull { person ->
                val pUserId = person.userId.trim()
                val pIdentifier = person.identifier.trim()
                val pEmail = person.email.trim()
                val pContact = person.contact.trim()
                (normalizedUserId.isNotEmpty() && (
                    pUserId.equals(normalizedUserId, ignoreCase = true) ||
                        pIdentifier.equals(normalizedUserId, ignoreCase = true)
                    )) ||
                    (normalizedEmail.isNotEmpty() && (
                        pEmail.equals(normalizedEmail, ignoreCase = true) ||
                            pIdentifier.equals(normalizedEmail, ignoreCase = true) ||
                            pContact.equals(normalizedEmail, ignoreCase = true)
                        ))
            }

        val roster = findRosterTeacher(normalizedUserId, normalizedEmail)

        val profileName = ownedProfile?.name?.trim()?.ifBlank { ownedProfile.displayName.trim() }.orEmpty()
        val profileWelcome = ownedProfile?.welcomeText?.trim().orEmpty()
        val profileDesignation = ownedProfile?.designation?.trim().orEmpty()
        val profileSubjects = ownedProfile?.subjectsTaught?.trim().orEmpty()
        val profilePanel = ownedProfile?.panel?.trim().orEmpty()

        val dirName = matchingPerson?.name?.trim().orEmpty()
        val dirDesignation = matchingPerson?.designationOrClass?.trim().orEmpty()
        val dirSubjects = matchingPerson?.subjectOrSection?.trim().orEmpty()
        val dirWelcome = matchingPerson?.welcomeText?.trim().orEmpty()

        val rosterName = roster?.name?.trim().orEmpty()
        val rosterDesignation = roster?.designation?.trim().orEmpty()
        val rosterSubjects = roster?.subjectsTaught?.trim().orEmpty()
        val rosterPanel = roster?.panel?.trim().orEmpty()

        val finalName = profileName
            .ifBlank { dirName }
            .ifBlank { rosterName }
            .ifBlank { normalizedUserId }
            .ifBlank { normalizedEmail.substringBefore("@") }
            .ifBlank { "Teacher" }

        val finalDesignation = profileDesignation.ifBlank { dirDesignation }.ifBlank { rosterDesignation }
        val finalSubjects = profileSubjects.ifBlank { dirSubjects }.ifBlank { rosterSubjects }
        val finalPanel = profilePanel.ifBlank { rosterPanel }
        val finalWelcome = profileWelcome.ifBlank { dirWelcome }

        return TeacherWelcomeInfo(
            name = finalName,
            designation = finalDesignation,
            subjectsTaught = finalSubjects,
            panel = finalPanel,
            welcomeText = finalWelcome,
        )
    }

    private val _selectedTab = MutableStateFlow(MainTab.HOME)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _directoryFilter = MutableStateFlow(DirectoryFilter.ALL)
    val directoryFilter: StateFlow<DirectoryFilter> = _directoryFilter.asStateFlow()

    private val _directoryQuery = MutableStateFlow("")
    val directoryQuery: StateFlow<String> = _directoryQuery.asStateFlow()

    private val _selectedDayOfWeek = MutableStateFlow(DateTimeUtils.todayDayOfWeek())
    val selectedDayOfWeek: StateFlow<Int> = _selectedDayOfWeek.asStateFlow()

    private val _scheduleViewMode = MutableStateFlow(ScheduleViewMode.DAY)
    val scheduleViewMode: StateFlow<ScheduleViewMode> = _scheduleViewMode.asStateFlow()

    private val _selectedCourseDetailId = MutableStateFlow<String?>(null)
    val selectedCourseDetailId: StateFlow<String?> = _selectedCourseDetailId.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<SnackbarMessage>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<SnackbarMessage> = _snackbarEvents.asSharedFlow()

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun selectDirectoryFilter(filter: DirectoryFilter) {
        _directoryFilter.value = filter
    }

    fun updateDirectoryQuery(query: String) {
        _directoryQuery.value = query
    }

    fun selectDayOfWeek(day: Int) {
        _selectedDayOfWeek.value = day.coerceIn(1, 7)
    }

    fun selectScheduleViewMode(mode: ScheduleViewMode) {
        _scheduleViewMode.value = mode
    }

    fun openCourseDetail(courseId: String) {
        _selectedCourseDetailId.value = courseId
    }

    fun closeCourseDetail() {
        _selectedCourseDetailId.value = null
    }

    fun saveCourse(course: CourseEntity) {
        viewModelScope.launch {
            val isNew = course.id.isBlank()
            repository.saveCourse(course)
                .onSuccess {
                    _snackbarEvents.emit(
                        SnackbarMessage.Info(if (isNew) "Added ${course.code}" else "Updated ${course.code}")
                    )
                }
                .onFailure {
                    _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to save subject"))
                }
        }
    }

    fun deleteCourse(course: CourseEntity) {
        viewModelScope.launch {
            repository.deleteCourse(course)
                .onSuccess {
                    if (_selectedCourseDetailId.value == course.id) _selectedCourseDetailId.value = null
                    _snackbarEvents.emit(SnackbarMessage.Info("Deleted ${course.name}"))
                }
                .onFailure {
                    _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to delete subject"))
                }
        }
    }

    fun saveHomework(homework: HomeworkEntity) {
        viewModelScope.launch {
            val isNew = homework.id.isBlank()
            repository.saveHomework(homework)
                .onSuccess { _snackbarEvents.emit(SnackbarMessage.Info(if (isNew) "Assignment added" else "Assignment updated")) }
                .onFailure { _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to save assignment")) }
        }
    }

    fun toggleHomeworkCompleted(homework: HomeworkEntity) {
        viewModelScope.launch {
            val newState = !homework.completed
            repository.setHomeworkCompleted(homework.id, newState)
                .onSuccess { _snackbarEvents.emit(SnackbarMessage.Info(if (newState) "Marked complete" else "Moved back to pending")) }
                .onFailure { _snackbarEvents.emit(SnackbarMessage.Info("Read-only access or update denied")) }
        }
    }

    fun deleteHomework(homework: HomeworkEntity) {
        viewModelScope.launch {
            repository.deleteHomework(homework)
                .onSuccess { _snackbarEvents.emit(SnackbarMessage.UndoHomeworkDelete("Removed \"${homework.title}\"", homework)) }
                .onFailure { _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to remove assignment")) }
        }
    }

    fun restoreHomework(homework: HomeworkEntity) {
        viewModelScope.launch { repository.saveHomework(homework.copy(id = "")) }
    }

    fun saveGrade(grade: GradeEntity) {
        viewModelScope.launch {
            val isNew = grade.id.isBlank()
            repository.saveGrade(grade)
                .onSuccess { _snackbarEvents.emit(SnackbarMessage.Info(if (isNew) "Grade logged" else "Grade updated")) }
                .onFailure { _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to save grade")) }
        }
    }

    fun deleteGrade(grade: GradeEntity) {
        viewModelScope.launch {
            repository.deleteGrade(grade)
                .onSuccess { _snackbarEvents.emit(SnackbarMessage.UndoGradeDelete("Removed \"${grade.title}\"", grade)) }
                .onFailure { _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to remove grade")) }
        }
    }

    fun restoreGrade(grade: GradeEntity) {
        viewModelScope.launch { repository.saveGrade(grade.copy(id = "")) }
    }

    fun saveScheduleEntry(entry: ScheduleEntryEntity) {
        viewModelScope.launch {
            val isNew = entry.id.isBlank()
            repository.saveScheduleEntry(entry)
                .onSuccess {
                    _isTimetableCleared.value = false
                    _snackbarEvents.emit(SnackbarMessage.Info(if (isNew) "Class session added" else "Class session updated"))
                }
                .onFailure { _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to save class session")) }
        }
    }

    fun saveScheduleEntriesForDays(
        courseId: String,
        daysOfWeek: Set<Int>,
        startMinutes: Int,
        endMinutes: Int,
        room: String,
        subject: String = "",
        period: String = "",
        className: String = "",
        section: String = "",
        teacherName: String = "",
        teacherId: String = "",
    ) {
        if (daysOfWeek.isEmpty()) return
        viewModelScope.launch {
            repository.saveScheduleEntriesForDays(
                courseId = courseId,
                daysOfWeek = daysOfWeek,
                startMinutes = startMinutes,
                endMinutes = endMinutes,
                room = room,
                subject = subject,
                period = period,
                className = className,
                section = section,
                teacherName = teacherName,
                teacherId = teacherId,
            )
                .onSuccess {
                    _isTimetableCleared.value = false
                    val label = if (daysOfWeek.size == 1) "Class session added" else "Added ${daysOfWeek.size} class sessions"
                    _snackbarEvents.emit(SnackbarMessage.Info(label))
                }
                .onFailure { _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to add class sessions")) }
        }
    }

    fun clearTimetable() {
        if (!isAdmin.value) return
        viewModelScope.launch {
            repository.clearTimetable()
                .onSuccess { count ->
                    _isTimetableCleared.value = true
                    _snackbarEvents.emit(SnackbarMessage.Info("Cleared timetable ($count entries removed)"))
                }
                .onFailure { _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to clear timetable")) }
        }
    }

    fun replaceTimetableWithDefault() {
        if (!isAdmin.value) return
        viewModelScope.launch {
            repository.replaceTimetableWithDefault()
                .onSuccess { count ->
                    _isTimetableCleared.value = false
                    _snackbarEvents.emit(SnackbarMessage.Info("Replaced timetable with default schedule ($count synced)"))
                }
                .onFailure { _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to replace timetable")) }
        }
    }

    fun deleteScheduleEntry(entry: ScheduleEntryEntity) {
        viewModelScope.launch {
            repository.deleteScheduleEntry(entry)
                .onSuccess { _snackbarEvents.emit(SnackbarMessage.UndoScheduleDelete("Removed class session", entry)) }
                .onFailure { _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to remove class session")) }
        }
    }

    fun restoreScheduleEntry(entry: ScheduleEntryEntity) {
        viewModelScope.launch { repository.saveScheduleEntry(entry.copy(id = "")) }
    }

    fun saveDirectoryPerson(person: DirectoryPersonEntity) {
        viewModelScope.launch {
            val isNew = person.id.isBlank()
            repository.saveDirectoryPerson(person)
                .onSuccess {
                    if (DirectoryRole.fromName(person.roleType) == DirectoryRole.STAFF) {
                        _locallyArchivedStaffIds.value = repository.getLocallyArchivedStaffIds()
                    }
                    _snackbarEvents.emit(SnackbarMessage.Info(if (isNew) "Added ${person.name}" else "Updated ${person.name}"))
                }
                .onFailure { _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to save record")) }
        }
    }

    fun deleteDirectoryPerson(person: DirectoryPersonEntity) {
        viewModelScope.launch {
            val role = DirectoryRole.fromName(person.roleType)
            if (role == DirectoryRole.STAFF) {
                if (isProtectedAdminStaff(person)) {
                    _snackbarEvents.emit(SnackbarMessage.Info("Admin account tanveerulgani cannot be deleted"))
                    return@launch
                }
                repository.removeStaffMember(person)
                    .onSuccess {
                        _locallyArchivedStaffIds.value = repository.getLocallyArchivedStaffIds()
                        _snackbarEvents.emit(SnackbarMessage.Info("Removed ${person.name}"))
                    }
                    .onFailure {
                        _locallyArchivedStaffIds.value = repository.getLocallyArchivedStaffIds()
                        _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to remove staff"))
                    }
            } else {
                repository.deleteDirectoryPerson(person)
                    .onSuccess { _snackbarEvents.emit(SnackbarMessage.UndoPersonDelete("Removed ${person.name}", person)) }
                    .onFailure { _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to remove record")) }
            }
        }
    }

    fun restoreDirectoryPerson(person: DirectoryPersonEntity) {
        viewModelScope.launch { repository.saveDirectoryPerson(person.copy(id = "")) }
    }

    fun saveSchoolEvent(event: SchoolEventEntity) {
        viewModelScope.launch {
            repository.saveSchoolEvent(event)
                .onSuccess { saveResult ->
                    val message = when {
                        !saveResult.isNew -> "Event updated"
                        saveResult.notificationQueued -> "Event published & alert queued"
                        isPermissionDenied(saveResult.notificationError) ->
                            "Event published, but alert queue permission denied (notification_queue)"
                        else -> {
                            val reason = saveResult.notificationError?.localizedMessage?.takeIf { it.isNotBlank() }
                            if (reason != null) {
                                "Event published, but alert queue failed: $reason"
                            } else {
                                "Event published, but alert queue failed (notification_queue)"
                            }
                        }
                    }
                    _snackbarEvents.emit(SnackbarMessage.Info(message))
                }
                .onFailure { _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to save event")) }
        }
    }

    fun deleteSchoolEvent(event: SchoolEventEntity) {
        viewModelScope.launch {
            repository.deleteSchoolEvent(event)
                .onSuccess { _snackbarEvents.emit(SnackbarMessage.UndoEventDelete("Removed \"${event.title}\"", event)) }
                .onFailure { _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to remove event")) }
        }
    }

    fun restoreSchoolEvent(event: SchoolEventEntity) {
        viewModelScope.launch { repository.saveSchoolEvent(event.copy(id = "")) }
    }

    fun saveProxyNotice(notice: ProxyNoticeEntity) {
        viewModelScope.launch {
            repository.saveProxyNotice(notice)
                .onSuccess { saveResult ->
                    val message = when {
                        !saveResult.isNew -> "Proxy notice updated"
                        saveResult.notificationQueued -> "Proxy notice posted & alert queued"
                        isPermissionDenied(saveResult.notificationError) ->
                            "Proxy notice posted, but alert queue permission denied (notification_queue)"
                        else -> {
                            val reason = saveResult.notificationError?.localizedMessage?.takeIf { it.isNotBlank() }
                            if (reason != null) {
                                "Proxy notice posted, but alert queue failed: $reason"
                            } else {
                                "Proxy notice posted, but alert queue failed (notification_queue)"
                            }
                        }
                    }
                    _snackbarEvents.emit(SnackbarMessage.Info(message))
                }
                .onFailure { err ->
                    val message = if (isPermissionDenied(err)) {
                        "Permission denied saving to proxy_notices. Publish firestore.rules and verify Admin access."
                    } else {
                        err.localizedMessage ?: "Failed to save proxy notice"
                    }
                    _snackbarEvents.emit(SnackbarMessage.Info(message))
                }
        }
    }

    private fun isPermissionDenied(error: Throwable?): Boolean {
        if (error == null) return false
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
            error.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true
    }

    fun registerFcmDevice(context: android.content.Context) {
        viewModelScope.launch {
            val result = NotificationHelper.registerDeviceForFcm(
                context = context.applicationContext,
                repository = repository,
                normalizedUserId = normalizedUserId,
            )
            Log.d(
                TAG,
                "FCM sync complete: tokenSaved=${result.tokenSaved}, topicSubscribed=${result.topicSubscribed}",
            )
        }
    }

    fun sendTestNotification(
        onDeliverLocal: (title: String, body: String, notificationId: String) -> Boolean,
    ) {
        if (!isAdmin.value || _isSendingTestNotification.value) return
        val title = "Test Notification · Govt Urdu HSS"
        val body = "Push alerts are active for all signed-in staff (${NotificationHelper.STAFF_FCM_TOPIC})."
        viewModelScope.launch {
            _isSendingTestNotification.value = true
            try {
                var queuedId = ""
                var queueError: String? = null
                repository.enqueueNotification(
                    title = title,
                    body = body,
                    type = "TEST",
                    topic = NotificationHelper.STAFF_FCM_TOPIC,
                )
                    .onSuccess { id ->
                        queuedId = id
                        repository.markNotificationSeen(id)
                    }
                    .onFailure { err ->
                        queueError = err.localizedMessage
                    }

                val shownLocally = onDeliverLocal(
                    title,
                    body,
                    queuedId.ifBlank { "test_${System.currentTimeMillis()}" },
                )

                val message = when {
                    queuedId.isNotBlank() && shownLocally -> "Test notification sent & queued for all staff"
                    queuedId.isNotBlank() -> "Test notification queued for all staff (enable notifications to see banner)"
                    shownLocally -> "Local test alert shown (publish firestore.rules to queue for all staff)"
                    else -> queueError ?: "Enable notification permission to test alerts"
                }
                _snackbarEvents.emit(SnackbarMessage.Info(message))
            } finally {
                _isSendingTestNotification.value = false
            }
        }
    }

    fun deleteProxyNotice(notice: ProxyNoticeEntity) {
        viewModelScope.launch {
            repository.deleteProxyNotice(notice)
                .onSuccess {
                    _snackbarEvents.emit(
                        SnackbarMessage.UndoNoticeDelete("Removed Period ${notice.periodRoman} notice", notice)
                    )
                }
                .onFailure {
                    _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to remove proxy notice"))
                }
        }
    }

    fun restoreProxyNotice(notice: ProxyNoticeEntity) {
        viewModelScope.launch { repository.saveProxyNotice(notice.copy(id = "")) }
    }

    fun loadSampleSemester() {
        viewModelScope.launch {
            repository.loadSampleSemester()
                .onSuccess { _snackbarEvents.emit(SnackbarMessage.Info("Sample school data loaded")) }
                .onFailure { _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to load sample data")) }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
                .onSuccess {
                    _selectedCourseDetailId.value = null
                    _snackbarEvents.emit(SnackbarMessage.Info("All shared data cleared"))
                }
                .onFailure { _snackbarEvents.emit(SnackbarMessage.Info(it.localizedMessage ?: "Failed to clear data")) }
        }
    }

    companion object {
        private const val TAG = "ScholarlyVM"
        private const val STOP_TIMEOUT_MS = 5_000L
    }

    class Factory(
        private val repository: ScholarlyRepository,
        private val currentUserId: String,
        private val currentUserEmail: String,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ScholarlyViewModel::class.java)) {
                return ScholarlyViewModel(repository, currentUserId, currentUserEmail) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
