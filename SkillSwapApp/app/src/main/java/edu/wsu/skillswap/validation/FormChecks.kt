package edu.wsu.skillswap.validation

import edu.wsu.skillswap.data.WEEK_ORDER

// Front-end checks that run before anything reaches Room/SQLite.
// Room has no annotation for CHECK constraints, so the CHECK rules from
// skillswap_checkin2.sql (post_type, skill_level, status, day_of_week) are enforced here.
object FormChecks {

    val POST_TYPES = listOf("TEACH", "LEARN")
    val LEVELS = listOf("Beginner", "Intermediate", "Advanced")
    val STATUSES = listOf("open", "closed")

    private val namePattern = Regex("^[A-Za-z][A-Za-z .'-]{1,59}$")
    private val eduEmailPattern = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.edu$", RegexOption.IGNORE_CASE)
    private val skillPattern = Regex("^[A-Za-z0-9][A-Za-z0-9 +#./-]{1,39}$")

    /** Trims and squeezes double spaces so "  python   basics " is stored as "python basics". */
    fun tidy(text: String): String = text.trim().replace(Regex("\\s+"), " ")

    fun checkStudent(fullName: String, email: String, major: String): Map<String, String> {
        val problems = mutableMapOf<String, String>()
        val cleanName = tidy(fullName)
        val cleanEmail = email.trim()

        when {
            cleanName.isEmpty() -> problems["name"] = "Name is required"
            !namePattern.matches(cleanName) -> problems["name"] = "Use 2-60 letters (spaces, ' and - allowed)"
        }
        when {
            cleanEmail.isEmpty() -> problems["email"] = "Email is required"
            !eduEmailPattern.matches(cleanEmail) -> problems["email"] = "Enter a valid school email ending in .edu"
        }
        if (tidy(major).length > 40) problems["major"] = "Major must be 40 characters or less"
        return problems
    }

    fun checkNewPost(
        studentId: Long?,
        skillName: String,
        postType: String?,
        level: String?,
        days: Set<String>
    ): Map<String, String> {
        val problems = mutableMapOf<String, String>()
        val cleanSkill = tidy(skillName)

        if (studentId == null) problems["student"] = "Pick a student"
        when {
            cleanSkill.isEmpty() -> problems["skill"] = "Skill name is required"
            !skillPattern.matches(cleanSkill) -> problems["skill"] = "2-40 characters: letters, numbers, spaces, + # . / -"
        }
        if (postType !in POST_TYPES) problems["type"] = "Choose TEACH or LEARN"
        problems.putAll(checkLevelAndDays(level, days))
        return problems
    }

    fun checkEdit(level: String?, status: String?, days: Set<String>): Map<String, String> {
        val problems = checkLevelAndDays(level, days).toMutableMap()
        if (status !in STATUSES) problems["status"] = "Choose open or closed"
        return problems
    }

    private fun checkLevelAndDays(level: String?, days: Set<String>): Map<String, String> {
        val problems = mutableMapOf<String, String>()
        if (level !in LEVELS) problems["level"] = "Choose a skill level"
        when {
            days.isEmpty() -> problems["days"] = "Pick at least one day"
            days.any { it !in WEEK_ORDER } -> problems["days"] = "Unknown day selected"
        }
        return problems
    }
}
