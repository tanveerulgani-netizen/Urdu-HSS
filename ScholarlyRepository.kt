package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ScholarlyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val prefs: SharedPreferences? = null,
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    fun getLocallyArchivedStaffIds(): Set<String> {
        val stored = prefs?.getStringSet(KEY_ARCHIVED_STAFF_IDS, emptySet()).orEmpty()
        return stored.mapNotNullTo(mutableSetOf()) { it.trim().lowercase().takeIf(String::isNotEmpty) }
    }

    private fun markStaffLocallyArchived(keys: Collection<String>) {
        val editor = prefs?.edit() ?: return
        val updated = getLocallyArchivedStaffIds().toMutableSet()
        keys.forEach { raw ->
            val normalized = raw.trim().lowercase()
            if (normalized.isNotEmpty()) updated.add(normalized)
        }
        editor.putStringSet(KEY_ARCHIVED_STAFF_IDS, updated).apply()
    }

    private fun unmarkStaffLocallyArchived(keys: Collection<String>) {
        val editor = prefs?.edit() ?: return
        val current = getLocallyArchivedStaffIds().toMutableSet()
        var changed = false
        keys.forEach { raw ->
            val normalized = raw.trim().lowercase()
            if (normalized.isNotEmpty() && current.remove(normalized)) changed = true
        }
        if (changed) {
            editor.putStringSet(KEY_ARCHIVED_STAFF_IDS, current).apply()
        }
    }

    fun isTimetableCleared(): Boolean =
        prefs?.getBoolean(KEY_TIMETABLE_CLEARED, false) == true

    private fun setTimetableCleared(cleared: Boolean) {
        prefs?.edit()?.putBoolean(KEY_TIMETABLE_CLEARED, cleared)?.apply()
    }

    private fun resolveStaffProfileDocId(person: DirectoryPersonEntity): String {
        val candidate = person.userId.trim()
            .ifBlank { person.identifier.trim() }
            .ifBlank { person.id.removePrefix("staff_").trim() }
            .lowercase()
        return candidate
    }

    private fun staffArchiveKeys(person: DirectoryPersonEntity, profileDocId: String = resolveStaffProfileDocId(person)): Set<String> =
        buildSet {
            add(person.id)
            add(person.identifier)
            add(person.userId)
            if (profileDocId.isNotEmpty()) {
                add(profileDocId)
                add("staff_$profileDocId")
            }
        }.mapNotNullTo(mutableSetOf()) { it.trim().lowercase().takeIf(String::isNotEmpty) }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with your Unique ID before accessing the portal.")

    private fun logStreamErrorIfActive(error: Throwable, expectedUid: String?, path: String, op: OperationType) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    /**
     * Grants Admin write permissions when any of the following holds:
     * 1. Teacher ID matches PRIMARY_ADMIN_TEACHER_ID (tanveerulgani -> tanveerulgani@urduhss.local, case-insensitive) or PRIMARY_ADMIN_UID.
     * 2. /users/{uid} exists with field role == "admin".
     * 3. /admins/{uid} exists.
     */
    fun observeIsAdmin(uid: String, authEmail: String = ""): Flow<Boolean> {
        if (isConfiguredPrimaryAdmin(uid, authEmail)) {
            return flowOf(true)
        }
        val userDocPath = "users/$uid"
        val isUsersAdminFlow = db.collection("users").document(uid)
            .snapshots()
            .map { snapshot ->
                snapshot.exists() &&
                    snapshot.getString("role")?.equals("admin", ignoreCase = true) == true
            }
            .catch { error -> logStreamErrorIfActive(error, uid, userDocPath, OperationType.GET) }

        val adminDocPath = "admins/$uid"
        val isAdminsMarkerFlow = db.collection("admins").document(uid)
            .snapshots()
            .map { snapshot -> snapshot.exists() }
            .catch { error -> logStreamErrorIfActive(error, uid, adminDocPath, OperationType.GET) }

        return combine(isUsersAdminFlow, isAdminsMarkerFlow) { fromUsers, fromAdmins ->
            fromUsers || fromAdmins
        }
    }

    // --- Shared Data Observations (All Signed-In School Accounts) ---
    fun observeCourses(currentUid: String): Flow<List<CourseEntity>> {
        val path = "courses"
        return db.collection("courses")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CourseEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.name.lowercase() }
            }
            .catch { error -> logStreamErrorIfActive(error, currentUid, path, OperationType.LIST) }
    }

    fun observeHomeworks(currentUid: String): Flow<List<HomeworkEntity>> {
        val path = "homeworks"
        return db.collection("homeworks")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(HomeworkEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy({ it.completed }, { it.dueDateEpochDay }, { it.dueTimeMinutes }))
            }
            .catch { error -> logStreamErrorIfActive(error, currentUid, path, OperationType.LIST) }
    }

    fun observeGrades(currentUid: String): Flow<List<GradeEntity>> {
        val path = "grades"
        return db.collection("grades")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(GradeEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<GradeEntity> { it.dateEpochDay }.thenByDescending { it.id })
            }
            .catch { error -> logStreamErrorIfActive(error, currentUid, path, OperationType.LIST) }
    }

    fun observeScheduleEntries(currentUid: String): Flow<List<ScheduleEntryEntity>> {
        val path = "schedule_entries"
        return db.collection("schedule_entries")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ScheduleEntryEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filterNot { DateTimeUtils.isSunday(it.dayOfWeek) }
                    .sortedWith(compareBy({ it.dayOfWeek }, { it.startMinutes }))
            }
            .catch { error -> logStreamErrorIfActive(error, currentUid, path, OperationType.LIST) }
    }

    fun observeDirectoryPeople(currentUid: String): Flow<List<DirectoryPersonEntity>> {
        val path = "directory_people"
        return db.collection("directory_people")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(DirectoryPersonEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy({ it.roleType != DirectoryRole.STAFF.name }, { it.name.lowercase() }))
            }
            .catch { error -> logStreamErrorIfActive(error, currentUid, path, OperationType.LIST) }
    }

    fun observeSchoolEvents(currentUid: String): Flow<List<SchoolEventEntity>> {
        val path = "school_events"
        return db.collection("school_events")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SchoolEventEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(SCHOOL_EVENT_CHRONOLOGICAL_COMPARATOR)
            }
            .catch { error -> logStreamErrorIfActive(error, currentUid, path, OperationType.LIST) }
    }

    fun observeProxyNotices(currentUid: String): Flow<List<ProxyNoticeEntity>> {
        val path = "proxy_notices"
        return db.collection("proxy_notices")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ProxyNoticeEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy({ it.dateEpochDay }, { proxyPeriodRank(it.periodRoman) }, { it.id }))
            }
            .catch { error -> logStreamErrorIfActive(error, currentUid, path, OperationType.LIST) }
    }

    private fun parseTeacherProfileSnapshot(snapshot: DocumentSnapshot): TeacherProfileEntity? {
        if (!snapshot.exists()) return null
        val resolvedName = sequenceOf(
            snapshot.getString("name"),
            snapshot.getString("displayName"),
            snapshot.getString("fullName"),
        )
            .mapNotNull { it?.trim() }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()
        val resolvedWelcome = sequenceOf(
            snapshot.getString("welcomeText"),
            snapshot.getString("welcomeMessage"),
        )
            .mapNotNull { it?.trim() }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()
        val resolvedDesignation = snapshot.getString("designation")?.trim().orEmpty()
        val resolvedPanel = snapshot.getString("panel")?.trim().orEmpty()
        val rawSubjects = sequenceOf("subjectsTaught", "subjects", "subject", "subjectOrSection")
            .mapNotNull { key ->
                when (val raw = snapshot.get(key)) {
                    is String -> raw.trim().takeIf { it.isNotEmpty() }
                    is List<*> -> raw.mapNotNull { (it as? String)?.trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString(", ")
                        .takeIf { it.isNotEmpty() }
                    else -> null
                }
            }
            .firstOrNull()
            .orEmpty()
        val resolvedPhone = sequenceOf(
            snapshot.getString("mobile"),
            snapshot.getString("phone"),
        )
            .mapNotNull { it?.trim() }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()
        return TeacherProfileEntity(
            id = snapshot.id,
            name = resolvedName,
            displayName = snapshot.getString("displayName")?.trim().orEmpty(),
            welcomeText = resolvedWelcome,
            designation = resolvedDesignation,
            subjectsTaught = rawSubjects,
            panel = resolvedPanel,
            phone = resolvedPhone,
            mobile = resolvedPhone,
            userId = snapshot.getString("userId")?.trim().orEmpty(),
            email = snapshot.getString("email")?.trim().orEmpty(),
            createdBy = snapshot.getString("createdBy")?.trim().orEmpty(),
        )
    }

    /**
     * Observes `teacher_profiles/{normalizedUserId}` in real time for the personalized Home banner.
     * Emits null (rather than failing the whole Home stream) if the doc does not exist,
     * the User ID is not a valid Firestore document ID, or access is denied.
     */
    fun observeTeacherProfile(
        currentUid: String,
        normalizedUserId: String,
    ): Flow<TeacherProfileEntity?> {
        val docId = normalizedUserId.trim().lowercase()
        if (docId.isEmpty() || !VALID_PROFILE_ID_REGEX.matches(docId)) {
            return flowOf(null)
        }
        val path = "teacher_profiles/$docId"
        return db.collection("teacher_profiles")
            .document(docId)
            .snapshots()
            .map { snapshot -> parseTeacherProfileSnapshot(snapshot) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                    firestoreError?.code == FirebaseFirestoreException.Code.UNAVAILABLE
                ) {
                    Log.w("ScholarlyRepo", "Profile stream unavailable for $path (${firestoreError.code}); using roster fallback.")
                } else {
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == currentUid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                }
                emit(null)
            }
    }

    /**
     * Fetches `teacher_profiles/{normalizedUserId}` directly from the Firestore server
     * so stale local cache entries never override the signed-in user's live profile.
     * Returns null gracefully if offline, missing, or denied.
     */
    suspend fun fetchTeacherProfileFromServer(
        currentUid: String,
        normalizedUserId: String,
    ): TeacherProfileEntity? {
        val docId = normalizedUserId.trim().lowercase()
        if (docId.isEmpty() || !VALID_PROFILE_ID_REGEX.matches(docId)) {
            return null
        }
        val path = "teacher_profiles/$docId"
        return try {
            val snapshot = db.collection("teacher_profiles")
                .document(docId)
                .get(Source.SERVER)
                .await()
            parseTeacherProfileSnapshot(snapshot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val firestoreError = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                firestoreError?.code == FirebaseFirestoreException.Code.UNAVAILABLE
            ) {
                Log.w("ScholarlyRepo", "Server profile read unavailable for $path (${firestoreError.code}); using roster fallback.")
            } else if (auth.currentUser?.uid == currentUid) {
                handleFirestoreError(e, OperationType.GET, path)
            }
            null
        }
    }

    /**
     * Imports and syncs the school's teacher roster into both `teacher_profiles/{userId}`
     * and `directory_people` (Admin only). Existing `welcomeText` values and original
     * `createdBy`/`createdAt` metadata are preserved on updates.
     *
     * When [forceRefresh] is true (manual Admin "Re-sync Profiles"), stale cached reads are
     * bypassed via `Source.SERVER` and CSV metadata overwrites mismatched Firestore values
     * without ever wiping custom `welcomeText` or `welcomeMessage`.
     *
     * Returns the count of profile/directory records created, updated, or cleaned up.
     */
    suspend fun syncTeacherRoster(
        roster: List<TeacherRosterEntry> = SCHOOL_TEACHER_ROSTER,
        forceRefresh: Boolean = false,
    ): Result<Int> {
        var currentPath = "directory_people"
        var currentOp = OperationType.LIST
        return try {
            val uid = requireUserId()
            val profilesCollection = db.collection("teacher_profiles")
            val directoryCollection = db.collection("directory_people")

            fun isPermissionDeniedError(error: Throwable): Boolean {
                val fsError = generateSequence<Throwable>(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                return fsError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            }

            fun readStringSafe(doc: DocumentSnapshot, field: String): String =
                when (val raw = doc.get(field)) {
                    is String -> raw.trim()
                    is Number -> raw.toString().trim()
                    else -> ""
                }

            suspend fun getDocFresh(ref: com.google.firebase.firestore.DocumentReference): DocumentSnapshot {
                currentPath = ref.path
                currentOp = OperationType.GET
                return try {
                    ref.get(Source.SERVER).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (isPermissionDeniedError(e)) throw e
                    ref.get().await()
                }
            }

            val existingDirectoryDocs = try {
                directoryCollection.get(Source.SERVER).await().documents
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isPermissionDeniedError(e)) throw e
                directoryCollection.get().await().documents
            }

            var changedCount = 0

            // Clean up any legacy sample placeholder that mapped "Mr. Rashid Mahmood" to tanveerulgani
            val cleanedDirectoryDocs = existingDirectoryDocs.filter { doc ->
                val docName = readStringSafe(doc, "name")
                val docIdentifier = readStringSafe(doc, "identifier")
                val isLeakedSample = docName.equals(LEGACY_SAMPLE_TEACHER_NAME, ignoreCase = true) &&
                    docIdentifier.equals(PRIMARY_ADMIN_TEACHER_ID, ignoreCase = true)
                if (isLeakedSample) {
                    currentPath = doc.reference.path
                    currentOp = OperationType.DELETE
                    doc.reference.delete().await()
                    changedCount++
                    false
                } else {
                    true
                }
            }

            val archivedKeys = getLocallyArchivedStaffIds().toMutableSet()
            cleanedDirectoryDocs.forEach { doc ->
                if (doc.get("archived") == true) {
                    archivedKeys.add(doc.id.trim().lowercase())
                    archivedKeys.add(doc.id.removePrefix("staff_").trim().lowercase())
                    readStringSafe(doc, "identifier").lowercase().takeIf { it.isNotEmpty() }?.let(archivedKeys::add)
                    readStringSafe(doc, "userId").lowercase().takeIf { it.isNotEmpty() }?.let(archivedKeys::add)
                }
            }

            val existingDirectoryByIdentifier = cleanedDirectoryDocs.associateBy { doc ->
                readStringSafe(doc, "identifier").lowercase()
            }.filterKeys { it.isNotEmpty() }

            for (entry in roster) {
                val docId = entry.userId.trim().lowercase()
                if (docId.isEmpty() || !VALID_PROFILE_ID_REGEX.matches(docId)) continue
                val isArchived = docId in archivedKeys ||
                    "staff_$docId" in archivedKeys ||
                    entry.rawUniqueId.trim().lowercase() in archivedKeys
                if (isArchived) continue

                // 1) Sync teacher_profiles/{userId}
                val profileRef = profilesCollection.document(docId)
                val existingProfile = getDocFresh(profileRef)
                val targetMobile = entry.mobile.trim().take(32)
                if (!existingProfile.exists()) {
                    val createPayload = mutableMapOf<String, Any>(
                        "name" to entry.name.trim().take(120),
                        "displayName" to entry.name.trim().take(120),
                        "designation" to entry.designation.trim().take(120),
                        "panel" to entry.panel.trim().take(100),
                        "userId" to docId.take(80),
                        "email" to entry.email.trim().lowercase().take(160),
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    if (entry.subjectsTaught.isNotBlank()) {
                        createPayload["subjectsTaught"] = entry.subjectsTaught.trim().take(240)
                    }
                    if (targetMobile.isNotEmpty()) {
                        createPayload["phone"] = targetMobile
                        createPayload["mobile"] = targetMobile
                    }
                    currentPath = profileRef.path
                    currentOp = OperationType.CREATE
                    profileRef.set(createPayload).await()
                    changedCount++
                } else {
                    val existingName = readStringSafe(existingProfile, "name")
                    val existingDisplayName = readStringSafe(existingProfile, "displayName")
                    val existingDesignation = readStringSafe(existingProfile, "designation")
                    val existingPanel = readStringSafe(existingProfile, "panel")
                    val existingPhone = readStringSafe(existingProfile, "phone")
                    val existingMobile = readStringSafe(existingProfile, "mobile")
                    val existingSubjectsRaw = existingProfile.get("subjectsTaught")
                    val existingSubjectsText = when (existingSubjectsRaw) {
                        is String -> existingSubjectsRaw.trim()
                        is List<*> -> existingSubjectsRaw.mapNotNull { (it as? String)?.trim() }
                            .filter { it.isNotEmpty() }
                            .joinToString(", ")
                        else -> ""
                    }
                    val existingEmail = readStringSafe(existingProfile, "email")
                    val existingUserIdField = readStringSafe(existingProfile, "userId")

                    val targetName = entry.name.trim().take(120)
                    val targetDesignation = entry.designation.trim().take(120)
                    val targetPanel = entry.panel.trim().take(100)
                    val targetSubjects = entry.subjectsTaught.trim().take(240)
                    val targetEmail = entry.email.trim().lowercase().take(160)

                    val updates = mutableMapOf<String, Any>()
                    if (existingName != targetName || (forceRefresh && existingDisplayName != targetName)) {
                        updates["name"] = targetName
                        updates["displayName"] = targetName
                    }
                    if (existingDesignation != targetDesignation) {
                        updates["designation"] = targetDesignation
                    }
                    if (existingPanel != targetPanel) {
                        updates["panel"] = targetPanel
                    }
                    if (targetSubjects.isNotEmpty() && (existingSubjectsText.isEmpty() || (forceRefresh && existingSubjectsText != targetSubjects))) {
                        updates["subjectsTaught"] = targetSubjects
                    }
                    if (targetMobile.isNotEmpty() && (existingPhone != targetMobile || existingMobile != targetMobile)) {
                        updates["phone"] = targetMobile
                        updates["mobile"] = targetMobile
                    }
                    if (existingUserIdField.isEmpty() || (forceRefresh && !existingUserIdField.equals(docId, ignoreCase = true))) {
                        updates["userId"] = docId.take(80)
                    }
                    if (existingEmail.isEmpty() || (forceRefresh && !existingEmail.equals(targetEmail, ignoreCase = true))) {
                        updates["email"] = targetEmail
                    }

                    // Never touch welcomeText, welcomeMessage, or tanveerulgani Admin data.
                    if (updates.isNotEmpty()) {
                        updates["updatedAt"] = FieldValue.serverTimestamp()
                        currentPath = profileRef.path
                        currentOp = OperationType.UPDATE
                        profileRef.update(updates).await()
                        changedCount++
                    }
                }

                // 2) Keep directory_people in sync without creating duplicates
                val subjectOrPanel = entry.subjectsTaught.trim().ifBlank { entry.panel.trim() }.take(100)
                val contactPanel = if (entry.subjectsTaught.isNotBlank()) entry.panel.trim().take(120) else ""
                val matchedDirDoc = existingDirectoryByIdentifier[docId]
                if (matchedDirDoc != null) {
                    val curName = readStringSafe(matchedDirDoc, "name")
                    val curDesignation = readStringSafe(matchedDirDoc, "designationOrClass")
                    val curSubject = readStringSafe(matchedDirDoc, "subjectOrSection")
                    val curContact = readStringSafe(matchedDirDoc, "contact")
                    val curPhone = readStringSafe(matchedDirDoc, "phone")
                    val curMobile = readStringSafe(matchedDirDoc, "mobile")
                    val phoneNeedsUpdate = targetMobile.isNotEmpty() && (curPhone != targetMobile || curMobile != targetMobile)
                    val needsUpdate = curName != entry.name.trim() ||
                        curDesignation != entry.designation.trim() ||
                        curSubject != subjectOrPanel ||
                        phoneNeedsUpdate ||
                        (contactPanel.isNotEmpty() && (curContact.isEmpty() || (forceRefresh && curContact != contactPanel)))
                    if (needsUpdate) {
                        val dirUpdates = mutableMapOf<String, Any>(
                            "name" to entry.name.trim().take(120),
                            "roleType" to DirectoryRole.STAFF.name,
                            "designationOrClass" to entry.designation.trim().take(100),
                            "identifier" to entry.rawUniqueId.trim().take(40),
                            "subjectOrSection" to subjectOrPanel,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                        if (contactPanel.isNotEmpty() && (curContact.isEmpty() || (forceRefresh && curContact != contactPanel))) {
                            dirUpdates["contact"] = contactPanel
                        }
                        if (phoneNeedsUpdate) {
                            dirUpdates["phone"] = targetMobile
                            dirUpdates["mobile"] = targetMobile
                        }
                        currentPath = matchedDirDoc.reference.path
                        currentOp = OperationType.UPDATE
                        matchedDirDoc.reference.update(dirUpdates).await()
                        changedCount++
                    }
                } else {
                    val deterministicRef = directoryCollection.document("staff_$docId")
                    val existingDet = getDocFresh(deterministicRef)
                    if (!existingDet.exists()) {
                        val createDirPayload = mutableMapOf<String, Any>(
                            "name" to entry.name.trim().take(120),
                            "roleType" to DirectoryRole.STAFF.name,
                            "designationOrClass" to entry.designation.trim().take(100),
                            "identifier" to entry.rawUniqueId.trim().take(40),
                            "subjectOrSection" to subjectOrPanel,
                            "contact" to contactPanel,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                        if (targetMobile.isNotEmpty()) {
                            createDirPayload["phone"] = targetMobile
                            createDirPayload["mobile"] = targetMobile
                        }
                        currentPath = deterministicRef.path
                        currentOp = OperationType.CREATE
                        deterministicRef.set(createDirPayload).await()
                        changedCount++
                    } else {
                        val detPhone = readStringSafe(existingDet, "phone")
                        val detMobile = readStringSafe(existingDet, "mobile")
                        val phoneNeedsUpdate = targetMobile.isNotEmpty() && (detPhone != targetMobile || detMobile != targetMobile)
                        if (forceRefresh || phoneNeedsUpdate) {
                            val detUpdates = mutableMapOf<String, Any>(
                                "name" to entry.name.trim().take(120),
                                "roleType" to DirectoryRole.STAFF.name,
                                "designationOrClass" to entry.designation.trim().take(100),
                                "identifier" to entry.rawUniqueId.trim().take(40),
                                "subjectOrSection" to subjectOrPanel,
                                "contact" to contactPanel,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                            if (targetMobile.isNotEmpty()) {
                                detUpdates["phone"] = targetMobile
                                detUpdates["mobile"] = targetMobile
                            }
                            currentPath = deterministicRef.path
                            currentOp = OperationType.UPDATE
                            deterministicRef.update(detUpdates).await()
                            changedCount++
                        }
                    }
                }
            }

            Result.success(changedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            val fsError = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            val detail = if (fsError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                "Permission denied (${currentOp.value}) on $currentPath"
            } else {
                e.localizedMessage ?: "Failed to sync on $currentPath"
            }
            Result.failure(Exception(detail, e))
        }
    }

    /**
     * Imports and syncs the official 2026-27 school timetable (66 class×period courses and
     * 372 Mon–Sat schedule_entries) into Firestore using atomic batches (Admin only).
     * Never modifies `teacher_profiles` (`welcomeText`), `directory_people`, `proxy_notices`,
     * or any custom non-`tt_` courses/entries created by the Admin.
     */
    suspend fun syncOfficialTimetable(
        slots: List<TimetableSeedSlot> = OFFICIAL_TIMETABLE_SLOTS,
        forceReplace: Boolean = false,
    ): Result<Int> {
        var currentPath = "courses"
        var currentOp = OperationType.LIST
        return try {
            val uid = requireUserId()
            if (isTimetableCleared() && !forceReplace) {
                return Result.success(0)
            }
            val coursesCol = db.collection("courses")
            val entriesCol = db.collection("schedule_entries")

            fun isPermissionDeniedError(error: Throwable): Boolean {
                val fsError = generateSequence<Throwable>(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                return fsError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            }

            val existingCourseIds = try {
                coursesCol.get(Source.SERVER).await().documents.mapTo(mutableSetOf()) { it.id }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isPermissionDeniedError(e)) throw e
                coursesCol.get().await().documents.mapTo(mutableSetOf()) { it.id }
            }

            currentPath = "schedule_entries"
            val existingEntryIds = try {
                entriesCol.get(Source.SERVER).await().documents.mapTo(mutableSetOf()) { it.id }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isPermissionDeniedError(e)) throw e
                entriesCol.get().await().documents.mapTo(mutableSetOf()) { it.id }
            }

            val missingCourses = slots.filter { it.courseId !in existingCourseIds }
            val missingEntries = slots.flatMap { slot ->
                slot.daysOfWeek.map { day -> slot to day }
            }.filter { (slot, day) -> "tt_s_${slot.key}_d$day" !in existingEntryIds }

            if (missingCourses.isEmpty() && missingEntries.isEmpty()) {
                return Result.success(0)
            }

            // 1) Commit courses FIRST so schedule_entries `exists(courses/...)` rule passes.
            currentPath = "courses"
            currentOp = OperationType.WRITE
            missingCourses.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { slot ->
                    val ref = coursesCol.document(slot.courseId)
                    batch.set(
                        ref,
                        mapOf(
                            "name" to slot.subject.trim().take(100),
                            "code" to slot.codeLabel.trim().take(24),
                            "teacher" to slot.teacherName.trim().take(100),
                            "room" to slot.roomLabel.trim().take(80),
                            "credits" to 1.0,
                            "targetGrade" to 100.0,
                            "colorHex" to slot.colorHex,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                batch.commit().await()
            }

            // 2) Commit schedule_entries SECOND, grouped by courseId so each batch touches at most
            //    10 unique courses (Firestore enforces a 20-doc get()/exists() limit per batch).
            currentPath = "schedule_entries"
            currentOp = OperationType.WRITE
            val entryBatches = missingEntries
                .groupBy { (slot, _) -> slot.courseId }
                .entries
                .chunked(10)
                .flatMap { courseGroups -> courseGroups.flatMap { it.value }.chunked(400) }
            entryBatches.forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (slot, day) ->
                    val ref = entriesCol.document("tt_s_${slot.key}_d$day")
                    batch.set(
                        ref,
                        mapOf(
                            "courseId" to slot.courseId,
                            "dayOfWeek" to day,
                            "startMinutes" to slot.startMinutes,
                            "endMinutes" to slot.endMinutes,
                            "room" to slot.roomLabel.trim().take(80),
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                batch.commit().await()
            }

            Result.success(missingCourses.size + missingEntries.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            val fsError = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            val detail = if (fsError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                "Permission denied (${currentOp.value}) on $currentPath"
            } else {
                e.localizedMessage ?: "Failed to sync $currentPath"
            }
            Result.failure(Exception(detail, e))
        }
    }

    private companion object {
        val VALID_PROFILE_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
        const val PREFS_NAME = "scholarly_prefs"
        const val KEY_ARCHIVED_STAFF_IDS = "archived_staff_ids"
        const val KEY_TIMETABLE_CLEARED = "timetable_cleared"
        const val KEY_SEEN_NOTIFICATION_IDS = "seen_notification_ids"
        const val MAX_FCM_TOKENS_PER_PROFILE = 20
        const val MAX_SEEN_NOTIFICATION_IDS = 60
    }

    // --- Course / Subject CRUD (Configured Admin UID Only) ---
    suspend fun saveCourse(course: CourseEntity): Result<String> {
        var path = "courses"
        return try {
            val uid = requireUserId()
            val name = course.name.trim().take(100)
            val code = course.code.trim().take(24)
            require(name.isNotEmpty()) { "Subject name is required." }
            require(code.isNotEmpty()) { "Subject code is required." }
            val credits = course.credits.coerceIn(0.0, 20.0)
            val targetGrade = course.targetGrade.coerceIn(0.0, 100.0)

            val docRef = if (course.id.isBlank()) {
                db.collection("courses").document()
            } else {
                db.collection("courses").document(course.id)
            }
            path = docRef.path

            if (course.id.isBlank()) {
                val payload = mapOf(
                    "name" to name,
                    "code" to code,
                    "teacher" to course.teacher.trim().take(100),
                    "room" to course.room.trim().take(80),
                    "credits" to credits,
                    "targetGrade" to targetGrade,
                    "colorHex" to course.colorHex,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "name" to name,
                    "code" to code,
                    "teacher" to course.teacher.trim().take(100),
                    "room" to course.room.trim().take(80),
                    "credits" to credits,
                    "targetGrade" to targetGrade,
                    "colorHex" to course.colorHex,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (course.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCourse(course: CourseEntity): Result<Unit> {
        val path = "courses/${course.id}"
        return try {
            requireUserId()
            require(course.id.isNotBlank()) { "Subject ID is required." }

            val hwDocs = db.collection("homeworks").whereEqualTo("courseId", course.id).get().await().documents
            val gradeDocs = db.collection("grades").whereEqualTo("courseId", course.id).get().await().documents
            val schedDocs = db.collection("schedule_entries").whereEqualTo("courseId", course.id).get().await().documents

            val batch = db.batch()
            hwDocs.forEach { batch.delete(it.reference) }
            gradeDocs.forEach { batch.delete(it.reference) }
            schedDocs.forEach { batch.delete(it.reference) }
            batch.delete(db.collection("courses").document(course.id))
            batch.commit().await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Homework CRUD (Configured Admin UID Only) ---
    suspend fun saveHomework(homework: HomeworkEntity): Result<String> {
        var path = "homeworks"
        return try {
            val uid = requireUserId()
            val title = homework.title.trim().take(160)
            require(title.isNotEmpty()) { "Assignment title is required." }
            require(homework.courseId.isNotBlank()) { "Please select a subject." }
            val dueTime = homework.dueTimeMinutes.coerceIn(0, 1439)
            val dueDay = homework.dueDateEpochDay.coerceIn(0L, 100_000L)

            val docRef = if (homework.id.isBlank()) {
                db.collection("homeworks").document()
            } else {
                db.collection("homeworks").document(homework.id)
            }
            path = docRef.path

            if (homework.id.isBlank()) {
                val payload = mapOf(
                    "courseId" to homework.courseId,
                    "title" to title,
                    "notes" to homework.notes.trim().take(2000),
                    "dueDateEpochDay" to dueDay,
                    "dueTimeMinutes" to dueTime,
                    "priority" to HomeworkPriority.fromName(homework.priority).name,
                    "type" to HomeworkType.fromName(homework.type).name,
                    "completed" to homework.completed,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "courseId" to homework.courseId,
                    "title" to title,
                    "notes" to homework.notes.trim().take(2000),
                    "dueDateEpochDay" to dueDay,
                    "dueTimeMinutes" to dueTime,
                    "priority" to HomeworkPriority.fromName(homework.priority).name,
                    "type" to HomeworkType.fromName(homework.type).name,
                    "completed" to homework.completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (homework.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setHomeworkCompleted(id: String, completed: Boolean): Result<Unit> {
        val path = "homeworks/$id"
        return try {
            requireUserId()
            require(id.isNotBlank()) { "Homework ID is required." }
            db.collection("homeworks").document(id)
                .update(
                    mapOf(
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHomework(homework: HomeworkEntity): Result<Unit> {
        val path = "homeworks/${homework.id}"
        return try {
            requireUserId()
            require(homework.id.isNotBlank()) { "Homework ID is required." }
            db.collection("homeworks").document(homework.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Grade CRUD (Configured Admin UID Only) ---
    suspend fun saveGrade(grade: GradeEntity): Result<String> {
        var path = "grades"
        return try {
            val uid = requireUserId()
            val title = grade.title.trim().take(160)
            require(title.isNotEmpty()) { "Assessment title is required." }
            require(grade.courseId.isNotBlank()) { "Please select a subject." }
            val earned = grade.scoreEarned.coerceIn(0.0, 10_000.0)
            val total = grade.scoreTotal.coerceIn(0.01, 10_000.0)
            val weight = grade.weight.coerceIn(0.0, 100.0)
            val dateDay = grade.dateEpochDay.coerceIn(0L, 100_000L)

            val docRef = if (grade.id.isBlank()) {
                db.collection("grades").document()
            } else {
                db.collection("grades").document(grade.id)
            }
            path = docRef.path

            if (grade.id.isBlank()) {
                val payload = mapOf(
                    "courseId" to grade.courseId,
                    "title" to title,
                    "category" to GradeCategory.fromName(grade.category).name,
                    "scoreEarned" to earned,
                    "scoreTotal" to total,
                    "weight" to weight,
                    "dateEpochDay" to dateDay,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "courseId" to grade.courseId,
                    "title" to title,
                    "category" to GradeCategory.fromName(grade.category).name,
                    "scoreEarned" to earned,
                    "scoreTotal" to total,
                    "weight" to weight,
                    "dateEpochDay" to dateDay,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (grade.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGrade(grade: GradeEntity): Result<Unit> {
        val path = "grades/${grade.id}"
        return try {
            requireUserId()
            require(grade.id.isNotBlank()) { "Grade ID is required." }
            db.collection("grades").document(grade.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Schedule CRUD (Configured Admin UID Only) ---
    private suspend fun ensureCourseExistsForScheduleEntry(
        uid: String,
        preferredCourseId: String,
        subject: String,
        period: String,
        room: String,
        teacherName: String,
    ): String {
        val coursesCol = db.collection("courses")
        val candidateId = preferredCourseId.trim().takeIf { VALID_PROFILE_ID_REGEX.matches(it) }
        if (candidateId != null) {
            val existing = coursesCol.document(candidateId).get().await()
            if (existing.exists()) return candidateId
            val seedCourse = OFFICIAL_TIMETABLE_COURSES.firstOrNull { it.id == candidateId }
            val fallbackName = subject.ifBlank { seedCourse?.name.orEmpty() }.ifBlank { "Class" }.take(100)
            val fallbackCode = (if (period.isNotBlank()) "Period $period" else seedCourse?.code.orEmpty())
                .ifBlank { fallbackName.take(10).uppercase() }.take(24)
            coursesCol.document(candidateId).set(
                mapOf(
                    "name" to fallbackName,
                    "code" to fallbackCode,
                    "teacher" to teacherName.ifBlank { seedCourse?.teacher.orEmpty() }.take(100),
                    "room" to room.ifBlank { seedCourse?.room.orEmpty() }.take(80),
                    "credits" to (seedCourse?.credits ?: 1.0),
                    "targetGrade" to (seedCourse?.targetGrade ?: 100.0),
                    "colorHex" to (seedCourse?.colorHex ?: 0xFF1A365D),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            return candidateId
        }

        val cleanName = subject.ifBlank { "Class" }.take(100)
        val cleanCode = (if (period.isNotBlank()) "Period $period" else cleanName.take(10).uppercase()).take(24)
        val newCourseRef = coursesCol.document()
        newCourseRef.set(
            mapOf(
                "name" to cleanName,
                "code" to cleanCode,
                "teacher" to teacherName.take(100),
                "room" to room.take(80),
                "credits" to 1.0,
                "targetGrade" to 100.0,
                "colorHex" to 0xFF1A365D,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        return newCourseRef.id
    }

    suspend fun saveScheduleEntry(entry: ScheduleEntryEntity): Result<String> {
        var path = "schedule_entries"
        return try {
            val uid = requireUserId()
            val cleanedSubject = entry.subject.trim().take(100)
            val cleanedPeriod = entry.period.trim().take(24)
            val cleanedClass = entry.className.trim().take(60)
            val cleanedSection = entry.section.trim().take(60)
            val cleanedTeacherName = entry.teacherName.trim().take(120)
            val cleanedTeacherId = entry.teacherId.trim().take(80)
            val cleanedRoom = formatTimetableClassSection(cleanedClass, cleanedSection)
                .ifBlank { entry.room.trim() }
                .take(80)

            require(entry.courseId.isNotBlank() || cleanedSubject.isNotBlank()) {
                "Please select or enter a subject."
            }

            val day = entry.dayOfWeek.coerceIn(1, 7)
            val start = entry.startMinutes.coerceIn(0, 1438)
            val end = entry.endMinutes.coerceIn(start + 1, 1439)

            val resolvedCourseId = ensureCourseExistsForScheduleEntry(
                uid = uid,
                preferredCourseId = entry.courseId,
                subject = cleanedSubject,
                period = cleanedPeriod,
                room = cleanedRoom,
                teacherName = cleanedTeacherName,
            )

            val docRef = if (entry.id.isBlank()) {
                db.collection("schedule_entries").document()
            } else {
                db.collection("schedule_entries").document(entry.id)
            }
            path = docRef.path

            val shouldSet = entry.id.isBlank() || !docRef.get().await().exists()
            if (shouldSet) {
                val payload = mapOf(
                    "courseId" to resolvedCourseId,
                    "dayOfWeek" to day,
                    "startMinutes" to start,
                    "endMinutes" to end,
                    "room" to cleanedRoom,
                    "subject" to cleanedSubject,
                    "period" to cleanedPeriod,
                    "className" to cleanedClass,
                    "section" to cleanedSection,
                    "teacherName" to cleanedTeacherName,
                    "teacherId" to cleanedTeacherId,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "courseId" to resolvedCourseId,
                    "dayOfWeek" to day,
                    "startMinutes" to start,
                    "endMinutes" to end,
                    "room" to cleanedRoom,
                    "subject" to cleanedSubject,
                    "period" to cleanedPeriod,
                    "className" to cleanedClass,
                    "section" to cleanedSection,
                    "teacherName" to cleanedTeacherName,
                    "teacherId" to cleanedTeacherId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(payload).await()
            }
            setTimetableCleared(false)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (entry.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveScheduleEntriesForDays(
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
    ): Result<Unit> {
        return try {
            requireUserId()
            daysOfWeek.sorted().forEach { day ->
                val result = saveScheduleEntry(
                    ScheduleEntryEntity(
                        courseId = courseId,
                        dayOfWeek = day,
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
                )
                if (result.isFailure) return result.map { }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "schedule_entries")
            Result.failure(e)
        }
    }

    suspend fun clearTimetable(): Result<Int> {
        return try {
            requireUserId()
            setTimetableCleared(true)
            val docs = db.collection("schedule_entries").get().await().documents
            docs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(docs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "schedule_entries")
            Result.failure(e)
        }
    }

    suspend fun replaceTimetableWithDefault(): Result<Int> {
        return try {
            requireUserId()
            val docs = db.collection("schedule_entries").get().await().documents
            docs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            setTimetableCleared(false)
            syncOfficialTimetable(forceReplace = true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "schedule_entries")
            Result.failure(e)
        }
    }

    suspend fun deleteScheduleEntry(entry: ScheduleEntryEntity): Result<Unit> {
        val path = "schedule_entries/${entry.id}"
        return try {
            requireUserId()
            require(entry.id.isNotBlank()) { "Schedule entry ID is required." }
            db.collection("schedule_entries").document(entry.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllData(): Result<Unit> {
        return try {
            requireUserId()
            for (collection in listOf("homeworks", "grades", "schedule_entries", "courses", "directory_people", "school_events", "proxy_notices")) {
                val docs = db.collection(collection).get().await().documents
                docs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "courses")
            Result.failure(e)
        }
    }

    suspend fun loadSampleSemester(): Result<Unit> {
        return try {
            requireUserId()
            val today = DateTimeUtils.todayEpochDay()

            val urduId = saveCourse(CourseEntity(name = "Urdu Literature", code = "URDU 101", teacher = "Mr. Rashid Mahmood", room = "Hall A-1", credits = 4.0, targetGrade = 92.0, colorHex = 0xFF1A365D)).getOrThrow()
            val mathId = saveCourse(CourseEntity(name = "Mathematics", code = "MATH 102", teacher = "Mrs. Farah Siddiqui", room = "Room 204", credits = 4.0, targetGrade = 90.0, colorHex = 0xFFB47A1E)).getOrThrow()
            val physId = saveCourse(CourseEntity(name = "Physics", code = "PHYS 103", teacher = "Mr. Imran Qureshi", room = "Science Lab 1", credits = 4.0, targetGrade = 88.0, colorHex = 0xFF8B2635)).getOrThrow()
            val chemId = saveCourse(CourseEntity(name = "Chemistry", code = "CHEM 104", teacher = "Ms. Nadia Hussain", room = "Lab B-2", credits = 3.0, targetGrade = 88.0, colorHex = 0xFF2C5F8A)).getOrThrow()
            val engId = saveCourse(CourseEntity(name = "English", code = "ENG 105", teacher = "Mr. Tariq Ansari", room = "Room 108", credits = 3.0, targetGrade = 90.0, colorHex = 0xFF5B4A7D)).getOrThrow()

            saveScheduleEntriesForDays(urduId, setOf(1, 3, 5), 8 * 60 + 30, 9 * 60 + 30, "Hall A-1")
            saveScheduleEntriesForDays(mathId, setOf(1, 3, 5), 9 * 60 + 45, 10 * 60 + 45, "Room 204")
            saveScheduleEntriesForDays(physId, setOf(2, 4), 8 * 60 + 30, 9 * 60 + 45, "Science Lab 1")
            saveScheduleEntriesForDays(chemId, setOf(2, 4), 10 * 60, 11 * 60 + 15, "Lab B-2")
            saveScheduleEntriesForDays(engId, setOf(1, 2, 4), 11 * 60 + 30, 12 * 60 + 30, "Room 108")
            saveScheduleEntry(ScheduleEntryEntity(courseId = physId, dayOfWeek = 6, startMinutes = 9 * 60, endMinutes = 10 * 60 + 15, room = "Science Lab 1"))

            saveHomework(HomeworkEntity(courseId = urduId, title = "Ghazal Summary & Tashreeh", notes = "Write explanation of stanzas 1–4 in your notebook.", dueDateEpochDay = today, dueTimeMinutes = 17 * 60, priority = HomeworkPriority.HIGH.name, type = HomeworkType.HOMEWORK.name))
            saveHomework(HomeworkEntity(courseId = mathId, title = "Trigonometry Exercise 4.2", notes = "Solve questions 1–12 and show complete steps.", dueDateEpochDay = today + 1, dueTimeMinutes = 23 * 60 + 59, priority = HomeworkPriority.HIGH.name, type = HomeworkType.HOMEWORK.name))
            saveHomework(HomeworkEntity(courseId = physId, title = "Ohm's Law Lab Record", notes = "Complete circuit diagram and observation table.", dueDateEpochDay = today + 2, dueTimeMinutes = 10 * 60, priority = HomeworkPriority.MEDIUM.name, type = HomeworkType.PROJECT.name))
            saveHomework(HomeworkEntity(courseId = chemId, title = "Periodic Trends Quiz", notes = "Review Chapter 3 ionization energy & electronegativity.", dueDateEpochDay = today + 3, dueTimeMinutes = 10 * 60, priority = HomeworkPriority.MEDIUM.name, type = HomeworkType.QUIZ.name))
            saveHomework(HomeworkEntity(courseId = engId, title = "Essay Draft: Value of Libraries", notes = "500 words structured with introduction and conclusion.", dueDateEpochDay = today + 5, dueTimeMinutes = 12 * 60, priority = HomeworkPriority.LOW.name, type = HomeworkType.HOMEWORK.name))

            saveGrade(GradeEntity(courseId = urduId, title = "Unit Test 1", category = GradeCategory.EXAM.name, scoreEarned = 46.0, scoreTotal = 50.0, weight = 30.0, dateEpochDay = today - 12))
            saveGrade(GradeEntity(courseId = mathId, title = "Algebra Midterm", category = GradeCategory.EXAM.name, scoreEarned = 88.0, scoreTotal = 100.0, weight = 35.0, dateEpochDay = today - 9))
            saveGrade(GradeEntity(courseId = physId, title = "Kinematics Practical", category = GradeCategory.LAB.name, scoreEarned = 18.5, scoreTotal = 20.0, weight = 20.0, dateEpochDay = today - 6))
            saveGrade(GradeEntity(courseId = chemId, title = "Stoichiometry Quiz", category = GradeCategory.QUIZ.name, scoreEarned = 17.0, scoreTotal = 20.0, weight = 15.0, dateEpochDay = today - 4))
            saveGrade(GradeEntity(courseId = engId, title = "Comprehension Test", category = GradeCategory.EXAM.name, scoreEarned = 91.0, scoreTotal = 100.0, weight = 30.0, dateEpochDay = today - 2))

            saveDirectoryPerson(DirectoryPersonEntity(name = "Mr. Rashid Mahmood", roleType = DirectoryRole.STAFF.name, designationOrClass = "Sample Urdu Lecturer", identifier = "SAMPLE01", subjectOrSection = "Urdu Literature", contact = "Office Block A"))
            saveDirectoryPerson(DirectoryPersonEntity(name = "Mrs. Farah Siddiqui", roleType = DirectoryRole.STAFF.name, designationOrClass = "Senior Mathematics Teacher", identifier = "MT4210", subjectOrSection = "Mathematics", contact = "Staff Room 1"))
            saveDirectoryPerson(DirectoryPersonEntity(name = "Mr. Imran Qureshi", roleType = DirectoryRole.STAFF.name, designationOrClass = "Physics Lecturer", identifier = "PH3189", subjectOrSection = "Physics", contact = "Science Lab 1"))
            saveDirectoryPerson(DirectoryPersonEntity(name = "Ayaan Ahmed", roleType = DirectoryRole.STUDENT.name, designationOrClass = "Class XII", identifier = "STU-101", subjectOrSection = "Section A · Science"))
            saveDirectoryPerson(DirectoryPersonEntity(name = "Zoya Fatima", roleType = DirectoryRole.STUDENT.name, designationOrClass = "Class XI", identifier = "STU-114", subjectOrSection = "Section B · Humanities"))

            saveSchoolEvent(SchoolEventEntity(title = "Annual Urdu Mushaira & Cultural Day", description = "Recitations, debate, and prize distribution in the main auditorium.", category = EventCategory.EVENT.name, dateEpochDay = today + 3, timeMinutes = 11 * 60, location = "Main Auditorium"))
            saveSchoolEvent(SchoolEventEntity(title = "Parent-Teacher Meeting", description = "Term progress discussion with subject teachers.", category = EventCategory.MEETING.name, dateEpochDay = today + 7, timeMinutes = 10 * 60 + 30, location = "Campus Halls A & B"))
            saveSchoolEvent(SchoolEventEntity(title = "Unit Assessment Week Begins", description = "First written evaluation across Classes IX–XII.", category = EventCategory.EXAM.name, dateEpochDay = today + 12, timeMinutes = 10 * 60 + 35, location = "All Classrooms"))

            saveProxyNotice(
                ProxyNoticeEntity(
                    dateEpochDay = today,
                    periodRoman = "II",
                    absentTeacher = "Mr. Imran Qureshi",
                    substituteTeacher = "Mrs. Farah Siddiqui",
                    classSectionSubject = "Class XII · Sec A · Physics",
                    note = "Complete Ch. 4 numericals from the workbook.",
                )
            )
            saveProxyNotice(
                ProxyNoticeEntity(
                    dateEpochDay = today,
                    periodRoman = "V",
                    absentTeacher = "Ms. Nadia Hussain",
                    substituteTeacher = "Mr. Tariq Ansari",
                    classSectionSubject = "Class XI · Sec B · Chemistry",
                    note = "Supervise revision in Lab B-2.",
                )
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "courses")
            Result.failure(e)
        }
    }

    // --- Staff & Student Directory CRUD (Configured Admin Only) ---
    suspend fun saveDirectoryPerson(person: DirectoryPersonEntity): Result<String> {
        var path = "directory_people"
        return try {
            val uid = requireUserId()
            val name = person.name.trim().take(120)
            require(name.isNotEmpty()) { "Name is required." }
            val role = DirectoryRole.fromName(person.roleType)
            val roleType = role.name
            val cleanedPhone = person.mobile.trim().ifBlank { person.phone.trim() }.take(32)
            val cleanedClassName = if (role == DirectoryRole.STUDENT) {
                person.effectiveClassName.trim().take(60)
            } else {
                ""
            }
            val cleanedSection = if (role == DirectoryRole.STUDENT) {
                person.effectiveSection.trim().take(60)
            } else {
                ""
            }
            val cleanedRollNumber = if (role == DirectoryRole.STUDENT) {
                person.effectiveRollNumber.trim().take(40)
            } else {
                ""
            }
            val cleanedAdmissionNumber = if (role == DirectoryRole.STUDENT) {
                person.admissionNumber.trim().take(40)
            } else {
                ""
            }
            val cleanedFatherName = if (role == DirectoryRole.STUDENT) {
                person.effectiveFatherName.trim().take(120)
            } else {
                ""
            }
            val cleanedMotherName = if (role == DirectoryRole.STUDENT) {
                person.motherName.trim().take(120)
            } else {
                ""
            }
            val cleanedSamagraId = if (role == DirectoryRole.STUDENT) {
                person.samagraId.trim().take(40)
            } else {
                ""
            }
            val cleanedApaarId = if (role == DirectoryRole.STUDENT) {
                person.apaarId.trim().take(40)
            } else {
                ""
            }
            val cleanedSubjectResults = if (role == DirectoryRole.STUDENT) {
                person.subjectResults
                    .filter { it.subject.isNotBlank() || it.marksObtained.isNotBlank() }
                    .take(30)
                    .map { row ->
                        mapOf(
                            "subject" to row.subject.trim().take(80),
                            "marksObtained" to row.marksObtained.trim().take(20),
                            "maxMarks" to row.maxMarks.trim().ifBlank { "100" }.take(20),
                            "grade" to row.grade.trim().take(12),
                        )
                    }
            } else {
                emptyList()
            }
            val cleanedResultSummary = if (role == DirectoryRole.STUDENT) {
                person.resultSummary.trim().ifBlank {
                    StudentResultCalculator.computeSummary(
                        person.subjectResults.filter { it.subject.isNotBlank() || it.marksObtained.isNotBlank() }
                    )
                }.take(160)
            } else {
                ""
            }

            val cleanedIdentifier = if (role == DirectoryRole.STUDENT) {
                cleanedRollNumber.ifBlank { cleanedAdmissionNumber }.ifBlank { person.identifier.trim() }.take(40)
            } else {
                person.identifier.trim().take(40)
            }
            val cleanedDesignation = if (role == DirectoryRole.STUDENT) {
                cleanedClassName.take(100)
            } else {
                person.designationOrClass.trim().take(100)
            }
            val cleanedSubject = if (role == DirectoryRole.STUDENT) {
                cleanedSection.take(100)
            } else {
                person.subjectOrSection.trim().take(100)
            }
            val cleanedContact = if (role == DirectoryRole.STUDENT) {
                cleanedFatherName.take(120)
            } else {
                person.contact.trim().take(120)
            }

            val profileDocId = if (role == DirectoryRole.STAFF) {
                resolveStaffProfileDocId(person)
            } else {
                ""
            }
            val hasValidProfileId = role == DirectoryRole.STAFF &&
                profileDocId.isNotEmpty() &&
                VALID_PROFILE_ID_REGEX.matches(profileDocId)

            val docRef = when {
                person.id.isNotBlank() -> db.collection("directory_people").document(person.id)
                hasValidProfileId -> db.collection("directory_people").document("staff_$profileDocId")
                else -> db.collection("directory_people").document()
            }
            path = docRef.path

            val isNewDoc = person.id.isBlank()
            val shouldSet = if (isNewDoc) {
                !hasValidProfileId || !docRef.get().await().exists()
            } else {
                !docRef.get().await().exists()
            }

            val basePayload = mutableMapOf<String, Any>(
                "name" to name,
                "roleType" to roleType,
                "designationOrClass" to cleanedDesignation,
                "identifier" to cleanedIdentifier,
                "subjectOrSection" to cleanedSubject,
                "contact" to cleanedContact,
                "phone" to cleanedPhone,
                "mobile" to cleanedPhone,
                "archived" to false,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (role == DirectoryRole.STUDENT) {
                basePayload["className"] = cleanedClassName
                basePayload["section"] = cleanedSection
                basePayload["rollNumber"] = cleanedRollNumber
                basePayload["admissionNumber"] = cleanedAdmissionNumber
                basePayload["fatherName"] = cleanedFatherName
                basePayload["motherName"] = cleanedMotherName
                basePayload["samagraId"] = cleanedSamagraId
                basePayload["apaarId"] = cleanedApaarId
                basePayload["resultSummary"] = cleanedResultSummary
                basePayload["subjectResults"] = cleanedSubjectResults
            }

            if (shouldSet) {
                basePayload["createdBy"] = uid
                basePayload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(basePayload).await()
            } else {
                docRef.update(basePayload).await()
            }

            if (hasValidProfileId) {
                val profileRef = db.collection("teacher_profiles").document(profileDocId)
                path = profileRef.path
                val existingProfile = profileRef.get().await()
                val profileEmail = "$profileDocId@urduhss.local".take(160)
                if (!existingProfile.exists()) {
                    val createProfile = mutableMapOf<String, Any>(
                        "name" to name,
                        "displayName" to name,
                        "designation" to cleanedDesignation,
                        "panel" to cleanedContact,
                        "userId" to profileDocId.take(80),
                        "email" to profileEmail,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    if (cleanedSubject.isNotEmpty()) {
                        createProfile["subjectsTaught"] = cleanedSubject
                    }
                    if (cleanedPhone.isNotEmpty()) {
                        createProfile["phone"] = cleanedPhone
                        createProfile["mobile"] = cleanedPhone
                    }
                    profileRef.set(createProfile).await()
                } else {
                    // Never overwrite custom welcomeText or welcomeMessage.
                    val updateProfile = mutableMapOf<String, Any>(
                        "name" to name,
                        "displayName" to name,
                        "designation" to cleanedDesignation,
                        "panel" to cleanedContact,
                        "subjectsTaught" to cleanedSubject,
                        "phone" to cleanedPhone,
                        "mobile" to cleanedPhone,
                        "userId" to profileDocId.take(80),
                        "email" to profileEmail,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    profileRef.update(updateProfile).await()
                }
            }

            if (role == DirectoryRole.STAFF) {
                unmarkStaffLocallyArchived(
                    staffArchiveKeys(person.copy(id = docRef.id), profileDocId)
                )
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (person.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeStaffMember(person: DirectoryPersonEntity): Result<Unit> {
        var path = "directory_people/${person.id}"
        return try {
            val uid = requireUserId()
            require(!isProtectedAdminStaff(person)) {
                "Admin account $PRIMARY_ADMIN_TEACHER_ID cannot be deleted."
            }

            val profileDocId = resolveStaffProfileDocId(person)
            val archiveKeys = staffArchiveKeys(person, profileDocId)
            markStaffLocallyArchived(archiveKeys)

            val isRosterTeacher = SCHOOL_TEACHER_ROSTER.any { entry ->
                (profileDocId.isNotEmpty() && entry.userId.equals(profileDocId, ignoreCase = true)) ||
                    (person.identifier.isNotBlank() && entry.rawUniqueId.equals(person.identifier.trim(), ignoreCase = true))
            }

            if (profileDocId.isNotEmpty() && VALID_PROFILE_ID_REGEX.matches(profileDocId)) {
                val profileRef = db.collection("teacher_profiles").document(profileDocId)
                path = profileRef.path
                try {
                    profileRef.delete().await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code != FirebaseFirestoreException.Code.NOT_FOUND) throw e
                }
            }

            if (isRosterTeacher) {
                val dirId = person.id.ifBlank { "staff_$profileDocId" }
                val dirRef = db.collection("directory_people").document(dirId)
                path = dirRef.path
                val existing = dirRef.get().await()
                if (existing.exists()) {
                    dirRef.update(
                        mapOf(
                            "archived" to true,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } else {
                    val cleanedPhone = person.mobile.trim().ifBlank { person.phone.trim() }.take(32)
                    dirRef.set(
                        mapOf(
                            "name" to person.name.trim().ifBlank { profileDocId }.take(120),
                            "roleType" to DirectoryRole.STAFF.name,
                            "designationOrClass" to person.designationOrClass.trim().take(100),
                            "identifier" to person.identifier.trim().take(40),
                            "subjectOrSection" to person.subjectOrSection.trim().take(100),
                            "contact" to person.contact.trim().take(120),
                            "phone" to cleanedPhone,
                            "mobile" to cleanedPhone,
                            "archived" to true,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            } else if (person.id.isNotBlank()) {
                val dirRef = db.collection("directory_people").document(person.id)
                path = dirRef.path
                try {
                    dirRef.delete().await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code != FirebaseFirestoreException.Code.NOT_FOUND) throw e
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDirectoryPerson(person: DirectoryPersonEntity): Result<Unit> {
        val path = "directory_people/${person.id}"
        return try {
            requireUserId()
            require(person.id.isNotBlank()) { "Entry ID is required." }
            db.collection("directory_people").document(person.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    data class SchoolEventSaveResult(
        val eventId: String,
        val isNew: Boolean,
        val notificationQueued: Boolean,
        val notificationError: Throwable? = null,
    )

    // --- School Events CRUD (Configured Admin Only) ---
    suspend fun saveSchoolEvent(event: SchoolEventEntity): Result<SchoolEventSaveResult> {
        var path = "school_events"
        val isNew = event.id.isBlank()
        return try {
            val uid = requireUserId()
            val title = event.title.trim().take(160)
            require(title.isNotEmpty()) { "Event title is required." }
            val categoryEnum = EventCategory.fromName(event.category)
            val category = categoryEnum.name
            val dateDay = event.dateEpochDay.coerceIn(0L, 100_000L)
            val timeMins = event.timeMinutes.coerceIn(0, 1439)
            val description = event.description.trim().take(2000)
            val location = event.location.trim().take(120)

            val docRef = if (isNew) {
                db.collection("school_events").document()
            } else {
                db.collection("school_events").document(event.id)
            }
            path = docRef.path

            if (isNew) {
                val payload = mapOf(
                    "title" to title,
                    "description" to description,
                    "category" to category,
                    "dateEpochDay" to dateDay,
                    "timeMinutes" to timeMins,
                    "location" to location,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()

                val alertTitle = "School ${categoryEnum.label} · $title".take(160)
                val alertBody = buildString {
                    append("${DateTimeUtils.formatEpochDay(dateDay, "EEE, MMM d")} at ${DateTimeUtils.formatMinutes(timeMins)}")
                    if (location.isNotEmpty()) append(" · $location")
                    if (description.isNotEmpty()) append(" · $description")
                }.take(500)
                var queued = false
                var queueError: Throwable? = null
                enqueueNotification(
                    title = alertTitle,
                    body = alertBody,
                    type = "ANNOUNCEMENT",
                    noticeId = docRef.id,
                )
                    .onSuccess { queued = true }
                    .onFailure { err ->
                        queueError = err
                        Log.w("ScholarlyRepo", "School event published, but notification queue skipped: ${err.message}")
                    }
                Result.success(
                    SchoolEventSaveResult(
                        eventId = docRef.id,
                        isNew = true,
                        notificationQueued = queued,
                        notificationError = queueError,
                    )
                )
            } else {
                val payload = mapOf(
                    "title" to title,
                    "description" to description,
                    "category" to category,
                    "dateEpochDay" to dateDay,
                    "timeMinutes" to timeMins,
                    "location" to location,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(payload).await()
                Result.success(
                    SchoolEventSaveResult(
                        eventId = docRef.id,
                        isNew = false,
                        notificationQueued = false,
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSchoolEvent(event: SchoolEventEntity): Result<Unit> {
        val path = "school_events/${event.id}"
        return try {
            requireUserId()
            require(event.id.isNotBlank()) { "Event ID is required." }
            db.collection("school_events").document(event.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    data class ProxyNoticeSaveResult(
        val noticeId: String,
        val isNew: Boolean,
        val notificationQueued: Boolean,
        val notificationError: Throwable? = null,
    )

    // --- Substitute / Proxy Notice Board CRUD (Configured Admin Only) ---
    suspend fun saveProxyNotice(notice: ProxyNoticeEntity): Result<ProxyNoticeSaveResult> {
        var path = "proxy_notices"
        val isNew = notice.id.isBlank()
        return try {
            val uid = requireUserId()
            val absentTeacher = notice.absentTeacher.trim().take(120)
            val substituteTeacher = notice.substituteTeacher.trim().take(120)
            val classSectionSubject = notice.classSectionSubject.trim().take(160)
            require(absentTeacher.isNotEmpty()) { "Absent teacher name is required." }
            require(substituteTeacher.isNotEmpty()) { "Assigned substitute teacher is required." }
            require(classSectionSubject.isNotEmpty()) { "Class, section, and subject are required." }
            val periodRoman = normalizeProxyPeriod(notice.periodRoman)
            val dateDay = notice.dateEpochDay.coerceIn(0L, 100_000L)
            val note = notice.note.trim().take(500)

            val docRef = if (isNew) {
                db.collection("proxy_notices").document()
            } else {
                db.collection("proxy_notices").document(notice.id)
            }
            path = docRef.path

            if (isNew) {
                val payload = mapOf(
                    "dateEpochDay" to dateDay,
                    "periodRoman" to periodRoman,
                    "absentTeacher" to absentTeacher,
                    "substituteTeacher" to substituteTeacher,
                    "classSectionSubject" to classSectionSubject,
                    "note" to note,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()

                val alertTitle = "Proxy Notice · Period $periodRoman"
                val alertBody = buildString {
                    append("$substituteTeacher covering for $absentTeacher ($classSectionSubject)")
                    if (note.isNotEmpty()) append(" · Note: $note")
                }.take(500)
                var queued = false
                var queueError: Throwable? = null
                enqueueNotification(
                    title = alertTitle,
                    body = alertBody,
                    type = "PROXY_NOTICE",
                    noticeId = docRef.id,
                    periodRoman = periodRoman,
                )
                    .onSuccess { queued = true }
                    .onFailure { err ->
                        queueError = err
                        Log.w("ScholarlyRepo", "Proxy notice posted, but notification queue skipped: ${err.message}")
                    }
                Result.success(
                    ProxyNoticeSaveResult(
                        noticeId = docRef.id,
                        isNew = true,
                        notificationQueued = queued,
                        notificationError = queueError,
                    )
                )
            } else {
                val payload = mapOf(
                    "dateEpochDay" to dateDay,
                    "periodRoman" to periodRoman,
                    "absentTeacher" to absentTeacher,
                    "substituteTeacher" to substituteTeacher,
                    "classSectionSubject" to classSectionSubject,
                    "note" to note,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(payload).await()
                Result.success(
                    ProxyNoticeSaveResult(
                        noticeId = docRef.id,
                        isNew = false,
                        notificationQueued = false,
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProxyNotice(notice: ProxyNoticeEntity): Result<Unit> {
        val path = "proxy_notices/${notice.id}"
        return try {
            requireUserId()
            require(notice.id.isNotBlank()) { "Notice ID is required." }
            db.collection("proxy_notices").document(notice.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- FCM Device Token & Live Notification Queue ---
    fun getSeenNotificationIds(): Set<String> {
        return prefs?.getStringSet(KEY_SEEN_NOTIFICATION_IDS, emptySet()).orEmpty().toSet()
    }

    fun markNotificationSeen(notificationId: String) {
        val id = notificationId.trim()
        if (id.isEmpty()) return
        val editor = prefs?.edit() ?: return
        val current = getSeenNotificationIds().toMutableList()
        if (current.contains(id)) return
        current.add(id)
        val trimmed = if (current.size > MAX_SEEN_NOTIFICATION_IDS) {
            current.takeLast(MAX_SEEN_NOTIFICATION_IDS)
        } else {
            current
        }
        editor.putStringSet(KEY_SEEN_NOTIFICATION_IDS, trimmed.toSet()).apply()
    }

    /**
     * Saves or refreshes this device's FCM token inside `teacher_profiles/{lowercasedUserId}.fcmTokens`.
     * Only touches `fcmTokens` and `fcmUpdatedAt` so non-admin staff pass strict self-only Firestore rules.
     */
    suspend fun registerFcmToken(
        normalizedUserId: String,
        token: String,
    ): Result<Unit> {
        val docId = normalizedUserId.trim().lowercase()
        val cleanToken = token.trim()
        if (docId.isEmpty() || !VALID_PROFILE_ID_REGEX.matches(docId) || cleanToken.isEmpty()) {
            return Result.success(Unit)
        }
        val path = "teacher_profiles/$docId"
        return try {
            requireUserId()
            val ref = db.collection("teacher_profiles").document(docId)
            val snapshot = try {
                ref.get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ref.get().await()
            }

            if (!snapshot.exists()) {
                ref.set(
                    mapOf(
                        "fcmTokens" to listOf(cleanToken),
                        "fcmUpdatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val existingTokens = (snapshot.get("fcmTokens") as? List<*>)
                    ?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
                    .orEmpty()
                if (existingTokens.contains(cleanToken)) {
                    ref.update(
                        mapOf(
                            "fcmUpdatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } else {
                    val updatedTokens = (existingTokens + cleanToken).distinct().takeLast(MAX_FCM_TOKENS_PER_PROFILE)
                    ref.update(
                        mapOf(
                            "fcmTokens" to updatedTokens,
                            "fcmUpdatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Streams the latest notification alert items in `notification_queue` so all connected
     * signed-in staff receive instant alerts with zero subscription cost.
     */
    fun observeNotificationQueue(currentUid: String): Flow<List<NotificationQueueItem>> {
        val path = "notification_queue"
        return db.collection(path)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(10)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(NotificationQueueItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                    firestoreError?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                    firestoreError?.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION
                ) {
                    Log.w("ScholarlyRepo", "Notification queue stream unavailable (${firestoreError.code}); publish firestore.rules to enable.")
                } else {
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == currentUid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                }
                emit(emptyList())
            }
    }

    suspend fun enqueueNotification(
        title: String,
        body: String,
        type: String = "PROXY_NOTICE",
        noticeId: String = "",
        periodRoman: String = "",
        topic: String = "all_staff",
    ): Result<String> {
        var path = "notification_queue"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(160)
            val cleanBody = body.trim().take(500)
            require(cleanTitle.isNotEmpty()) { "Notification title is required." }
            require(cleanBody.isNotEmpty()) { "Notification message is required." }
            val validType = if (type in setOf("PROXY_NOTICE", "TEST", "ANNOUNCEMENT")) type else "ANNOUNCEMENT"
            val docRef = db.collection("notification_queue").document()
            path = docRef.path

            val payload = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "body" to cleanBody,
                "topic" to topic.trim().ifBlank { "all_staff" }.take(64),
                "type" to validType,
                "status" to "PENDING",
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (noticeId.isNotBlank()) payload["noticeId"] = noticeId.trim().take(128)
            if (periodRoman.isNotBlank()) payload["periodRoman"] = periodRoman.trim().take(24)

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
