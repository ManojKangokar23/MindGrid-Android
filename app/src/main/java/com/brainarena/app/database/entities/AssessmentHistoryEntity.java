package com.brainarena.app.database.entities;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "assessment_history",
        foreignKeys = @ForeignKey(
                entity = UserEntity.class,
                parentColumns = "userId",
                childColumns = "userId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index(value = {"userId", "assessedAt"})}
)
public class AssessmentHistoryEntity {
    @PrimaryKey(autoGenerate = true)
    public long assessmentId;

    public long userId;
    public int visualMemoryScore;
    public int logicalReasoningScore;
    public int reactionSpeedScore;
    public int concentrationScore;
    public int numericalAbilityScore;
    public int overallScore;
    public String strengthCategory;
    public String improvementCategory;
    public String summaryNote;
    public long assessedAt;

    public AssessmentHistoryEntity() {}
}
