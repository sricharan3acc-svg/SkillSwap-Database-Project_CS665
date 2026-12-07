package edu.wsu.skillswap.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// Shared SELECT for anything that shows a post card. The days come back as one
// comma string (like the LegacySkillPost view) and get sorted in Kotlin.
private const val CARD_COLUMNS = """
    SELECT p.post_id AS postId, p.student_id AS studentId, s.full_name AS studentName,
           k.skill_name AS skillName, p.post_type AS postType, p.skill_level AS skillLevel,
           p.status AS status,
           (SELECT group_concat(a.day_of_week, ',') FROM PostAvailability a
             WHERE a.post_id = p.post_id) AS days
    FROM SkillPost p
    JOIN Student s ON s.student_id = p.student_id
    JOIN Skill k ON k.skill_id = p.skill_id
"""

@Dao
interface SwapDao {

    // ---------- reads ----------

    @Query("$CARD_COLUMNS ORDER BY p.post_id")
    fun watchPostCards(): Flow<List<PostCard>>

    @Query("$CARD_COLUMNS WHERE p.post_id = :postId")
    suspend fun postCardById(postId: Long): PostCard?

    @Query("SELECT * FROM Student ORDER BY full_name")
    fun watchStudents(): Flow<List<StudentRow>>

    @Query("SELECT * FROM Skill ORDER BY skill_name")
    fun watchSkills(): Flow<List<SkillRow>>

    @Query("SELECT * FROM Skill WHERE skill_name = :name COLLATE NOCASE LIMIT 1")
    suspend fun skillByName(name: String): SkillRow?

    @Query("SELECT COUNT(*) FROM Student WHERE email = :email COLLATE NOCASE")
    suspend fun emailCount(email: String): Int

    @Query("SELECT COUNT(*) FROM Student WHERE student_id = :studentId")
    suspend fun studentCount(studentId: Long): Int

    @Query(
        """SELECT COUNT(*) FROM SkillPost
           WHERE student_id = :studentId AND skill_id = :skillId AND post_type = :postType
             AND status = 'open' AND post_id <> :ignorePostId"""
    )
    suspend fun openDuplicateCount(studentId: Long, skillId: Long, postType: String, ignorePostId: Long): Int

    @Query("SELECT * FROM SkillPost WHERE post_id = :postId")
    suspend fun postRow(postId: Long): SkillPostRow?

    @Query("SELECT day_of_week FROM PostAvailability WHERE post_id = :postId")
    suspend fun daysFor(postId: Long): List<String>

    // Same logic as the matching query from Check-in 1/2: same skill, opposite post type,
    // tutor post still open, different student, and at least one shared day.
    @Query(
        """
        SELECT DISTINCT t.post_id AS postId, t.student_id AS studentId, ts.full_name AS studentName,
               k.skill_name AS skillName, t.post_type AS postType, t.skill_level AS skillLevel,
               t.status AS status,
               (SELECT group_concat(a.day_of_week, ',') FROM PostAvailability a
                 WHERE a.post_id = t.post_id) AS days
        FROM SkillPost l
        JOIN SkillPost t ON t.skill_id = l.skill_id AND t.post_type = 'TEACH'
                        AND t.status = 'open' AND t.student_id <> l.student_id
        JOIN PostAvailability la ON la.post_id = l.post_id
        JOIN PostAvailability ta ON ta.post_id = t.post_id AND ta.day_of_week = la.day_of_week
        JOIN Student ts ON ts.student_id = t.student_id
        JOIN Skill k ON k.skill_id = t.skill_id
        WHERE l.post_id = :learnPostId
        ORDER BY t.post_id
        """
    )
    suspend fun tutorMatches(learnPostId: Long): List<PostCard>

    // ---------- writes ----------

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStudent(row: StudentRow): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSkill(row: SkillRow): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPost(row: SkillPostRow): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDays(rows: List<DaySlotRow>)

    // Plain UPDATE ... WHERE post_id = ?  (child rows are left alone)
    @Update
    suspend fun updatePost(row: SkillPostRow): Int

    // The original save method. Room turns this into INSERT OR REPLACE, which SQLite runs
    // as DELETE + INSERT, so ON DELETE CASCADE quietly wipes the PostAvailability rows.
    // Only used when DevFlags.USE_REPLACE_SAVE is true (see Check-in 3, Section 6).
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replacePostLegacy(row: SkillPostRow): Long

    @Query("DELETE FROM PostAvailability WHERE post_id = :postId")
    suspend fun clearDays(postId: Long)
}
