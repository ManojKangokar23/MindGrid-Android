package com.brainarena.app.database.entities;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;

@Entity(
        tableName = "user_achievements",
        primaryKeys = {"userId", "achievementId"},
        foreignKeys = {
                @ForeignKey(
                        entity = UserEntity.class,
                        parentColumns = "userId",
                        childColumns = "userId",
                        onDelete = ForeignKey.CASCADE
                ),
                @ForeignKey(
                        entity = AchievementEntity.class,
                        parentColumns = "achievementId",
                        childColumns = "achievementId",
                        onDelete = ForeignKey.CASCADE
                )
        },
        indices = {@Index(value = {"achievementId"})}
)
public class UserAchievementEntity {
    public long userId;

    @NonNull
    public String achievementId = "";

    public long unlockedAt;

    public UserAchievementEntity() {}

    @Ignore
    public UserAchievementEntity(long userId, @NonNull String achievementId, long unlockedAt) {
        this.userId = userId;
        this.achievementId = achievementId;
        this.unlockedAt = unlockedAt;
    }
}
