
# SkillSwap Database Project – Check-in 2

**Course:** CS 665 – Database Management Systems  
**Project:** SkillSwap – Peer-to-Peer Student Skill Exchange  
**Name**:** Sricharan Cherepally - C986X996 **

---

## 1. Project Overview

SkillSwap is a peer-to-peer student skill exchange application designed to help students connect with others who can teach or learn different skills.

Students can create posts offering to teach a skill or requesting to learn one. The database stores student profiles, skills, teaching and learning posts, and availability information.

In Check-in 1, the database contained two main tables: `Student` and `SkillPost`.

For Check-in 2, the database design was improved by applying normalization concepts and separating repeated information into related tables.

The updated design focuses on reducing data redundancy, maintaining referential integrity, and supporting future application features.

## 2. Database Schema Evolution

The Check-in 2 database contains four tables.

### Student

Stores student profile information.

- `student_id` – Primary Key
- `full_name` – Student name
- `email` – Student email
- `major` – Academic major

### Skill

Stores unique skill names to avoid repeating the same skill information across multiple posts.

- `skill_id` – Primary Key
- `skill_name` – Unique skill name

### SkillPost

Stores teaching and learning posts created by students.

- `post_id` – Primary Key
- `student_id` – Foreign Key referencing Student
- `skill_id` – Foreign Key referencing Skill
- `post_type` – TEACH or LEARN

Additional post attributes are defined in the SQL implementation.

### PostAvailability

Stores availability information separately for each skill post.

- `post_id` – Foreign Key referencing SkillPost
- `day_of_week` – Available day

The final SQL file defines the keys and constraints for this table.

## 3. Normalization

The database was reviewed using First Normal Form (1NF), Second Normal Form (2NF), and Third Normal Form (3NF).

### First Normal Form (1NF)

Availability values that originally contained multiple days were separated into individual records.

This ensures that each availability field contains a single day.

### Second Normal Form (2NF)

The database design was examined for partial dependencies.

Student information was kept in the Student table rather than being repeated across skill posts.

Post information is associated with its primary key, while availability records reference their corresponding posts.

### Third Normal Form (3NF)

The final design separates student information, skill definitions, posts, and availability into related tables.

The Skill table centralizes skill names, reducing repeated information and helping maintain consistent skill definitions.

The detailed normalization analysis and functional dependencies are documented in `Check-in2_CS665.md`.

## 4. Entity Relationship Diagram

The updated ER diagram illustrates the relationships between the four tables.

The main relationships are:

- One Student can create multiple SkillPost records.
- One Skill can be referenced by multiple SkillPost records.
- One SkillPost can have multiple PostAvailability records.

The diagram is available in:

`skillswap_ER_diagram.png`

## 5. Sample Data

The database preserves the original SkillSwap sample dataset from Check-in 1.

| Table | Number of Records |
|---|---:|
| Student | 5 |
| Skill | 5 |
| SkillPost | 11 |
| PostAvailability | 13 |

The five skills represented in the dataset are:

- SQL Basics
- Python
- Calculus I
- Excel
- Public Speaking

## 6. Running the Database

The SQL implementation was tested using DB Browser for SQLite.

### Requirements

- DB Browser for SQLite
- `skillswap_checkin2.sql`

### Execution Steps

1. Open DB Browser for SQLite.
2. Click **New Database**.
3. Create a database named `skillswap.db`.
4. Open the **Execute SQL** tab.
5. Load the `skillswap_checkin2.sql` file using the Open SQL File option.
6. Click **Execute all SQL**.
7. Verify that the script finishes without errors.
8. Click **Write Changes** to save the database.
9. Open **Database Structure** to inspect the tables.
10. Use **Browse Data** or **Execute SQL** to inspect the inserted records.

## 7. Database Testing and Verification

The database was executed and tested using DB Browser for SQLite.

### Test 1: Record Count Verification

The following query was executed:

