package com.brainarena.app.ai.engine;

import com.brainarena.app.ai.models.AdaptiveAnalysis;
import com.brainarena.app.database.entities.GameSessionEntity;
import com.brainarena.app.models.GameType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pure Java offline adaptive intelligence engine.
 * Uses configurable game-performance heuristics (EWMA smoothing, minimum sample guards,
 * linear trend estimation, and speed-accuracy balance) to adapt game difficulty smoothly.
 */
public class AdaptiveEngine {
    public static final int MIN_DIFFICULTY = 1;
    public static final int MAX_DIFFICULTY = 10;
    public static final int DEFAULT_DIFFICULTY = 2;

    private static final double EWMA_ALPHA = 0.45;
    private static final int MIN_SAMPLES_FOR_STEP_UP = 2;

    /**
     * Evaluates recent sessions (ordered newest-first) for a single game and computes
     * smoothed difficulty adaptation plus speed-vs-accuracy advice.
     */
    public AdaptiveAnalysis evaluateGamePerformance(
            GameType gameType,
            int currentDifficulty,
            List<GameSessionEntity> recentSessionsNewestFirst
    ) {
        AdaptiveAnalysis analysis = new AdaptiveAnalysis();
        analysis.gameType = gameType;
        analysis.previousDifficulty = clampDifficulty(currentDifficulty);

        if (recentSessionsNewestFirst == null || recentSessionsNewestFirst.isEmpty()) {
            analysis.recommendedDifficulty = analysis.previousDifficulty;
            analysis.rollingAccuracy = 0.0;
            analysis.rollingScore = 0.0;
            analysis.avgResponseTimeMs = 0.0;
            analysis.accuracyTrendSlope = 0.0;
            analysis.difficultyReason = "Starting at baseline difficulty " + analysis.previousDifficulty
                    + ". Play a few sessions so the adaptive engine can calibrate to your pace.";
            analysis.focusAdvice = "Complete your initial sessions to unlock personalized speed and accuracy insights.";
            return analysis;
        }

        // Convert to chronological order (oldest -> newest) up to last 10 sessions
        int count = Math.min(10, recentSessionsNewestFirst.size());
        List<GameSessionEntity> chronological = new ArrayList<>(count);
        for (int i = count - 1; i >= 0; i--) {
            chronological.add(recentSessionsNewestFirst.get(i));
        }

        double ewmaAccuracy = chronological.get(0).accuracy;
        double ewmaScore = chronological.get(0).score;
        double ewmaResponseMs = effectiveResponseMs(chronological.get(0));

        for (int i = 1; i < chronological.size(); i++) {
            GameSessionEntity s = chronological.get(i);
            ewmaAccuracy = EWMA_ALPHA * s.accuracy + (1.0 - EWMA_ALPHA) * ewmaAccuracy;
            ewmaScore = EWMA_ALPHA * s.score + (1.0 - EWMA_ALPHA) * ewmaScore;
            ewmaResponseMs = EWMA_ALPHA * effectiveResponseMs(s) + (1.0 - EWMA_ALPHA) * ewmaResponseMs;
        }

        analysis.rollingAccuracy = ewmaAccuracy;
        analysis.rollingScore = ewmaScore;
        analysis.avgResponseTimeMs = ewmaResponseMs;
        analysis.accuracyTrendSlope = computeLinearSlope(chronological);

        GameSessionEntity latest = chronological.get(chronological.size() - 1);
        int nextDifficulty = analysis.previousDifficulty;

        // Count consecutive recent sessions at or above current difficulty with >= 90% accuracy
        int consecutiveHighAtLevel = 0;
        for (int i = chronological.size() - 1; i >= 0; i--) {
            GameSessionEntity s = chronological.get(i);
            if (s.accuracy >= 90.0 && s.difficulty >= analysis.previousDifficulty) {
                consecutiveHighAtLevel++;
            } else {
                break;
            }
        }

        // Count consecutive low-accuracy sessions (< 50%)
        int consecutiveLow = 0;
        for (int i = chronological.size() - 1; i >= 0; i--) {
            if (chronological.get(i).accuracy < 50.0) {
                consecutiveLow++;
            } else {
                break;
            }
        }

        StringBuilder reasonBuilder = new StringBuilder();
        if (ewmaAccuracy > 90.0 && consecutiveHighAtLevel >= MIN_SAMPLES_FOR_STEP_UP) {
            nextDifficulty = clampDifficulty(analysis.previousDifficulty + 1);
            if (nextDifficulty > analysis.previousDifficulty) {
                reasonBuilder.append(String.format(
                        "Rolling accuracy reached %.0f%% across %d recent rounds. Stepping difficulty from %d to %d.",
                        ewmaAccuracy, consecutiveHighAtLevel, analysis.previousDifficulty, nextDifficulty));
            } else {
                reasonBuilder.append(String.format(
                        "Peak difficulty %d mastered at %.0f%% rolling accuracy.",
                        nextDifficulty, ewmaAccuracy));
            }
        } else if (ewmaAccuracy < 50.0 || (consecutiveLow >= 2 && latest.accuracy < 60.0)) {
            nextDifficulty = clampDifficulty(analysis.previousDifficulty - 1);
            if (nextDifficulty < analysis.previousDifficulty) {
                reasonBuilder.append(String.format(
                        "Rolling accuracy dropped to %.0f%%. Stepping difficulty gently from %d to %d to keep practice achievable.",
                        ewmaAccuracy, analysis.previousDifficulty, nextDifficulty));
            } else {
                reasonBuilder.append(String.format(
                        "Maintaining foundational difficulty %d while accuracy stabilizes (%.0f%%).",
                        nextDifficulty, ewmaAccuracy));
            }
        } else if (ewmaAccuracy >= 85.0 && analysis.accuracyTrendSlope > 2.5 && chronological.size() >= 3) {
            nextDifficulty = clampDifficulty(analysis.previousDifficulty + 1);
            reasonBuilder.append(String.format(
                    "Strong upward accuracy trend (+%.1f%%/session) at %.0f%% rolling accuracy. Increasing difficulty to %d.",
                    analysis.accuracyTrendSlope, ewmaAccuracy, nextDifficulty));
        } else {
            reasonBuilder.append(String.format(
                    "Rolling accuracy is %.0f%% (target zone 70%%–90%%). Maintaining difficulty %d for steady reinforcement.",
                    ewmaAccuracy, nextDifficulty));
        }

        analysis.recommendedDifficulty = nextDifficulty;
        analysis.difficultyReason = reasonBuilder.toString();
        analysis.focusAdvice = classifySpeedAccuracyAdvice(gameType, latest, ewmaAccuracy, ewmaResponseMs);
        return analysis;
    }

