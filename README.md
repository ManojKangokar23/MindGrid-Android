# BrainArena – Intelligent Brain Training

**BrainArena** is a strictly offline, pure **Java** and **XML** Android cognitive training application built as a complete, production-structured MCA Major Project. Every screen, adaptive difficulty calculation, assessment report, 2D analytics chart, and Room/SQLite persistence flow runs 100% locally on the device without network access, cloud services, or external APIs.

---

## Key Highlights

- **100% Pure Java & XML**: Zero Kotlin source files and zero Jetpack Compose; uses AndroidX AppCompat, Material Components 3 (`Theme.Material3.DayNight.NoActionBar`), ViewBinding, Fragments, RecyclerView, ViewPager2, LiveData/ViewModel, Room, and WorkManager.
- **Strictly Offline Privacy**: No `android.permission.INTERNET` in `AndroidManifest.xml`. Only `VIBRATE` and `POST_NOTIFICATIONS` (optional local daily reminder) are declared.
- **5 Playable Cognitive Mini-Games** across 5 cognitive domains:
  1. **Memory Matrix** (*Visual Memory*) — Custom 2D canvas grid (3×3 to 6×6) with randomized unique pattern generation, memorize countdown, and tactile recall phase.
  2. **Number Master** (*Logical Reasoning*) — Algorithmic multi-rule sequence generator (arithmetic, growing-step, geometric, alternating, Fibonacci-style, square-offset, two-step) with repeat avoidance and timed multiple choice.
  3. **Reaction Rush** (*Reaction Speed*) — Monotonic `SystemClock.elapsedRealtime()` millisecond timing, randomized wait intervals, and false-start detection.
  4. **Focus Challenge** (*Concentration & Focus*) — Stroop color-word interference paired with accessible geometric shape symbols (`●`, `▲`, `■`, `◆`, `★`) and alternating font-color / shape-matching task cues.
  5. **Math Sprint** (*Numerical Ability*) — 60-second sprint covering `+`, `−`, `×`, `÷` (exact integer division with zero division-by-zero), supporting both multiple-choice chips and a built-in 2D numeric keypad.
- **Offline Adaptive AI Engine**: EWMA-smoothed rolling accuracy, linear trend slope, speed-vs-accuracy classification, and bounded difficulty adjustment (`1..10`) persisted per user and game.
- **8 Integrated Core Modules**: Local Account/Guest Auth (salted `PBKDF2WithHmacSHA256`), Game Center, Adaptive AI Engine, Daily Training Routines & Streaks, Brain Assessment (0–100 across 5 domains with clinical disclaimer), Analytics (3 custom 2D Canvas charts) & History, Gamification (XP, levels, coins, 8 duplicate-safe badges), and Settings (Dark/Light/System theme, synthesized audio tones, WorkManager offline reminders, Storage Access Framework JSON export/restore).

---

## Technology Stack

| Layer | Implementation |
| :--- | :--- |
| Language | Java 11 (`com.brainarena.app.*`, `namespace = "com.example"`) |
| UI Toolkit | Android XML Layouts, Material 3, ViewBinding, Custom 2D Canvas Views |
| Architecture | MVVM + Repository Pattern (`ViewModel`, `LiveData`, `AppExecutors`) |
| Database | Room + SQLite (10 Entities, 9 DAOs, Foreign Keys, Indexes, Exported Schema) |
| Background Work | AndroidX WorkManager (`DailyReminderWorker`) |
| Security & Auth | Local PBKDF2-HMAC-SHA256 (`65536` iterations, 16-byte random salt) + SharedPreferences |
| Build & Testing | Gradle Kotlin DSL (`compileSdk 36`, `minSdk 26`, `targetSdk 36`), JUnit 4, Robolectric 4.14.1 |

---

## Documentation Index

- [Project Architecture](PROJECT_ARCHITECTURE.md)
- [Database Design](DATABASE_DESIGN.md)
- [Offline Adaptive AI Implementation](AI_IMPLEMENTATION.md)
- [Development Progress](DEVELOPMENT_PROGRESS.md)
- [Testing Report](TESTING_REPORT.md)
- [Setup & Build Instructions](SETUP_INSTRUCTIONS.md)
