package com.brainarena.app.repositories;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.brainarena.app.achievements.AchievementCatalog;
import com.brainarena.app.achievements.AchievementEvaluator;
import com.brainarena.app.ai.engine.AdaptiveEngine;
import com.brainarena.app.ai.models.AdaptiveAnalysis;
import com.brainarena.app.database.BrainArenaDatabase;
import com.brainarena.app.database.entities.AIRecommendationEntity;
import com.brainarena.app.database.entities.AchievementEntity;
import com.brainarena.app.database.entities.AssessmentHistoryEntity;
import com.brainarena.app.database.entities.CognitiveScoreEntity;
import com.brainarena.app.database.entities.DailyChallengeEntity;
import com.brainarena.app.database.entities.GameSessionEntity;
import com.brainarena.app.database.entities.UserAchievementEntity;
import com.brainarena.app.database.entities.UserPreferencesEntity;
import com.brainarena.app.database.entities.UserProgressEntity;
import com.brainarena.app.models.CognitiveCategory;
import com.brainarena.app.models.GameResultSummary;
import com.brainarena.app.models.GameType;
import com.brainarena.app.training.DailyRoutineGenerator;
import com.brainarena.app.utils.AppExecutors;
import com.brainarena.app.utils.DateUtils;
import com.brainarena.app.utils.SessionManager;

import java.util.ArrayList;
import java.util.List;

public class BrainArenaRepository {
    private final BrainArenaDatabase db;
    private final AppExecutors executors;
    private final AdaptiveEngine adaptiveEngine;
    private final SessionManager sessionManager;

    public interface ResultCallback<T> {
        void onResult(T data);
    }

    public BrainArenaRepository(Context context) {
        Context app = context.getApplicationContext();
        this.db = BrainArenaDatabase.getInstance(app);
        this.executors = AppExecutors.getInstance();
        this.adaptiveEngine = new AdaptiveEngine();
        this.sessionManager = new SessionManager(app);
    }

    public LiveData<UserProgressEntity> observeProgress(long userId) {
        return db.userProgressDao().observeByUserId(userId);
    }

    public LiveData<UserPreferencesEntity> observePreferences(long userId) {
        return db.userPreferencesDao().observeByUserId(userId);
    }

    public LiveData<List<CognitiveScoreEntity>> observeCognitiveScores(long userId) {
        return db.cognitiveScoreDao().observeByUser(userId);
    }

    public LiveData<List<AIRecommendationEntity>> observeRecommendations(long userId) {
        return db.aiRecommendationDao().observeByUser(userId);
    }

    public LiveData<List<GameSessionEntity>> observeSessions(long userId) {
        return db.gameSessionDao().observeAllByUser(userId);
    }

    public LiveData<List<DailyChallengeEntity>> observeTodayChallenges(long userId) {
        return db.dailyChallengeDao().observeByDate(userId, DateUtils.todayKey());
    }

    public LiveData<List<AchievementEntity>> observeAchievementCatalog() {
        return db.achievementDao().observeCatalog();
    }

    public LiveData<List<UserAchievementEntity>> observeUnlockedAchievements(long userId) {
        return db.achievementDao().observeUnlockedByUser(userId);
    }

    public LiveData<List<AssessmentHistoryEntity>> observeAssessmentHistory(long userId) {
        return db.assessmentHistoryDao().observeByUser(userId);
    }

    public void ensureTodayDailyChallenges(long userId) {
        executors.diskIO().execute(() -> ensureTodayDailyChallengesSync(userId));
    }

    private List<DailyChallengeEntity> ensureTodayDailyChallengesSync(long userId) {
        String today = DateUtils.todayKey();
        List<DailyChallengeEntity> existing = db.dailyChallengeDao().getByDateSync(userId, today);
        if (existing != null && !existing.isEmpty()) {
            return existing;
        }
        List<CognitiveScoreEntity> scores = db.cognitiveScoreDao().getByUserSync(userId);
        List<AIRecommendationEntity> recs = db.aiRecommendationDao().getByUserSync(userId);
        List<DailyChallengeEntity> generated = DailyRoutineGenerator.generateForDate(userId, today, scores, recs);
        db.dailyChallengeDao().insertAll(generated);
        return db.dailyChallengeDao().getByDateSync(userId, today);
    }

    public void getRecommendedDifficulty(long userId, GameType gameType, ResultCallback<Integer> callback) {
        executors.diskIO().execute(() -> {
            AIRecommendationEntity rec = db.aiRecommendationDao().getByUserAndGameSync(userId, gameType.getKey());
            int diff = rec != null ? AdaptiveEngine.clampDifficulty(rec.recommendedDifficulty) : AdaptiveEngine.DEFAULT_DIFFICULTY;
            executors.mainThread().execute(() -> callback.onResult(diff));
        });
    }

