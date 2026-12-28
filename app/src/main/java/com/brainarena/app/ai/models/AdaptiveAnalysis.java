package com.brainarena.app.ai.models;

import com.brainarena.app.models.CognitiveCategory;
import com.brainarena.app.models.GameType;

public class AdaptiveAnalysis {
    public GameType gameType;
    public int previousDifficulty;
    public int recommendedDifficulty;
    public double rollingAccuracy;
    public double accuracyTrendSlope;
    public double rollingScore;
    public double avgResponseTimeMs;
    public String difficultyReason;
    public String focusAdvice;

    public static class OverallProfile {
        public CognitiveCategory strongestCategory;
        public CognitiveCategory weakestCategory;
        public GameType recommendedGame;
        public String headlineRecommendation;
        public String detailedSuggestion;
    }
}
