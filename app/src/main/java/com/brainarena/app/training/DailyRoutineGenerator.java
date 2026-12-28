package com.brainarena.app.training;

import com.brainarena.app.ai.recommendations.RecommendationGenerator;
import com.brainarena.app.database.entities.AIRecommendationEntity;
import com.brainarena.app.database.entities.CognitiveScoreEntity;
import com.brainarena.app.database.entities.DailyChallengeEntity;
import com.brainarena.app.models.CognitiveCategory;
import com.brainarena.app.models.GameType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Generates a deterministic, personalized 3-game daily training routine for a given local date.
 * Once stored in Room for (userId, dateKey), the routine remains stable across restarts.
 */
public final class DailyRoutineGenerator {
    private DailyRoutineGenerator() {}

    public static List<DailyChallengeEntity> generateForDate(
            long userId,
            String dateKey,
            List<CognitiveScoreEntity> cognitiveScores,
            List<AIRecommendationEntity> aiRecs
    ) {
        Map<CognitiveCategory, Integer> scoreMap = new EnumMap<>(CognitiveCategory.class);
        for (CognitiveCategory cat : CognitiveCategory.values()) {
            scoreMap.put(cat, 50);
        }
        if (cognitiveScores != null) {
            for (CognitiveScoreEntity cs : cognitiveScores) {
                scoreMap.put(CognitiveCategory.fromKey(cs.category), cs.score);
            }
        }

        Map<GameType, Integer> diffMap = new EnumMap<>(GameType.class);
        for (GameType gt : GameType.values()) {
            diffMap.put(gt, 2);
        }
        if (aiRecs != null) {
            for (AIRecommendationEntity rec : aiRecs) {
                diffMap.put(GameType.fromKey(rec.gameType), rec.recommendedDifficulty);
            }
        }

        // Order categories from lowest score to highest so daily training prioritizes growth areas,
        // with deterministic date-hash rotation to keep routines fresh each day.
        List<CognitiveCategory> ordered = new ArrayList<>();
        Collections.addAll(ordered, CognitiveCategory.values());
        ordered.sort(Comparator.comparingInt(c -> scoreMap.getOrDefault(c, 50)));

        int dateOffset = Math.abs(dateKey.hashCode()) % 5;
        List<GameType> chosenGames = new ArrayList<>(3);
        chosenGames.add(RecommendationGenerator.gameForCategory(ordered.get(0))); // weakest skill
        chosenGames.add(RecommendationGenerator.gameForCategory(ordered.get((1 + (dateOffset % 2)) % ordered.size())));
        GameType third = GameType.values()[(dateOffset + 2) % GameType.values().length];
        for (GameType candidate : GameType.values()) {
            if (!chosenGames.contains(third)) break;
            third = candidate;
        }
        chosenGames.add(third);

        List<DailyChallengeEntity> result = new ArrayList<>(3);
        for (int i = 0; i < chosenGames.size(); i++) {
            GameType gt = chosenGames.get(i);
            int diff = diffMap.getOrDefault(gt, 2);
            DailyChallengeEntity challenge = new DailyChallengeEntity();
            challenge.userId = userId;
            challenge.dateKey = dateKey;
            challenge.slotOrder = i + 1;
            challenge.gameType = gt.getKey();
            challenge.targetScore = computeTargetScore(gt, diff);
            challenge.targetAccuracy = gt == GameType.REACTION_RUSH ? 80 : Math.min(85, 65 + diff * 2);
            challenge.completed = false;
            challenge.achievedScore = 0;
            challenge.xpBonus = 60 + (i * 20);
            challenge.coinBonus = 30 + (i * 10);
            result.add(challenge);
        }
        return result;
    }

    private static int computeTargetScore(GameType type, int difficulty) {
        switch (type) {
            case REACTION_RUSH:
                return 350 + difficulty * 35;
            case MEMORY_MATRIX:
                return 250 + difficulty * 45;
            case NUMBER_MASTER:
                return 300 + difficulty * 40;
            case FOCUS_CHALLENGE:
                return 320 + difficulty * 40;
            case MATH_SPRINT:
            default:
                return 300 + difficulty * 50;
        }
    }
}
