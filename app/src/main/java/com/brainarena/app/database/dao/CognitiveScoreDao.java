package com.brainarena.app.database.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.brainarena.app.database.entities.CognitiveScoreEntity;

import java.util.List;

@Dao
public interface CognitiveScoreDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(CognitiveScoreEntity score);

    @Query("SELECT * FROM cognitive_scores WHERE userId = :userId")
    LiveData<List<CognitiveScoreEntity>> observeByUser(long userId);

    @Query("SELECT * FROM cognitive_scores WHERE userId = :userId")
    List<CognitiveScoreEntity> getByUserSync(long userId);

    @Query("SELECT * FROM cognitive_scores WHERE userId = :userId AND category = :category LIMIT 1")
    CognitiveScoreEntity getByUserAndCategorySync(long userId, String category);

    @Query("DELETE FROM cognitive_scores WHERE userId = :userId")
    void deleteAllForUser(long userId);
}
