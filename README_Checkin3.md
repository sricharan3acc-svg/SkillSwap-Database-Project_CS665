# SkillSwap – Check-in 3 (Android app)

Android app for the SkillSwap database: Kotlin + Jetpack Compose, with Room as the ORM over SQLite.
The full write-up is in `Check-in3_CS665.md`.

## Run it

1. Install **Android Studio** (it includes the Android SDK and the emulator).
2. **File → Open** and choose the `SkillSwapApp` folder. Wait for the Gradle sync to finish. The first sync downloads Gradle and the libraries, so it can take a few minutes.
   - If Android Studio offers to upgrade the Android Gradle Plugin, you can skip it. The project works as it is.
3. **Tools → Device Manager → Create device** → any phone (tested on Medium Phone, API 37) → system image API 34 or higher.
4. Press **Run ▶**. The app opens showing 11 posts from the Check-in 2 sample data.

To reset back to the sample data, uninstall the app from the emulator (or **Settings → Apps → SkillSwap → Storage → Clear storage**) and run again.

## See the SQL behind the ORM

- **Logcat:** filter by `SkillSwapSQL`. Every statement Room runs is printed with its arguments.
- **Database Inspector:** **View → Tool Windows → App Inspection → Database Inspector**, pick `skillswap.db`, then run any query from Check-in 2, for example:

```sql
SELECT * FROM PostAvailability WHERE post_id = 1;
```

## Reproduce the abstraction roadblock (Section 6)

1. Clear the app storage first, so the app starts at 11 posts.
2. Open `app/src/main/java/edu/wsu/skillswap/DevFlags.kt` and set `USE_REPLACE_SAVE = true`.
3. Run the app, edit post **#1**, and change only the level. Save.
4. Post #1 now shows **"Days: none"**.
5. Logcat shows `INSERT OR REPLACE INTO SkillPost ...`. The Database Inspector shows 0 rows for `post_id = 1`.
6. Set the flag back to `false`, clear the app storage, and run again. The bug is gone (test case TC-12).

Screenshots of this are in Section 6 of `Check-in3_CS665.md` (folder `images/`).

## Project layout

```
app/src/main/java/edu/wsu/skillswap/
├── MainActivity.kt          screen switching
├── DevFlags.kt              REPLACE-bug switch
├── data/
│   ├── Entities.kt          Student, Skill, SkillPost, PostAvailability
│   ├── SwapDao.kt           all SQL / Room methods
│   ├── SkillSwapDb.kt       Room database + SQL logging
│   ├── SeedData.kt          Check-in 2 sample rows
│   └── SwapRepository.kt    validation + transactions
├── validation/FormChecks.kt front-end rules
└── ui/                      Compose screens + ViewModel
```

Versions: AGP 8.7.3, Kotlin 2.0.21, Room 2.6.1, Compose BOM 2024.12.01, minSdk 26, targetSdk 35, Gradle 8.9.
