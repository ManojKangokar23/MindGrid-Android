package com.brainarena.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.NotificationManager;
import android.content.Context;
import android.net.Uri;
import android.os.Looper;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.test.core.app.ApplicationProvider;

import com.brainarena.app.achievements.AchievementCatalog;
import com.brainarena.app.database.BrainArenaDatabase;
import com.brainarena.app.database.entities.AIRecommendationEntity;
import com.brainarena.app.database.entities.AssessmentHistoryEntity;
import com.brainarena.app.database.entities.CognitiveScoreEntity;
import com.brainarena.app.database.entities.DailyChallengeEntity;
import com.brainarena.app.database.entities.UserEntity;
import com.brainarena.app.database.entities.UserProgressEntity;
import com.brainarena.app.models.CognitiveCategory;
import com.brainarena.app.models.GameResultSummary;
import com.brainarena.app.models.GameType;
import com.brainarena.app.notifications.NotificationHelper;
import com.brainarena.app.notifications.ReminderScheduler;
import com.brainarena.app.repositories.BrainArenaRepository;
import com.brainarena.app.repositories.LocalBackupManager;
import com.brainarena.app.repositories.UserRepository;
import com.brainarena.app.utils.DateUtils;
import com.brainarena.app.utils.SessionManager;
import com.brainarena.app.utils.ThemeManager;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.File;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {36})
public class RoomPersistenceAndModulesTest {
    private Context context;
    private BrainArenaDatabase db;
    private BrainArenaRepository repository;
    private UserRepository userRepository;
    private long testUserId;

    @Before
    public void setUp() throws Exception {
        context = ApplicationProvider.getApplicationContext();
        context.getSharedPreferences("brainarena_session_prefs", Context.MODE_PRIVATE).edit().clear().commit();
        db = BrainArenaDatabase.initInMemoryForTesting(context);

        repository = new BrainArenaRepository(context);
        userRepository = new UserRepository(context);

        AtomicReference<UserEntity> userRef = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        userRepository.register("arena_pro", "Arena Pro", "pass1234", 1, new UserRepository.AuthCallback() {
            @Override
            public void onSuccess(UserEntity user) {
                userRef.set(user);
                latch.countDown();
            }

            @Override
            public void onError(String message) {
                latch.countDown();
            }
        });
        awaitWithMainLooper(latch);
        testUserId = userRef.get().userId;
    }

    @After
    public void tearDown() {
        BrainArenaDatabase.resetInstanceForTesting();
    }

    @Test
    public void recordGameSession_updatesProgressDailyChallengeAIAndPreventsDuplicateBadges() {
        // Play Focus Challenge with 100% accuracy -> unlocks First Victory & Perfect Focus
        GameResultSummary first = repository.recordGameSessionSync(
                testUserId, GameType.FOCUS_CHALLENGE, 540, 100.0,
                42000L, 2, 750L, 12, 0, true, false
        );
        assertTrue(first.getXpEarned() > 0);
        assertTrue(first.getCoinsEarned() > 0);
        assertTrue(first.getNewlyUnlockedAchievementTitles().contains("First Victory"));
        assertTrue(first.getNewlyUnlockedAchievementTitles().contains("Perfect Focus"));

        UserProgressEntity progressAfterFirst = db.userProgressDao().getByUserIdSync(testUserId);
        assertEquals(1, progressAfterFirst.totalGamesPlayed);
        assertEquals(1, progressAfterFirst.currentStreak);
        assertEquals(DateUtils.todayKey(), progressAfterFirst.lastPlayedDate);

        // Replay with 100% accuracy -> achievements must NOT unlock twice
        GameResultSummary second = repository.recordGameSessionSync(
                testUserId, GameType.FOCUS_CHALLENGE, 560, 100.0,
                40000L, 2, 710L, 12, 0, false, false
        );
        assertFalse(second.getNewlyUnlockedAchievementTitles().contains("First Victory"));
        assertFalse(second.getNewlyUnlockedAchievementTitles().contains("Perfect Focus"));
        assertEquals(2, db.achievementDao().getUnlockedByUserSync(testUserId).size());

        // CognitiveScore and AIRecommendation must reflect updated data
        List<CognitiveScoreEntity> scores = db.cognitiveScoreDao().getByUserSync(testUserId);
        int focusScore = 0;
        for (CognitiveScoreEntity cs : scores) {
            if (CognitiveCategory.CONCENTRATION.getKey().equals(cs.category)) {
                focusScore = cs.score;
            }
        }
        assertTrue("Focus score should be updated > 0", focusScore > 0);

        AIRecommendationEntity rec = db.aiRecommendationDao().getByUserAndGameSync(
                testUserId, GameType.FOCUS_CHALLENGE.getKey());
        assertNotNull(rec);
        assertEquals(3, rec.recommendedDifficulty);
    }

    @Test
    public void dailyChallenge_persistsPerLocalDateAndMarksCompletion() {
        List<DailyChallengeEntity> firstSet = db.dailyChallengeDao().getByDateSync(testUserId, DateUtils.todayKey());
        assertTrue(firstSet.isEmpty());

        repository.recordGameSessionSync(
                testUserId, GameType.MEMORY_MATRIX, 650, 92.0,
                35000L, 2, 1800L, 6, 0, true, false
        );

        List<DailyChallengeEntity> afterGame = db.dailyChallengeDao().getByDateSync(testUserId, DateUtils.todayKey());
        assertEquals(3, afterGame.size());

        // Ensure calling ensureTodayDailyChallenges again does NOT regenerate or overwrite progress
        repository.ensureTodayDailyChallenges(testUserId);
        List<DailyChallengeEntity> reloaded = db.dailyChallengeDao().getByDateSync(testUserId, DateUtils.todayKey());
        assertEquals(3, reloaded.size());
        for (int i = 0; i < 3; i++) {
            assertEquals(afterGame.get(i).gameType, reloaded.get(i).gameType);
            assertEquals(afterGame.get(i).completed, reloaded.get(i).completed);
        }
    }

