package com.edupass.app.ui.shared

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.Color
import com.edupass.app.ui.cr.CrStudent

/**
 * Result returned by [CrAssignmentStore.assignCr] so the UI can show accurate
 * feedback without throwing exceptions.
 */
enum class CrAssignResult {
    ASSIGNED,
    ALREADY_ASSIGNED,
    LIMIT_REACHED
}

/**
 * Read-only permission status mirrored from the Student/Faculty permission workflow.
 */
enum class CrPermissionStatus(
    val label: String,
    val badgeBg: Color,
    val badgeText: Color
) {
    APPROVED("Approved", Color(0xFFDCFCE7), Color(0xFF15803D)),
    PENDING("Pending", Color(0xFFFEF3C7), Color(0xFFB45309)),
    REJECTED("Rejected", Color(0xFFFEE2E2), Color(0xFFB91C1C))
}

/**
 * Read-only permission letter / pass record visible to the CR for their section.
 */
data class CrPermissionRecord(
    val id: String,
    val section: String,
    val studentName: String,
    val rollNumber: String,
    val category: String,
    val title: String,
    val destination: String,
    val dateTime: String,
    val status: CrPermissionStatus
)

/**
 * Single shared in-memory source of truth for CR (Class Representative) section
 * assignments (up to 2 CRs per section, matching the SQL `enforce_max_two_crs` trigger)
 * and view-only section permission records.
 *
 * No persistence layer (Room/DataStore/SharedPreferences) exists in the app, so
 * assignments live in memory for the current process and reset on app restart.
 * Backed by Compose `mutableStateMapOf` so Faculty and Student screens recompose reactively.
 */
object CrAssignmentStore {

    const val DEFAULT_SECTION = "B"
    const val DEFAULT_DEPARTMENT = "CSE"
    const val DEFAULT_DEMO_STUDENT_ROLL = "22CSE1047"
    const val MIN_TARGET_CRS_PER_SECTION = 1
    const val MAX_CRS_PER_SECTION = 2

    // section letter -> deduplicated set of assigned CR roll numbers (reactive Compose state map)
    private val _crAssignments = mutableStateMapOf<String, Set<String>>()
    val crAssignments: Map<String, Set<String>>
        get() = _crAssignments

    // section letter -> students in that section
    private val _studentsBySection = mutableMapOf<String, List<CrStudent>>()
    val studentsBySection: Map<String, List<CrStudent>>
        get() = _studentsBySection

    // section letter -> permission records (read-only for CR)
    private val _permissionsBySection = mutableMapOf<String, List<CrPermissionRecord>>()

    val allSections: List<String> = listOf("A", "B", "C", "D", "E", "F")

    init {
        seedStudents()
        seedPermissions()
        // Pre-seed Section B with Arjun Kumar (22CSE1047) so demo flows work out of the box
        // while keeping one slot open to test assigning a second CR (max 2 per section).
        _crAssignments[DEFAULT_SECTION] = linkedSetOf(DEFAULT_DEMO_STUDENT_ROLL)
    }

    private fun seedStudents() {
        _studentsBySection["A"] = listOf(
            CrStudent("Aarav Mehta", "22CSE1001", "Inside"),
            CrStudent("Diya Nair", "22CSE1002", "Outside"),
            CrStudent("Kabir Singh", "22CSE1003", "Inside"),
            CrStudent("Zara Khan", "22CSE1004", "On Leave")
        )
        _studentsBySection["B"] = listOf(
            CrStudent("Arjun Kumar", "22CSE1047", "Inside"),
            CrStudent("Riya Shah", "22CSE1012", "Outside"),
            CrStudent("Kiran Nair", "22CSE1088", "Inside"),
            CrStudent("Meera Iyer", "22CSE1099", "Outside"),
            CrStudent("Sanya Reddy", "22CSE1055", "Inside"),
            CrStudent("Vikram Singh", "22CSE1067", "Outside"),
            CrStudent("Neha Desai", "22CSE1078", "On Leave"),
            CrStudent("Aditya Pillai", "22CSE1089", "Inside")
        )
        _studentsBySection["C"] = listOf(
            CrStudent("Ishaan Verma", "22CSE1021", "Inside"),
            CrStudent("Ananya Rao", "22CSE1022", "Outside"),
            CrStudent("Rohan Das", "22CSE1023", "Inside")
        )
        _studentsBySection["D"] = listOf(
            CrStudent("Sneha Gupta", "22CSE1031", "Inside"),
            CrStudent("Arjun Malhotra", "22CSE1032", "Outside")
        )
        _studentsBySection["E"] = listOf(
            CrStudent("Kavya Joshi", "22CSE1041", "Inside"),
            CrStudent("Ritik Shah", "22CSE1042", "Outside"),
            CrStudent("Pooja Menon", "22CSE1043", "On Leave")
        )
        _studentsBySection["F"] = listOf(
            CrStudent("Dev Patel", "22CSE1051", "Inside"),
            CrStudent("Alia Bose", "22CSE1052", "Outside"),
            CrStudent("Samir Khan", "22CSE1053", "Inside")
        )
    }

