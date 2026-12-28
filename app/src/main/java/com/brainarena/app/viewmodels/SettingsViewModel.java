package com.brainarena.app.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.brainarena.app.database.entities.UserEntity;
import com.brainarena.app.database.entities.UserPreferencesEntity;
import com.brainarena.app.repositories.BrainArenaRepository;
import com.brainarena.app.repositories.UserRepository;
import com.brainarena.app.utils.SessionManager;

public class SettingsViewModel extends AndroidViewModel {
    private final BrainArenaRepository repo;
    private final UserRepository userRepo;
    private final long userId;

    public SettingsViewModel(@NonNull Application application) {
        super(application);
        this.repo = new BrainArenaRepository(application);
        this.userRepo = new UserRepository(application);
        this.userId = new SessionManager(application).getActiveUserId();
    }

    public long getUserId() {
        return userId;
    }

    public LiveData<UserEntity> observeUser() {
        return userRepo.observeUser(userId);
    }

    public LiveData<UserPreferencesEntity> observePreferences() {
        return repo.observePreferences(userId);
    }

    public void savePreferences(UserPreferencesEntity prefs, Runnable onDone) {
        repo.updatePreferences(prefs, onDone);
    }

    public void resetProgress(Runnable onDone) {
        repo.resetUserProgress(userId, onDone);
    }

    public void deleteAccount(UserRepository.SimpleCallback callback) {
        userRepo.deleteAccount(userId, callback);
    }

    public void loadLocalStats(BrainArenaRepository.ResultCallback<String> callback) {
        repo.getLocalDataStats(userId, callback);
    }
}
