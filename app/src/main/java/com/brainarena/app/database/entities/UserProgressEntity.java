package com.brainarena.app.database.entities;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "user_progress",
        foreignKeys = @ForeignKey(
                entity = UserEntity.class,
                parentColumns = "userId",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE
        )
)
public class UserProgressEntity {
    @PrimaryKey
    public long userId;

    public int totalXP;
    public int level;
    public int coins;
    public int currentStreak;
    public int longestStreak;
    public String lastPlayedDate;
    public String lastDailyCompletedDate;
    public int totalGamesPlayed;
    public long totalPlaytimeMs;

    public UserProgressEntity() {}

    public static UserProgressEntity createInitial(long userId) {
        UserProgressEntity p = new UserProgressEntity();
        p.userId = userId;
        p.totalXP = 0;
        p.level = 1;
        p.coins = 50;
        p.currentStreak = 0;
        p.longestStreak = 0;
        p.lastPlayedDate = "";
        p.lastDailyCompletedDate = "";
        p.totalGamesPlayed = 0;
        p.totalPlaytimeMs = 0L;
        return p;
    }
}