    /**
     * Minimal realistic sample permission records reusing the same student names,
     * roll numbers, categories, and venues already shown in Student & Faculty screens.
     */
    private fun seedPermissions() {
        _permissionsBySection["A"] = listOf(
            CrPermissionRecord(
                id = "CP-2025-00411",
                section = "A",
                studentName = "Diya Nair",
                rollNumber = "22CSE1002",
                category = "WORKSHOP",
                title = "Cloud Foundations Workshop",
                destination = "TechHub Auditorium",
                dateTime = "12 Jun 2025 \u00B7 11:00\u201313:00",
                status = CrPermissionStatus.APPROVED
            ),
            CrPermissionRecord(
                id = "CP-2025-00412",
                section = "A",
                studentName = "Zara Khan",
                rollNumber = "22CSE1004",
                category = "MEDICAL",
                title = "Medical appointment leave",
                destination = "City Care Clinic",
                dateTime = "18 Jun 2025 \u00B7 09:30\u201312:00",
                status = CrPermissionStatus.PENDING
            )
        )
        _permissionsBySection["B"] = listOf(
            CrPermissionRecord(
                id = "CP-2025-00482",
                section = "B",
                studentName = "Arjun Kumar",
                rollNumber = "22CSE1047",
                category = "WORKSHOP",
                title = "Cloud Foundations Workshop",
                destination = "TechHub Auditorium",
                dateTime = "12 Jun 2025 \u00B7 11:00\u201313:00",
                status = CrPermissionStatus.APPROVED
            ),
            CrPermissionRecord(
                id = "CP-2025-00483",
                section = "B",
                studentName = "Riya Shah",
                rollNumber = "22CSE1012",
                category = "INTERNSHIP",
                title = "Internship at Nexora Labs",
                destination = "Nexora Labs, Koramangala",
                dateTime = "18 Jun 2025 \u00B7 10:00\u201314:00",
                status = CrPermissionStatus.PENDING
            ),
            CrPermissionRecord(
                id = "CP-2025-00484",
                section = "B",
                studentName = "Kiran Nair",
                rollNumber = "22CSE1088",
                category = "WORKSHOP",
                title = "AI Systems Seminar",
                destination = "Seminar Hall A",
                dateTime = "18 Jun 2025 \u00B7 11:00\u201313:00",
                status = CrPermissionStatus.PENDING
            ),
            CrPermissionRecord(
                id = "CP-2025-00485",
                section = "B",
                studentName = "Meera Iyer",
                rollNumber = "22CSE1099",
                category = "MEDICAL",
                title = "Medical checkup pass",
                destination = "Campus Health Center",
                dateTime = "18 Jun 2025 \u00B7 13:00\u201315:00",
                status = CrPermissionStatus.APPROVED
            ),
            CrPermissionRecord(
                id = "CP-2025-00486",
                section = "B",
                studentName = "Vikram Singh",
                rollNumber = "22CSE1067",
                category = "COMPANY VISIT",
                title = "Company visit \u00B7 Orion Systems",
                destination = "Orion Systems",
                dateTime = "24 Jun 2025 \u00B7 14:00\u201317:00",
                status = CrPermissionStatus.REJECTED
            )
        )
        _permissionsBySection["C"] = listOf(
            CrPermissionRecord(
                id = "CP-2025-00501",
                section = "C",
                studentName = "Ananya Rao",
                rollNumber = "22CSE1022",
                category = "INTERNSHIP",
                title = "Internship orientation",
                destination = "Delta Tech Park",
                dateTime = "19 Jun 2025 \u00B7 10:00\u201313:00",
                status = CrPermissionStatus.APPROVED
            )
        )
        _permissionsBySection["D"] = listOf(
            CrPermissionRecord(
                id = "CP-2025-00511",
                section = "D",
                studentName = "Arjun Malhotra",
                rollNumber = "22CSE1032",
                category = "WORKSHOP",
                title = "Embedded Systems Lab",
                destination = "Block C Lab 2",
                dateTime = "20 Jun 2025 \u00B7 14:00\u201316:00",
                status = CrPermissionStatus.PENDING
            )
        )
        _permissionsBySection["E"] = listOf(
            CrPermissionRecord(
                id = "CP-2025-00521",
                section = "E",
                studentName = "Ritik Shah",
                rollNumber = "22CSE1042",
                category = "COMPANY VISIT",
                title = "Industry Visit",
                destination = "Vertex Labs",
                dateTime = "21 Jun 2025 \u00B7 09:30\u201315:00",
                status = CrPermissionStatus.APPROVED
            ),
            CrPermissionRecord(
                id = "CP-2025-00522",
                section = "E",
                studentName = "Pooja Menon",
                rollNumber = "22CSE1043",
                category = "MEDICAL",
                title = "Medical leave request",
                destination = "City Hospital",
                dateTime = "21 Jun 2025 \u00B7 11:00\u201314:00",
                status = CrPermissionStatus.PENDING
            )
        )
        _permissionsBySection["F"] = listOf(
            CrPermissionRecord(
                id = "CP-2025-00531",
                section = "F",
                studentName = "Alia Bose",
                rollNumber = "22CSE1052",
                category = "WORKSHOP",
                title = "Security Basics Bootcamp",
                destination = "Main Auditorium",
                dateTime = "22 Jun 2025 \u00B7 10:00\u201312:30",
                status = CrPermissionStatus.APPROVED
            )
        )
    }

