package com.brainarena.app.database.entities;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "cognitive_scores",
        foreignKeys = @ForeignKey(
                entity = UserEntity.class,
                parentColumns = "userId",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index(value = {"userId", "category"}, unique = true)}
)
public class CognitiveScoreEntity {
    @PrimaryKey(autoGenerate = true)
    public long scoreId;

    public long userId;
    public String category;
    public int score;
    public long updatedAt;

    public CognitiveScoreEntity() {}
}