    /**
     * Atomically saves a completed game session, updates XP/level/coins/streaks,
     * updates Daily Challenges, runs Adaptive AI analysis, updates Cognitive Scores,
     * and evaluates unlockable Achievements without duplicate rewards.
     */
    public void recordGameSession(
            long userId,
            GameType gameType,
            int score,
            double accuracy,
            long durationMs,
            int difficultyPlayed,
            long reactionTimeMs,
            int roundsCompleted,
            int incorrectAttempts,
            boolean isDailyTrainingFlag,
            boolean isAssessmentFlag,
            ResultCallback<GameResultSummary> callback
    ) {
        executors.diskIO().execute(() -> {
            GameResultSummary summary = recordGameSessionSync(
                    userId, gameType, score, accuracy, durationMs, difficultyPlayed,
                    reactionTimeMs, roundsCompleted, incorrectAttempts, isDailyTrainingFlag, isAssessmentFlag
            );
            executors.mainThread().execute(() -> callback.onResult(summary));
        });
    }

    public GameResultSummary recordGameSessionSync(
            long userId,
            GameType gameType,
            int score,
            double accuracy,
            long durationMs,
            int difficultyPlayed,
            long reactionTimeMs,
            int roundsCompleted,
            int incorrectAttempts,
            boolean isDailyTrainingFlag,
            boolean isAssessmentFlag
    ) {
        final GameResultSummary summary = new GameResultSummary();
        summary.setGameTypeKey(gameType.getKey());
        summary.setScore(score);
        summary.setAccuracy(accuracy);
        summary.setDurationMs(durationMs);
        summary.setReactionTimeMs(reactionTimeMs);
        summary.setDifficultyPlayed(difficultyPlayed);

        db.runInTransaction(() -> {
            long now = System.currentTimeMillis();
            String today = DateUtils.todayKey();

            // Check previous best before inserting
            Integer prevBest = db.gameSessionDao().getBestScoreForGameSync(userId, gameType.getKey());
            boolean personalBest = (prevBest == null || score > prevBest) && score > 0;
            summary.setPersonalBestBroken(personalBest);

            GameSessionEntity session = new GameSessionEntity();
            session.userId = userId;
            session.gameType = gameType.getKey();
            session.category = gameType.getCategory().getKey();
            session.score = score;
            session.accuracy = accuracy;
            session.durationMs = durationMs;
            session.difficulty = difficultyPlayed;
            session.reactionTimeMs = reactionTimeMs;
            session.roundsCompleted = roundsCompleted;
            session.incorrectAttempts = incorrectAttempts;
            session.isDailyTraining = isDailyTrainingFlag;
            session.isAssessment = isAssessmentFlag;
            session.playedAt = now;
            session.modeTag = isAssessmentFlag ? "ASSESSMENT" : (isDailyTrainingFlag ? "DAILY" : "STANDARD");
            db.gameSessionDao().insert(session);

            // Progress, XP, Coins, Streak
            UserProgressEntity progress = db.userProgressDao().getByUserIdSync(userId);
            if (progress == null) {
                progress = UserProgressEntity.createInitial(userId);
            }
            int prevLevel = progress.level;
            summary.setPreviousLevel(prevLevel);

            int baseXp = Math.max(15, (int) Math.round((score / 12.0) + (accuracy * 0.4) + (difficultyPlayed * 5)));
            int baseCoins = Math.max(8, (int) Math.round((score / 30.0) + (accuracy * 0.15)));

            // Update streak on local date transition
            if (progress.lastPlayedDate == null || progress.lastPlayedDate.isEmpty()) {
                progress.currentStreak = 1;
            } else {
                long diffDays = DateUtils.daysBetweenKeys(progress.lastPlayedDate, today);
                if (diffDays == 1L) {
                    progress.currentStreak += 1;
                } else if (diffDays > 1L) {
                    progress.currentStreak = 1;
                }
            }
            if (progress.currentStreak > progress.longestStreak) {
                progress.longestStreak = progress.currentStreak;
            }
            progress.lastPlayedDate = today;
            progress.totalGamesPlayed += 1;
            progress.totalPlaytimeMs += Math.max(0L, durationMs);

            // Daily challenges check
            List<DailyChallengeEntity> todayChallenges = ensureTodayDailyChallengesSync(userId);
            boolean dailyBonusAwarded = false;
            boolean allCompletedNow = !todayChallenges.isEmpty();
            for (DailyChallengeEntity ch : todayChallenges) {
                if (!ch.completed && ch.gameType.equals(gameType.getKey())
                        && (score >= ch.targetScore || accuracy >= ch.targetAccuracy)) {
                    ch.completed = true;
                    ch.achievedScore = Math.max(ch.achievedScore, score);
                    db.dailyChallengeDao().update(ch);
                    baseXp += ch.xpBonus;
                    baseCoins += ch.coinBonus;
                    dailyBonusAwarded = true;
                } else if (!ch.completed) {
                    allCompletedNow = false;
                }
            }
            if (allCompletedNow && !today.equals(progress.lastDailyCompletedDate)) {
                progress.lastDailyCompletedDate = today;
                baseXp += 100; // Full daily routine bonus
                baseCoins += 50;
            }
            summary.setDailyChallengeCompletedNow(dailyBonusAwarded);

            progress.totalXP += baseXp;
            progress.coins += baseCoins;

            // Adaptive AI Evaluation for this game
            List<GameSessionEntity> recentForGame = db.gameSessionDao().getRecentByGameSync(userId, gameType.getKey(), 10);
            AdaptiveAnalysis analysis = adaptiveEngine.evaluateGamePerformance(gameType, difficultyPlayed, recentForGame);
            AIRecommendationEntity rec = new AIRecommendationEntity();
            rec.userId = userId;
            rec.gameType = gameType.getKey();
            rec.recommendedDifficulty = analysis.recommendedDifficulty;
            rec.reason = analysis.difficultyReason;
            rec.focusAdvice = analysis.focusAdvice;
            rec.createdAt = now;
            db.aiRecommendationDao().upsert(rec);

            summary.setNextRecommendedDifficulty(analysis.recommendedDifficulty);
            summary.setAiReason(analysis.difficultyReason);
            summary.setAiFocusAdvice(analysis.focusAdvice);

            // Update category cognitive score (0..100) from real gameplay history
            int catScore = adaptiveEngine.computeCategoryScore(recentForGame);
            CognitiveScoreEntity cs = new CognitiveScoreEntity();
            cs.userId = userId;
            cs.category = gameType.getCategory().getKey();
            cs.score = catScore;
            cs.updatedAt = now;
            db.cognitiveScoreDao().upsert(cs);

            // Evaluate achievements (adds any unlock bonus XP/coins directly to progress)
            int xpBeforeAch = progress.totalXP;
            int coinsBeforeAch = progress.coins;
            List<GameSessionEntity> allSessions = db.gameSessionDao().getAllByUserSync(userId);
            List<AchievementEntity> unlockedNow = AchievementEvaluator.evaluateAndUnlock(
                    userId, session, progress, allSessions, db.achievementDao()
            );

            progress.level = AchievementEvaluator.computeLevelForXp(progress.totalXP);
            db.userProgressDao().upsert(progress);

            summary.setXpEarned(baseXp + (progress.totalXP - xpBeforeAch));
            summary.setCoinsEarned(baseCoins + (progress.coins - coinsBeforeAch));
            summary.setNewLevel(progress.level);
            List<String> unlockedTitles = new ArrayList<>();
            for (AchievementEntity a : unlockedNow) {
                unlockedTitles.add(a.title);
            }
            summary.setNewlyUnlockedAchievementTitles(unlockedTitles);
        });

        return summary;
    }

