package com.brainarena.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.brainarena.app.ai.engine.AdaptiveEngine;
import com.brainarena.app.ai.models.AdaptiveAnalysis;
import com.brainarena.app.ai.recommendations.RecommendationGenerator;
import com.brainarena.app.database.entities.CognitiveScoreEntity;
import com.brainarena.app.database.entities.GameSessionEntity;
import com.brainarena.app.models.CognitiveCategory;
import com.brainarena.app.models.GameType;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class AdaptiveEngineAndAITest {
    private final AdaptiveEngine engine = new AdaptiveEngine();

    @Test
    public void evaluateGamePerformance_stepsUpAfterConsistentHighAccuracy() {
        List<GameSessionEntity> sessions = new ArrayList<>();
        sessions.add(makeSession(GameType.MEMORY_MATRIX, 96.0, 5, 650, 2200));
        sessions.add(makeSession(GameType.MEMORY_MATRIX, 93.0, 5, 610, 2100));

        AdaptiveAnalysis analysis = engine.evaluateGamePerformance(GameType.MEMORY_MATRIX, 5, sessions);
        assertEquals(6, analysis.recommendedDifficulty);
        assertTrue(analysis.rollingAccuracy > 90.0);
    }

    @Test
    public void evaluateGamePerformance_stepsDownAfterLowAccuracyAndClampsBounds() {
        List<GameSessionEntity> lowSessions = new ArrayList<>();
        lowSessions.add(makeSession(GameType.MATH_SPRINT, 38.0, 4, 150, 1200));
        lowSessions.add(makeSession(GameType.MATH_SPRINT, 42.0, 4, 180, 1300));

        AdaptiveAnalysis down = engine.evaluateGamePerformance(GameType.MATH_SPRINT, 4, lowSessions);
        assertEquals(3, down.recommendedDifficulty);

        // Already at min difficulty 1 -> must clamp at 1
        AdaptiveAnalysis minClamped = engine.evaluateGamePerformance(GameType.MATH_SPRINT, 1, lowSessions);
        assertEquals(1, minClamped.recommendedDifficulty);

        // Already at max difficulty 10 with high accuracy -> must clamp at 10
        List<GameSessionEntity> highSessions = new ArrayList<>();
        highSessions.add(makeSession(GameType.MATH_SPRINT, 98.0, 10, 900, 1500));
        highSessions.add(makeSession(GameType.MATH_SPRINT, 97.0, 10, 880, 1400));
        AdaptiveAnalysis maxClamped = engine.evaluateGamePerformance(GameType.MATH_SPRINT, 10, highSessions);
        assertEquals(10, maxClamped.recommendedDifficulty);
    }

    @Test
    public void evaluateGamePerformance_maintainsDifficultyInTargetZoneAndTailorsAdvice() {
        List<GameSessionEntity> targetZone = new ArrayList<>();
        targetZone.add(makeSession(GameType.NUMBER_MASTER, 78.0, 4, 480, 5000));
        targetZone.add(makeSession(GameType.NUMBER_MASTER, 81.0, 4, 510, 4800));

        AdaptiveAnalysis steady = engine.evaluateGamePerformance(GameType.NUMBER_MASTER, 4, targetZone);
        assertEquals(4, steady.recommendedDifficulty);

        // Fast but inaccurate -> accuracy-focused advice
        List<GameSessionEntity> fastSloppy = new ArrayList<>();
        fastSloppy.add(makeSession(GameType.FOCUS_CHALLENGE, 58.0, 3, 200, 650));
        fastSloppy.add(makeSession(GameType.FOCUS_CHALLENGE, 62.0, 3, 220, 700));
        AdaptiveAnalysis accAdvice = engine.evaluateGamePerformance(GameType.FOCUS_CHALLENGE, 3, fastSloppy);
        assertTrue(accAdvice.focusAdvice.contains("Accuracy-focused"));

        // Slow but very accurate -> speed-focused advice
        List<GameSessionEntity> slowAccurate = new ArrayList<>();
        slowAccurate.add(makeSession(GameType.FOCUS_CHALLENGE, 89.0, 3, 420, 3100));
        slowAccurate.add(makeSession(GameType.FOCUS_CHALLENGE, 88.0, 3, 410, 3000));
        AdaptiveAnalysis spdAdvice = engine.evaluateGamePerformance(GameType.FOCUS_CHALLENGE, 3, slowAccurate);
        assertTrue(spdAdvice.focusAdvice.contains("Speed-focused"));
    }

    @Test
    public void recommendationGenerator_targetsWeakestTrainedDomainWhenAllGamesPlayed() {
        List<CognitiveScoreEntity> scores = new ArrayList<>();
        for (CognitiveCategory cat : CognitiveCategory.values()) {
            CognitiveScoreEntity cs = new CognitiveScoreEntity();
            cs.category = cat.getKey();
            cs.score = (cat == CognitiveCategory.REACTION_SPEED) ? 44 : 82;
            scores.add(cs);
        }

        List<GameSessionEntity> playedAll = new ArrayList<>();
        for (GameType gt : GameType.values()) {
            playedAll.add(makeSession(gt, 80.0, 3, 500, 300));
        }

        AdaptiveAnalysis.OverallProfile profile = RecommendationGenerator.buildOverallProfile(scores, playedAll, null);
        assertEquals(CognitiveCategory.REACTION_SPEED, profile.weakestCategory);
        assertEquals(GameType.REACTION_RUSH, profile.recommendedGame);
    }

    private GameSessionEntity makeSession(GameType type, double accuracy, int difficulty, int score, long rtMs) {
        GameSessionEntity s = new GameSessionEntity();
        s.gameType = type.getKey();
        s.category = type.getCategory().getKey();
        s.accuracy = accuracy;
        s.difficulty = difficulty;
        s.score = score;
        s.reactionTimeMs = rtMs;
        s.durationMs = 30000L;
        s.roundsCompleted = 8;
        s.playedAt = System.currentTimeMillis();
        return s;
    }
}
