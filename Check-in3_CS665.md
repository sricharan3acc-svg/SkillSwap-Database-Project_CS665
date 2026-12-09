# CS 665 Semester Project – Check-in 3
## SkillSwap: Integration, Validation and Demo

**Student:** Sricharan Cherepally
**Platform:** Android (Kotlin, Jetpack Compose)
**Database:** SQLite through Room (ORM)

---

## 1. What this check-in adds

In Check-in 2 I normalized SkillSwap into four tables: `Student`, `Skill`, `SkillPost` and `PostAvailability`. For this check-in I connected that schema to an Android app. The app lets a user:

- browse all TEACH and LEARN posts, with a filter
- add a student
- create a new post (student, skill, type, level, available days)
- edit a post's level, status and days
- find tutors for a LEARN post (same skill, open TEACH post, different student, at least one shared day)

The database starts with exactly the same sample data as Check-in 2 (5 students, 5 skills, 11 posts, 13 availability rows), so the numbers in this report line up with my earlier check-ins.

I kept the scope on the core feature, matching learners with tutors. Appointments and messaging are still out of scope.

---

## 2. Architecture

```mermaid
flowchart TD
    UI["Compose screens<br/>PostList / PostForm / Match / Student"] --> VM["SwapViewModel<br/>(StateFlow for lists)"]
    VM --> REPO["SwapRepository<br/>validation + transactions"]
    REPO --> CHECKS["FormChecks<br/>front-end validation"]
    REPO --> DAO["SwapDao (Room)<br/>@Query / @Insert / @Update"]
    DAO --> DB[("SQLite<br/>skillswap.db")]
    DB -. "SQL log (SkillSwapSQL)" .-> LOG["Logcat"]
```

- **Screens** only show data and collect input. They never touch the database directly.
- **SwapViewModel** exposes the post, student and skill lists as `StateFlow`, so the screens update by themselves when a row changes.
- **SwapRepository** is where every save goes. It runs the validation first, then the extra checks that need the database (duplicate email, duplicate open post), then the writes inside one Room transaction.
- **SwapDao** is the Room interface. Room generates the SQL for `@Insert` and `@Update`, and I wrote the `@Query` SQL by hand.
- I turned on Room's query callback, so every statement Room sends to SQLite shows up in Logcat under the tag `SkillSwapSQL`. This turned out to matter for Section 6.

---

## 3. ORM layer (Room)

### 3.1 Tables to entities

| Table (Check-in 2) | Room entity | Notes |
|---|---|---|
| `Student` | `StudentRow` | unique index on `email` |
| `Skill` | `SkillRow` | unique index on `skill_name` |
| `SkillPost` | `SkillPostRow` | FK to Student `ON DELETE CASCADE`, FK to Skill `ON DELETE RESTRICT`, index `idx_post_skill_type_status` kept from Check-in 2 |
| `PostAvailability` | `DaySlotRow` | composite PK `(post_id, day_of_week)`, FK to SkillPost `ON DELETE CASCADE` |

I used `@ColumnInfo(name = ...)` on every field so the column names stay exactly the same as `skillswap_checkin2.sql`. That way the queries from Check-in 2 still run against the app's database without changes.

### 3.2 How the app uses it

| App feature | DAO method | SQL that runs |
|---|---|---|
| Post list | `watchPostCards()` | `SELECT ... FROM SkillPost JOIN Student JOIN Skill` with a `group_concat` subquery for the days (same idea as the `LegacySkillPost` view) |
| Find tutors | `tutorMatches(learnPostId)` | the self-join matching query from Check-in 2, joined through `PostAvailability` on `day_of_week` |
| New post | `insertSkill`, `insertPost`, `insertDays` | `INSERT OR ABORT ...`, all three inside one transaction |
| Edit post | `updatePost` | `UPDATE OR ABORT SkillPost SET ... WHERE post_id = ?` |
| New student | `insertStudent` | `INSERT OR ABORT INTO Student ...` |

A new post writes to up to three tables (a new `Skill` row if the skill is new, the `SkillPost` row, and one `PostAvailability` row per day). I wrapped those in `withTransaction` so a failure halfway leaves no post without days.

### 3.3 Something Room does not carry over

Room has no annotation for `CHECK` constraints. The rules `post_type IN ('TEACH','LEARN')`, `skill_level IN (...)`, `status IN ('open','closed')` and `day_of_week IN ('Mon',...,'Sun')` from my Check-in 2 SQL are therefore **not** in the database Room creates. I moved those rules into the validation layer (Section 4), and the screens only offer those values as chips, so the user cannot type anything else.

---

## 4. Front-end validation

