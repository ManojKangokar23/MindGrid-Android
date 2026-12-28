package com.brainarena.app.repositories;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.brainarena.app.database.BrainArenaDatabase;
import com.brainarena.app.database.entities.AIRecommendationEntity;
import com.brainarena.app.database.entities.CognitiveScoreEntity;
import com.brainarena.app.database.entities.UserEntity;
import com.brainarena.app.database.entities.UserPreferencesEntity;
import com.brainarena.app.database.entities.UserProgressEntity;
import com.brainarena.app.models.CognitiveCategory;
import com.brainarena.app.models.GameType;
import com.brainarena.app.notifications.ReminderScheduler;
import com.brainarena.app.utils.AppExecutors;
import com.brainarena.app.utils.PasswordHasher;
import com.brainarena.app.utils.SessionManager;
import com.brainarena.app.utils.ThemeManager;

import java.util.regex.Pattern;

public class UserRepository {
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{3,24}$");

    private final Context appContext;
    private final BrainArenaDatabase db;
    private final SessionManager sessionManager;
    private final AppExecutors executors;

    public interface AuthCallback {
        void onSuccess(UserEntity user);
        void onError(String message);
    }

    public interface SimpleCallback {
        void onComplete(boolean success, String message);
    }

    public UserRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.db = BrainArenaDatabase.getInstance(appContext);
        this.sessionManager = new SessionManager(appContext);
        this.executors = AppExecutors.getInstance();
    }

    public void register(String username, String displayName, String password, int avatarIndex, AuthCallback callback) {
        String cleanUser = username == null ? "" : username.trim();
        String cleanDisplay = displayName == null ? "" : displayName.trim();

        if (!USERNAME_PATTERN.matcher(cleanUser).matches()) {
            executors.mainThread().execute(() -> callback.onError("Username must be 3–24 letters, numbers, or underscores."));
            return;
        }
        if (cleanDisplay.isEmpty()) {
            executors.mainThread().execute(() -> callback.onError("Please enter a display name."));
            return;
        }
        if (password == null || password.length() < 6) {
            executors.mainThread().execute(() -> callback.onError("Password must be at least 6 characters."));
            return;
        }

        executors.diskIO().execute(() -> {
            UserEntity existing = db.userDao().findByUsernameSync(cleanUser);
            if (existing != null) {
                executors.mainThread().execute(() -> callback.onError("That username is already registered locally."));
                return;
            }
            UserEntity user = new UserEntity();
            user.username = cleanUser;
            user.displayName = cleanDisplay;
            user.passwordHash = PasswordHasher.hashPassword(password);
            user.isGuest = false;
            user.avatarIndex = Math.max(0, Math.min(5, avatarIndex));
            user.bio = "MindGrid Challenger";
            user.createdAt = System.currentTimeMillis();

            db.runInTransaction(() -> {
                long newId = db.userDao().insert(user);
                user.userId = newId;
                initializeDefaultsForUserSync(newId);
            });

            sessionManager.setActiveUserId(user.userId);
            applyStoredPreferencesToCacheSync(user.userId);
            executors.mainThread().execute(() -> callback.onSuccess(user));
        });
    }

    public void login(String username, String password, AuthCallback callback) {
        String cleanUser = username == null ? "" : username.trim();
        if (cleanUser.isEmpty() || password == null || password.isEmpty()) {
            executors.mainThread().execute(() -> callback.onError("Enter both username and password."));
            return;
        }
        executors.diskIO().execute(() -> {
            UserEntity user = db.userDao().findByUsernameSync(cleanUser);
            if (user == null || user.isGuest || !PasswordHasher.verifyPassword(password, user.passwordHash)) {
                executors.mainThread().execute(() -> callback.onError("Incorrect username or password."));
                return;
            }
            sessionManager.setActiveUserId(user.userId);
            applyStoredPreferencesToCacheSync(user.userId);
            executors.mainThread().execute(() -> callback.onSuccess(user));
        });
    }

    public void continueAsGuest(String nickname, int avatarIndex, AuthCallback callback) {
        executors.diskIO().execute(() -> {
            UserEntity guest = db.userDao().findLatestGuestSync();
            if (guest == null) {
                guest = new UserEntity();
                guest.username = "guest_" + (System.currentTimeMillis() % 100000L);
                guest.displayName = (nickname != null && !nickname.trim().isEmpty()) ? nickname.trim() : "Guest Player";
                guest.passwordHash = "";
                guest.isGuest = true;
                guest.avatarIndex = Math.max(0, Math.min(5, avatarIndex));
                guest.bio = "Local Guest Explorer";
                guest.createdAt = System.currentTimeMillis();

                UserEntity finalGuest = guest;
                db.runInTransaction(() -> {
                    long newId = db.userDao().insert(finalGuest);
                    finalGuest.userId = newId;
                    initializeDefaultsForUserSync(newId);
                });
            } else if (nickname != null && !nickname.trim().isEmpty()) {
                guest.displayName = nickname.trim();
                guest.avatarIndex = Math.max(0, Math.min(5, avatarIndex));
                db.userDao().update(guest);
            }

            UserEntity resolved = guest;
            sessionManager.setActiveUserId(resolved.userId);
            applyStoredPreferencesToCacheSync(resolved.userId);
            executors.mainThread().execute(() -> callback.onSuccess(resolved));
        });
    }

    public void upgradeGuestToAccount(long userId, String username, String displayName, String password, AuthCallback callback) {
        String cleanUser = username == null ? "" : username.trim();
        String cleanDisplay = displayName == null ? "" : displayName.trim();
        if (!USERNAME_PATTERN.matcher(cleanUser).matches()) {
            executors.mainThread().execute(() -> callback.onError("Username must be 3–24 letters, numbers, or underscores."));
            return;
        }
        if (cleanDisplay.isEmpty()) {
            executors.mainThread().execute(() -> callback.onError("Please enter a display name."));
            return;
        }
        if (password == null || password.length() < 6) {
            executors.mainThread().execute(() -> callback.onError("Password must be at least 6 characters."));
            return;
        }
        executors.diskIO().execute(() -> {
            UserEntity existing = db.userDao().findByUsernameSync(cleanUser);
            if (existing != null && existing.userId != userId) {
                executors.mainThread().execute(() -> callback.onError("That username is already registered locally."));
                return;
            }
            UserEntity current = db.userDao().getByIdSync(userId);
            if (current == null) {
                executors.mainThread().execute(() -> callback.onError("Account not found."));
                return;
            }
            current.username = cleanUser;
            current.displayName = cleanDisplay;
            current.passwordHash = PasswordHasher.hashPassword(password);
            current.isGuest = false;
            db.userDao().update(current);
            executors.mainThread().execute(() -> callback.onSuccess(current));
        });
    }

    public void updateProfile(long userId, String displayName, String bio, int avatarIndex, SimpleCallback callback) {
        String cleanDisplay = displayName == null ? "" : displayName.trim();
        if (cleanDisplay.isEmpty()) {
            executors.mainThread().execute(() -> callback.onComplete(false, "Display name cannot be empty."));
            return;
        }
        executors.diskIO().execute(() -> {
            UserEntity user = db.userDao().getByIdSync(userId);
            if (user == null) {
                executors.mainThread().execute(() -> callback.onComplete(false, "User not found."));
                return;
            }
            user.displayName = cleanDisplay;
            user.bio = bio == null ? "" : bio.trim();
            user.avatarIndex = Math.max(0, Math.min(5, avatarIndex));
            db.userDao().update(user);
            executors.mainThread().execute(() -> callback.onComplete(true, "Profile updated."));
        });
    }

    public void logout() {
        ReminderScheduler.cancelReminders(appContext);
        sessionManager.clearActiveUser();
    }

    public void deleteAccount(long userId, SimpleCallback callback) {
        executors.diskIO().execute(() -> {
            ReminderScheduler.cancelReminders(appContext);
            db.userDao().deleteById(userId);
            sessionManager.clearActiveUser();
            executors.mainThread().execute(() -> callback.onComplete(true, "Account and local data deleted."));
        });
    }

    public LiveData<UserEntity> observeUser(long userId) {
        return db.userDao().observeById(userId);
    }

    public void verifyActiveUserExists(Runnable onValid, Runnable onMissing) {
        long userId = sessionManager.getActiveUserId();
        if (userId <= 0) {
            executors.mainThread().execute(onMissing);
            return;
        }
        executors.diskIO().execute(() -> {
            UserEntity user = db.userDao().getByIdSync(userId);
            if (user != null) {
                applyStoredPreferencesToCacheSync(userId);
                executors.mainThread().execute(onValid);
            } else {
                sessionManager.clearActiveUser();
                executors.mainThread().execute(onMissing);
            }
        });
    }

    private void initializeDefaultsForUserSync(long userId) {
        db.userPreferencesDao().upsert(UserPreferencesEntity.createDefault(userId));
        db.userProgressDao().upsert(UserProgressEntity.createInitial(userId));
        long now = System.currentTimeMillis();
        for (CognitiveCategory cat : CognitiveCategory.values()) {
            CognitiveScoreEntity cs = new CognitiveScoreEntity();
            cs.userId = userId;
            cs.category = cat.getKey();
            cs.score = 0;
            cs.updatedAt = now;
            db.cognitiveScoreDao().upsert(cs);
        }
        for (GameType gt : GameType.values()) {
            AIRecommendationEntity rec = new AIRecommendationEntity();
            rec.userId = userId;
            rec.gameType = gt.getKey();
            rec.recommendedDifficulty = 2;
            rec.reason = "Initial baseline difficulty calibrated for new player.";
            rec.focusAdvice = "Play a session to start personalized adaptive calibration.";
            rec.createdAt = now;
            db.aiRecommendationDao().upsert(rec);
        }
    }

    private void applyStoredPreferencesToCacheSync(long userId) {
        UserPreferencesEntity prefs = db.userPreferencesDao().getByUserIdSync(userId);
        if (prefs != null) {
            sessionManager.setCachedThemeMode(prefs.themeMode);
            sessionManager.setSoundEnabled(prefs.soundEnabled);
            sessionManager.setMusicEnabled(prefs.musicEnabled);
            sessionManager.setVibrationEnabled(prefs.vibrationEnabled);
            executors.mainThread().execute(() -> ThemeManager.applyTheme(prefs.themeMode));
            if (prefs.reminderEnabled) {
                ReminderScheduler.scheduleDailyReminder(appContext, prefs.reminderHour, prefs.reminderMinute);
            }
        }
    }
}
