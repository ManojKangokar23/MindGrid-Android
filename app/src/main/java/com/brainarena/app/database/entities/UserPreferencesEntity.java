package com.brainarena.app.database.entities;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "user_preferences",
        foreignKeys = @ForeignKey(
                entity = UserEntity.class,
                parentColumns = "userId",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE
        )
)
public class UserPreferencesEntity {
    @PrimaryKey
    public long userId;

    public String themeMode;
    public boolean soundEnabled;
    public boolean musicEnabled;
    public boolean vibrationEnabled;
    public boolean reminderEnabled;
    public int reminderHour;
    public int reminderMinute;

    public UserPreferencesEntity() {}

    public static UserPreferencesEntity createDefault(long userId) {
        UserPreferencesEntity prefs = new UserPreferencesEntity();
        prefs.userId = userId;
        prefs.themeMode = "SYSTEM";
        prefs.soundEnabled = true;
        prefs.musicEnabled = false;
        prefs.vibrationEnabled = true;
        prefs.reminderEnabled = false;
        prefs.reminderHour = 19;
        prefs.reminderMinute = 0;
        return prefs;
    }
}
