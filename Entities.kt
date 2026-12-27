package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val PRIMARY_ADMIN_TEACHER_ID = "tanveerulgani"
const val PRIMARY_ADMIN_UID = "RUxxeqT9NmOzUdRJTvzuwtAeTPC2"
const val LEGACY_SAMPLE_TEACHER_NAME = "Mr. Rashid Mahmood"
const val DEFAULT_TEACHER_WELCOME_TEXT = "Check today's proxy notices and live timetable."

fun isConfiguredPrimaryAdmin(uid: String, authEmail: String): Boolean {
    if (uid == PRIMARY_ADMIN_UID) return true
    val expectedEmail = "${PRIMARY_ADMIN_TEACHER_ID.lowercase()}@urduhss.local"
    return authEmail.trim().equals(expectedEmail, ignoreCase = true)
}

fun isProtectedAdminStaff(person: DirectoryPersonEntity): Boolean {
    if (DirectoryRole.fromName(person.roleType) != DirectoryRole.STAFF) return false
    val adminId = PRIMARY_ADMIN_TEACHER_ID.lowercase()
    val adminEmail = "$adminId@urduhss.local"
    return person.userId.trim().equals(adminId, ignoreCase = true) ||
        person.identifier.trim().equals(adminId, ignoreCase = true) ||
        person.email.trim().equals(adminEmail, ignoreCase = true) ||
        person.id.trim().equals("staff_$adminId", ignoreCase = true)
}

enum class HomeworkPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun fromName(raw: String): HomeworkPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class HomeworkType(val label: String) {
    HOMEWORK("Homework"),
    QUIZ("Quiz"),
    PROJECT("Project"),
    EXAM("Exam");

    companion object {
        fun fromName(raw: String): HomeworkType =
            entries.firstOrNull { it.name == raw } ?: HOMEWORK
    }
}

enum class GradeCategory(val label: String) {
    EXAM("Exam"),
    QUIZ("Quiz"),
    HOMEWORK("Homework"),
    PROJECT("Project"),
    LAB("Lab"),
    PARTICIPATION("Participation");

    companion object {
        fun fromName(raw: String): GradeCategory =
            entries.firstOrNull { it.name == raw } ?: HOMEWORK
    }
}

