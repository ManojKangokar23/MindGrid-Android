package com.brainarena.app.database.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.brainarena.app.database.entities.AchievementEntity;
import com.brainarena.app.database.entities.UserAchievementEntity;

import java.util.List;

@Dao
public interface AchievementDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertCatalog(List<AchievementEntity> achievements);

    @Query("SELECT * FROM achievements ORDER BY sortOrder ASC")
    List<AchievementEntity> getAllCatalogSync();

    @Query("SELECT * FROM achievements ORDER BY sortOrder ASC")
    LiveData<List<AchievementEntity>> observeCatalog();

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insertUserUnlock(UserAchievementEntity unlock);

    @Query("SELECT * FROM user_achievements WHERE userId = :userId ORDER BY unlockedAt DESC")
    List<UserAchievementEntity> getUnlockedByUserSync(long userId);

    @Query("SELECT * FROM user_achievements WHERE userId = :userId ORDER BY unlockedAt DESC")
    LiveData<List<UserAchievementEntity>> observeUnlockedByUser(long userId);

    @Query("SELECT COUNT(*) FROM user_achievements WHERE userId = :userId AND achievementId = :achievementId")
    int isUnlockedSync(long userId, String achievementId);

    @Query("DELETE FROM user_achievements WHERE userId = :userId")
    void deleteAllForUser(long userId);
}
