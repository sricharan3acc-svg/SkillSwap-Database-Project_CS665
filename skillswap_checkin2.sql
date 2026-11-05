-- CS665 SkillSwap Check-in 2 | SQLite | preserves all Check-in 1 facts
PRAGMA foreign_keys = ON;
DROP VIEW IF EXISTS LegacySkillPost;
DROP TABLE IF EXISTS PostAvailability;
DROP TABLE IF EXISTS SkillPost;
DROP TABLE IF EXISTS Skill;
DROP TABLE IF EXISTS Student;
CREATE TABLE Student (student_id INTEGER PRIMARY KEY, full_name TEXT NOT NULL, email TEXT NOT NULL UNIQUE, major TEXT);
CREATE TABLE Skill (skill_id INTEGER PRIMARY KEY, skill_name TEXT NOT NULL UNIQUE);
CREATE TABLE SkillPost (
 post_id INTEGER PRIMARY KEY, student_id INTEGER NOT NULL, skill_id INTEGER NOT NULL,
 post_type TEXT NOT NULL CHECK(post_type IN ('TEACH','LEARN')),
 skill_level TEXT NOT NULL CHECK(skill_level IN ('Beginner','Intermediate','Advanced')),
 status TEXT NOT NULL DEFAULT 'open' CHECK(status IN ('open','closed')),
 FOREIGN KEY(student_id) REFERENCES Student(student_id) ON DELETE CASCADE,
 FOREIGN KEY(skill_id) REFERENCES Skill(skill_id) ON DELETE RESTRICT
);
CREATE TABLE PostAvailability (
 post_id INTEGER NOT NULL, day_of_week TEXT NOT NULL CHECK(day_of_week IN ('Mon','Tue','Wed','Thu','Fri','Sat','Sun')),
 PRIMARY KEY(post_id,day_of_week), FOREIGN KEY(post_id) REFERENCES SkillPost(post_id) ON DELETE CASCADE
);
CREATE INDEX idx_post_skill_type_status ON SkillPost(skill_id,post_type,status);
INSERT INTO Student VALUES
(1,'Aarav Mehta','aarav.mehta@example.edu','Computer Science'),
(2,'Priya Nair','priya.nair@example.edu','Mathematics'),
(3,'Jordan Blake','jordan.blake@example.edu','Business'),
(4,'Maria Lopez','maria.lopez@example.edu','Mathematics'),
(5,'Daniel Kim','daniel.kim@example.edu','Computer Science');
INSERT INTO Skill VALUES (1,'SQL Basics'),(2,'Python'),(3,'Calculus I'),(4,'Excel'),(5,'Public Speaking');
INSERT INTO SkillPost VALUES
(1,1,1,'TEACH','Advanced','open'),
(2,2,2,'TEACH','Intermediate','open'),
(3,3,1,'LEARN','Beginner','open'),
(4,4,2,'LEARN','Beginner','open'),
(5,5,1,'LEARN','Beginner','open'),
(6,4,3,'TEACH','Advanced','open'),
(7,3,4,'TEACH','Intermediate','open'),
(8,2,3,'LEARN','Beginner','open'),
(9,1,5,'LEARN','Beginner','open'),
(10,5,2,'TEACH','Beginner','closed'),
(11,5,4,'LEARN','Beginner','open');
INSERT INTO PostAvailability VALUES
(1,'Mon'),(1,'Wed'),(2,'Tue'),(2,'Thu'),(3,'Mon'),(4,'Thu'),(5,'Wed'),
(6,'Fri'),(7,'Tue'),(8,'Fri'),(9,'Thu'),(10,'Mon'),(11,'Tue');
-- Reconstruct all 11 original posts with their original comma-separated day order.
CREATE VIEW LegacySkillPost AS
SELECT p.post_id,p.student_id,p.post_type,k.skill_name,p.skill_level,
 (SELECT group_concat(day_of_week,',') FROM
   (SELECT day_of_week FROM PostAvailability a WHERE a.post_id=p.post_id
    ORDER BY CASE day_of_week WHEN 'Mon' THEN 1 WHEN 'Tue' THEN 2 WHEN 'Wed' THEN 3 WHEN 'Thu' THEN 4 WHEN 'Fri' THEN 5 WHEN 'Sat' THEN 6 ELSE 7 END)) AS available_days,
 p.status FROM SkillPost p JOIN Skill k ON k.skill_id=p.skill_id;
-- Q1: SQL Basics teaching posts
SELECT * FROM LegacySkillPost WHERE post_type='TEACH' AND skill_name='SQL Basics' AND status='open';
-- Q2: SQL Basics tutors
SELECT s.full_name FROM Student s JOIN SkillPost p ON p.student_id=s.student_id JOIN Skill k ON k.skill_id=p.skill_id WHERE p.post_type='TEACH' AND p.status='open' AND k.skill_name='SQL Basics';
-- Q3: Jordan's learning requests
SELECT k.skill_name FROM Student s JOIN SkillPost p ON p.student_id=s.student_id JOIN Skill k ON k.skill_id=p.skill_id WHERE s.full_name='Jordan Blake' AND p.post_type='LEARN';
-- Q4: matches, including shared available day (new stronger match criterion)
SELECT DISTINCT tutor.full_name AS tutor_name,learner.full_name AS learner_name,k.skill_name,a.day_of_week AS shared_day
FROM SkillPost t JOIN SkillPost l ON t.skill_id=l.skill_id AND t.student_id<>l.student_id
JOIN PostAvailability a ON a.post_id=t.post_id
JOIN PostAvailability b ON b.post_id=l.post_id AND b.day_of_week=a.day_of_week
JOIN Student tutor ON tutor.student_id=t.student_id JOIN Student learner ON learner.student_id=l.student_id
JOIN Skill k ON k.skill_id=t.skill_id
WHERE t.post_type='TEACH' AND t.status='open' AND l.post_type='LEARN' AND l.status='open'
ORDER BY k.skill_name,tutor.full_name,learner.full_name;
-- Q5: unmet demand
SELECT k.skill_name FROM Skill k JOIN SkillPost p ON p.skill_id=k.skill_id WHERE p.post_type='LEARN' AND p.status='open'
EXCEPT
SELECT k.skill_name FROM Skill k JOIN SkillPost p ON p.skill_id=k.skill_id WHERE p.post_type='TEACH' AND p.status='open';
-- Integrity check: expected output is 'ok'
PRAGMA integrity_check;
PRAGMA foreign_key_check;