All checks run in `FormChecks` and `SwapRepository` **before** any insert or update. Errors show under the field that caused them, and nothing is written.

| Form | Field | Rule | Message shown |
|---|---|---|---|
| Student | Full name | required, 2–60 characters, letters / space / `'` / `-`, must start with a letter | "Use 2-60 letters (spaces, ' and - allowed)" |
| Student | Email | required, must be a valid address ending in `.edu` | "Enter a valid school email ending in .edu" |
| Student | Email | must not already exist (case-insensitive DB check) | "A student with this email already exists" |
| Student | Major | optional, max 40 characters | "Major must be 40 characters or less" |
| Post | Student | must be picked from the list | "Pick a student" |
| Post | Skill | required, 2–40 characters, letters / numbers / space / `+ # . / -` | "2-40 characters: letters, numbers, spaces, + # . / -" |
| Post | Type | TEACH or LEARN | "Choose TEACH or LEARN" |
| Post | Level | Beginner / Intermediate / Advanced | "Choose a skill level" |
| Post | Days | at least one day from Mon–Sun | "Pick at least one day" |
| Post | Duplicate | same student cannot have two open posts for the same skill and type | "This student already has an open LEARN post for Python" |
| Edit | Status | open or closed; cannot reopen if another open post already covers it | "Another open post already covers this skill" |

I also clean the input before saving: names and skills are trimmed and double spaces are removed, and emails are lowercased. A skill typed as `python` is matched against the existing `Python` row (case-insensitive), so it reuses `skill_id = 2` instead of creating a duplicate skill. This keeps the 3NF design from Check-in 2 intact.

As a last safety net, the repository catches `SQLiteConstraintException` and shows a message instead of crashing, in case a constraint ever gets past the checks above.

---

## 5. Test cases and demo video

**Demo video:** https://youtu.be/IKr9YOdo9Gg

These are the test cases the demo video follows, in this order. Expected results are based on the Check-in 2 sample data. In the video, every test gave the expected result.

