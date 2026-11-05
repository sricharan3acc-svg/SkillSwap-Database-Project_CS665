# CS 665 Semester Project — Check-in 2
## SkillSwap: Normalization and Architectural Evolution
**Student:** Sricharan Cherepally (C986X996)  


## 1. Overview and continuity
SkillSwap helps students post skills they can teach or want to learn, then matches tutors and learners. Check-in 1 deliberately started with `Student(student_id, full_name, email, major)` and `SkillPost(post_id, student_id, post_type, skill_name, skill_level, available_days, status)`. This check-in keeps the original five students, eleven posts, post IDs, statuses, and day values, while addressing repeated skill names and comma-separated availability. Appointment scheduling remains a stretch goal; adding it now would introduce data not present in Check-in 1.

## 2. Problems in the original design
- `available_days` stored `Mon,Wed` or `Tue,Thu` in one cell. Individual days could not be reliably indexed, constrained, or joined.
- `skill_name` was repeated in many posts. Inconsistent spelling could prevent matches; changing a displayed skill name would require multiple updates.
- `Student` information was already stored separately and linked with a foreign key, which was a good starting point.
- `TEACH` and `LEARN` share identical stored attributes. Keeping `post_type` in a single `SkillPost` table avoids unnecessary duplicated tables; a separate tutor-skill junction table would only be needed if we modeled durable tutor qualifications independent of posts.

## 3. Functional dependencies and keys
**Original relations:**
- `student_id → full_name, email, major` (and `email → student_id` because email is unique).
- `post_id → student_id, post_type, skill_name, skill_level, available_days, status`.
- `skill_name` does **not** determine `skill_level`, since levels belong to individual posts.

**Final relations:**
- `Student`: `student_id → full_name, email, major`; `email → student_id`. Candidate keys: `student_id`, `email`.
- `Skill`: `skill_id → skill_name`; `skill_name → skill_id`. Candidate keys: `skill_id`, `skill_name`.
- `SkillPost`: `post_id → student_id, skill_id, post_type, skill_level, status`.
- `PostAvailability`: composite key `(post_id, day_of_week)`; there are no non-key attributes.

The application imposes no rule that a student's major determines a skill, or that one skill has a fixed level. Such dependencies would be incorrect.

## 4. Normalization, step by step
### Starting point (not 1NF)
The Check-in 1 `SkillPost` row `(1, 1, TEACH, SQL Basics, Advanced, 'Mon,Wed', open)` contains a list of days in a single attribute. Although SQLite stores this as text, the application treats it as multiple day values, so it is not atomic for this data model.

### 1NF: make each availability value atomic
For the demonstration, expand each original post into one row per day in `PostDay_1NF(post_id, day_of_week, student_id, post_type, skill_name, skill_level, status)`. Its composite key is `(post_id, day_of_week)`. Examples:

| post_id | day_of_week | student_id | post_type | skill_name | skill_level | status |
|---|---|---|---|---|---|---|
| 1 | Mon | 1 | TEACH | SQL Basics | Advanced | open |
| 1 | Wed | 1 | TEACH | SQL Basics | Advanced | open |
| 2 | Tue | 2 | TEACH | Python | Intermediate | open |
| 2 | Thu | 2 | TEACH | Python | Intermediate | open |
| 3 | Mon | 3 | LEARN | SQL Basics | Beginner | open |

All other original posts expand in the same way. Eleven posts produce **13** day rows, not eleven: posts 1 and 2 each contribute two days. This 1NF relation still repeats post attributes across days.

### 2NF: remove partial dependencies
In `PostDay_1NF`, `post_id → student_id, post_type, skill_name, skill_level, status` depends on only part of the composite key `(post_id, day_of_week)`. Separate it into:

- `Post_2NF(post_id PK, student_id, post_type, skill_name, skill_level, status)` — 11 rows.
- `PostAvailability(post_id PK/FK, day_of_week PK)` — 13 rows; composite primary key `(post_id, day_of_week)`.

The already separate `Student` table stays unchanged. This removes repeated post attributes for multi-day posts. Joining on `post_id` recreates the 1NF rows exactly, without inventing or dropping days.

### 3NF: extract shared skill definitions
In the Check-in 1 data, `skill_name` is only a text value on each post; strictly speaking, the 2NF `Post_2NF` table has no demonstrated non-key-to-non-key functional dependency involving `skill_name`. **Therefore a separate Skill table is a useful reference-data and integrity improvement, not a mathematically required 3NF decomposition of that table.** We add `Skill(skill_id PK, skill_name UNIQUE)` and replace `Post_2NF.skill_name` with `SkillPost.skill_id FK`.

Final schema:

| Relation | Primary key | Foreign keys | Purpose |
|---|---|---|---|
| Student | student_id | — | Student identity and profile |
| Skill | skill_id | — | Canonical skill names |
| SkillPost | post_id | student_id → Student; skill_id → Skill | Teaching and learning posts |
| PostAvailability | (post_id, day_of_week) | post_id → SkillPost | Atomic available days |

Each final relation satisfies 3NF: every nontrivial functional dependency has a superkey on its left side (in fact, the listed relations satisfy BCNF under these assumptions). The decomposition preserves the original post facts through the `LegacySkillPost` view in the SQL file.

