package com.example.data

/**
 * Official 2026-27 School Timetable (Monday to Saturday) imported directly from
 * `Teacher_Timetable_2_38b2e65a.csv` for Govt. Urdu Higher Secondary School, Seoni.
 */
data class TimetableSeedSlot(
    val key: String,
    val className: String,
    val section: String,
    val periodRoman: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val subject: String,
    val teacherName: String,
    val teacherIds: List<String>,
    val daysOfWeek: List<Int>,
    val colorHex: Long,
) {
    val courseId: String get() = "tt_c_$key"
    val roomLabel: String get() = if (section == "General") className else "$className · $section"
    val codeLabel: String
        get() {
            val shortCls = className.removePrefix("Class ").trim()
            val shortSec = when (section) {
                "General" -> ""
                "Art / HS / Bio" -> " All"
                "Art & HS" -> " Art/HS"
                else -> " $section"
            }
            return "$shortCls$shortSec · $periodRoman".take(24)
        }
}

val OFFICIAL_TIMETABLE_SLOTS: List<TimetableSeedSlot> = listOf(
    TimetableSeedSlot("06_p1", "Class 6th", "General", "I", 635, 690, "Science", "Mrs. Kazmi Begam", listOf("az5143"), listOf(1, 2, 3, 4, 5, 6), 0xFF1D4ED8),
    TimetableSeedSlot("06_p2", "Class 6th", "General", "II", 691, 740, "English", "Miss Ragini Ramteke", listOf("ce2797"), listOf(1, 2, 3, 4, 5, 6), 0xFF1D4ED8),
    TimetableSeedSlot("06_p3", "Class 6th", "General", "III", 741, 790, "Urdu", "Mr. Mohammad Shakeel", listOf("az5145"), listOf(1, 2, 3, 4, 5, 6), 0xFF1D4ED8),
    TimetableSeedSlot("06_p4", "Class 6th", "General", "IV", 841, 890, "Maths", "Mr. Atiqurrahman Khan", listOf("gtjj8705"), listOf(1, 2, 3, 4, 5, 6), 0xFF1D4ED8),
    TimetableSeedSlot("06_p5", "Class 6th", "General", "V", 891, 940, "Hindi", "Mrs. Safeena Khan", listOf("az5142"), listOf(1, 2, 3, 4, 5, 6), 0xFF1D4ED8),
    TimetableSeedSlot("06_p6", "Class 6th", "General", "VI", 941, 985, "Social Science", "Mr. Mohammad Shakeel", listOf("az5145"), listOf(1, 2, 3, 4, 5, 6), 0xFF1D4ED8),
    TimetableSeedSlot("07_p1", "Class 7th", "General", "I", 635, 690, "Urdu", "Mrs. Safeena Khan", listOf("az5142"), listOf(1, 2, 3, 4, 5, 6), 0xFF2563EB),
    TimetableSeedSlot("07_p2", "Class 7th", "General", "II", 691, 740, "Science", "Mrs. Saira Khursheed", listOf("az5148"), listOf(1, 2, 3, 4, 5, 6), 0xFF2563EB),
    TimetableSeedSlot("07_p3", "Class 7th", "General", "III", 741, 790, "English", "Miss Ragini Ramteke", listOf("ce2797"), listOf(1, 2, 3, 4, 5, 6), 0xFF2563EB),
    TimetableSeedSlot("07_p4", "Class 7th", "General", "IV", 841, 890, "Hindi", "Mrs. Safeena Khan", listOf("az5142"), listOf(1, 2, 3, 4, 5, 6), 0xFF2563EB),
    TimetableSeedSlot("07_p5", "Class 7th", "General", "V", 891, 940, "Social Science", "Mr. Mohammad Shakeel", listOf("az5145"), listOf(1, 2, 3, 4, 5, 6), 0xFF2563EB),
    TimetableSeedSlot("07_p6", "Class 7th", "General", "VI", 941, 985, "Maths", "Mr. Atiqurrahman Khan", listOf("gtjj8705"), listOf(1, 2, 3, 4, 5, 6), 0xFF2563EB),
    TimetableSeedSlot("08_p1", "Class 8th", "General", "I", 635, 690, "Science", "Mrs. Saira Khursheed", listOf("az5148"), listOf(1, 2, 3, 4, 5, 6), 0xFF0284C7),
    TimetableSeedSlot("08_p2", "Class 8th", "General", "II", 691, 740, "Hindi", "Mrs. Seema Soni", listOf("bv6336"), listOf(1, 2, 3, 4, 5, 6), 0xFF0284C7),
    TimetableSeedSlot("08_p3", "Class 8th", "General", "III", 741, 790, "Urdu", "Mrs. Aliya Ali", listOf("ay8997"), listOf(1, 2, 3, 4, 5, 6), 0xFF0284C7),
    TimetableSeedSlot("08_p4", "Class 8th", "General", "IV", 841, 890, "Social Science", "Mrs. Kazmi Begam", listOf("az5143"), listOf(1, 2, 3, 4, 5, 6), 0xFF0284C7),
    TimetableSeedSlot("08_p5", "Class 8th", "General", "V", 891, 940, "Maths", "Mr. Atiqurrahman Khan", listOf("gtjj8705"), listOf(1, 2, 3, 4, 5, 6), 0xFF0284C7),
    TimetableSeedSlot("08_p6", "Class 8th", "General", "VI", 941, 985, "English", "Miss Ragini Ramteke", listOf("ce2797"), listOf(1, 2, 3, 4, 5, 6), 0xFF0284C7),
    TimetableSeedSlot("09a_p1", "Class 9th", "Sec A", "I", 635, 690, "English", "Mrs. Sheereen Khan", listOf("cd3037"), listOf(1, 2, 3, 4, 5, 6), 0xFF4338CA),
    TimetableSeedSlot("09a_p2", "Class 9th", "Sec A", "II", 691, 740, "Maths", "Mr. Atiqurrahman Khan", listOf("gtjj8705"), listOf(1, 2, 3, 4, 5, 6), 0xFF4338CA),
    TimetableSeedSlot("09a_p3", "Class 9th", "Sec A", "III", 741, 790, "Social Science", "Miss Afshan Naseem", listOf("gtah9057"), listOf(1, 2, 3, 4, 5, 6), 0xFF4338CA),
    TimetableSeedSlot("09a_p4", "Class 9th", "Sec A", "IV", 841, 890, "Hindi / IT", "Mrs. Seema Soni / Mrs. Kokila Choudhary", listOf("bv6336", "gtaa7482"), listOf(1, 2, 3, 4, 5, 6), 0xFF4338CA),
    TimetableSeedSlot("09a_p5", "Class 9th", "Sec A", "V", 891, 940, "Science", "Mrs. Shamsunnisa Khan", listOf("az5147"), listOf(1, 2, 3, 4, 5, 6), 0xFF4338CA),
    TimetableSeedSlot("09a_p6", "Class 9th", "Sec A", "VI", 941, 985, "Urdu", "Mrs. Aliya Ali", listOf("ay8997"), listOf(1, 2, 3, 4, 5, 6), 0xFF4338CA),
    TimetableSeedSlot("09b_p1", "Class 9th", "Sec B", "I", 635, 690, "Hindi / IT", "Mrs. Seema Soni / Mrs. Kokila Choudhary", listOf("bv6336", "gtaa7482"), listOf(1, 2, 3, 4, 5, 6), 0xFF6D28D9),
    TimetableSeedSlot("09b_p2", "Class 9th", "Sec B", "II", 691, 740, "English", "Mrs. Sheereen Khan", listOf("cd3037"), listOf(1, 2, 3, 4, 5, 6), 0xFF6D28D9),
    TimetableSeedSlot("09b_p3", "Class 9th", "Sec B", "III", 741, 790, "Maths", "Mr. Atiqurrahman Khan", listOf("gtjj8705"), listOf(1, 2, 3, 4, 5, 6), 0xFF6D28D9),
    TimetableSeedSlot("09b_p4", "Class 9th", "Sec B", "IV", 841, 890, "Science", "Mrs. Shamsunnisa Khan", listOf("az5147"), listOf(1, 2, 3, 4, 5, 6), 0xFF6D28D9),
    TimetableSeedSlot("09b_p5", "Class 9th", "Sec B", "V", 891, 940, "Urdu", "Mrs. Aliya Ali", listOf("ay8997"), listOf(1, 2, 3, 4, 5, 6), 0xFF6D28D9),
    TimetableSeedSlot("09b_p6", "Class 9th", "Sec B", "VI", 941, 985, "Social Science", "Miss Afshan Naseem", listOf("gtah9057"), listOf(1, 2, 3, 4, 5, 6), 0xFF6D28D9),
    TimetableSeedSlot("10_p1", "Class 10th", "General", "I", 635, 690, "Maths", "Mr. Nasir Mohammad Siddiqui", listOf("az5132"), listOf(1, 2, 3, 4, 5, 6), 0xFF047857),
    TimetableSeedSlot("10_p2", "Class 10th", "General", "II", 691, 740, "Urdu", "Mrs. Rubeena Khan", listOf("az5155"), listOf(1, 2, 3, 4, 5, 6), 0xFF047857),
    TimetableSeedSlot("10_p3", "Class 10th", "General", "III", 741, 790, "Science", "Mrs. Shamsunnisa Khan", listOf("az5147"), listOf(1, 2, 3, 4, 5, 6), 0xFF047857),
    TimetableSeedSlot("10_p4", "Class 10th", "General", "IV", 841, 890, "English", "Mrs. Sheereen Khan", listOf("cd3037"), listOf(1, 2, 3, 4, 5, 6), 0xFF047857),
    TimetableSeedSlot("10_p5", "Class 10th", "General", "V", 891, 940, "Social Science", "Miss Afshan Naseem", listOf("gtah9057"), listOf(1, 2, 3, 4, 5, 6), 0xFF047857),
    TimetableSeedSlot("10_p6", "Class 10th", "General", "VI", 941, 985, "Hindi", "Mrs. Seema Soni", listOf("bv6336"), listOf(1, 2, 3, 4, 5, 6), 0xFF047857),
    TimetableSeedSlot("11all_p1", "Class 11th", "Art / HS / Bio", "I", 635, 690, "English", "Mrs. Mukta Jain", listOf("ay9387"), listOf(1, 2, 3, 4, 5, 6), 0xFFD97706),
    TimetableSeedSlot("11art_p2", "Class 11th", "Art", "II", 691, 740, "History", "Mr. Abdul Malik Khan", listOf("az5133"), listOf(1, 2, 3, 4, 5, 6), 0xFFD97706),
    TimetableSeedSlot("11hs_p2", "Class 11th", "HS", "II", 691, 740, "Anatomy", "Mrs. Asma Khatoon", listOf("az5144"), listOf(1, 2, 3, 4, 5, 6), 0xFFB45309),
    TimetableSeedSlot("11bio_p2", "Class 11th", "Bio", "II", 691, 740, "Chemistry", "Mr. Nikesh Kumar Baghel", listOf("bx2043"), listOf(1, 2, 3, 4, 5, 6), 0xFFEA580C),
    TimetableSeedSlot("11all_p3", "Class 11th", "Art / HS / Bio", "III", 741, 790, "Urdu", "Mrs. Rubeena Khan", listOf("az5155"), listOf(1, 2, 3, 4, 5, 6), 0xFFD97706),
    TimetableSeedSlot("11art_p4", "Class 11th", "Art", "IV", 841, 890, "Home Science Arts", "Mrs. Asma Khatoon", listOf("az5144"), listOf(1, 2, 3, 4, 5, 6), 0xFFD97706),
    TimetableSeedSlot("11hs_p4", "Class 11th", "HS", "IV", 841, 890, "El. Of Science", "Mrs. Saira Khursheed", listOf("az5148"), listOf(1, 2, 3, 4, 5, 6), 0xFFB45309),
    TimetableSeedSlot("11bio_p4", "Class 11th", "Bio", "IV", 841, 890, "Physics", "Mr. Hariom Malvi", listOf("cb5912"), listOf(1, 2, 3, 4, 5, 6), 0xFFEA580C),
    TimetableSeedSlot("11art_p5", "Class 11th", "Art", "V", 891, 940, "Political Science", "Mrs. Shabana Khan", listOf("gthh1767"), listOf(1, 2, 3, 4, 5, 6), 0xFFD97706),
    TimetableSeedSlot("11hs_p5", "Class 11th", "HS", "V", 891, 940, "Home Science", "Mrs. Alka Sharma", listOf("az5135"), listOf(1, 2, 3, 4, 5, 6), 0xFFB45309),
    TimetableSeedSlot("11bio_p5", "Class 11th", "Bio", "V", 891, 940, "Biology", "Mrs. Aparna Upadhyay", listOf("ay9572"), listOf(1, 2, 3, 4, 5, 6), 0xFFEA580C),
    TimetableSeedSlot("11as_p6", "Class 11th", "Art & HS", "VI", 941, 985, "Sports", "Miss Arti Vishwakarma", listOf("gtaj4353"), listOf(1, 2, 3, 4, 5, 6), 0xFFD97706),
    TimetableSeedSlot("11bio_p6_mt", "Class 11th", "Bio", "VI", 941, 985, "Biology Practical", "Mrs. Aparna Upadhyay", listOf("ay9572"), listOf(1, 2), 0xFFEA580C),
    TimetableSeedSlot("11bio_p6_wt", "Class 11th", "Bio", "VI", 941, 985, "Chemistry Practical", "Mr. Nikesh Kumar Baghel", listOf("bx2043"), listOf(3, 4), 0xFFEA580C),
    TimetableSeedSlot("11bio_p6_fs", "Class 11th", "Bio", "VI", 941, 985, "Physics Practical", "Mr. Hariom Malvi", listOf("cb5912"), listOf(5, 6), 0xFFEA580C),
    TimetableSeedSlot("12art_p1", "Class 12th", "Art", "I", 635, 690, "History", "Mr. Abdul Malik Khan", listOf("az5133"), listOf(1, 2, 3, 4, 5, 6), 0xFFBE123C),
    TimetableSeedSlot("12hs_p1", "Class 12th", "HS", "I", 635, 690, "Anatomy", "Mrs. Asma Khatoon", listOf("az5144"), listOf(1, 2, 3, 4, 5, 6), 0xFF9F1239),
    TimetableSeedSlot("12bio_p1", "Class 12th", "Bio", "I", 635, 690, "Chemistry", "Mr. Nikesh Kumar Baghel", listOf("bx2043"), listOf(1, 2, 3, 4, 5, 6), 0xFFE11D48),
    TimetableSeedSlot("12art_p2", "Class 12th", "Art", "II", 691, 740, "Home Science Arts", "Mrs. Alka Sharma", listOf("az5135"), listOf(1, 2, 3, 4, 5, 6), 0xFFBE123C),
    TimetableSeedSlot("12hs_p2", "Class 12th", "HS", "II", 691, 740, "El. Of Science", "Mrs. Shamsunnisa Khan", listOf("az5147"), listOf(1, 2, 3, 4, 5, 6), 0xFF9F1239),
    TimetableSeedSlot("12bio_p2", "Class 12th", "Bio", "II", 691, 740, "Physics", "Mr. Hariom Malvi", listOf("cb5912"), listOf(1, 2, 3, 4, 5, 6), 0xFFE11D48),
    TimetableSeedSlot("12all_p3", "Class 12th", "Art / HS / Bio", "III", 741, 790, "English", "Mrs. Mukta Jain", listOf("ay9387"), listOf(1, 2, 3, 4, 5, 6), 0xFFBE123C),
    TimetableSeedSlot("12art_p4", "Class 12th", "Art", "IV", 841, 890, "Political Science", "Mrs. Shabana Khan", listOf("gthh1767"), listOf(1, 2, 3, 4, 5, 6), 0xFFBE123C),
    TimetableSeedSlot("12hs_p4", "Class 12th", "HS", "IV", 841, 890, "Home Management", "Mrs. Alka Sharma", listOf("az5135"), listOf(1, 2, 3, 4, 5, 6), 0xFF9F1239),
    TimetableSeedSlot("12bio_p4", "Class 12th", "Bio", "IV", 841, 890, "Biology", "Mrs. Aparna Upadhyay", listOf("ay9572"), listOf(1, 2, 3, 4, 5, 6), 0xFFE11D48),
    TimetableSeedSlot("12all_p5", "Class 12th", "Art / HS / Bio", "V", 891, 940, "Urdu", "Mrs. Rubeena Khan", listOf("az5155"), listOf(1, 2, 3, 4, 5, 6), 0xFFBE123C),
    TimetableSeedSlot("12as_p6", "Class 12th", "Art & HS", "VI", 941, 985, "Sports", "Miss Arti Vishwakarma", listOf("gtaj4353"), listOf(1, 2, 3, 4, 5, 6), 0xFFBE123C),
    TimetableSeedSlot("12bio_p6_mt", "Class 12th", "Bio", "VI", 941, 985, "Physics Practical", "Mr. Hariom Malvi", listOf("cb5912"), listOf(1, 2), 0xFFE11D48),
    TimetableSeedSlot("12bio_p6_wt", "Class 12th", "Bio", "VI", 941, 985, "Biology Practical", "Mrs. Aparna Upadhyay", listOf("ay9572"), listOf(3, 4), 0xFFE11D48),
    TimetableSeedSlot("12bio_p6_fs", "Class 12th", "Bio", "VI", 941, 985, "Chemistry Practical", "Mr. Nikesh Kumar Baghel", listOf("bx2043"), listOf(5, 6), 0xFFE11D48),
)

