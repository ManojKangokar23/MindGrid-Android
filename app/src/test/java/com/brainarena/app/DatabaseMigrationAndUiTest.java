package com.brainarena.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;

import androidx.room.testing.MigrationTestHelper;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.platform.app.InstrumentationRegistry;

import com.brainarena.app.activities.AssessmentActivity;
import com.brainarena.app.activities.GameHistoryActivity;
import com.brainarena.app.activities.MainActivity;
import com.brainarena.app.analytics.CategoryBarChartView;
import com.brainarena.app.analytics.LineTrendChartView;
import com.brainarena.app.analytics.RadarChartView;
import com.brainarena.app.database.BrainArenaDatabase;
import com.brainarena.app.database.entities.UserEntity;
import com.brainarena.app.games.focuschallenge.FocusChallengeActivity;
import com.brainarena.app.games.mathsprint.MathSprintActivity;
import com.brainarena.app.games.memorymatrix.MemoryMatrixActivity;
import com.brainarena.app.games.numbermaster.NumberMasterActivity;
import com.brainarena.app.games.reactionrush.ReactionRushActivity;
import com.brainarena.app.repositories.UserRepository;
import com.example.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigationrail.NavigationRailView;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {36})
public class DatabaseMigrationAndUiTest {

    @Rule
    public MigrationTestHelper migrationHelper = new MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            BrainArenaDatabase.class,
            java.util.Collections.emptyList(),
            new FrameworkSQLiteOpenHelperFactory()
    );

    private Context context;

    @Before
    public void setUp() throws Exception {
        context = ApplicationProvider.getApplicationContext();
        context.getSharedPreferences("brainarena_session_prefs", Context.MODE_PRIVATE).edit().clear().commit();
        BrainArenaDatabase.initInMemoryForTesting(context);

        UserRepository userRepo = new UserRepository(context);
        AtomicReference<UserEntity> userRef = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        userRepo.continueAsGuest("UiTester", 0, new UserRepository.AuthCallback() {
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
        assertNotNull(userRef.get());
    }

    @After
    public void tearDown() {
        BrainArenaDatabase.resetInstanceForTesting();
    }

    @Test
    public void migrate1To2_preservesExistingDataAndAddsModeTagColumn() throws IOException {
        String testDb = "migration-test-db";
        SupportSQLiteDatabase dbV1 = migrationHelper.createDatabase(testDb, 1);
        dbV1.execSQL("INSERT INTO users (userId, username, displayName, passwordHash, isGuest, avatarIndex, bio, createdAt) "
                + "VALUES (1, 'migrated_user', 'Migrated', '', 1, 0, 'Bio', 1000)");
        dbV1.execSQL("INSERT INTO game_sessions (sessionId, userId, gameType, category, score, accuracy, durationMs, difficulty, reactionTimeMs, roundsCompleted, incorrectAttempts, isDailyTraining, isAssessment, playedAt) "
                + "VALUES (10, 1, 'MEMORY_MATRIX', 'VISUAL_MEMORY', 450, 90.0, 25000, 3, 1200, 5, 1, 0, 0, 2000)");
        dbV1.close();

        SupportSQLiteDatabase dbV2 = migrationHelper.runMigrationsAndValidate(
                testDb, 2, true, BrainArenaDatabase.MIGRATION_1_2);

        Cursor cursor = dbV2.query("SELECT score, modeTag FROM game_sessions WHERE sessionId = 10");
        assertTrue(cursor.moveToFirst());
        assertEquals(450, cursor.getInt(0));
        cursor.close();
        dbV2.close();
    }

    @Test
    public void interactiveCharts_respondToTouchSelection() {
        LineTrendChartView lineChart = new LineTrendChartView(context);
        lineChart.measure(
                View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY)
        );
        lineChart.layout(0, 0, 400, 200);
        lineChart.setData(Arrays.asList(
                new LineTrendChartView.Point("#1", 70f),
                new LineTrendChartView.Point("#2", 85f),
                new LineTrendChartView.Point("#3", 95f)
        ), 100f);

        MotionEvent lineTap = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 370f, 100f, 0);
        lineChart.dispatchTouchEvent(lineTap);
        lineTap.recycle();
        assertEquals(2, lineChart.getSelectedIndex());

        CategoryBarChartView barChart = new CategoryBarChartView(context);
        barChart.measure(
                View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY)
        );
        barChart.layout(0, 0, 400, 200);
        barChart.setEntries(Arrays.asList(
                new CategoryBarChartView.BarEntry("Memory", 80f, Color.BLUE),
                new CategoryBarChartView.BarEntry("Logic", 65f, Color.GREEN)
        ), 100f);
        MotionEvent barTap = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 120f, 150f, 0);
        barChart.dispatchTouchEvent(barTap);
        barTap.recycle();
        assertEquals(1, barChart.getSelectedIndex());

        RadarChartView radarChart = new RadarChartView(context);
        radarChart.measure(
                View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY)
        );
        radarChart.layout(0, 0, 300, 300);
        radarChart.setScores(90, 75, 82, 68, 88);
        MotionEvent radarTap = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 150f, 70f, 0);
        radarChart.dispatchTouchEvent(radarTap);
        radarTap.recycle();
        assertEquals(0, radarChart.getSelectedIndex());
    }

    @Test
    public void mainActivity_switchesTabsOnPhone_andUsesNavigationRailOnTablet() {
        try (ActivityController<MainActivity> phoneController = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = phoneController.get();
            BottomNavigationView bottomNav = activity.findViewById(R.id.bottom_navigation);
            assertNotNull(bottomNav);
            activity.navigateToTab(R.id.nav_games);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            activity.navigateToTab(R.id.nav_analytics);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            activity.navigateToTab(R.id.nav_profile);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertEquals(R.id.nav_profile, bottomNav.getSelectedItemId());
        }
    }

    @Test
    @Config(qualifiers = "sw600dp-land")
    public void mainActivity_usesNavigationRailOnSw600dpTablet() {
        try (ActivityController<MainActivity> tabletController = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = tabletController.get();
            NavigationRailView railView = activity.findViewById(R.id.navigation_rail);
            assertNotNull("Expected NavigationRailView on sw600dp layout", railView);
            activity.navigateToTab(R.id.nav_training);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertEquals(R.id.nav_training, railView.getSelectedItemId());
        }
    }

    @Test
    public void historyAssessmentAndAllFiveGames_launchAndRenderCleanly() {
        try (ActivityController<GameHistoryActivity> histCtrl = Robolectric.buildActivity(GameHistoryActivity.class).setup()) {
            GameHistoryActivity hist = histCtrl.get();
            View sortBtn = hist.findViewById(R.id.btn_history_sort);
            assertNotNull(sortBtn);
            sortBtn.performClick();
            Shadows.shadowOf(Looper.getMainLooper()).idle();
        }

        try (ActivityController<AssessmentActivity> assessCtrl = Robolectric.buildActivity(AssessmentActivity.class).setup()) {
            AssessmentActivity assess = assessCtrl.get();
            assess.findViewById(R.id.btn_assess_start_new).performClick();
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertEquals(View.VISIBLE, assess.findViewById(R.id.card_assessment_runner).getVisibility());
        }

        Class<?>[] gameActivities = new Class<?>[]{
                MemoryMatrixActivity.class,
                NumberMasterActivity.class,
                ReactionRushActivity.class,
                FocusChallengeActivity.class,
                MathSprintActivity.class
        };
        for (Class<?> cls : gameActivities) {
            Intent intent = new Intent(context, cls);
            try (ActivityController<?> ctrl = Robolectric.buildActivity((Class) cls, intent).setup()) {
                assertNotNull("Failed to inflate " + cls.getSimpleName(), ctrl.get());
            }
        }
    }

    @Test
    public void coldStartFlow_splashOnboardingGuestLoginRegisterSettings_allLaunchCleanly() {
        // Reset onboarding and active user to simulate brand-new install cold start
        context.getSharedPreferences("brainarena_session_prefs", Context.MODE_PRIVATE).edit().clear().commit();

        try (ActivityController<com.brainarena.app.activities.SplashActivity> splashCtrl =
                     Robolectric.buildActivity(com.brainarena.app.activities.SplashActivity.class).setup()) {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(1100, TimeUnit.MILLISECONDS);
            Intent nextFromSplash = Shadows.shadowOf((android.app.Application) context).getNextStartedActivity();
            assertNotNull("SplashActivity must navigate to OnboardingActivity on fresh install", nextFromSplash);
            assertEquals(com.brainarena.app.activities.OnboardingActivity.class.getName(),
                    nextFromSplash.getComponent().getClassName());
        }

        try (ActivityController<com.brainarena.app.activities.OnboardingActivity> onbCtrl =
                     Robolectric.buildActivity(com.brainarena.app.activities.OnboardingActivity.class).setup()) {
            onbCtrl.get().findViewById(R.id.btn_onboarding_skip).performClick();
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            Intent nextFromOnb = Shadows.shadowOf((android.app.Application) context).getNextStartedActivity();
            assertNotNull(nextFromOnb);
            assertEquals(com.brainarena.app.activities.GuestEntryActivity.class.getName(),
                    nextFromOnb.getComponent().getClassName());
        }

        Class<?>[] remainingScreens = new Class<?>[]{
                com.brainarena.app.activities.GuestEntryActivity.class,
                com.brainarena.app.activities.LoginActivity.class,
                com.brainarena.app.activities.RegisterActivity.class,
                com.brainarena.app.activities.SettingsActivity.class,
                com.brainarena.app.activities.AchievementsActivity.class,
                com.brainarena.app.activities.AboutActivity.class
        };
        for (Class<?> cls : remainingScreens) {
            try (ActivityController<?> ctrl = Robolectric.buildActivity((Class) cls).setup()) {
                assertNotNull("Failed to inflate " + cls.getSimpleName(), ctrl.get());
            }
        }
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
