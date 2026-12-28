package com.brainarena.app.ai.recommendations;

import com.brainarena.app.ai.models.AdaptiveAnalysis;
import com.brainarena.app.database.entities.AIRecommendationEntity;
import com.brainarena.app.database.entities.CognitiveScoreEntity;
import com.brainarena.app.database.entities.GameSessionEntity;
import com.brainarena.app.models.CognitiveCategory;
import com.brainarena.app.models.GameType;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Generates personalized training recommendations grounded strictly in actual local database records.
 */
public final class RecommendationGenerator {
    private RecommendationGenerator() {}

    public static AdaptiveAnalysis.OverallProfile buildOverallProfile(
            List<CognitiveScoreEntity> scores,
            List<GameSessionEntity> recentSessions,
            List<AIRecommendationEntity> gameRecommendations
    ) {
        AdaptiveAnalysis.OverallProfile profile = new AdaptiveAnalysis.OverallProfile();

        if (recentSessions == null || recentSessions.isEmpty()) {
            profile.strongestCategory = CognitiveCategory.VISUAL_MEMORY;
            profile.weakestCategory = CognitiveCategory.LOGICAL_REASONING;
            profile.recommendedGame = GameType.MEMORY_MATRIX;
            profile.headlineRecommendation = "Begin with Memory Matrix to establish your baseline.";
            profile.detailedSuggestion = "Play your first sessions across all five games or run the Brain Assessment so the offline engine can learn your strengths.";
            return profile;
        }

        Map<CognitiveCategory, Integer> scoreMap = new EnumMap<>(CognitiveCategory.class);
        for (CognitiveCategory cat : CognitiveCategory.values()) {
            scoreMap.put(cat, 0);
        }
        if (scores != null) {
            for (CognitiveScoreEntity entity : scores) {
                scoreMap.put(CognitiveCategory.fromKey(entity.category), entity.score);
            }
        }

        CognitiveCategory strongest = CognitiveCategory.VISUAL_MEMORY;
        CognitiveCategory weakest = CognitiveCategory.VISUAL_MEMORY;
        int maxScore = -1;
        int minScore = 101;

        for (CognitiveCategory cat : CognitiveCategory.values()) {
            int val = scoreMap.getOrDefault(cat, 0);
            if (val > maxScore) {
                maxScore = val;
                strongest = cat;
            }
            if (val < minScore) {
                minScore = val;
                weakest = cat;
            }
        }

        profile.strongestCategory = strongest;
        profile.weakestCategory = weakest;

        // Recommend the game matching the weakest (or unplayed) category
        GameType targetGame = gameForCategory(weakest);
        profile.recommendedGame = targetGame;

        // Check if a game was never played yet — prioritize unplayed games first for balanced profile
        for (GameType type : GameType.values()) {
            boolean played = false;
            for (GameSessionEntity s : recentSessions) {
                if (type.getKey().equals(s.gameType)) {
                    played = true;
                    break;
                }
            }
            if (!played) {
                targetGame = type;
                profile.recommendedGame = type;
                profile.headlineRecommendation = "Explore " + type.getDisplayName() + " to round out your profile.";
                profile.detailedSuggestion = "You haven't trained " + type.getCategory().getDisplayName()
                        + " yet. Completing a round will calibrate your adaptive difficulty and assessment.";
                return profile;
            }
        }

        // Otherwise inspect latest AIRecommendation for the target game
        AIRecommendationEntity targetRec = null;
        if (gameRecommendations != null) {
            for (AIRecommendationEntity rec : gameRecommendations) {
                if (targetGame.getKey().equals(rec.gameType)) {
                    targetRec = rec;
                    break;
                }
            }
        }

        if (minScore < 65) {
            profile.headlineRecommendation = "Focus on " + weakest.getDisplayName() + " with " + targetGame.getDisplayName() + ".";
            profile.detailedSuggestion = "Your " + weakest.getDisplayName() + " score (" + minScore
                    + "/100) trails your strongest area (" + strongest.getDisplayName() + " at " + maxScore
                    + "/100). " + (targetRec != null ? targetRec.focusAdvice : "Try a focused session today.");
        } else {
            GameType strongestGame = gameForCategory(strongest);
            profile.recommendedGame = strongestGame;
            profile.headlineRecommendation = "Your " + strongest.getDisplayName() + " is thriving—push higher in " + strongestGame.getDisplayName() + ".";
            profile.detailedSuggestion = "All cognitive categories are above 65/100. Challenge yourself at a higher difficulty level or maintain your streak in "
                    + targetGame.getDisplayName() + ".";
        }

        return profile;
    }

    public static GameType gameForCategory(CognitiveCategory category) {
        switch (category) {
            case LOGICAL_REASONING: return GameType.NUMBER_MASTER;
            case REACTION_SPEED: return GameType.REACTION_RUSH;
            case CONCENTRATION: return GameType.FOCUS_CHALLENGE;
            case NUMERICAL_ABILITY: return GameType.MATH_SPRINT;
            case VISUAL_MEMORY:
            default: return GameType.MEMORY_MATRIX;
        }
    }
}
