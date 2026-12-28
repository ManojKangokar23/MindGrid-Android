package com.brainarena.app.games;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;

import com.brainarena.app.activities.BaseActivity;
import com.brainarena.app.activities.GameResultsActivity;
import com.brainarena.app.models.GameType;
import com.brainarena.app.repositories.BrainArenaRepository;
import com.brainarena.app.utils.SessionManager;
import com.example.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public abstract class BaseGameActivity extends BaseActivity {
    protected BrainArenaRepository repository;
    protected long userId;
    protected boolean isDailyTraining;
    protected int currentDifficulty = 2;
    protected boolean isPaused = false;
    protected boolean isFinishedSession = false;
    protected long sessionStartElapsedMs;

    protected TextView tvHudTitle, tvHudDifficulty, tvHudRound, tvHudScore, tvHudTimer, tvHudTimerLabel;
    protected View pauseOverlay;

    protected abstract GameType getGameType();
    protected abstract void onRestartGameRequested();
    protected abstract void onPauseGame();
    protected abstract void onResumeGame();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = new BrainArenaRepository(this);
        userId = new SessionManager(this).getActiveUserId();
        isDailyTraining = getIntent().getBooleanExtra(GameLauncher.EXTRA_IS_DAILY, false);
        sessionStartElapsedMs = SystemClock.elapsedRealtime();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmExit();
            }
        });
    }

    protected void bindCommonHud(View rootView) {
        applySystemBarInsets(rootView);
        tvHudTitle = findViewById(R.id.tv_hud_title);
        tvHudDifficulty = findViewById(R.id.tv_hud_difficulty);
        tvHudRound = findViewById(R.id.tv_hud_round);
        tvHudScore = findViewById(R.id.tv_hud_score);
        tvHudTimer = findViewById(R.id.tv_hud_timer);
        tvHudTimerLabel = findViewById(R.id.tv_hud_timer_label);
        pauseOverlay = findViewById(R.id.game_pause_overlay);

        tvHudTitle.setText(getGameType().getDisplayName());
        tvHudDifficulty.setText("Difficulty Lv " + currentDifficulty);

        findViewById(R.id.btn_game_exit).setOnClickListener(v -> confirmExit());
        findViewById(R.id.btn_game_help).setOnClickListener(v -> showInstructionsDialog());
        findViewById(R.id.btn_game_restart).setOnClickListener(v -> onRestartGameRequested());
        findViewById(R.id.btn_game_pause).setOnClickListener(v -> pauseGameUi());

        findViewById(R.id.btn_overlay_resume).setOnClickListener(v -> resumeGameUi());
        findViewById(R.id.btn_overlay_restart).setOnClickListener(v -> {
            resumeGameUi();
            onRestartGameRequested();
        });
        findViewById(R.id.btn_overlay_exit).setOnClickListener(v -> finish());
    }

    protected void loadAdaptiveDifficultyAndStart(Runnable onReady) {
        int override = getIntent().getIntExtra(GameLauncher.EXTRA_DIFFICULTY, -1);
        if (override >= 1 && override <= 10) {
            currentDifficulty = override;
            tvHudDifficulty.setText("Difficulty Lv " + currentDifficulty);
            onReady.run();
            return;
        }
        repository.getRecommendedDifficulty(userId, getGameType(), diff -> {
            if (isFinishing() || isDestroyed()) return;
            currentDifficulty = diff;
            tvHudDifficulty.setText("Difficulty Lv " + currentDifficulty);
            onReady.run();
        });
    }

    protected void pauseGameUi() {
        if (isPaused || isFinishedSession) return;
        isPaused = true;
        if (pauseOverlay != null) {
            pauseOverlay.setVisibility(View.VISIBLE);
        }
        onPauseGame();
    }

    protected void resumeGameUi() {
        if (!isPaused) return;
        isPaused = false;
        if (pauseOverlay != null) {
            pauseOverlay.setVisibility(View.GONE);
        }
        onResumeGame();
    }

    protected void showInstructionsDialog() {
        boolean wasPaused = isPaused;
        if (!wasPaused) pauseGameUi();
        new MaterialAlertDialogBuilder(this)
                .setTitle(getGameType().getDisplayName())
                .setMessage(getGameType().getInstructions())
                .setPositiveButton("Got It", (d, w) -> {
                    if (!wasPaused) resumeGameUi();
                })
                .setOnCancelListener(d -> {
                    if (!wasPaused) resumeGameUi();
                })
                .show();
    }

    protected void confirmExit() {
        if (isFinishedSession) {
            finish();
            return;
        }
        boolean wasPaused = isPaused;
        if (!wasPaused) pauseGameUi();
        new MaterialAlertDialogBuilder(this)
                .setTitle("Leave Game?")
                .setMessage("Your current round progress will not be saved.")
                .setPositiveButton("Exit", (d, w) -> finish())
                .setNegativeButton("Resume", (d, w) -> {
                    if (!wasPaused) resumeGameUi();
                })
                .show();
    }

    protected void completeAndOpenResults(int score, double accuracy, long reactionTimeMs,
                                          int roundsCompleted, int incorrectAttempts) {
        if (isFinishedSession) return;
        isFinishedSession = true;
        long totalDurationMs = Math.max(1000L, SystemClock.elapsedRealtime() - sessionStartElapsedMs);

        repository.recordGameSession(
                userId,
                getGameType(),
                score,
                accuracy,
                totalDurationMs,
                currentDifficulty,
                reactionTimeMs,
                roundsCompleted,
                incorrectAttempts,
                isDailyTraining,
                false,
                summary -> {
                    if (isFinishing() || isDestroyed()) return;
                    Intent intent = new Intent(this, GameResultsActivity.class);
                    intent.putExtra(GameResultsActivity.EXTRA_RESULT_SUMMARY, summary);
                    startActivitySoftly(intent);
                    finish();
                }
        );
    }
}