    @Test
    public void assessmentHistory_savesAndUpdatesCognitiveProfile() throws Exception {
        AtomicReference<AssessmentHistoryEntity> saved = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        repository.saveAssessmentResult(testUserId, 88, 72, 95, 64, 81, entity -> {
            saved.set(entity);
            latch.countDown();
        });
        awaitWithMainLooper(latch);

        AssessmentHistoryEntity result = saved.get();
        assertNotNull(result);
        assertEquals(80, result.overallScore);
        assertEquals(CognitiveCategory.REACTION_SPEED.getDisplayName(), result.strengthCategory);
        assertEquals(CognitiveCategory.CONCENTRATION.getDisplayName(), result.improvementCategory);
        assertEquals(1, db.assessmentHistoryDao().getByUserSync(testUserId).size());
    }

    @Test
    public void themePersistence_notifications_andLocalBackupRoundTrip() throws Exception {
        SessionManager session = new SessionManager(context);
        ThemeManager.applyTheme(ThemeManager.THEME_DARK);
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppCompatDelegate.getDefaultNightMode());
        session.setCachedThemeMode(ThemeManager.THEME_DARK);
        assertEquals(ThemeManager.THEME_DARK, session.getCachedThemeMode());

        ThemeManager.applyTheme(ThemeManager.THEME_LIGHT);
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.getDefaultNightMode());

        NotificationHelper.ensureChannel(context);
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        assertNotNull(nm.getNotificationChannel(NotificationHelper.CHANNEL_ID));
        long delayMs = ReminderScheduler.computeInitialDelayMillis(20, 0);
        assertTrue(delayMs >= 1000L && delayMs <= TimeUnit.DAYS.toMillis(1) + 1000L);
        ReminderScheduler.scheduleDailyReminder(context, 20, 0);
        ReminderScheduler.cancelReminders(context);

        // Seed session, assessment, achievement, daily challenge, and preference before export
        repository.recordGameSessionSync(
                testUserId, GameType.MATH_SPRINT, 700, 95.0,
                60000L, 3, 1400L, 14, 1, false, false
        );
        CountDownLatch assessLatch = new CountDownLatch(1);
        repository.saveAssessmentResult(testUserId, 82, 76, 88, 79, 91, entity -> assessLatch.countDown());
        awaitWithMainLooper(assessLatch);

        File backupFile = new File(context.getCacheDir(), "test_backup_v2.json");
        Uri uri = Uri.fromFile(backupFile);
        LocalBackupManager backupManager = new LocalBackupManager(context);

        AtomicBoolean exportOk = new AtomicBoolean(false);
        CountDownLatch exportLatch = new CountDownLatch(1);
        backupManager.exportToUri(testUserId, uri, (success, message) -> {
            exportOk.set(success);
            exportLatch.countDown();
        });
        awaitWithMainLooper(exportLatch);
        assertTrue(exportOk.get());
        assertTrue(backupFile.exists() && backupFile.length() > 100);

        // Reset progress then restore losslessly
        CountDownLatch resetLatch = new CountDownLatch(1);
        repository.resetUserProgress(testUserId, resetLatch::countDown);
        awaitWithMainLooper(resetLatch);
        assertEquals(0, db.gameSessionDao().getTotalCountSync(testUserId));
        assertEquals(0, db.assessmentHistoryDao().getByUserSync(testUserId).size());
        assertEquals(0, db.achievementDao().getUnlockedByUserSync(testUserId).size());

        AtomicBoolean importOk = new AtomicBoolean(false);
        CountDownLatch importLatch = new CountDownLatch(1);
        backupManager.importFromUri(testUserId, uri, (success, message) -> {
            importOk.set(success);
            importLatch.countDown();
        });
        awaitWithMainLooper(importLatch);
        assertTrue(importOk.get());
        assertEquals(1, db.gameSessionDao().getTotalCountSync(testUserId));
        assertEquals(1, db.assessmentHistoryDao().getByUserSync(testUserId).size());
        assertTrue(db.achievementDao().getUnlockedByUserSync(testUserId).size() >= 1);
        assertEquals(3, db.dailyChallengeDao().getRecentChallengesSync(testUserId).size());
        assertEquals(5, db.cognitiveScoreDao().getByUserSync(testUserId).size());

        // Second import must be duplicate-safe
        CountDownLatch reimportLatch = new CountDownLatch(1);
        backupManager.importFromUri(testUserId, uri, (success, message) -> reimportLatch.countDown());
        awaitWithMainLooper(reimportLatch);
        assertEquals(1, db.gameSessionDao().getTotalCountSync(testUserId));
        assertEquals(1, db.assessmentHistoryDao().getByUserSync(testUserId).size());
    }

    private void awaitWithMainLooper(CountDownLatch latch) throws InterruptedException {
        long deadline = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(5);
        while (latch.getCount() > 0 && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            latch.await(20, TimeUnit.MILLISECONDS);
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals("Timed out awaiting async callback", 0, latch.getCount());
    }
}