val OFFICIAL_TIMETABLE_COURSES: List<CourseEntity> by lazy {
    OFFICIAL_TIMETABLE_SLOTS.map { slot ->
        CourseEntity(
            id = slot.courseId,
            name = slot.subject,
            code = slot.codeLabel,
            teacher = slot.teacherName,
            room = slot.roomLabel,
            credits = 1.0,
            targetGrade = 100.0,
            colorHex = slot.colorHex,
        )
    }
}

val OFFICIAL_TIMETABLE_ENTRIES: List<ScheduleEntryEntity> by lazy {
    OFFICIAL_TIMETABLE_SLOTS.flatMap { slot ->
        slot.daysOfWeek.map { day ->
            ScheduleEntryEntity(
                id = "tt_s_${slot.key}_d$day",
                courseId = slot.courseId,
                dayOfWeek = day,
                startMinutes = slot.startMinutes,
                endMinutes = slot.endMinutes,
                room = slot.roomLabel,
            )
        }
    }
}

val TIMETABLE_CLASS_FILTERS: List<String> = listOf(
    "All", "6th", "7th", "8th", "9th A", "9th B", "10th", "11th", "12th"
)

fun entryMatchesClassFilter(room: String, filter: String): Boolean {
    if (filter == "All") return true
    val clean = room.trim()
    return when (filter) {
        "9th A" -> clean.contains("9th", ignoreCase = true) &&
            (clean.contains("Sec A", ignoreCase = true) || Regex("\\bA\\b", RegexOption.IGNORE_CASE).containsMatchIn(clean.substringAfter("9th")))
        "9th B" -> clean.contains("9th", ignoreCase = true) &&
            (clean.contains("Sec B", ignoreCase = true) || Regex("\\bB\\b", RegexOption.IGNORE_CASE).containsMatchIn(clean.substringAfter("9th")))
        else -> clean.contains(filter, ignoreCase = true)
    }
}

