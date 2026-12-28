package com.brainarena.app.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class GameResultSummary implements Serializable {
    private String gameTypeKey;
    private int score;
    private double accuracy;
    private long durationMs;
    private long reactionTimeMs;
    private int difficultyPlayed;
    private int nextRecommendedDifficulty;
    private String aiReason;
    private String aiFocusAdvice;
    private int xpEarned;
    private int coinsEarned;
    private int previousLevel;
    private int newLevel;
    private boolean dailyChallengeCompletedNow;
    private boolean personalBestBroken;
    private List<String> newlyUnlockedAchievementTitles = new ArrayList<>();

    public String getGameTypeKey() { return gameTypeKey; }
    public void setGameTypeKey(String gameTypeKey) { this.gameTypeKey = gameTypeKey; }

    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }

    public double getAccuracy() { return accuracy; }
    public void setAccuracy(double accuracy) { this.accuracy = accuracy; }

    public long getDurationMs() { return durationMs; }
    public void setDurationMs(long durationMs) { this.durationMs = durationMs; }

    public long getReactionTimeMs() { return reactionTimeMs; }
    public void setReactionTimeMs(long reactionTimeMs) { this.reactionTimeMs = reactionTimeMs; }

    public int getDifficultyPlayed() { return difficultyPlayed; }
    public void setDifficultyPlayed(int difficultyPlayed) { this.difficultyPlayed = difficultyPlayed; }

    public int getNextRecommendedDifficulty() { return nextRecommendedDifficulty; }
    public void setNextRecommendedDifficulty(int nextRecommendedDifficulty) {
        this.nextRecommendedDifficulty = nextRecommendedDifficulty;
    }

    public String getAiReason() { return aiReason; }
    public void setAiReason(String aiReason) { this.aiReason = aiReason; }

    public String getAiFocusAdvice() { return aiFocusAdvice; }
    public void setAiFocusAdvice(String aiFocusAdvice) { this.aiFocusAdvice = aiFocusAdvice; }

    public int getXpEarned() { return xpEarned; }
    public void setXpEarned(int xpEarned) { this.xpEarned = xpEarned; }

    public int getCoinsEarned() { return coinsEarned; }
    public void setCoinsEarned(int coinsEarned) { this.coinsEarned = coinsEarned; }

    public int getPreviousLevel() { return previousLevel; }
    public void setPreviousLevel(int previousLevel) { this.previousLevel = previousLevel; }

    public int getNewLevel() { return newLevel; }
    public void setNewLevel(int newLevel) { this.newLevel = newLevel; }

    public boolean isDailyChallengeCompletedNow() { return dailyChallengeCompletedNow; }
    public void setDailyChallengeCompletedNow(boolean dailyChallengeCompletedNow) {
        this.dailyChallengeCompletedNow = dailyChallengeCompletedNow;
    }

    public boolean isPersonalBestBroken() { return personalBestBroken; }
    public void setPersonalBestBroken(boolean personalBestBroken) {
        this.personalBestBroken = personalBestBroken;
    }

    public List<String> getNewlyUnlockedAchievementTitles() { return newlyUnlockedAchievementTitles; }
    public void setNewlyUnlockedAchievementTitles(List<String> titles) {
        this.newlyUnlockedAchievementTitles = titles != null ? titles : new ArrayList<>();
    }
}
