package com.brainarena.app.database.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.brainarena.app.database.entities.GameSessionEntity;

import java.util.List;

@Dao
public interface GameSessionDao {
    @Insert
    long insert(GameSessionEntity session);

    @Query("SELECT * FROM game_sessions WHERE userId = :userId ORDER BY playedAt DESC")
    LiveData<List<GameSessionEntity>> observeAllByUser(long userId);

    @Query("SELECT * FROM game_sessions WHERE userId = :userId ORDER BY playedAt DESC")
    List<GameSessionEntity> getAllByUserSync(long userId);

    @Query("SELECT * FROM game_sessions WHERE userId = :userId AND gameType = :gameType ORDER BY playedAt DESC LIMIT :limit")
    List<GameSessionEntity> getRecentByGameSync(long userId, String gameType, int limit);

    @Query("SELECT * FROM game_sessions WHERE userId = :userId ORDER BY playedAt DESC LIMIT :limit")
    List<GameSessionEntity> getRecentByUserSync(long userId, int limit);

    @Query("SELECT MAX(score) FROM game_sessions WHERE userId = :userId AND gameType = :gameType")
    Integer getBestScoreForGameSync(long userId, String gameType);

    @Query("SELECT MIN(reactionTimeMs) FROM game_sessions WHERE userId = :userId AND gameType = 'REACTION_RUSH' AND reactionTimeMs > 0")
    Long getBestReactionTimeSync(long userId);

    @Query("SELECT COUNT(*) FROM game_sessions WHERE userId = :userId")
    int getTotalCountSync(long userId);

    @Query("SELECT AVG(accuracy) FROM game_sessions WHERE userId = :userId")
    Double getAverageAccuracySync(long userId);

    @Query("SELECT * FROM game_sessions WHERE userId = :userId AND playedAt >= :sinceMillis ORDER BY playedAt ASC")
    List<GameSessionEntity> getSessionsSinceSync(long userId, long sinceMillis);

    @Query("DELETE FROM game_sessions WHERE userId = :userId")
    void deleteAllForUser(long userId);
}
