package edu.wsu.skillswap.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// These four classes map 1:1 to the Check-in 2 tables. Table and column names are kept
// exactly the same as skillswap_checkin2.sql so the SQL I wrote earlier still works.

@Entity(
    tableName = "Student",
    indices = [Index(value = ["email"], unique = true)]
)
data class StudentRow(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "student_id") val studentId: Long = 0,
    @ColumnInfo(name = "full_name") val fullName: String,
    @ColumnInfo(name = "email") val email: String,
    @ColumnInfo(name = "major") val major: String?
)

@Entity(
    tableName = "Skill",
    indices = [Index(value = ["skill_name"], unique = true)]
)
data class SkillRow(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "skill_id") val skillId: Long = 0,
    @ColumnInfo(name = "skill_name") val skillName: String
)

@Entity(
    tableName = "SkillPost",
    foreignKeys = [
        ForeignKey(
            entity = StudentRow::class,
            parentColumns = ["student_id"],
            childColumns = ["student_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SkillRow::class,
            parentColumns = ["skill_id"],
            childColumns = ["skill_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["student_id"]),
        Index(value = ["skill_id", "post_type", "status"], name = "idx_post_skill_type_status")
    ]
)
data class SkillPostRow(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "post_id") val postId: Long = 0,
    @ColumnInfo(name = "student_id") val studentId: Long,
    @ColumnInfo(name = "skill_id") val skillId: Long,
    @ColumnInfo(name = "post_type") val postType: String,     // TEACH or LEARN
    @ColumnInfo(name = "skill_level") val skillLevel: String, // Beginner / Intermediate / Advanced
    @ColumnInfo(name = "status", defaultValue = "open") val status: String = "open"
)

@Entity(
    tableName = "PostAvailability",
    primaryKeys = ["post_id", "day_of_week"],
    foreignKeys = [
        ForeignKey(
            entity = SkillPostRow::class,
            parentColumns = ["post_id"],
            childColumns = ["post_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class DaySlotRow(
    @ColumnInfo(name = "post_id") val postId: Long,
    @ColumnInfo(name = "day_of_week") val dayOfWeek: String
)

// Read-only shape for the list screens (joined result, not a table).
data class PostCard(
    val postId: Long,
    val studentId: Long,
    val studentName: String,
    val skillName: String,
    val postType: String,
    val skillLevel: String,
    val status: String,
    val days: String?
) {
    val dayList: List<String>
        get() = days.orEmpty()
            .split(",")
            .filter { it.isNotBlank() }
            .sortedBy { WEEK_ORDER.indexOf(it) }
}

val WEEK_ORDER = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