## 5. ER diagram
See `skillswap_ER_diagram.png` for a visual ER diagram. The same relationships are shown below in Mermaid:

```mermaid
erDiagram
    Student ||--o{ SkillPost : creates
    Skill ||--o{ SkillPost : categorizes
    SkillPost ||--o{ PostAvailability : has
    Student {
      INTEGER student_id PK
      TEXT full_name
      TEXT email UK
      TEXT major
    }
    Skill {
      INTEGER skill_id PK
      TEXT skill_name UK
    }
    SkillPost {
      INTEGER post_id PK
      INTEGER student_id FK
      INTEGER skill_id FK
      TEXT post_type
      TEXT skill_level
      TEXT status
    }
    PostAvailability {
      INTEGER post_id PK,FK
      TEXT day_of_week PK
    }
```

## 6. Anomalies and their resolution
**Update anomaly:** If `Python` were renamed, multiple `SkillPost.skill_name` values would have to change; missing one could break matching. In the new design, the canonical name is stored once in `Skill` and posts reference its ID.

**Insertion anomaly:** Previously, a skill could only be represented if somebody created a post. Now `Skill` can store a valid skill before a student creates a post.

**Deletion anomaly:** Deleting the last `Public Speaking` post would erase the only stored mention of that skill. Now deleting a post does not delete the skill catalog entry.

**Availability anomaly:** Searching for `Mon` using substring matching could be fragile, and the database could not reject an invalid day embedded in free text. The new `PostAvailability` relation constrains each day to an allowed value, avoids duplicate days per post, and supports joins on shared days.

## 7. Data integrity and preservation
The SQLite implementation enforces primary keys, unique emails and skill names, foreign keys, allowed post types, levels, statuses, and weekdays. `ON DELETE CASCADE` removes a student's posts and their availability rows; deleting a referenced skill is restricted. SQLite foreign-key enforcement is explicitly enabled using `PRAGMA foreign_keys = ON`.

**Preservation checks:** Original: 5 students, 11 posts, 5 distinct skills. Final: 5 students, 5 skills, 11 posts, 13 day rows. Post 1 retains Monday and Wednesday; post 2 retains Tuesday and Thursday; closed post 10 stays closed. The `LegacySkillPost` view reconstructs all eleven Check-in 1 rows, including their original comma-separated availability values in weekday order. The original skill-based matching query still yields five pairs. A new optional shared-day criterion can further filter matches without changing stored facts.

## 8. Query support
The accompanying SQL script includes updated versions of all five Check-in 1 queries: SQL Basics offers, SQL Basics tutors, Jordan's learning requests, tutor/learner matching, and unmet demand. The new matching query checks both a shared `skill_id` and an overlapping availability day. The original five skill-based matches all happen to have at least one shared day in this sample dataset; the extra check becomes useful when new posts are added.

## 9. Problem-Solving Journey and Testing Experience

For Check-in 2, I focused on understanding how normalization improves the database structure of my SkillSwap application. The original design stored student information and skill posts in two tables. The updated design separates skills and availability into their own tables to reduce repeated information and improve data consistency.

I used DB Browser for SQLite to execute and test the updated SQL script. First, I checked whether the original records were preserved after normalization. I executed SQL queries to count the records and confirmed that the database contained 5 students, 5 skills, 11 skill posts, and 13 availability records.

Next, I checked the relationships between tables using `PRAGMA foreign_key_check`, which returned zero violations. I also executed JOIN queries to retrieve student names, skill names, and post types. The query successfully returned all 11 skill posts, confirming that the information could be reconstructed from the normalized tables.

To test data integrity, I intentionally attempted to insert another skill named Python. SQLite returned the error `UNIQUE constraint failed: Skill.skill_name`. This was an expected error and demonstrated that the database prevents duplicate skill names.

Finally, I tested the availability records using a JOIN between SkillPost, Skill, and PostAvailability. The query executed successfully, confirming that availability information could be retrieved from separate records.

These tests helped me verify the updated database structure and understand how normalization, foreign keys, and uniqueness constraints contribute to data consistency.

AI assistance was used to suggest the database design, generate parts of the SQL implementation, and guide the testing process. I executed the tests in DB Browser for SQLite and reviewed their results.

## 10. AI use disclosure
Me: I completed Check-in 1 of my SkillSwap Database Project. How can I improve the database design for Check-in 2?

AI: Your initial database contains Student and SkillPost tables. For Check-in 2, you can improve the design by applying normalization up to Third Normal Form (3NF) and separating repeated information into related tables.

Me: What changes should I make to achieve 3NF?

AI: You can introduce a separate Skill table to avoid repeating skill names and a PostAvailability table to store availability days individually. This reduces redundancy and improves data consistency.

Me: How do these changes help prevent database anomalies?

AI: Separating skill information prevents update inconsistencies, while storing availability separately makes it easier to add, modify, or remove individual days without affecting unrelated data.

Me: How can I verify that the updated database works correctly?

AI: You can execute the SQLite script, check the inserted records, run JOIN queries to reconstruct the original data, and use PRAGMA foreign_key_check to verify referential integrity.

Me: What should I include in my final Check-in 2 submission?

AI: Include a normalization report explaining 1NF, 2NF, and 3NF, the updated SQL implementation, an ER diagram showing table relationships, and a README with execution instructions.
