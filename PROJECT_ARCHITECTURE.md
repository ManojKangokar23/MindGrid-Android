# BrainArena – Project Architecture

## Architectural Pattern
BrainArena follows **MVVM (Model–View–ViewModel)** backed by a **Repository Layer** and **Room/SQLite** persistence, implemented exclusively in **Java 11** and **Android XML**.

```
+-------------------------------------------------------------------+
|                        UI Layer (Views)                           |
|  17 Activities + 5 Main Fragments + 24 XML Layouts + ViewBinding  |
|  Custom 2D Views: MemoryMatrixBoardView, ReactionPadView,         |
|  LineTrendChartView, CategoryBarChartView, RadarChartView         |
+---------------------------------+---------------------------------+
                                  | observes LiveData / invokes actions
+---------------------------------v---------------------------------+
|                        ViewModel Layer                            |
|            MainViewModel              SettingsViewModel           |
+---------------------------------+---------------------------------+
                                  | delegates async/transactional work
+---------------------------------v---------------------------------+
|                       Repository & Domain                         |
|  UserRepository  |  BrainArenaRepository  |  LocalBackupManager   |
|  AdaptiveEngine  |  RecommendationGenerator | AchievementEvaluator  |
|  DailyRoutineGenerator  |  NotificationHelper & ReminderScheduler |
+---------------------------------+---------------------------------+
                                  | Room DAOs on AppExecutors.diskIO()
+---------------------------------v---------------------------------+
|                    Local Persistence (Offline)                    |
|     BrainArenaDatabase (Room + SQLite, 10 Entities, 9 DAOs)       |
|     SessionManager (SharedPreferences)                            |
+-------------------------------------------------------------------+
```

---

## Package Structure (`app/src/main/java/com/brainarena/app/`)

- `BrainArenaApplication.java` — Applies cached theme on startup, ensures the local notification channel exists, and provides `Configuration.Provider` for WorkManager.
- `activities/` — `BaseActivity`, `SplashActivity`, `OnboardingActivity`, `LoginActivity`, `RegisterActivity`, `GuestEntryActivity`, `MainActivity` (hosts 5 navigation Fragments: `HomeFragment`, `GamesFragment`, `TrainingFragment`, `AnalyticsFragment`, `ProfileFragment`), `GameResultsActivity`, `AssessmentActivity`, `GameHistoryActivity`, `AchievementsActivity`, `SettingsActivity`, `AboutActivity`.
- `adapters/` — `OnboardingAdapter`, `GameLibraryAdapter`, `GameHistoryAdapter`, `AchievementAdapter`, `DailyChallengeAdapter`.
- `ai/` — `ai/engine/AdaptiveEngine.java`, `ai/models/AdaptiveAnalysis.java`, `ai/recommendations/RecommendationGenerator.java`.
- `analytics/` — Custom 2D Canvas Views (`LineTrendChartView`, `CategoryBarChartView`, `RadarChartView`).
- `achievements/` — `AchievementCatalog`, `AchievementEvaluator`.
- `database/` — `BrainArenaDatabase`, `entities/` (10 entities), `dao/` (9 DAOs).
- `games/` — `BaseGameActivity`, `GameLauncher`, and subpackages `memorymatrix/`, `numbermaster/`, `reactionrush/`, `focuschallenge/`, `mathsprint/`.
- `models/` — `CognitiveCategory`, `GameType`, `GameResultSummary`.
- `notifications/` — `NotificationHelper`, `DailyReminderWorker`, `ReminderScheduler`.
- `repositories/` — `UserRepository`, `BrainArenaRepository`, `LocalBackupManager`.
- `training/` — `DailyRoutineGenerator`.
- `utils/` — `AppExecutors`, `AvatarHelper`, `DateUtils`, `MotionHelper`, `PasswordHasher`, `SessionManager`, `SoundFeedbackManager`, `ThemeManager`.
- `viewmodels/` — `MainViewModel`, `SettingsViewModel`.

---

## Threading & Transactional Guarantees
- Disk reads/writes execute via `AppExecutors.getInstance().diskIO()`; UI callbacks post to `AppExecutors.getInstance().mainThread()`.
- `BrainArenaRepository.recordGameSessionSync(...)` executes inside `db.runInTransaction(...)` so inserting a `GameSessionEntity`, updating `UserProgressEntity` (XP, coins, level, streak), updating `DailyChallengeEntity`, recalculating `AIRecommendationEntity` and `CognitiveScoreEntity`, and unlocking `UserAchievementEntity` badges are atomic.
- All animations (`MotionHelper`, `res/anim/*`) use smooth 2D alpha/translation/scale curves (150–400 ms) without 3D rotations.