    private String classifySpeedAccuracyAdvice(
            GameType gameType,
            GameSessionEntity latest,
            double rollingAccuracy,
            double avgResponseMs
    ) {
        double fastThresholdMs = getFastResponseThresholdMs(gameType);
        double slowThresholdMs = getSlowResponseThresholdMs(gameType);

        if (avgResponseMs > 0 && avgResponseMs <= fastThresholdMs && rollingAccuracy < 70.0) {
            return "Accuracy-focused practice: your responses are very fast, but accuracy ("
                    + Math.round(rollingAccuracy) + "%) is slipping. Pause slightly before tapping.";
        }
        if (avgResponseMs > slowThresholdMs && rollingAccuracy >= 85.0) {
            return "Speed-focused practice: your accuracy is high ("
                    + Math.round(rollingAccuracy) + "%). Try accelerating your response tempo.";
        }
        if (rollingAccuracy >= 90.0 && (avgResponseMs <= slowThresholdMs || avgResponseMs == 0)) {
            return "Balanced mastery in " + gameType.getDisplayName()
                    + ". Consistency is strong across both accuracy and tempo.";
        }
        if (latest.incorrectAttempts >= 4 && rollingAccuracy < 75.0) {
            return "Focus on deliberate verification in " + gameType.getDisplayName()
                    + " to cut down avoidable errors.";
        }
        return "Steady progress in " + gameType.getDisplayName()
                + ". Keep building consistent accuracy around 80%+ before pushing speed.";
    }

    private double effectiveResponseMs(GameSessionEntity s) {
        if (s.reactionTimeMs > 0) {
            return s.reactionTimeMs;
        }
        if (s.roundsCompleted > 0 && s.durationMs > 0) {
            return (double) s.durationMs / s.roundsCompleted;
        }
        return 0.0;
    }

    private double getFastResponseThresholdMs(GameType type) {
        switch (type) {
            case REACTION_RUSH: return 270.0;
            case FOCUS_CHALLENGE: return 900.0;
            case MATH_SPRINT: return 1800.0;
            case NUMBER_MASTER: return 3200.0;
            case MEMORY_MATRIX:
            default: return 3500.0;
        }
    }

    private double getSlowResponseThresholdMs(GameType type) {
        switch (type) {
            case REACTION_RUSH: return 430.0;
            case FOCUS_CHALLENGE: return 2200.0;
            case MATH_SPRINT: return 4500.0;
            case NUMBER_MASTER: return 9000.0;
            case MEMORY_MATRIX:
            default: return 9000.0;
        }
    }

    private double computeLinearSlope(List<GameSessionEntity> chronological) {
        int n = chronological.size();
        if (n < 2) return 0.0;
        double sumX = 0, sumY = 0, sumXY = 0, sumX2 = 0;
        for (int i = 0; i < n; i++) {
            double x = i;
            double y = chronological.get(i).accuracy;
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumX2 += x * x;
        }
        double denom = (n * sumX2) - (sumX * sumX);
        if (Math.abs(denom) < 1e-6) return 0.0;
        return ((n * sumXY) - (sumX * sumY)) / denom;
    }

    public static int clampDifficulty(int diff) {
        return Math.max(MIN_DIFFICULTY, Math.min(MAX_DIFFICULTY, diff));
    }

    /**
     * Computes a transparent 0-100 game-based performance indicator for a category from saved sessions.
     */
    public int computeCategoryScore(List<GameSessionEntity> categorySessions) {
        if (categorySessions == null || categorySessions.isEmpty()) {
            return 0;
        }
        int limit = Math.min(8, categorySessions.size());
        double weightedScoreSum = 0.0;
        double weightTotal = 0.0;
        for (int i = 0; i < limit; i++) {
            GameSessionEntity s = categorySessions.get(i); // newest first
            double weight = (limit - i);
            double normalizedAccuracy = Math.min(100.0, Math.max(0.0, s.accuracy));
            double difficultyBonus = Math.min(20.0, s.difficulty * 2.0);
            double sessionIndex = Math.min(100.0, (normalizedAccuracy * 0.80) + difficultyBonus);
            if (GameType.REACTION_RUSH.getKey().equals(s.gameType) && s.reactionTimeMs > 0) {
                // Map reaction speed: 180ms -> 100, 600ms -> 30
                double speedComponent = Math.max(20.0, Math.min(100.0, 125.0 - (s.reactionTimeMs / 6.0)));
                sessionIndex = Math.min(100.0, (normalizedAccuracy * 0.45) + (speedComponent * 0.55));
            }
            weightedScoreSum += sessionIndex * weight;
            weightTotal += weight;
        }
        return (int) Math.round(Math.min(100.0, Math.max(0.0, weightedScoreSum / weightTotal)));
    }
}
