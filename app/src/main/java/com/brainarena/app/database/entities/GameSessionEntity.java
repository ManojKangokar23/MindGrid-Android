package com.brainarena.app.database.entities;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "game_sessions",
        foreignKeys = @ForeignKey(
                entity = UserEntity.class,
                parentColumns = "userId",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {
                @Index(value = {"userId", "playedAt"}),
                @Index(value = {"userId", "gameType"}),
                @Index(value = {"userId", "category", "playedAt"})
        }
)
public class GameSessionEntity {
    @PrimaryKey(autoGenerate = true)
    public long sessionId;

    public long userId;
    public String gameType;
    public String category;
    public int score;
    public double accuracy;
    public long durationMs;
    public int difficulty;
    public long reactionTimeMs;
    public int roundsCompleted;
    public int incorrectAttempts;
    public boolean isDailyTraining;
    public boolean isAssessment;
    public long playedAt;
    public String modeTag;

    public GameSessionEntity() {}
}
