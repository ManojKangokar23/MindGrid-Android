package com.brainarena.app.database.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.brainarena.app.database.entities.AssessmentHistoryEntity;

import java.util.List;

@Dao
public interface AssessmentHistoryDao {
    @Insert
    long insert(AssessmentHistoryEntity assessment);

    @Query("SELECT * FROM assessment_history WHERE userId = :userId ORDER BY assessedAt DESC")
    LiveData<List<AssessmentHistoryEntity>> observeByUser(long userId);

    @Query("SELECT * FROM assessment_history WHERE userId = :userId ORDER BY assessedAt DESC")
    List<AssessmentHistoryEntity> getByUserSync(long userId);

    @Query("SELECT * FROM assessment_history WHERE userId = :userId ORDER BY assessedAt DESC LIMIT 1")
    AssessmentHistoryEntity getLatestSync(long userId);

    @Query("DELETE FROM assessment_history WHERE userId = :userId")
    void deleteAllForUser(long userId);
}
