package com.example.data

/**
 * Immutable teacher roster record imported directly from `Teacher_uid_2__1__c48d656c.csv`.
 * Each `userId` is trimmed and lowercased to match Firestore `teacher_profiles/{userId}`.
 */
data class TeacherRosterEntry(
    val userId: String,
    val rawUniqueId: String,
    val name: String,
    val panel: String,
    val designation: String,
    val subjectsTaught: String,
    val mobile: String = "",
) {
    val email: String get() = "$userId@urduhss.local"
    val phone: String get() = mobile
}

val SCHOOL_TEACHER_ROSTER: List<TeacherRosterEntry> = listOf(
    TeacherRosterEntry(
        userId = "cb5912",
        rawUniqueId = "CB5912",
        name = "HARIOM MALVI",
        panel = "Varg-1 Physics",
        designation = "Ucch Madhyamik Shikshak",
        subjectsTaught = "Physics (210)",
        mobile = "9425175543",
    ),
    TeacherRosterEntry(
        userId = "bx2043",
        rawUniqueId = "BX2043",
        name = "Nikesh Kumar Baghel",
        panel = "Varg-1 Chemistry",
        designation = "Ucch Madhyamik Shikshak",
        subjectsTaught = "Chemistry (220)",
        mobile = "9179701541",
    ),
    TeacherRosterEntry(
        userId = "cd3037",
        rawUniqueId = "CD3037",
        name = "SHEEREEN KHAN",
        panel = "Varg-2 English",
        designation = "Madhyamik Shikshak",
        subjectsTaught = "English (411)",
        mobile = "6263279282",
    ),
    TeacherRosterEntry(
        userId = "ca6576",
        rawUniqueId = "CA6576",
        name = "SHRIDEEP PAWAR",
        panel = "Varg-3 Lab",
        designation = "Prathmik Shikshak-vigyan",
        subjectsTaught = "Lab",
        mobile = "7773845698",
    ),
    TeacherRosterEntry(
        userId = "ay8997",
        rawUniqueId = "AY8997",
        name = "Aliya Ali",
        panel = "Varg-2 Urdu",
        designation = "Madhyamik Shikshak",
        subjectsTaught = "Urdu (508)",
        mobile = "7000926795",
    ),
    TeacherRosterEntry(
        userId = "ca7496",
        rawUniqueId = "CA7496",
        name = "TANVEERUL GANI QURESHI",
        panel = "Varg-3 Lab",
        designation = "Prathmik Shikshak-vigyan",
        subjectsTaught = "Lab",
        mobile = "7000211588",
    ),
    TeacherRosterEntry(
        userId = "bv6336",
        rawUniqueId = "BV6336",
        name = "Seema Soni",
        panel = "Varg-2 Hindi",
        designation = "Madhyamik Shikshak",
        subjectsTaught = "Hindi (401)",
        mobile = "9406763025",
    ),
    TeacherRosterEntry(
        userId = "ay9387",
        rawUniqueId = "AY9387",
        name = "Mukta Jain",
        panel = "Varg-1 English",
        designation = "Ucch Madhyamik Shikshak",
        subjectsTaught = "English (052)",
        mobile = "9424659854",
    ),
    TeacherRosterEntry(
        userId = "ay9572",
        rawUniqueId = "AY9572",
        name = "Aparna Upadhyay",
        panel = "Varg-1 Biology",
        designation = "Ucch Madhyamik Shikshak",
        subjectsTaught = "Biology (231)",
        mobile = "9425838793",
    ),
    TeacherRosterEntry(
        userId = "az5132",
        rawUniqueId = "AZ5132",
        name = "Nasir Mohammad Siddiqui",
        panel = "Varg-1 Maths",
        designation = "Ucch Madhyamik Shikshak",
        subjectsTaught = "Maths (101)",
        mobile = "8770449902",
    ),
    TeacherRosterEntry(
        userId = "az5133",
        rawUniqueId = "AZ5133",
        name = "Abdul Malik Khan",
        panel = "Varg-1 History",
        designation = "Ucch Madhyamik Shikshak",
        subjectsTaught = "History (110)",
        mobile = "9406747852",
    ),
    TeacherRosterEntry(
        userId = "az5135",
        rawUniqueId = "AZ5135",
        name = "Alka Sharma",
        panel = "Varg-1 Home Science",
        designation = "Ucch Madhyamik Shikshak",
        subjectsTaught = "Home Management (610), Home Science Arts (168)",
        mobile = "8839381818",
    ),
    TeacherRosterEntry(
        userId = "az5142",
        rawUniqueId = "AZ5142",
        name = "Safeena Khan",
        panel = "Varg-3 General",
        designation = "Prathmik Shikshak",
        subjectsTaught = "Hindi, Urdu",
        mobile = "7725856569",
    ),
    TeacherRosterEntry(
        userId = "az5143",
        rawUniqueId = "AZ5143",
        name = "Kazmi Begam",
        panel = "Varg-3 General",
        designation = "Prathmik Shikshak",
        subjectsTaught = "Science, Social Studies",
        mobile = "9303635103",
    ),
    TeacherRosterEntry(
        userId = "az5144",
        rawUniqueId = "AZ5144",
        name = "Asma Khatoon",
        panel = "Varg-3 General",
        designation = "Prathmik Shikshak",
        subjectsTaught = "Anatomy (620)",
        mobile = "9301526015",
    ),
    TeacherRosterEntry(
        userId = "az5145",
        rawUniqueId = "AZ5145",
        name = "Mohammad Shakeel",
        panel = "Varg-3 General",
        designation = "Prathmik Shikshak",
        subjectsTaught = "Urdu, Social Studies",
        mobile = "8770155683",
    ),
    TeacherRosterEntry(
        userId = "az5147",
        rawUniqueId = "AZ5147",
        name = "Shamsunnisa Khan",
        panel = "Varg-2 Biology",
        designation = "Madhyamik Shikshak",
        subjectsTaught = "Science (200), El. Of Science (631)",
        mobile = "8770580706",
    ),
    TeacherRosterEntry(
        userId = "az5148",
        rawUniqueId = "AZ5148",
        name = "Saira Khursheed",
        panel = "Varg-3 General",
        designation = "Prathmik Shikshak",
        subjectsTaught = "Science, El. Of Science (631)",
        mobile = "7869542918",
    ),
    TeacherRosterEntry(
        userId = "az5155",
        rawUniqueId = "AZ5155",
        name = "Rubeena Khan",
        panel = "Varg-1 Urdu",
        designation = "Ucch Madhyamik Shikshak (UPP)",
        subjectsTaught = "Urdu (508), Urdu (055)",
        mobile = "9340860834",
    ),
    TeacherRosterEntry(
        userId = "az6847",
        rawUniqueId = "AZ6847",
        name = "Sami Ahmed Naz",
        panel = "Varg-3 Lab",
        designation = "Asstt Teacher (Science)",
        subjectsTaught = "",
        mobile = "8827574080",
    ),
    TeacherRosterEntry(
        userId = "ce2797",
        rawUniqueId = "CE2797",
        name = "RAGINI RAMTEKE",
        panel = "Varg-2 English",
        designation = "Madhyamik Shikshak",
        subjectsTaught = "English",
        mobile = "8719047432",
    ),
    TeacherRosterEntry(
        userId = "db4491",
        rawUniqueId = "DB4491",
        name = "AKHILESH DEHARIYA",
        panel = "Varg-2 Maths",
        designation = "Madhyamik Shikshak",
        subjectsTaught = "Maths",
        mobile = "7067655527",
    ),
    TeacherRosterEntry(
        userId = "gthh1767",
        rawUniqueId = "GTHH1767",
        name = "Shabana Khan",
        panel = "Varg-1 Political Science",
        designation = "Guest Teacher",
        subjectsTaught = "Political Science (130)",
        mobile = "9755440037",
    ),
    TeacherRosterEntry(
        userId = "gtjj8705",
        rawUniqueId = "GTJJ8705",
        name = "Atiqurrahman Khan",
        panel = "Varg-2 Maths",
        designation = "Guest Teacher",
        subjectsTaught = "Maths, Maths (101)",
        mobile = "8319736968",
    ),
    TeacherRosterEntry(
        userId = "gtah9057",
        rawUniqueId = "GTAH9057",
        name = "Afshan Naseem",
        panel = "Varg-2 Social Science",
        designation = "Guest Teacher",
        subjectsTaught = "Social Studies (300)",
        mobile = "9340070341",
    ),
    TeacherRosterEntry(
        userId = "gtaj4353",
        rawUniqueId = "GTAJ4353",
        name = "Arti Vishwakarma",
        panel = "Varg-3 PTI",
        designation = "Guest Teacher",
        subjectsTaught = "Sports",
        mobile = "6265813893",
    ),
    TeacherRosterEntry(
        userId = "gtaa7482",
        rawUniqueId = "GTAA7482",
        name = "Kokila Choudhary",
        panel = "Varg-2 IT",
        designation = "ICT Computer Instructor",
        subjectsTaught = "ICT",
        mobile = "9644564557",
    ),
)

