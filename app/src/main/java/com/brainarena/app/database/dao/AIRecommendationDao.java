package com.brainarena.app.database.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.brainarena.app.database.entities.AIRecommendationEntity;

import java.util.List;

@Dao
public interface AIRecommendationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(AIRecommendationEntity rec);

    @Query("SELECT * FROM ai_recommendations WHERE userId = :userId")
    LiveData<List<AIRecommendationEntity>> observeByUser(long userId);

    @Query("SELECT * FROM ai_recommendations WHERE userId = :userId")
    List<AIRecommendationEntity> getByUserSync(long userId);

    @Query("SELECT * FROM ai_recommendations WHERE userId = :userId AND gameType = :gameType LIMIT 1")
    AIRecommendationEntity getByUserAndGameSync(long userId, String gameType);

    @Query("DELETE FROM ai_recommendations WHERE userId = :userId")
    void deleteAllForUser(long userId);
}