@Keep
@IgnoreExtraProperties
data class CourseEntity(
    @DocumentId val id: String = "",
    val name: String = "",
    val code: String = "",
    val teacher: String = "",
    val room: String = "",
    val credits: Double = 3.0,
    val targetGrade: Double = 90.0,
    val colorHex: Long = 0xFF1A365D,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HomeworkEntity(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val title: String = "",
    val notes: String = "",
    val dueDateEpochDay: Long = 0L,
    val dueTimeMinutes: Int = 23 * 60 + 59,
    val priority: String = HomeworkPriority.MEDIUM.name,
    val type: String = HomeworkType.HOMEWORK.name,
    val completed: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GradeEntity(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val title: String = "",
    val category: String = GradeCategory.HOMEWORK.name,
    val scoreEarned: Double = 0.0,
    val scoreTotal: Double = 100.0,
    val weight: Double = 10.0,
    val dateEpochDay: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ScheduleEntryEntity(
    @DocumentId val id: String = "",
    val courseId: String = "",
    /** 1 = Monday ... 7 = Sunday */
    val dayOfWeek: Int = 1,
    /** Minutes since midnight, e.g. 9:30 AM = 570 */
    val startMinutes: Int = 9 * 60,
    /** Minutes since midnight, e.g. 10:45 AM = 645 */
    val endMinutes: Int = 10 * 60 + 15,
    val room: String = "",
    val subject: String = "",
    val period: String = "",
    val className: String = "",
    val section: String = "",
    val teacherName: String = "",
    val teacherId: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudentSubjectResult(
    val subject: String = "",
    val marksObtained: String = "",
    val maxMarks: String = "100",
    val grade: String = "",
)

object StudentResultCalculator {
    fun gradeForPercentage(percent: Double): String = when {
        percent >= 90.0 -> "A+"
        percent >= 80.0 -> "A"
        percent >= 70.0 -> "B+"
        percent >= 60.0 -> "B"
        percent >= 50.0 -> "C"
        percent >= 33.0 -> "D"
        else -> "F"
    }

    fun formatCleanNumber(value: Double): String {
        val rounded = Math.round(value).toDouble()
        return if (kotlin.math.abs(value - rounded) < 0.001) {
            rounded.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.1f", value)
        }
    }

    fun computeSummary(rows: List<StudentSubjectResult>): String {
        var totalObtained = 0.0
        var totalMax = 0.0
        var validCount = 0
        var allPassed = true
        rows.forEach { row ->
            val obt = row.marksObtained.trim().toDoubleOrNull()
            val max = row.maxMarks.trim().toDoubleOrNull()
            if (obt != null && max != null && max > 0.0) {
                totalObtained += obt.coerceAtLeast(0.0)
                totalMax += max
                validCount++
                if ((obt / max) * 100.0 < 33.0) {
                    allPassed = false
                }
            }
        }
        if (validCount == 0 || totalMax <= 0.0) return ""
        val pct = (totalObtained / totalMax) * 100.0
        val status = if (allPassed && pct >= 33.0) "Pass" else "Fail"
        val grade = gradeForPercentage(pct)
        return "$status · ${formatCleanNumber(totalObtained)}/${formatCleanNumber(totalMax)} (${String.format(java.util.Locale.US, "%.1f", pct)}%) · Grade $grade"
    }
}

enum class DirectoryRole(val label: String) {
    STAFF("Staff"),
    STUDENT("Student");

    companion object {
        fun fromName(raw: String): DirectoryRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STAFF
    }
}

@Keep
@IgnoreExtraProperties
data class DirectoryPersonEntity(
    @DocumentId val id: String = "",
    val name: String = "",
    val roleType: String = DirectoryRole.STAFF.name,
    val designationOrClass: String = "",
    val identifier: String = "",
    val subjectOrSection: String = "",
    val contact: String = "",
    val phone: String = "",
    val mobile: String = "",
    val userId: String = "",
    val email: String = "",
    val welcomeText: String = "",
    val archived: Boolean = false,
    // Expanded student fields (backward-compatible with legacy fields above)
    val className: String = "",
    val section: String = "",
    val rollNumber: String = "",
    val admissionNumber: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val samagraId: String = "",
    val apaarId: String = "",
    val resultSummary: String = "",
    val subjectResults: List<StudentSubjectResult> = emptyList(),
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val effectiveClassName: String
        get() = className.ifBlank { designationOrClass }

    val effectiveSection: String
        get() = section.ifBlank { subjectOrSection }

    val effectiveRollNumber: String
        get() = rollNumber.ifBlank { identifier }

    val effectiveFatherName: String
        get() = fatherName.ifBlank { contact }
}

enum class EventCategory(val label: String) {
    EVENT("Event"),
    EXAM("Exam"),
    HOLIDAY("Holiday"),
    MEETING("Meeting"),
    NOTICE("Notice");

    companion object {
        fun fromName(raw: String): EventCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EVENT
    }
}

@Keep
@IgnoreExtraProperties
data class SchoolEventEntity(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = EventCategory.EVENT.name,
    val dateEpochDay: Long = 0L,
    val timeMinutes: Int = 10 * 60 + 30,
    val location: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

val SCHOOL_EVENT_CHRONOLOGICAL_COMPARATOR: Comparator<SchoolEventEntity> =
    compareBy<SchoolEventEntity>({ it.dateEpochDay }, { it.timeMinutes })
        .thenBy { it.title.trim().lowercase() }
        .thenBy { it.id }

val PROXY_PERIOD_OPTIONS: List<String> = listOf("I", "II", "III", "IV", "V", "VI")

fun normalizeProxyPeriod(raw: String): String {
    val upper = raw.trim().uppercase()
    return if (upper in PROXY_PERIOD_OPTIONS) upper else "I"
}

fun proxyPeriodRank(roman: String): Int {
    val idx = PROXY_PERIOD_OPTIONS.indexOf(roman.trim().uppercase())
    return if (idx >= 0) idx else 99
}

@Keep
@IgnoreExtraProperties
data class ProxyNoticeEntity(
    @DocumentId val id: String = "",
    val dateEpochDay: Long = 0L,
    val periodRoman: String = "I",
    val absentTeacher: String = "",
    val substituteTeacher: String = "",
    val classSectionSubject: String = "",
    val note: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TeacherProfileEntity(
    @DocumentId val id: String = "",
    val name: String = "",
    val displayName: String = "",
    val welcomeText: String = "",
    val designation: String = "",
    val subjectsTaught: String = "",
    val panel: String = "",
    val phone: String = "",
    val mobile: String = "",
    val userId: String = "",
    val email: String = "",
    val fcmTokens: List<String> = emptyList(),
    @ServerTimestamp val fcmUpdatedAt: Timestamp? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationQueueItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val topic: String = "all_staff",
    val type: String = "PROXY_NOTICE",
    val noticeId: String = "",
    val periodRoman: String = "",
    val status: String = "PENDING",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class TeacherWelcomeInfo(
    val name: String = "",
    val designation: String = "",
    val subjectsTaught: String = "",
    val panel: String = "",
    val welcomeText: String = "",
)
