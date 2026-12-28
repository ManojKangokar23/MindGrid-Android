package com.brainarena.app.database.entities;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "achievements")
public class AchievementEntity {
    @PrimaryKey
    @NonNull
    public String achievementId = "";

    public String title;
    public String description;
    public int xpReward;
    public int coinReward;
    public String unlockCondition;
    public String iconKey;
    public int sortOrder;

    public AchievementEntity() {}

    @Ignore
    public AchievementEntity(@NonNull String achievementId, String title, String description,
                             int xpReward, int coinReward, String unlockCondition,
                             String iconKey, int sortOrder) {
        this.achievementId = achievementId;
        this.title = title;
        this.description = description;
        this.xpReward = xpReward;
        this.coinReward = coinReward;
        this.unlockCondition = unlockCondition;
        this.iconKey = iconKey;
        this.sortOrder = sortOrder;
    }
}
