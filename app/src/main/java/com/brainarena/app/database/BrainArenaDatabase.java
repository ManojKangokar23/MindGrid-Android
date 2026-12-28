package com.brainarena.app.database;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.brainarena.app.achievements.AchievementCatalog;
import com.brainarena.app.database.dao.AIRecommendationDao;
import com.brainarena.app.database.dao.AchievementDao;
import com.brainarena.app.database.dao.AssessmentHistoryDao;
import com.brainarena.app.database.dao.CognitiveScoreDao;
import com.brainarena.app.database.dao.DailyChallengeDao;
import com.brainarena.app.database.dao.GameSessionDao;
import com.brainarena.app.database.dao.UserDao;
import com.brainarena.app.database.dao.UserPreferencesDao;
import com.brainarena.app.database.dao.UserProgressDao;
import com.brainarena.app.database.entities.AIRecommendationEntity;
import com.brainarena.app.database.entities.AchievementEntity;
import com.brainarena.app.database.entities.AssessmentHistoryEntity;
import com.brainarena.app.database.entities.CognitiveScoreEntity;
import com.brainarena.app.database.entities.DailyChallengeEntity;
import com.brainarena.app.database.entities.GameSessionEntity;
import com.brainarena.app.database.entities.UserAchievementEntity;
import com.brainarena.app.database.entities.UserEntity;
import com.brainarena.app.database.entities.UserPreferencesEntity;
import com.brainarena.app.database.entities.UserProgressEntity;
import com.brainarena.app.utils.AppExecutors;

@Database(
        entities = {
                UserEntity.class,
                UserPreferencesEntity.class,
                GameSessionEntity.class,
                CognitiveScoreEntity.class,
                AssessmentHistoryEntity.class,
                AIRecommendationEntity.class,
                AchievementEntity.class,
                UserAchievementEntity.class,
                DailyChallengeEntity.class,
                UserProgressEntity.class
        },
        version = 2,
        exportSchema = true
)
public abstract class BrainArenaDatabase extends RoomDatabase {
    private static final String DB_NAME = "brainarena.db";
    private static volatile BrainArenaDatabase instance;

    /**
     * Non-destructive schema migration v1 -> v2: adds modeTag column and category+playedAt index.
     */
    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE `game_sessions` ADD COLUMN `modeTag` TEXT");
            database.execSQL("CREATE INDEX IF NOT EXISTS `index_game_sessions_userId_category_playedAt` ON `game_sessions` (`userId`, `category`, `playedAt`)");
        }
    };

    public abstract UserDao userDao();
    public abstract UserPreferencesDao userPreferencesDao();
    public abstract GameSessionDao gameSessionDao();
    public abstract CognitiveScoreDao cognitiveScoreDao();
    public abstract AssessmentHistoryDao assessmentHistoryDao();
    public abstract AIRecommendationDao aiRecommendationDao();
    public abstract AchievementDao achievementDao();
    public abstract DailyChallengeDao dailyChallengeDao();
    public abstract UserProgressDao userProgressDao();

    public static BrainArenaDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (BrainArenaDatabase.class) {
                if (instance == null) {
                    Context appContext = context.getApplicationContext();
                    instance = Room.databaseBuilder(appContext, BrainArenaDatabase.class, DB_NAME)
                            .addMigrations(MIGRATION_1_2)
                            .addCallback(new Callback() {
                                @Override
                                public void onCreate(@NonNull SupportSQLiteDatabase db) {
                                    super.onCreate(db);
                                    AppExecutors.getInstance().diskIO().execute(() ->
                                            getInstance(appContext).achievementDao()
                                                    .insertCatalog(AchievementCatalog.buildDefaultCatalog())
                                    );
                                }
                            })
                            .build();
                }
            }
        }
        return instance;
    }

    public static synchronized BrainArenaDatabase initInMemoryForTesting(Context context) {
        resetInstanceForTesting();
        instance = Room.inMemoryDatabaseBuilder(
                        context.getApplicationContext(),
                        BrainArenaDatabase.class
                )
                .allowMainThreadQueries()
                .build();
        instance.achievementDao().insertCatalog(AchievementCatalog.buildDefaultCatalog());
        return instance;
    }

    public static synchronized void resetInstanceForTesting() {
        if (instance != null) {
            if (instance.isOpen()) {
                instance.close();
            }
            instance = null;
        }
    }
}