    public void saveAssessmentResult(
            long userId,
            int visualScore,
            int logicalScore,
            int reactionScore,
            int concentrationScore,
            int numericalScore,
            ResultCallback<AssessmentHistoryEntity> callback
    ) {
        executors.diskIO().execute(() -> {
            AssessmentHistoryEntity entity = new AssessmentHistoryEntity();
            entity.userId = userId;
            entity.visualMemoryScore = clamp100(visualScore);
            entity.logicalReasoningScore = clamp100(logicalScore);
            entity.reactionSpeedScore = clamp100(reactionScore);
            entity.concentrationScore = clamp100(concentrationScore);
            entity.numericalAbilityScore = clamp100(numericalScore);
            entity.overallScore = Math.round((entity.visualMemoryScore + entity.logicalReasoningScore
                    + entity.reactionSpeedScore + entity.concentrationScore + entity.numericalAbilityScore) / 5.0f);

            int[] vals = {entity.visualMemoryScore, entity.logicalReasoningScore, entity.reactionSpeedScore,
                    entity.concentrationScore, entity.numericalAbilityScore};
            CognitiveCategory[] cats = CognitiveCategory.values();
            int maxIdx = 0, minIdx = 0;
            for (int i = 1; i < vals.length; i++) {
                if (vals[i] > vals[maxIdx]) maxIdx = i;
                if (vals[i] < vals[minIdx]) minIdx = i;
            }
            entity.strengthCategory = cats[maxIdx].getDisplayName();
            entity.improvementCategory = cats[minIdx].getDisplayName();
            entity.summaryNote = "Strongest performance in " + entity.strengthCategory
                    + " (" + vals[maxIdx] + "/100). Recommended focus: " + entity.improvementCategory
                    + " (" + vals[minIdx] + "/100).";
            entity.assessedAt = System.currentTimeMillis();

            db.runInTransaction(() -> {
                db.assessmentHistoryDao().insert(entity);
                for (int i = 0; i < cats.length; i++) {
                    CognitiveScoreEntity cs = new CognitiveScoreEntity();
                    cs.userId = userId;
                    cs.category = cats[i].getKey();
                    cs.score = vals[i];
                    cs.updatedAt = entity.assessedAt;
                    db.cognitiveScoreDao().upsert(cs);
                }
            });

            executors.mainThread().execute(() -> callback.onResult(entity));
        });
    }

