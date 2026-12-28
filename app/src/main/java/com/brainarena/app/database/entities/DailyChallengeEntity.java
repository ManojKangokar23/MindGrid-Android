package com.brainarena.app.database.entities;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "daily_challenges",
        foreignKeys = @ForeignKey(
                entity = UserEntity.class,
                parentColumns = "userId",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index(value = {"userId", "dateKey", "slotOrder"}, unique = true)}
)
public class DailyChallengeEntity {
    @PrimaryKey(autoGenerate = true)
    public long challengeId;

    public long userId;
    public String dateKey;
    public int slotOrder;
    public String gameType;
    public int targetScore;
    public int targetAccuracy;
    public boolean completed;
    public int achievedScore;
    public int xpBonus;
    public int coinBonus;

    public DailyChallengeEntity() {}
}
