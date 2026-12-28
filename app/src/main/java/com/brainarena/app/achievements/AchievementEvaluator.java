package com.brainarena.app.achievements;

import com.brainarena.app.database.dao.AchievementDao;
import com.brainarena.app.database.dao.GameSessionDao;
import com.brainarena.app.database.entities.AchievementEntity;
import com.brainarena.app.database.entities.GameSessionEntity;
import com.brainarena.app.database.entities.UserAchievementEntity;
import com.brainarena.app.database.entities.UserProgressEntity;
import com.brainarena.app.models.GameType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Evaluates achievement unlock conditions deterministically and prevents duplicate rewards.
 */
public final class AchievementEvaluator {
    private AchievementEvaluator() {}

    public static List<AchievementEntity> evaluateAndUnlock(
            long userId,
            GameSessionEntity latestSession,
            UserProgressEntity progress,
            List<GameSessionEntity> allSessions,
            AchievementDao achievementDao
    ) {
        List<AchievementEntity> newlyUnlocked = new ArrayList<>();
        List<AchievementEntity> catalog = achievementDao.getAllCatalogSync();
        if (catalog.isEmpty()) {
            catalog = AchievementCatalog.buildDefaultCatalog();
            achievementDao.insertCatalog(catalog);
        }

        Map<String, AchievementEntity> byId = new HashMap<>();
        for (AchievementEntity a : catalog) {
            byId.put(a.achievementId, a);
        }

        Set<String> playedGames = new HashSet<>();
        for (GameSessionEntity s : allSessions) {
            playedGames.add(s.gameType);
        }

        List<String> satisfiedIds = new ArrayList<>();

        if (progress.totalGamesPlayed >= 1) {
            satisfiedIds.add(AchievementCatalog.ID_FIRST_VICTORY);
        }
        if (GameType.MEMORY_MATRIX.getKey().equals(latestSession.gameType)
                && latestSession.score >= 500
                && latestSession.accuracy >= 85.0) {
            satisfiedIds.add(AchievementCatalog.ID_MEMORY_MASTER);
        }
        if (GameType.REACTION_RUSH.getKey().equals(latestSession.gameType)
                && latestSession.reactionTimeMs > 0
                && latestSession.reactionTimeMs <= 260
                && latestSession.incorrectAttempts == 0) {
            satisfiedIds.add(AchievementCatalog.ID_SPEED_DEMON);
        }
        if (GameType.FOCUS_CHALLENGE.getKey().equals(latestSession.gameType)
                && latestSession.accuracy >= 99.9) {
            satisfiedIds.add(AchievementCatalog.ID_PERFECT_FOCUS);
        }
        if (GameType.MATH_SPRINT.getKey().equals(latestSession.gameType)
                && latestSession.score >= 650
                && latestSession.accuracy >= 90.0) {
            satisfiedIds.add(AchievementCatalog.ID_MATH_GENIUS);
        }
        if (progress.currentStreak >= 7 || progress.longestStreak >= 7) {
            satisfiedIds.add(AchievementCatalog.ID_SEVEN_DAY_STREAK);
        }
        if (progress.totalGamesPlayed >= 100) {
            satisfiedIds.add(AchievementCatalog.ID_HUNDRED_GAMES);
        }
        if (playedGames.size() >= GameType.values().length) {
            satisfiedIds.add(AchievementCatalog.ID_ALL_ROUNDER);
        }

        long now = System.currentTimeMillis();
        for (String id : satisfiedIds) {
            if (achievementDao.isUnlockedSync(userId, id) == 0) {
                long rowId = achievementDao.insertUserUnlock(new UserAchievementEntity(userId, id, now));
                if (rowId != -1L) {
                    AchievementEntity entity = byId.get(id);
                    if (entity != null) {
                        newlyUnlocked.add(entity);
                        progress.totalXP += entity.xpReward;
                        progress.coins += entity.coinReward;
                    }
                }
            }
        }
        return newlyUnlocked;
    }

    public static int computeLevelForXp(int totalXp) {
        // Smooth quadratic-step progression: L1=0, L2=150, L3=350, L4=600, ...
        int level = 1;
        int threshold = 150;
        int remaining = Math.max(0, totalXp);
        while (remaining >= threshold) {
            remaining -= threshold;
            level++;
            threshold += 75;
        }
        return level;
    }

    public static int xpIntoCurrentLevel(int totalXp) {
        int threshold = 150;
        int remaining = Math.max(0, totalXp);
        while (remaining >= threshold) {
            remaining -= threshold;
            threshold += 75;
        }
        return remaining;
    }

    public static int xpRequiredForNextLevel(int totalXp) {
        int threshold = 150;
        int remaining = Math.max(0, totalXp);
        while (remaining >= threshold) {
            remaining -= threshold;
            threshold += 75;
        }
        return threshold;
    }
}
