package com.brainarena.app.database.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.brainarena.app.database.entities.UserPreferencesEntity;

@Dao
public interface UserPreferencesDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(UserPreferencesEntity prefs);

    @Query("SELECT * FROM user_preferences WHERE userId = :userId LIMIT 1")
    UserPreferencesEntity getByUserIdSync(long userId);

    @Query("SELECT * FROM user_preferences WHERE userId = :userId LIMIT 1")
    LiveData<UserPreferencesEntity> observeByUserId(long userId);
}