```sql
SELECT 'Student' AS table_name, COUNT(*) AS total
FROM Student
UNION ALL
SELECT 'Skill', COUNT(*) FROM Skill
UNION ALL
SELECT 'SkillPost', COUNT(*) FROM SkillPost
UNION ALL
SELECT 'PostAvailability', COUNT(*) FROM PostAvailability;
```

**Result:** The query returned 5 students, 5 skills, 11 skill posts, and 13 availability records.

### Test 2: Foreign Key Integrity

```sql
PRAGMA foreign_key_check;
```

**Result:** Zero rows were returned, indicating no existing foreign-key violations.

### Test 3: Duplicate Skill Verification

```sql
SELECT skill_name, COUNT(*) AS occurrences
FROM Skill
GROUP BY skill_name
HAVING COUNT(*) > 1;
```

**Result:** Zero rows were returned, confirming that the current Skill table contains no duplicate skill names.

### Test 4: Python Skill Verification

```sql
SELECT p.post_id, s.skill_name
FROM SkillPost p
JOIN Skill s ON p.skill_id = s.skill_id
WHERE s.skill_name = 'Python'
ORDER BY p.post_id;
```

**Result:** Python was found in posts 2, 4, and 10.

### Test 5: JOIN Query Verification

```sql
SELECT
    p.post_id,
    st.full_name,
    sk.skill_name,
    p.post_type
FROM SkillPost p
JOIN Student st ON p.student_id = st.student_id
JOIN Skill sk ON p.skill_id = sk.skill_id
ORDER BY p.post_id;
```

**Result:** The query successfully returned all 11 skill posts with their corresponding student names, skill names, and post types.

### Test 6: UNIQUE Constraint Verification

To verify that duplicate skill names cannot be inserted, the following statement was executed:

```sql
INSERT INTO Skill (skill_name)
VALUES ('Python');
```

**Result:** SQLite rejected the insertion and displayed:

```text
UNIQUE constraint failed: Skill.skill_name
```

This was an expected error, confirming that the UNIQUE constraint prevents duplicate skill names.

### Test 7: Availability Verification

```sql
SELECT
    p.post_id,
    s.skill_name,
    a.day_of_week
FROM SkillPost p
JOIN Skill s ON p.skill_id = s.skill_id
JOIN PostAvailability a ON p.post_id = a.post_id
ORDER BY p.post_id, a.day_of_week;
```

**Result:** The availability JOIN query executed successfully, confirming that individual availability records could be retrieved from the normalized database.

## 8. Database Design Improvements

The Check-in 2 implementation introduces several improvements over the original database.

**Reduced Redundancy:** Skill names are stored centrally in the Skill table instead of being repeated in every skill post.

**Improved Availability Storage:** Availability days are stored in separate records rather than being combined in a single field.

**Referential Integrity:** Foreign keys maintain relationships between students, skills, posts, and availability records.

**Data Consistency:** The UNIQUE constraint on skill names prevents duplicate skill definitions.

**Simplified Maintenance:** Changes to a skill name can be made in one location without updating multiple posts.

## 9. Future Improvements

The current Check-in 2 implementation focuses on database normalization and schema improvements.

Potential future enhancements include:

- Adding a MatchRequest table to track tutoring requests between students.
- Introducing a Session table for scheduling tutoring appointments.
- Implementing additional matching queries based on skills and availability.
- Adding application-level functionality to create, update, and manage tutoring sessions.

These features are planned improvements and are not part of the current four-table implementation.

## 10. AI Assistance Disclosure

AI assistance was used during Check-in 2 to suggest database normalization improvements, propose the separation of Skill and PostAvailability tables, generate portions of the SQL implementation, and assist with documentation.

AI was also used to guide SQL testing and explain the results.

The SQL script was executed in DB Browser for SQLite, and the following results were reviewed: record counts, foreign-key integrity, duplicate skill checks, JOIN queries, and UNIQUE constraint enforcement.

The database testing results documented above reflect the actual tests performed.


