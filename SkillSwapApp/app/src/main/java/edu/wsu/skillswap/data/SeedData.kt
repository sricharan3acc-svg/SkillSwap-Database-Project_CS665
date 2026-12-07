package edu.wsu.skillswap.data

import androidx.sqlite.db.SupportSQLiteDatabase

// Same sample data as skillswap_checkin2.sql: 5 students, 5 skills, 11 posts, 13 day rows.
// Runs once, the first time the database file is created.
object SeedData {

    fun loadCheckin2Rows(db: SupportSQLiteDatabase) {
        db.execSQL(
            """INSERT INTO Student (student_id, full_name, email, major) VALUES
               (1, 'Aarav Mehta',  'aarav.mehta@example.edu',  'Computer Science'),
               (2, 'Priya Nair',   'priya.nair@example.edu',   'Mathematics'),
               (3, 'Jordan Blake', 'jordan.blake@example.edu', 'Business'),
               (4, 'Maria Lopez',  'maria.lopez@example.edu',  'Mathematics'),
               (5, 'Daniel Kim',   'daniel.kim@example.edu',   'Computer Science')"""
        )
        db.execSQL(
            """INSERT INTO Skill (skill_id, skill_name) VALUES
               (1, 'SQL Basics'), (2, 'Python'), (3, 'Calculus I'), (4, 'Excel'), (5, 'Public Speaking')"""
        )
        db.execSQL(
            """INSERT INTO SkillPost (post_id, student_id, skill_id, post_type, skill_level, status) VALUES
               (1, 1, 1, 'TEACH', 'Advanced',     'open'),
               (2, 2, 2, 'TEACH', 'Intermediate', 'open'),
               (3, 3, 1, 'LEARN', 'Beginner',     'open'),
               (4, 4, 2, 'LEARN', 'Beginner',     'open'),
               (5, 5, 1, 'LEARN', 'Beginner',     'open'),
               (6, 4, 3, 'TEACH', 'Advanced',     'open'),
               (7, 3, 4, 'TEACH', 'Intermediate', 'open'),
               (8, 2, 3, 'LEARN', 'Beginner',     'open'),
               (9, 1, 5, 'LEARN', 'Beginner',     'open'),
               (10, 5, 2, 'TEACH', 'Beginner',    'closed'),
               (11, 5, 4, 'LEARN', 'Beginner',    'open')"""
        )
        db.execSQL(
            """INSERT INTO PostAvailability (post_id, day_of_week) VALUES
               (1, 'Mon'), (1, 'Wed'), (2, 'Tue'), (2, 'Thu'), (3, 'Mon'), (4, 'Thu'), (5, 'Wed'),
               (6, 'Fri'), (7, 'Tue'), (8, 'Fri'), (9, 'Thu'), (10, 'Mon'), (11, 'Tue')"""
        )
    }
}