fun timetableClassSortRank(room: String): Int {
    val r = room.lowercase()
    return when {
        "6th" in r -> 1
        "7th" in r -> 2
        "8th" in r -> 3
        "9th" in r && "sec a" in r -> 4
        "9th" in r && "sec b" in r -> 5
        "9th" in r -> 6
        "10th" in r -> 7
        "11th" in r && "art / hs" in r -> 8
        "11th" in r && "art" in r -> 9
        "11th" in r && "hs" in r -> 10
        "11th" in r && "bio" in r -> 11
        "11th" in r -> 12
        "12th" in r && "art / hs" in r -> 13
        "12th" in r && "art" in r -> 14
        "12th" in r && "hs" in r -> 15
        "12th" in r && "bio" in r -> 16
        "12th" in r -> 17
        else -> 99
    }
}

fun normalizeTeacherNameKey(raw: String): String {
    return raw.trim().lowercase()
        .replace(Regex("^(mr|mrs|miss|ms|dr)\\.?\\s+"), "")
        .replace("aaliya", "aliya")
        .replace(Regex("\\s+"), " ")
        .trim()
}

val TIMETABLE_CLASS_OPTIONS: List<String> = listOf(
    "6th", "7th", "8th", "9th", "10th", "11th", "12th"
)

val TIMETABLE_SECTION_OPTIONS: List<String> = listOf(
    "Sec A", "Sec B", "Art", "HS", "Art / HS", "Bio", "Science", "General"
)