    /** Returns the normalized roll numbers currently assigned as CRs for a section. */
    fun getCrRollsForSection(section: String): Set<String> {
        return _crAssignments[section] ?: emptySet()
    }

    /** Returns all assigned CR students for a section (reactive via `_crAssignments`). */
    fun getCrsForSection(section: String): List<CrStudent> {
        val rolls = _crAssignments[section] ?: return emptyList()
        val students = _studentsBySection[section] ?: return emptyList()
        return rolls.mapNotNull { roll ->
            students.firstOrNull { it.rollNumber.equals(roll, ignoreCase = true) }
        }
    }

    /**
     * Reactive lookup returning the section letter where [studentId] is currently a CR,
     * or null if the student is not assigned as a CR in any section.
     */
    fun getAssignedSectionForStudent(studentId: String): String? {
        val normalized = studentId.trim()
        if (normalized.isEmpty()) return null
        return _crAssignments.entries.firstOrNull { (_, rolls) ->
            rolls.any { it.equals(normalized, ignoreCase = true) }
        }?.key
    }

    /** True if [studentId] is currently assigned as a CR in any section (case-insensitive). */
    fun isStudentCr(studentId: String): Boolean {
        return getAssignedSectionForStudent(studentId) != null
    }

    /** Finds a student and their section by roll number (trimmed, case-insensitive). */
    fun findStudentByRoll(studentId: String): Pair<String, CrStudent>? {
        val normalized = studentId.trim()
        if (normalized.isEmpty()) return null
        for ((section, students) in _studentsBySection) {
            val match = students.firstOrNull { it.rollNumber.equals(normalized, ignoreCase = true) }
            if (match != null) return section to match
        }
        return null
    }

    /** Returns the students list for a section (empty if missing). */
    fun getStudentsForSection(section: String): List<CrStudent> {
        return _studentsBySection[section] ?: emptyList()
    }

    /** Returns the read-only permission records for a section. */
    fun getPermissionsForSection(section: String): List<CrPermissionRecord> {
        return _permissionsBySection[section] ?: emptyList()
    }

    /** Returns the latest permission record for a specific student in a section, or null. */
    fun getPermissionForStudent(section: String, rollNumber: String): CrPermissionRecord? {
        return _permissionsBySection[section]?.firstOrNull {
            it.rollNumber.equals(rollNumber, ignoreCase = true)
        }
    }

    /**
     * Assigns a student as CR of a section (up to [MAX_CRS_PER_SECTION] = 2).
     * Deduplicates safely and never throws on duplicate or max-limit attempts.
     * Also removes the student from any other section first so each student CRs one section.
     */
    fun assignCr(section: String, rollNumber: String): CrAssignResult {
        val normalized = rollNumber.trim().uppercase()
        if (normalized.isEmpty()) return CrAssignResult.ALREADY_ASSIGNED

        val currentSet = _crAssignments[section] ?: emptySet()
        if (currentSet.any { it.equals(normalized, ignoreCase = true) }) {
            return CrAssignResult.ALREADY_ASSIGNED
        }
        if (currentSet.size >= MAX_CRS_PER_SECTION) {
            return CrAssignResult.LIMIT_REACHED
        }

        // Remove this student from any other section without mutating while iterating.
        val otherSections = _crAssignments.entries
            .filter { (sec, rolls) ->
                sec != section && rolls.any { it.equals(normalized, ignoreCase = true) }
            }
            .map { it.key }
        otherSections.forEach { oldSection ->
            val updated = (_crAssignments[oldSection] ?: emptySet())
                .filterNot { it.equals(normalized, ignoreCase = true) }
                .toCollection(linkedSetOf())
            if (updated.isEmpty()) {
                _crAssignments.remove(oldSection)
            } else {
                _crAssignments[oldSection] = updated
            }
        }

        val updatedSet = LinkedHashSet(currentSet)
        updatedSet.add(normalized)
        _crAssignments[section] = updatedSet
        return CrAssignResult.ASSIGNED
    }

    /** Removes a specific student from a section's CR list. */
    fun removeCr(section: String, rollNumber: String) {
        val normalized = rollNumber.trim()
        val currentSet = _crAssignments[section] ?: return
        val updatedSet = currentSet
            .filterNot { it.equals(normalized, ignoreCase = true) }
            .toCollection(linkedSetOf())
        if (updatedSet.isEmpty()) {
            _crAssignments.remove(section)
        } else {
            _crAssignments[section] = updatedSet
        }
    }
}