fun findRosterTeacher(
    normalizedUserId: String,
    normalizedEmail: String,
): TeacherRosterEntry? {
    val cleanId = normalizedUserId.trim().lowercase()
    val cleanEmail = normalizedEmail.trim().lowercase()
    return SCHOOL_TEACHER_ROSTER.firstOrNull { entry ->
        (cleanId.isNotEmpty() && entry.userId == cleanId) ||
            (cleanEmail.isNotEmpty() && entry.email.equals(cleanEmail, ignoreCase = true))
    }
}

fun TeacherRosterEntry.toDirectoryPersonEntity(): DirectoryPersonEntity {
    val cleanSubjects = subjectsTaught.trim()
    val cleanPanel = panel.trim()
    val cleanMobile = mobile.trim()
    return DirectoryPersonEntity(
        id = "staff_$userId",
        name = name.trim(),
        roleType = DirectoryRole.STAFF.name,
        designationOrClass = designation.trim(),
        identifier = rawUniqueId.trim(),
        subjectOrSection = cleanSubjects.ifBlank { cleanPanel },
        contact = if (cleanSubjects.isNotBlank()) cleanPanel else "",
        phone = cleanMobile,
        mobile = cleanMobile,
        userId = userId.trim().lowercase(),
        email = email.trim().lowercase(),
    )
}

