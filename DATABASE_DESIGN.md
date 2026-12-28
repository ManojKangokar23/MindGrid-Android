# BrainArena – Database Design

BrainArena uses **Room + SQLite** (`BrainArenaDatabase`, version `2`, `exportSchema = true`, schemas exported to `app/schemas/com.brainarena.app.database.BrainArenaDatabase/{1,2}.json`). All user-scoped tables cascade on user deletion (`ForeignKey.CASCADE`).

---

## Schema Overview (10 Tables)

| Table Name | Entity Class | Primary Key | Foreign Keys & Indexes |
| :--- | :--- | :--- | :--- |
| `users` | `UserEntity` | `userId` (auto) | Unique index on `username` |
| `user_preferences` | `UserPreferencesEntity` | `userId` | FK → `users(userId)` CASCADE |
| `game_sessions` | `GameSessionEntity` | `sessionId` (auto) | FK → `users(userId)` CASCADE; Indexes on `(userId, playedAt)`, `(userId, gameType)`, and `(userId, category, playedAt)`; `modeTag` column (v2) |
| `cognitive_scores` | `CognitiveScoreEntity` | `(userId, category)` | FK → `users(userId)` CASCADE |
| `assessment_history` | `AssessmentHistoryEntity` | `assessmentId` (auto) | FK → `users(userId)` CASCADE; Index on `(userId, assessedAt)` |
| `ai_recommendations` | `AIRecommendationEntity` | `(userId, gameType)` | FK → `users(userId)` CASCADE |
| `achievements` | `AchievementEntity` | `achievementId` | Pre-populated 8-badge catalog |
| `user_achievements` | `UserAchievementEntity` | `(userId, achievementId)` | FK → `users(userId)` CASCADE, FK → `achievements(achievementId)` CASCADE; Index on `achievementId` |
| `daily_challenges` | `DailyChallengeEntity` | `challengeId` (auto) | FK → `users(userId)` CASCADE; Index on `(userId, dateKey, slotOrder)` unique |
| `user_progress` | `UserProgressEntity` | `userId` | FK → `users(userId)` CASCADE |

---

## Data Access Objects (9 DAOs)

1. `UserDao` — Account registration, username lookup, guest lookup, profile updates, and account deletion.
2. `UserPreferencesDao` — Theme mode (`SYSTEM`, `LIGHT`, `DARK`), audio/vibration flags, and local daily reminder schedule.
3. `GameSessionDao` — Session inserts, chronological history queries, per-game recent windows (`LIMIT 10`) for `AdaptiveEngine`, best-score queries, and deletion.
4. `CognitiveScoreDao` — Per-category `0..100` score upserts and LiveData streams for charts and AI profiling.
5. `AssessmentHistoryDao` — Multi-domain assessment records (`overallScore`, per-category scores, strength/improvement labels) ordered newest-first.
6. `AIRecommendationDao` — Per-game adaptive difficulty (`1..10`), explanation text, and focus advice.
7. `AchievementDao` — Catalog seeding (`IGNORE`), duplicate-safe user unlock inserts (`IGNORE`), unlock checks, and LiveData observations.
8. `DailyChallengeDao` — Date-keyed (`yyyy-MM-dd`) daily routine persistence, completion updates, and recent challenge history.
9. `UserProgressDao` — XP, quadratic level progression, coins, current/longest streak, last-played local date, total games, and total playtime.

---

## Migrations & Backup
- **Schema Evolution (`v1 → v2`)**: `BrainArenaDatabase.MIGRATION_1_2` adds `modeTag` to `game_sessions` and the `(userId, category, playedAt)` composite index non-destructively, verified via Room `MigrationTestHelper`.
- **Offline Lossless Backup & Restore**: `LocalBackupManager` (format v2, backwards-compatible with v1) exports and restores `progress`, `preferences`, `cognitiveScores`, `aiRecommendations`, `sessions`, `assessments`, `unlockedAchievements`, and `dailyChallenges` as JSON via Android Storage Access Framework (`CreateDocument` / `OpenDocument`), with duplicate-safe re-import guards and zero storage permissions.
