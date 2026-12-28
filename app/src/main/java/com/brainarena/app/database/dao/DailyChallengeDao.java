package com.brainarena.app.database.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.brainarena.app.database.entities.DailyChallengeEntity;

import java.util.List;

@Dao
public interface DailyChallengeDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertAll(List<DailyChallengeEntity> challenges);

    @Update
    void update(DailyChallengeEntity challenge);

    @Query("SELECT * FROM daily_challenges WHERE userId = :userId AND dateKey = :dateKey ORDER BY slotOrder ASC")
    List<DailyChallengeEntity> getByDateSync(long userId, String dateKey);

    @Query("SELECT * FROM daily_challenges WHERE userId = :userId AND dateKey = :dateKey ORDER BY slotOrder ASC")
    LiveData<List<DailyChallengeEntity>> observeByDate(long userId, String dateKey);

    @Query("SELECT DISTINCT dateKey FROM daily_challenges WHERE userId = :userId AND completed = 1 ORDER BY dateKey DESC LIMIT 30")
    List<String> getCompletedDatesSync(long userId);

    @Query("SELECT * FROM daily_challenges WHERE userId = :userId ORDER BY dateKey DESC, slotOrder ASC LIMIT 30")
    List<DailyChallengeEntity> getRecentChallengesSync(long userId);

    @Query("DELETE FROM daily_challenges WHERE userId = :userId")
    void deleteAllForUser(long userId);
}