    public void updatePreferences(UserPreferencesEntity prefs, Runnable onDone) {
        executors.diskIO().execute(() -> {
            db.userPreferencesDao().upsert(prefs);
            sessionManager.setCachedThemeMode(prefs.themeMode);
            sessionManager.setSoundEnabled(prefs.soundEnabled);
            sessionManager.setMusicEnabled(prefs.musicEnabled);
            sessionManager.setVibrationEnabled(prefs.vibrationEnabled);
            if (onDone != null) {
                executors.mainThread().execute(onDone);
            }
        });
    }

    public void resetUserProgress(long userId, Runnable onDone) {
        executors.diskIO().execute(() -> {
            db.runInTransaction(() -> {
                db.gameSessionDao().deleteAllForUser(userId);
                db.assessmentHistoryDao().deleteAllForUser(userId);
                db.achievementDao().deleteAllForUser(userId);
                db.dailyChallengeDao().deleteAllForUser(userId);
                db.userProgressDao().upsert(UserProgressEntity.createInitial(userId));
                long now = System.currentTimeMillis();
                for (CognitiveCategory cat : CognitiveCategory.values()) {
                    CognitiveScoreEntity cs = new CognitiveScoreEntity();
                    cs.userId = userId;
                    cs.category = cat.getKey();
                    cs.score = 0;
                    cs.updatedAt = now;
                    db.cognitiveScoreDao().upsert(cs);
                }
                for (GameType gt : GameType.values()) {
                    AIRecommendationEntity rec = new AIRecommendationEntity();
                    rec.userId = userId;
                    rec.gameType = gt.getKey();
                    rec.recommendedDifficulty = 2;
                    rec.reason = "Progress reset. Starting from baseline difficulty 2.";
                    rec.focusAdvice = "Play a session to start personalized adaptive calibration.";
                    rec.createdAt = now;
                    db.aiRecommendationDao().upsert(rec);
                }
            });
            if (onDone != null) {
                executors.mainThread().execute(onDone);
            }
        });
    }

    public void getLocalDataStats(long userId, ResultCallback<String> callback) {
        executors.diskIO().execute(() -> {
            int sessions = db.gameSessionDao().getTotalCountSync(userId);
            int assessments = db.assessmentHistoryDao().getByUserSync(userId).size();
            int achievements = db.achievementDao().getUnlockedByUserSync(userId).size();
            String msg = sessions + " game sessions • " + assessments + " assessments • " + achievements + " unlocked achievements";
            executors.mainThread().execute(() -> callback.onResult(msg));
        });
    }

    public void getRecentChallenges(long userId, ResultCallback<List<DailyChallengeEntity>> callback) {
        executors.diskIO().execute(() -> {
            List<DailyChallengeEntity> list = db.dailyChallengeDao().getRecentChallengesSync(userId);
            executors.mainThread().execute(() -> callback.onResult(list));
        });
    }

    public void getBestScoresMap(long userId, ResultCallback<java.util.Map<String, Integer>> callback) {
        executors.diskIO().execute(() -> {
            java.util.Map<String, Integer> map = new java.util.HashMap<>();
            for (GameType gt : GameType.values()) {
                Integer best = db.gameSessionDao().getBestScoreForGameSync(userId, gt.getKey());
                map.put(gt.getKey(), best != null ? best : 0);
            }
            executors.mainThread().execute(() -> callback.onResult(map));
        });
    }

    public void seedAchievementsIfEmpty() {
        executors.diskIO().execute(() -> {
            if (db.achievementDao().getAllCatalogSync().isEmpty()) {
                db.achievementDao().insertCatalog(AchievementCatalog.buildDefaultCatalog());
            }
        });
    }

    private int clamp100(int v) {
        return Math.max(0, Math.min(100, v));
    }
}