val TIMETABLE_SUBJECT_SUGGESTIONS: List<String> = listOf(
    "Urdu", "Hindi", "English", "Maths", "Science", "Social Science",
    "Physics", "Chemistry", "Biology", "History", "Home Science",
    "Home Management", "Anatomy", "Sports", "Lab", "Assembly",
)

fun splitTimetableRoomClassAndSection(room: String): Pair<String, String> {
    val parts = room.split("·").map { it.trim() }.filter { it.isNotEmpty() }
    return when {
        parts.size >= 2 -> parts[0] to parts.drop(1).joinToString(" · ")
        parts.size == 1 -> parts[0] to ""
        else -> "" to ""
    }
}

fun formatTimetableClassSection(className: String, section: String): String {
    val cls = className.trim()
    val sec = section.trim()
    return when {
        cls.isNotEmpty() && sec.isNotEmpty() -> "$cls · $sec"
        cls.isNotEmpty() -> cls
        else -> sec
    }
}

fun resolvePeriodRoman(
    explicitPeriod: String,
    courseCode: String?,
    startMinutes: Int,
    endMinutes: Int,
): String {
    if (explicitPeriod.isNotBlank()) return explicitPeriod.trim()
    val code = courseCode.orEmpty()
    val periodRegex = Regex("\\b(VI|IV|V|III|II|I)\\b", RegexOption.IGNORE_CASE)
    periodRegex.find(code)?.groupValues?.getOrNull(1)?.uppercase()?.let { return it }
    val matchingSlot = SchoolBellSchedule.dailySlots.firstOrNull { slot ->
        slot.romanNumeral != null &&
            startMinutes <= slot.endMinutes && endMinutes >= slot.startMinutes
    }
    return matchingSlot?.romanNumeral.orEmpty()
}

fun resolveScheduleSubject(entry: ScheduleEntryEntity, course: CourseEntity?): String =
    entry.subject.trim().ifBlank { course?.name?.trim().orEmpty() }

fun resolveScheduleTeacher(entry: ScheduleEntryEntity, course: CourseEntity?): String =
    entry.teacherName.trim().ifBlank { course?.teacher?.trim().orEmpty() }

fun resolveScheduleClassName(entry: ScheduleEntryEntity, course: CourseEntity?): String =
    entry.className.trim().ifBlank {
        splitTimetableRoomClassAndSection(entry.room.ifBlank { course?.room.orEmpty() }).first
    }

fun resolveScheduleSection(entry: ScheduleEntryEntity, course: CourseEntity?): String =
    entry.section.trim().ifBlank {
        splitTimetableRoomClassAndSection(entry.room.ifBlank { course?.room.orEmpty() }).second
    }

fun resolveScheduleRoom(entry: ScheduleEntryEntity, course: CourseEntity?): String {
    val combined = formatTimetableClassSection(entry.className, entry.section)
    return combined.ifBlank { entry.room.trim().ifBlank { course?.room?.trim().orEmpty() } }
}

