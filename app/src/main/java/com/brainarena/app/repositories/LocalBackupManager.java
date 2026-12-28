package com.brainarena.app.repositories;

import android.content.Context;
import android.net.Uri;

import com.brainarena.app.database.BrainArenaDatabase;
import com.brainarena.app.database.entities.AIRecommendationEntity;
import com.brainarena.app.database.entities.AssessmentHistoryEntity;
import com.brainarena.app.database.entities.CognitiveScoreEntity;
import com.brainarena.app.database.entities.DailyChallengeEntity;
import com.brainarena.app.database.entities.GameSessionEntity;
import com.brainarena.app.database.entities.UserAchievementEntity;
import com.brainarena.app.database.entities.UserPreferencesEntity;
import com.brainarena.app.database.entities.UserProgressEntity;
import com.brainarena.app.notifications.ReminderScheduler;
import com.brainarena.app.utils.AppExecutors;
import com.brainarena.app.utils.SessionManager;
import com.brainarena.app.utils.ThemeManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Handles complete offline local JSON backup and lossless restore via Android Storage Access Framework
 * covering progress, preferences, cognitive scores, AI recommendations, sessions, assessments,
 * achievements, and daily challenges (supports both v1 and v2 backup formats).
 */
public class LocalBackupManager {
    private static final int BACKUP_FORMAT_VERSION = 2;

    private final Context appContext;
    private final BrainArenaDatabase db;
    private final AppExecutors executors;
    private final SessionManager sessionManager;

    public interface BackupCallback {
        void onComplete(boolean success, String message);
    }

