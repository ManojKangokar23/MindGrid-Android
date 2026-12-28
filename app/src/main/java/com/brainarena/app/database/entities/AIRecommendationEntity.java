package com.brainarena.app.database.entities;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "ai_recommendations",
        foreignKeys = @ForeignKey(
                entity = UserEntity.class,
                parentColumns = "userId",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index(value = {"userId", "gameType"}, unique = true)}
)
public class AIRecommendationEntity {
    @PrimaryKey(autoGenerate = true)
    public long recommendationId;

    public long userId;
    public String gameType;
    public int recommendedDifficulty;
    public String reason;
    public String focusAdvice;
    public long createdAt;

    public AIRecommendationEntity() {}
}
