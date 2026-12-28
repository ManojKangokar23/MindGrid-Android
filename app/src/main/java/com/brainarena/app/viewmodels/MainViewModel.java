package com.brainarena.app.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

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
import com.brainarena.app.repositories.BrainArenaRepository;
import com.brainarena.app.repositories.UserRepository;
import com.brainarena.app.utils.SessionManager;

import java.util.List;

public class MainViewModel extends AndroidViewModel {
    private final BrainArenaRepository repo;
    private final UserRepository userRepo;
    private final long userId;

    public MainViewModel(@NonNull Application application) {
        super(application);
        this.repo = new BrainArenaRepository(application);
        this.userRepo = new UserRepository(application);
        this.userId = new SessionManager(application).getActiveUserId();
        this.repo.seedAchievementsIfEmpty();
        if (this.userId > 0) {
            this.repo.ensureTodayDailyChallenges(this.userId);
        }
    }

    public long getUserId() {
        return userId;
    }

    public LiveData<UserEntity> observeUser() {
        return userRepo.observeUser(userId);
    }

    public LiveData<UserProgressEntity> observeProgress() {
        return repo.observeProgress(userId);
    }

    public LiveData<UserPreferencesEntity> observePreferences() {
        return repo.observePreferences(userId);
    }

    public LiveData<List<CognitiveScoreEntity>> observeCognitiveScores() {
        return repo.observeCognitiveScores(userId);
    }

    public LiveData<List<AIRecommendationEntity>> observeRecommendations() {
        return repo.observeRecommendations(userId);
    }

    public LiveData<List<GameSessionEntity>> observeSessions() {
        return repo.observeSessions(userId);
    }

    public LiveData<List<DailyChallengeEntity>> observeTodayChallenges() {
        return repo.observeTodayChallenges(userId);
    }

    public LiveData<List<AchievementEntity>> observeAchievementCatalog() {
        return repo.observeAchievementCatalog();
    }

    public LiveData<List<UserAchievementEntity>> observeUnlockedAchievements() {
        return repo.observeUnlockedAchievements(userId);
    }

    public LiveData<List<AssessmentHistoryEntity>> observeAssessments() {
        return repo.observeAssessmentHistory(userId);
    }

    public BrainArenaRepository getRepository() {
        return repo;
    }

    public UserRepository getUserRepository() {
        return userRepo;
    }
}
