package edu.wsu.skillswap.data

import android.database.sqlite.SQLiteConstraintException
import android.util.Log
import androidx.room.withTransaction
import edu.wsu.skillswap.DevFlags
import edu.wsu.skillswap.validation.FormChecks

sealed interface SaveOutcome {
    data class Saved(val rowId: Long) : SaveOutcome
    data class Rejected(val problems: Map<String, String>) : SaveOutcome
}

data class EditSnapshot(
    val card: PostCard,
    val level: String,
    val status: String,
    val days: Set<String>
)

class SwapRepository(private val swapDb: SkillSwapDb) {

    private val dao = swapDb.swapDao()

    val postCards = dao.watchPostCards()
    val students = dao.watchStudents()
    val skills = dao.watchSkills()

    suspend fun addStudent(fullName: String, email: String, major: String): SaveOutcome {
        val problems = FormChecks.checkStudent(fullName, email, major).toMutableMap()
        val cleanEmail = email.trim().lowercase()
        if ("email" !in problems && dao.emailCount(cleanEmail) > 0) {
            problems["email"] = "A student with this email already exists"
        }
        if (problems.isNotEmpty()) return SaveOutcome.Rejected(problems)

        return guardConstraints {
            val newId = dao.insertStudent(
                StudentRow(
                    fullName = FormChecks.tidy(fullName),
                    email = cleanEmail,
                    major = FormChecks.tidy(major).ifEmpty { null }
                )
            )
            SaveOutcome.Saved(newId)
        }
    }

    suspend fun addPost(
        studentId: Long?,
        skillName: String,
        postType: String?,
        level: String?,
        days: Set<String>
    ): SaveOutcome {
        val problems = FormChecks.checkNewPost(studentId, skillName, postType, level, days).toMutableMap()
        if (problems.isNotEmpty()) return SaveOutcome.Rejected(problems)

        // the checks above guarantee these are non-null
        val owner = studentId!!
        val type = postType!!
        val lvl = level!!
        if (dao.studentCount(owner) == 0) return SaveOutcome.Rejected(mapOf("student" to "That student no longer exists"))

        val cleanSkill = FormChecks.tidy(skillName)
        val existingSkill = dao.skillByName(cleanSkill)
        if (existingSkill != null && dao.openDuplicateCount(owner, existingSkill.skillId, type, -1) > 0) {
            return SaveOutcome.Rejected(mapOf("skill" to "This student already has an open $type post for ${existingSkill.skillName}"))
        }

        return guardConstraints {
            val newPostId = swapDb.withTransaction {
                // reuse the Skill row if it exists (case-insensitive), otherwise create it
                val skillId = existingSkill?.skillId ?: dao.insertSkill(SkillRow(skillName = cleanSkill))
                val postId = dao.insertPost(
                    SkillPostRow(studentId = owner, skillId = skillId, postType = type, skillLevel = lvl)
                )
                dao.insertDays(days.map { DaySlotRow(postId, it) })
                postId
            }
            SaveOutcome.Saved(newPostId)
        }
    }

    suspend fun loadForEdit(postId: Long): EditSnapshot? {
        val card = dao.postCardById(postId) ?: return null
        return EditSnapshot(card, card.skillLevel, card.status, card.dayList.toSet())
    }

    suspend fun saveEdit(postId: Long, level: String?, status: String?, days: Set<String>): SaveOutcome {
        val problems = FormChecks.checkEdit(level, status, days)
        if (problems.isNotEmpty()) return SaveOutcome.Rejected(problems)

        val current = dao.postRow(postId) ?: return SaveOutcome.Rejected(mapOf("form" to "Post not found"))
        if (status == "open" && current.status == "closed" &&
            dao.openDuplicateCount(current.studentId, current.skillId, current.postType, postId) > 0
        ) {
            return SaveOutcome.Rejected(mapOf("status" to "Another open post already covers this skill"))
        }

        return guardConstraints {
            swapDb.withTransaction {
                // days the post had before this save
                val daysBefore = dao.daysFor(postId).toSet()
                val edited = current.copy(skillLevel = level!!, status = status!!)

                if (DevFlags.USE_REPLACE_SAVE) {
                    dao.replacePostLegacy(edited)   // INSERT OR REPLACE -> hidden DELETE -> cascade
                } else {
                    dao.updatePost(edited)          // UPDATE only touches SkillPost
                }

                // only rewrite availability when the user actually changed the days
                if (daysBefore != days) {
                    dao.clearDays(postId)
                    dao.insertDays(days.map { DaySlotRow(postId, it) })
                }
                Unit
            }
            SaveOutcome.Saved(postId)
        }
    }

    suspend fun tutorsFor(learnPostId: Long): Pair<PostCard?, List<PostCard>> =
        dao.postCardById(learnPostId) to dao.tutorMatches(learnPostId)

    // Last safety net: if a constraint still fails in SQLite, show a message instead of crashing.
    private suspend fun guardConstraints(block: suspend () -> SaveOutcome): SaveOutcome =
        try {
            block()
        } catch (e: SQLiteConstraintException) {
            Log.e(SkillSwapDb.SQL_LOG_TAG, "Constraint failed", e)
            SaveOutcome.Rejected(mapOf("form" to "Database rejected the save: ${e.message}"))
        }
}
