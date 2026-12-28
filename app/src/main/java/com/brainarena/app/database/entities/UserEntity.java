package com.brainarena.app.database.entities;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "users",
        indices = {@Index(value = {"username"}, unique = true)}
)
public class UserEntity {
    @PrimaryKey(autoGenerate = true)
    public long userId;

    public String username;
    public String displayName;
    public String passwordHash;
    public boolean isGuest;
    public int avatarIndex;
    public String bio;
    public long createdAt;

    public UserEntity() {}
}