    public LocalBackupManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.db = BrainArenaDatabase.getInstance(appContext);
        this.executors = AppExecutors.getInstance();
        this.sessionManager = new SessionManager(appContext);
    }

    public void exportToUri(long userId, Uri uri, BackupCallback callback) {
        executors.diskIO().execute(() -> {
            try {
                JSONObject root = new JSONObject();
                root.put("app", "MindGrid");
                root.put("version", BACKUP_FORMAT_VERSION);
                root.put("exportedAt", System.currentTimeMillis());

                UserProgressEntity progress = db.userProgressDao().getByUserIdSync(userId);
                if (progress != null) {
                    JSONObject pObj = new JSONObject();
                    pObj.put("totalXP", progress.totalXP);
                    pObj.put("level", progress.level);
                    pObj.put("coins", progress.coins);
                    pObj.put("currentStreak", progress.currentStreak);
                    pObj.put("longestStreak", progress.longestStreak);
                    pObj.put("lastPlayedDate", progress.lastPlayedDate != null ? progress.lastPlayedDate : "");
                    pObj.put("lastDailyCompletedDate", progress.lastDailyCompletedDate != null ? progress.lastDailyCompletedDate : "");
                    pObj.put("totalGamesPlayed", progress.totalGamesPlayed);
                    pObj.put("totalPlaytimeMs", progress.totalPlaytimeMs);
                    root.put("progress", pObj);
                }

                UserPreferencesEntity prefs = db.userPreferencesDao().getByUserIdSync(userId);
                if (prefs != null) {
                    JSONObject prefObj = new JSONObject();
                    prefObj.put("themeMode", prefs.themeMode);
                    prefObj.put("soundEnabled", prefs.soundEnabled);
                    prefObj.put("musicEnabled", prefs.musicEnabled);
                    prefObj.put("vibrationEnabled", prefs.vibrationEnabled);
                    prefObj.put("reminderEnabled", prefs.reminderEnabled);
                    prefObj.put("reminderHour", prefs.reminderHour);
                    prefObj.put("reminderMinute", prefs.reminderMinute);
                    root.put("preferences", prefObj);
                }

                JSONArray scoresArr = new JSONArray();
                for (CognitiveScoreEntity cs : db.cognitiveScoreDao().getByUserSync(userId)) {
                    JSONObject obj = new JSONObject();
                    obj.put("category", cs.category);
                    obj.put("score", cs.score);
                    obj.put("updatedAt", cs.updatedAt);
                    scoresArr.put(obj);
                }
                root.put("cognitiveScores", scoresArr);

                JSONArray aiArr = new JSONArray();
                for (AIRecommendationEntity rec : db.aiRecommendationDao().getByUserSync(userId)) {
                    JSONObject obj = new JSONObject();
                    obj.put("gameType", rec.gameType);
                    obj.put("recommendedDifficulty", rec.recommendedDifficulty);
                    obj.put("reason", rec.reason != null ? rec.reason : "");
                    obj.put("focusAdvice", rec.focusAdvice != null ? rec.focusAdvice : "");
                    obj.put("createdAt", rec.createdAt);
                    aiArr.put(obj);
                }
                root.put("aiRecommendations", aiArr);

                JSONArray sessionsArr = new JSONArray();
                List<GameSessionEntity> sessions = db.gameSessionDao().getAllByUserSync(userId);
                for (GameSessionEntity s : sessions) {
                    JSONObject sObj = new JSONObject();
                    sObj.put("gameType", s.gameType);
                    sObj.put("category", s.category);
                    sObj.put("score", s.score);
                    sObj.put("accuracy", s.accuracy);
                    sObj.put("durationMs", s.durationMs);
                    sObj.put("difficulty", s.difficulty);
                    sObj.put("reactionTimeMs", s.reactionTimeMs);
                    sObj.put("roundsCompleted", s.roundsCompleted);
                    sObj.put("incorrectAttempts", s.incorrectAttempts);
                    sObj.put("isDailyTraining", s.isDailyTraining);
                    sObj.put("isAssessment", s.isAssessment);
                    sObj.put("playedAt", s.playedAt);
                    sObj.put("modeTag", s.modeTag != null ? s.modeTag : "STANDARD");
                    sessionsArr.put(sObj);
                }
                root.put("sessions", sessionsArr);

                JSONArray assessArr = new JSONArray();
                List<AssessmentHistoryEntity> assessments = db.assessmentHistoryDao().getByUserSync(userId);
                for (AssessmentHistoryEntity a : assessments) {
                    JSONObject aObj = new JSONObject();
                    aObj.put("visualMemoryScore", a.visualMemoryScore);
                    aObj.put("logicalReasoningScore", a.logicalReasoningScore);
                    aObj.put("reactionSpeedScore", a.reactionSpeedScore);
                    aObj.put("concentrationScore", a.concentrationScore);
                    aObj.put("numericalAbilityScore", a.numericalAbilityScore);
                    aObj.put("overallScore", a.overallScore);
                    aObj.put("strengthCategory", a.strengthCategory != null ? a.strengthCategory : "");
                    aObj.put("improvementCategory", a.improvementCategory != null ? a.improvementCategory : "");
                    aObj.put("summaryNote", a.summaryNote != null ? a.summaryNote : "");
                    aObj.put("assessedAt", a.assessedAt);
                    assessArr.put(aObj);
                }
                root.put("assessments", assessArr);

                JSONArray achArr = new JSONArray();
                List<UserAchievementEntity> unlocks = db.achievementDao().getUnlockedByUserSync(userId);
                for (UserAchievementEntity u : unlocks) {
                    JSONObject uObj = new JSONObject();
                    uObj.put("achievementId", u.achievementId);
                    uObj.put("unlockedAt", u.unlockedAt);
                    achArr.put(uObj);
                }
                root.put("unlockedAchievements", achArr);

                JSONArray dailyArr = new JSONArray();
                for (DailyChallengeEntity dc : db.dailyChallengeDao().getRecentChallengesSync(userId)) {
                    JSONObject dObj = new JSONObject();
                    dObj.put("dateKey", dc.dateKey);
                    dObj.put("slotOrder", dc.slotOrder);
                    dObj.put("gameType", dc.gameType);
                    dObj.put("targetScore", dc.targetScore);
                    dObj.put("targetAccuracy", dc.targetAccuracy);
                    dObj.put("completed", dc.completed);
                    dObj.put("achievedScore", dc.achievedScore);
                    dObj.put("xpBonus", dc.xpBonus);
                    dObj.put("coinBonus", dc.coinBonus);
                    dailyArr.put(dObj);
                }
                root.put("dailyChallenges", dailyArr);

                try (OutputStream os = appContext.getContentResolver().openOutputStream(uri)) {
                    if (os == null) throw new IllegalStateException("Unable to open output stream");
                    os.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
                    os.flush();
                }
                executors.mainThread().execute(() ->
                        callback.onComplete(true, "Exported " + sessions.size() + " sessions, "
                                + assessments.size() + " assessments & " + unlocks.size() + " badges locally."));
            } catch (Exception e) {
                executors.mainThread().execute(() ->
                        callback.onComplete(false, "Backup failed: " + e.getMessage()));
            }
        });
    }

    public void importFromUri(long userId, Uri uri, BackupCallback callback) {
        executors.diskIO().execute(() -> {
            try {
                StringBuilder sb = new StringBuilder();
                try (InputStream is = appContext.getContentResolver().openInputStream(uri)) {
                    if (is == null) throw new IllegalStateException("Unable to read selected file");
                    BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                }
                JSONObject root = new JSONObject(sb.toString());
                String appTag = root.optString("app");
                if (!"MindGrid".equals(appTag) && !"BrainArena".equals(appTag)) {
                    executors.mainThread().execute(() ->
                            callback.onComplete(false, "Selected file is not a valid MindGrid backup."));
                    return;
                }

                final int[] counts = new int[3]; // [sessions, assessments, achievements]
                final UserPreferencesEntity[] restoredPrefs = {null};

                db.runInTransaction(() -> {
                    JSONObject pObj = root.optJSONObject("progress");
                    if (pObj != null) {
                        UserProgressEntity progress = db.userProgressDao().getByUserIdSync(userId);
                        if (progress == null) progress = UserProgressEntity.createInitial(userId);
                        progress.totalXP = Math.max(progress.totalXP, pObj.optInt("totalXP", 0));
                        progress.level = Math.max(progress.level, pObj.optInt("level", 1));
                        progress.coins = Math.max(progress.coins, pObj.optInt("coins", 50));
                        progress.currentStreak = Math.max(progress.currentStreak, pObj.optInt("currentStreak", 0));
                        progress.longestStreak = Math.max(progress.longestStreak, pObj.optInt("longestStreak", 0));
                        progress.totalGamesPlayed = Math.max(progress.totalGamesPlayed, pObj.optInt("totalGamesPlayed", 0));
                        progress.totalPlaytimeMs = Math.max(progress.totalPlaytimeMs, pObj.optLong("totalPlaytimeMs", 0L));
                        String lpd = pObj.optString("lastPlayedDate", "");
                        if (!lpd.isEmpty()) progress.lastPlayedDate = lpd;
                        String ldcd = pObj.optString("lastDailyCompletedDate", "");
                        if (!ldcd.isEmpty()) progress.lastDailyCompletedDate = ldcd;
                        db.userProgressDao().upsert(progress);
                    }

                    JSONObject prefObj = root.optJSONObject("preferences");
                    if (prefObj != null) {
                        UserPreferencesEntity prefs = db.userPreferencesDao().getByUserIdSync(userId);
                        if (prefs == null) prefs = UserPreferencesEntity.createDefault(userId);
                        prefs.themeMode = prefObj.optString("themeMode", prefs.themeMode);
                        prefs.soundEnabled = prefObj.optBoolean("soundEnabled", prefs.soundEnabled);
                        prefs.musicEnabled = prefObj.optBoolean("musicEnabled", prefs.musicEnabled);
                        prefs.vibrationEnabled = prefObj.optBoolean("vibrationEnabled", prefs.vibrationEnabled);
                        prefs.reminderEnabled = prefObj.optBoolean("reminderEnabled", prefs.reminderEnabled);
                        prefs.reminderHour = prefObj.optInt("reminderHour", prefs.reminderHour);
                        prefs.reminderMinute = prefObj.optInt("reminderMinute", prefs.reminderMinute);
                        db.userPreferencesDao().upsert(prefs);
                        restoredPrefs[0] = prefs;
                    }

                    JSONArray scoresArr = root.optJSONArray("cognitiveScores");
                    if (scoresArr != null) {
                        for (int i = 0; i < scoresArr.length(); i++) {
                            JSONObject obj = scoresArr.optJSONObject(i);
                            if (obj == null) continue;
                            CognitiveScoreEntity cs = new CognitiveScoreEntity();
                            cs.userId = userId;
                            cs.category = obj.optString("category", "VISUAL_MEMORY");
                            cs.score = obj.optInt("score", 0);
                            cs.updatedAt = obj.optLong("updatedAt", System.currentTimeMillis());
                            db.cognitiveScoreDao().upsert(cs);
                        }
                    }

                    JSONArray aiArr = root.optJSONArray("aiRecommendations");
                    if (aiArr != null) {
                        for (int i = 0; i < aiArr.length(); i++) {
                            JSONObject obj = aiArr.optJSONObject(i);
                            if (obj == null) continue;
                            AIRecommendationEntity rec = new AIRecommendationEntity();
                            rec.userId = userId;
                            rec.gameType = obj.optString("gameType", "MEMORY_MATRIX");
                            rec.recommendedDifficulty = obj.optInt("recommendedDifficulty", 2);
                            rec.reason = obj.optString("reason", "");
                            rec.focusAdvice = obj.optString("focusAdvice", "");
                            rec.createdAt = obj.optLong("createdAt", System.currentTimeMillis());
                            db.aiRecommendationDao().upsert(rec);
                        }
                    }

                    JSONArray sessionsArr = root.optJSONArray("sessions");
                    if (sessionsArr != null) {
                        Set<String> existingKeys = new HashSet<>();
                        for (GameSessionEntity ex : db.gameSessionDao().getAllByUserSync(userId)) {
                            existingKeys.add(ex.playedAt + "|" + ex.gameType + "|" + ex.score);
                        }
                        for (int i = 0; i < sessionsArr.length(); i++) {
                            JSONObject sObj = sessionsArr.optJSONObject(i);
                            if (sObj == null) continue;
                            long playedAt = sObj.optLong("playedAt", System.currentTimeMillis());
                            String gameType = sObj.optString("gameType", "MEMORY_MATRIX");
                            int score = sObj.optInt("score", 0);
                            String sig = playedAt + "|" + gameType + "|" + score;
                            if (existingKeys.contains(sig)) continue;
                            existingKeys.add(sig);

                            GameSessionEntity s = new GameSessionEntity();
                            s.userId = userId;
                            s.gameType = gameType;
                            s.category = sObj.optString("category", "VISUAL_MEMORY");
                            s.score = score;
                            s.accuracy = sObj.optDouble("accuracy", 0.0);
                            s.durationMs = sObj.optLong("durationMs", 0L);
                            s.difficulty = sObj.optInt("difficulty", 2);
                            s.reactionTimeMs = sObj.optLong("reactionTimeMs", 0L);
                            s.roundsCompleted = sObj.optInt("roundsCompleted", 1);
                            s.incorrectAttempts = sObj.optInt("incorrectAttempts", 0);
                            s.isDailyTraining = sObj.optBoolean("isDailyTraining", false);
                            s.isAssessment = sObj.optBoolean("isAssessment", false);
                            s.playedAt = playedAt;
                            s.modeTag = sObj.optString("modeTag", "STANDARD");
                            db.gameSessionDao().insert(s);
                            counts[0]++;
                        }
                    }

                    JSONArray assessArr = root.optJSONArray("assessments");
                    if (assessArr != null) {
                        Set<Long> existingAssessed = new HashSet<>();
                        for (AssessmentHistoryEntity ex : db.assessmentHistoryDao().getByUserSync(userId)) {
                            existingAssessed.add(ex.assessedAt);
                        }
                        for (int i = 0; i < assessArr.length(); i++) {
                            JSONObject aObj = assessArr.optJSONObject(i);
                            if (aObj == null) continue;
                            long assessedAt = aObj.optLong("assessedAt", System.currentTimeMillis());
                            if (existingAssessed.contains(assessedAt)) continue;
                            existingAssessed.add(assessedAt);

                            AssessmentHistoryEntity a = new AssessmentHistoryEntity();
                            a.userId = userId;
                            a.visualMemoryScore = aObj.optInt("visualMemoryScore", 0);
                            a.logicalReasoningScore = aObj.optInt("logicalReasoningScore", 0);
                            a.reactionSpeedScore = aObj.optInt("reactionSpeedScore", 0);
                            a.concentrationScore = aObj.optInt("concentrationScore", 0);
                            a.numericalAbilityScore = aObj.optInt("numericalAbilityScore", 0);
                            a.overallScore = aObj.optInt("overallScore", 0);
                            a.strengthCategory = aObj.optString("strengthCategory", "");
                            a.improvementCategory = aObj.optString("improvementCategory", "");
                            a.summaryNote = aObj.optString("summaryNote", "");
                            a.assessedAt = assessedAt;
                            db.assessmentHistoryDao().insert(a);
                            counts[1]++;
                        }
                    }

                    JSONArray achArr = root.optJSONArray("unlockedAchievements");
                    if (achArr != null) {
                        for (int i = 0; i < achArr.length(); i++) {
                            JSONObject uObj = achArr.optJSONObject(i);
                            if (uObj == null) continue;
                            String achId = uObj.optString("achievementId", "");
                            if (achId.isEmpty()) continue;
                            long unlockedAt = uObj.optLong("unlockedAt", System.currentTimeMillis());
                            long inserted = db.achievementDao().insertUserUnlock(
                                    new UserAchievementEntity(userId, achId, unlockedAt));
                            if (inserted != -1L) {
                                counts[2]++;
                            }
                        }
                    }

                    JSONArray dailyArr = root.optJSONArray("dailyChallenges");
                    if (dailyArr != null) {
                        Set<String> existingDates = new HashSet<>();
                        for (DailyChallengeEntity ex : db.dailyChallengeDao().getRecentChallengesSync(userId)) {
                            existingDates.add(ex.dateKey + "|" + ex.slotOrder);
                        }
                        java.util.ArrayList<DailyChallengeEntity> toInsert = new java.util.ArrayList<>();
                        for (int i = 0; i < dailyArr.length(); i++) {
                            JSONObject dObj = dailyArr.optJSONObject(i);
                            if (dObj == null) continue;
                            String dateKey = dObj.optString("dateKey", "");
                            int slot = dObj.optInt("slotOrder", i);
                            if (dateKey.isEmpty() || existingDates.contains(dateKey + "|" + slot)) continue;
                            existingDates.add(dateKey + "|" + slot);

                            DailyChallengeEntity dc = new DailyChallengeEntity();
                            dc.userId = userId;
                            dc.dateKey = dateKey;
                            dc.slotOrder = slot;
                            dc.gameType = dObj.optString("gameType", "MEMORY_MATRIX");
                            dc.targetScore = dObj.optInt("targetScore", 300);
                            dc.targetAccuracy = dObj.optInt("targetAccuracy", 75);
                            dc.completed = dObj.optBoolean("completed", false);
                            dc.achievedScore = dObj.optInt("achievedScore", 0);
                            dc.xpBonus = dObj.optInt("xpBonus", 40);
                            dc.coinBonus = dObj.optInt("coinBonus", 20);
                            toInsert.add(dc);
                        }
                        if (!toInsert.isEmpty()) {
                            db.dailyChallengeDao().insertAll(toInsert);
                        }
                    }
                });

                if (restoredPrefs[0] != null) {
                    UserPreferencesEntity prefs = restoredPrefs[0];
                    sessionManager.setCachedThemeMode(prefs.themeMode);
                    sessionManager.setSoundEnabled(prefs.soundEnabled);
                    sessionManager.setMusicEnabled(prefs.musicEnabled);
                    sessionManager.setVibrationEnabled(prefs.vibrationEnabled);
                    executors.mainThread().execute(() -> ThemeManager.applyTheme(prefs.themeMode));
                    if (prefs.reminderEnabled) {
                        ReminderScheduler.scheduleDailyReminder(appContext, prefs.reminderHour, prefs.reminderMinute);
                    }
                }

                executors.mainThread().execute(() ->
                        callback.onComplete(true, "Restored " + counts[0] + " sessions, "
                                + counts[1] + " assessments & " + counts[2] + " badges from local backup."));
            } catch (Exception e) {
                executors.mainThread().execute(() ->
                        callback.onComplete(false, "Restore failed: " + e.getMessage()));
            }
        });
    }
}