val SCHOOL_TEACHER_DIRECTORY_PEOPLE: List<DirectoryPersonEntity> =
    SCHOOL_TEACHER_ROSTER.map { it.toDirectoryPersonEntity() }

/**
 * Merges Firestore `directory_people` with the imported 27-teacher CSV roster so that
 * all 27 teachers appear immediately even if Firestore is empty or blocked by rules.
 * Firestore records take precedence when a teacher already exists there; missing
 * mobile/phone values are seamlessly filled from the imported roster without duplicating entries.
 * Archived/removed staff members (either marked `archived = true` in Firestore or stored in
 * [locallyArchivedIds]) are suppressed so they do not reappear on reload.
 */
fun mergeDirectoryWithRoster(
    firestorePeople: List<DirectoryPersonEntity>,
    rosterPeople: List<DirectoryPersonEntity> = SCHOOL_TEACHER_DIRECTORY_PEOPLE,
    locallyArchivedIds: Set<String> = emptySet(),
): List<DirectoryPersonEntity> {
    val rosterByUserId = rosterPeople.associateBy { it.userId.trim().lowercase() }
    val rosterByIdentifier = rosterPeople.associateBy { it.identifier.trim().lowercase() }
    val normalizedLocalArchived = locallyArchivedIds.mapTo(mutableSetOf()) { it.trim().lowercase() }

    val cleanedFirestore = firestorePeople.filterNot { person ->
        person.name.trim().equals(LEGACY_SAMPLE_TEACHER_NAME, ignoreCase = true) &&
            person.identifier.trim().equals(PRIMARY_ADMIN_TEACHER_ID, ignoreCase = true)
    }.map { person ->
        val existingNumber = person.mobile.trim().ifBlank { person.phone.trim() }
        val matchedRoster = rosterByUserId[person.userId.trim().lowercase()]
            ?: rosterByIdentifier[person.identifier.trim().lowercase()]
            ?: rosterByUserId[person.id.removePrefix("staff_").trim().lowercase()]
        if (existingNumber.isEmpty() && matchedRoster != null && matchedRoster.mobile.isNotBlank()) {
            person.copy(
                phone = matchedRoster.mobile,
                mobile = matchedRoster.mobile,
            )
        } else if (person.phone.isBlank() && existingNumber.isNotBlank()) {
            person.copy(phone = existingNumber, mobile = existingNumber)
        } else if (person.mobile.isBlank() && existingNumber.isNotBlank()) {
            person.copy(phone = existingNumber, mobile = existingNumber)
        } else {
            person
        }
    }

    val existingIds = cleanedFirestore.mapNotNullTo(mutableSetOf()) {
        it.id.trim().lowercase().takeIf { id -> id.isNotEmpty() }
    }
    val existingIdentifiers = cleanedFirestore.mapNotNullTo(mutableSetOf()) {
        it.identifier.trim().lowercase().takeIf { id -> id.isNotEmpty() }
    }
    val existingUserIds = cleanedFirestore.mapNotNullTo(mutableSetOf()) {
        it.userId.trim().lowercase().takeIf { id -> id.isNotEmpty() }
    }

    val missingRosterTeachers = rosterPeople.filter { entry ->
        val idKey = entry.id.trim().lowercase()
        val identifierKey = entry.identifier.trim().lowercase()
        val userIdKey = entry.userId.trim().lowercase()
        val isLocallyArchived = idKey in normalizedLocalArchived ||
            identifierKey in normalizedLocalArchived ||
            userIdKey in normalizedLocalArchived
        val alreadyPresent = (idKey.isNotEmpty() && idKey in existingIds) ||
            (identifierKey.isNotEmpty() && identifierKey in existingIdentifiers) ||
            (userIdKey.isNotEmpty() && (userIdKey in existingUserIds || userIdKey in existingIdentifiers))
        !isLocallyArchived && !alreadyPresent
    }

    val visibleFirestore = cleanedFirestore.filterNot { person ->
        if (person.archived) return@filterNot true
        if (DirectoryRole.fromName(person.roleType) != DirectoryRole.STAFF) return@filterNot false
        val idKey = person.id.trim().lowercase()
        val identifierKey = person.identifier.trim().lowercase()
        val userIdKey = person.userId.trim().lowercase()
        val strippedId = idKey.removePrefix("staff_")
        (idKey.isNotEmpty() && idKey in normalizedLocalArchived) ||
            (identifierKey.isNotEmpty() && identifierKey in normalizedLocalArchived) ||
            (userIdKey.isNotEmpty() && userIdKey in normalizedLocalArchived) ||
            (strippedId.isNotEmpty() && strippedId in normalizedLocalArchived)
    }

    return (visibleFirestore + missingRosterTeachers)
        .sortedWith(compareBy({ it.roleType != DirectoryRole.STAFF.name }, { it.name.lowercase() }))
}

