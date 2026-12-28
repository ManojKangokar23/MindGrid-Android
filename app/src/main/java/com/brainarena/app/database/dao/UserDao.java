package com.brainarena.app.database.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.brainarena.app.database.entities.UserEntity;

import java.util.List;

@Dao
public interface UserDao {
    @Insert
    long insert(UserEntity user);

    @Update
    void update(UserEntity user);

    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    UserEntity getByIdSync(long userId);

    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    LiveData<UserEntity> observeById(long userId);

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    UserEntity findByUsernameSync(String username);

    @Query("SELECT * FROM users WHERE isGuest = 1 ORDER BY createdAt DESC LIMIT 1")
    UserEntity findLatestGuestSync();

    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    List<UserEntity> getAllUsersSync();

    @Query("DELETE FROM users WHERE userId = :userId")
    void deleteById(long userId);
}
