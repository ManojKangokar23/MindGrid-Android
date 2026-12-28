package com.brainarena.app.database.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.brainarena.app.database.entities.UserProgressEntity;

@Dao
public interface UserProgressDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(UserProgressEntity progress);

    @Query("SELECT * FROM user_progress WHERE userId = :userId LIMIT 1")
    UserProgressEntity getByUserIdSync(long userId);

    @Query("SELECT * FROM user_progress WHERE userId = :userId LIMIT 1")
    LiveData<UserProgressEntity> observeByUserId(long userId);
}