| ID | What I test | Steps / input | Expected result | Result |
|---|---|---|---|---|
| TC-01 | Data loads from the database | Open the app; tap TEACH, then LEARN, then ALL | "11 posts"; TEACH shows 5 (#1, 2, 6, 7, 10); LEARN shows 6 (#3, 4, 5, 8, 9, 11) | Pass |
| TC-02 | Matching query | On #3 (Jordan, SQL Basics, Mon) tap **Find tutors** | Aarav Mehta, post #1 (Mon, Wed) | Pass |
| TC-03 | No-match case | On #9 (Aarav, Public Speaking, Thu) tap **Find tutors** | "No open tutors share a day with this request yet." | Pass |
| TC-04 | Add valid student | Students → name "sricharan", email `c986x996@wichita.edu`, major "CS" → Add student | The list grows from 5 to 6 students and shows the new student | Pass |
| TC-05 | Invalid email blocked | Name "Dany", email `example@gmail.com` → Add student | "Enter a valid school email ending in .edu", nothing saved | Pass |
| TC-06 | Duplicate email blocked | Name "Dany", email `c986x996@wichita.edu` (the one added in TC-04) → Add student | "A student with this email already exists" | Pass |
| TC-07 | Empty required fields | Leave the name blank, email `hi@wichita.edu` → Add student; then clear the email too | "Name is required"; with the email also blank, "Email is required" is shown as well | Pass |
| TC-08 | Empty post form | New post → tap **Create post** with nothing filled | "Pick a student", "Skill name is required", "Choose TEACH or LEARN", "Choose a skill level" and "Pick at least one day" | Pass |
| TC-09 | Valid post + skill reuse | Student "sricharan", skill `python` (lowercase), LEARN, Beginner, Tue → Create. Then tap **Find tutors** on the new post | Post #12 is saved and shown as "Python" (no new skill; 12 posts). Find tutors shows Priya Nair #2 (Tue, Thu). Daniel's #10 is not shown because it is closed | Pass |
| TC-10 | Duplicate open post | Student "sricharan", skill `python`, LEARN, Beginner, Wed → Create | "This student already has an open LEARN post for Python" | Pass |
| TC-11 | Invalid skill name | Same form, skill `!!` → Create | "2-40 characters: letters, numbers, spaces, + # . / -" | Pass |
| TC-12 | Edit keeps availability | Edit #1 → change only the level to Intermediate → Save. Then tap **Find tutors** on #3 | #1 shows Intermediate and still shows "Days: Mon, Wed"; Find tutors on #3 still shows Aarav | Pass |
| TC-13 | Edit with no days | Edit #1 → unselect Mon and Wed → Save | "Pick at least one day", nothing saved (#1 still has Mon, Wed) | Pass |
| TC-14 | New skill row | New post: student "sricharan", skill `salesforce`, LEARN, any level, at least one day → Create. Then open **New post** again | The post is saved (13 posts), and "salesforce" now appears in the "Existing" skill list | Pass |

**Demo video steps (Android Studio emulator, Medium Phone, API 37):**

1. Fresh install so the seed data is loaded (11 posts).
2. Run TC-01 to TC-14 in the order above, saying the test ID before each one.
3. For the validation cases (TC-05 to TC-08, TC-10, TC-11, TC-13), the video shows the error message under the field that caused it.
4. The app ends with 13 posts and 6 students.

---

## 6. Abstraction roadblock: the save that deleted my availability days

### What happened

The first version of the edit screen in the starter project saved posts with this DAO method:

```kotlin
@Insert(onConflict = OnConflictStrategy.REPLACE)
suspend fun replacePostLegacy(row: SkillPostRow): Long
```

On the surface it reads as "insert, or overwrite if the post already exists", which sounds right for an edit screen. Creating posts worked, and editing seemed to work too: the new level showed up on the card.

The problem only showed up when I edited **just the level or status** of a post. To reproduce it, I set `DevFlags.USE_REPLACE_SAVE = true` and edited only the level of post #1. Before the edit, post #1 showed Days: Mon, Wed. After saving, the card showed **"Days: none"**. There was no crash and the app showed no error message. The ORM reported a normal successful insert.

![Post #1 after editing only the level, showing Days: none](images/post1-days-none.png)

### Why it was hidden

The repository only rewrites `PostAvailability` when the days change. If they don't change, it leaves those rows alone, so the app code never deleted them. Nothing in the Kotlin code said "delete".

### How I got under the abstraction

1. **Looked at the real SQL.** I filtered Logcat by the tag `SkillSwapSQL`, which prints every statement Room runs (the app uses Room's `setQueryCallback` for this). The edit produced:

   ```
   INSERT OR REPLACE INTO `SkillPost` (`post_id`,`student_id`,`skill_id`,`post_type`,`skill_level`,`status`) VALUES (nullif(?, 0),?,?,?,?,?)  args=[1, 1, 1, TEACH, Intermediate, open]
   ```

   ![Logcat (tag SkillSwapSQL) showing INSERT OR REPLACE INTO SkillPost inside the save transaction](images/logcat-insert-or-replace.png)

   There was no `DELETE FROM PostAvailability` and no `UPDATE` in the log. Room had turned the "save" into `INSERT OR REPLACE`.
2. **Looked at the tables directly.** In Android Studio's Database Inspector I ran

   ```sql
   SELECT * FROM PostAvailability WHERE post_id = 1;
   ```

   ![Database Inspector: PostAvailability for post_id = 1 is empty after the edit](images/inspector-empty.png)

   Before the edit, post #1's card showed Days: Mon, Wed. After the edit, this query returned an empty table (0 rows).

### Root cause

SQLite does not update the row for `INSERT OR REPLACE`. When the primary key already exists, it **deletes the old row and inserts a new one**. In Check-in 2 I set `PostAvailability.post_id` to `ON DELETE CASCADE`, which was the right decision for really deleting a post. That delete triggered the cascade and removed all of the post's availability rows. The new `SkillPost` row came back with the same `post_id`, so from the app's side everything looked normal except for the missing days.

So the ORM hid two things: the delete inside REPLACE, and the cascade that followed. Neither one shows up in the Kotlin code.

### Fix

- Edits now use `@Update`, which Room turns into `UPDATE OR ABORT SkillPost SET ... WHERE post_id = ?`. Child rows are not touched.
- The read of the old days, the update and the day rewrite all run in one `withTransaction` block.
- The old method is kept behind `DevFlags.USE_REPLACE_SAVE` (default `false`) so the problem can be reproduced: set it to `true`, edit post #1's level, and the days disappear.
- TC-12 is the regression test for this bug and is part of the demo.

### What I took from it

I was surprised that the edit looked like it worked: the new level showed up and nothing showed an error, but the availability days were gone. I learned that `INSERT OR REPLACE` does not update a row, it deletes the old one and inserts a new one, and the `ON DELETE CASCADE` I set up in Check-in 2 then removed the days. Next time I use an ORM, I will check the SQL it actually runs in Logcat, and I will use `@Update` for edits.

---

## 7. AI Use Disclosure

**AI Tool Used:** Claude (Anthropic)

I used Claude as an assistant during Check-in 3. I was responsible for implementing the Android application, working with the database, running the application, testing its functionality, and recording the demonstration. I used AI assistance during the development process to help troubleshoot errors, review my implementation, understand unexpected database behavior, plan test cases, and improve the project documentation.

The following prompts and responses are reconstructed summaries of my AI interactions, not verbatim transcripts of the original conversations.

### 7.1 Prompts, AI Responses, and Outcomes

The following prompts are reconstructed summaries of my interactions with Claude. They are not exact word-for-word transcripts of the original conversations. The response summaries and outcomes describe how I used the assistance during this project.

**Interaction 1: Debugging Application Errors**

- **Reconstructed prompt:** "I am developing an Android application using Kotlin, Jetpack Compose, Room, and SQLite. I am encountering errors while connecting the database and implementing the application features. Help me identify possible causes and debugging steps."
- **AI response summary:** Claude provided troubleshooting suggestions for identifying application errors, checking database operations, and examining the interaction between the repository, DAO, and Room.
- **Outcome:** I used the debugging guidance while working through application issues and verifying that the application ran correctly.

**Interaction 2: Understanding Room and SQLite Behavior**

- **Reconstructed prompt:** "Explain how Room handles INSERT OR REPLACE and UPDATE operations in SQLite. What happens to related records when a parent record is replaced and foreign keys use ON DELETE CASCADE?"
- **AI response summary:** Claude explained the difference between SQLite's REPLACE conflict strategy and a normal UPDATE operation, including how cascading deletion can affect related child records.
- **Outcome:** This helped me investigate the availability-day issue described in Section 6. I examined the SQL statements in Logcat and checked the PostAvailability table using Database Inspector to identify the cause and verify the fix.

**Interaction 3: Reviewing My Implementation**

- **Reconstructed prompt:** "Review my Android application implementation, particularly the Room entities, DAO queries, repository operations, validation logic, and transaction handling. Identify potential issues and areas that need attention."
- **AI response summary:** Claude reviewed the implementation and provided feedback on database operations, validation, and consistency between the application and the database schema.
- **Outcome:** I used the feedback as a reference while reviewing my implementation and checking that the application behavior matched the intended requirements.

**Interaction 4: Planning Test Cases and Demonstration**

- **Reconstructed prompt:** "Help me organize test cases for my SkillSwap application. Include valid inputs, invalid inputs, duplicate records, tutor matching, editing posts, and database validation. Arrange them in a logical order for a demonstration."
- **AI response summary:** Claude suggested a structured testing approach covering normal operations, validation failures, duplicate entries, matching functionality, and editing behavior.
- **Outcome:** I used the suggestions to organize the 14 test cases documented in Section 5. I executed the tests in the Android emulator and recorded the demonstration video.

**Interaction 5: README and Report Documentation**

- **Reconstructed prompt:** "Review my Check-in 3 project documentation and help organize the README and report. Make sure the architecture, application features, test cases, database behavior, and instructions for reproducing the issue are clearly explained."
- **AI response summary:** Claude provided suggestions for improving the organization, clarity, and presentation of the project documentation.
- **Outcome:** I used the suggestions to improve the README and Check-in 3 report, checking the descriptions against my implementation, screenshots, and demonstration.

### 7.2 My Contributions

- I was responsible for implementing the Android application using Kotlin and Jetpack Compose.
- I worked on integrating the Check-in 2 database schema with Room and SQLite.
- I worked on the application screens, database operations, validation, and repository functionality.
- I reproduced the availability-day issue and investigated the SQL statements through Logcat and Android Studio Database Inspector.
- I verified the correction using the application and regression testing.
- I executed all 14 test cases and recorded the demonstration video.
- I reviewed and finalized the project documentation.

### 7.3 Reflection

This check-in helped me understand the importance of examining what happens underneath an ORM rather than relying only on the application-level behavior. The availability-day issue demonstrated how a database operation can affect related records even when the application does not explicitly perform a delete operation.

I also learned the importance of testing database operations, verifying changes directly in SQLite, and checking that updates preserve related data.

AI assistance was used during development and documentation, as described in the interactions above. The implementation, execution, testing, and final verification were my responsibilities.

## 8. Files

| File | Purpose |
|---|---|
| `SkillSwapApp/` | Android Studio project (open this folder) |
| `app/src/main/java/edu/wsu/skillswap/data/` | Room entities, DAO, database, seed data, repository |
| `app/src/main/java/edu/wsu/skillswap/validation/FormChecks.kt` | front-end validation rules |
| `app/src/main/java/edu/wsu/skillswap/ui/` | Compose screens and ViewModel |
| `app/src/main/java/edu/wsu/skillswap/DevFlags.kt` | switch to reproduce the Section 6 bug |
| `README_Checkin3.md` | how to run the app and reproduce the Section 6 bug |
