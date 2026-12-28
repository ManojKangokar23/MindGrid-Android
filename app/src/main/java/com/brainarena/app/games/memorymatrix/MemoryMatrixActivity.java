package com.brainarena.app.games.memorymatrix;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.brainarena.app.games.BaseGameActivity;
import com.brainarena.app.models.GameType;
import com.brainarena.app.utils.SoundFeedbackManager;
import com.example.R;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MemoryMatrixActivity extends BaseGameActivity {
    private static final int TOTAL_ROUNDS = 5;
    private static final String KEY_ROUND = "mm_round";
    private static final String KEY_SCORE = "mm_score";
    private static final String KEY_TOTAL_HITS = "mm_hits";
    private static final String KEY_TOTAL_ATTEMPTS = "mm_attempts";
    private static final String KEY_WRONG_TAPS = "mm_wrong";
    private static final String KEY_DIFF = "mm_diff";

    private MemoryMatrixBoardView boardView;
    private TextView tvPhase, tvFooter;
    private ProgressBar pbPhase;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private CountDownTimer phaseTimer;

    private int currentRound = 1;
    private int totalScore = 0;
    private int totalCorrectHits = 0;
    private int totalExpectedTargets = 0;
    private int totalWrongTaps = 0;

    private MemoryPatternGenerator.GridConfig activeConfig;
    private final Set<Integer> targets = new HashSet<>();
    private final Set<Integer> roundCorrect = new HashSet<>();
    private final Set<Integer> roundWrong = new HashSet<>();
    private boolean inRecallPhase = false;
    private long remainingPhaseMs = 0L;
    private long totalPhaseMs = 1L;
    private boolean showingMemorizePhase = true;

    @Override
    protected GameType getGameType() {
        return GameType.MEMORY_MATRIX;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_memory_matrix);
        bindCommonHud(findViewById(R.id.memory_root));

        boardView = findViewById(R.id.memory_board_view);
        tvPhase = findViewById(R.id.tv_memory_phase);
        tvFooter = findViewById(R.id.tv_memory_footer);
        pbPhase = findViewById(R.id.pb_memory_phase);

        boardView.setOnCellTapListener(this::handleCellTap);

        if (savedInstanceState != null) {
            currentRound = savedInstanceState.getInt(KEY_ROUND, 1);
            totalScore = savedInstanceState.getInt(KEY_SCORE, 0);
            totalCorrectHits = savedInstanceState.getInt(KEY_TOTAL_HITS, 0);
            totalExpectedTargets = savedInstanceState.getInt(KEY_TOTAL_ATTEMPTS, 0);
            totalWrongTaps = savedInstanceState.getInt(KEY_WRONG_TAPS, 0);
            currentDifficulty = savedInstanceState.getInt(KEY_DIFF, 2);
            tvHudDifficulty.setText("Difficulty Lv " + currentDifficulty);
            startRound();
        } else {
            loadAdaptiveDifficultyAndStart(this::startRound);
        }
    }

    private void startRound() {
        cancelTimers();
        if (currentRound > TOTAL_ROUNDS) {
            finishGame();
            return;
        }
        activeConfig = MemoryPatternGenerator.configFor(currentDifficulty, currentRound - 1);
        List<Integer> list = MemoryPatternGenerator.generateUniqueTargets(activeConfig.gridSize, activeConfig.targetCount);
        targets.clear();
        targets.addAll(list);
        roundCorrect.clear();
        roundWrong.clear();
        inRecallPhase = false;
        showingMemorizePhase = true;

        updateHud();
        tvPhase.setText("Memorize " + targets.size() + " tiles (" + activeConfig.gridSize + "×" + activeConfig.gridSize + ")");
        tvFooter.setText("Watch the highlighted cells carefully");
        boardView.configureRound(activeConfig.gridSize, targets, true, roundCorrect, roundWrong, false, false);

        startPhaseCountdown(activeConfig.memorizeDurationMs, true);
    }

    private void beginRecallPhase() {
        showingMemorizePhase = false;
        inRecallPhase = true;
        tvPhase.setText("Recall! Tap " + targets.size() + " matching tiles");
        tvFooter.setText("Remaining: " + (targets.size() - roundCorrect.size()));
        boardView.configureRound(activeConfig.gridSize, targets, false, roundCorrect, roundWrong, true, false);
        startPhaseCountdown(activeConfig.recallDurationMs, false);
    }

    private void startPhaseCountdown(long durationMs, boolean memorize) {
        cancelTimers();
        totalPhaseMs = memorize ? activeConfig.memorizeDurationMs : activeConfig.recallDurationMs;
        remainingPhaseMs = durationMs;
        phaseTimer = new CountDownTimer(durationMs, 50) {
            @Override
            public void onTick(long millisUntilFinished) {
                remainingPhaseMs = millisUntilFinished;
                int pct = Math.max(0, Math.min(100, Math.round((millisUntilFinished * 100f) / Math.max(1L, totalPhaseMs))));
                pbPhase.setProgress(pct);
                tvHudTimer.setText(String.format("%.1fs", millisUntilFinished / 1000f));
            }

            @Override
            public void onFinish() {
                remainingPhaseMs = 0L;
                pbPhase.setProgress(0);
                if (memorize) {
                    beginRecallPhase();
                } else {
                    completeRound(false);
                }
            }
        }.start();
    }

    private void handleCellTap(int idx) {
        if (!inRecallPhase || isPaused || isFinishedSession) return;
        if (roundCorrect.contains(idx) || roundWrong.contains(idx)) return;

        if (targets.contains(idx)) {
            roundCorrect.add(idx);
            SoundFeedbackManager.getInstance(this).playCorrect();
        } else {
            roundWrong.add(idx);
            totalWrongTaps++;
            SoundFeedbackManager.getInstance(this).playWrong();
        }
        boardView.configureRound(activeConfig.gridSize, targets, false, roundCorrect, roundWrong, true, false);
        tvFooter.setText("Found " + roundCorrect.size() + "/" + targets.size() + " • Mistakes: " + roundWrong.size());

        boolean allFound = roundCorrect.size() == targets.size();
        boolean tooManyWrong = roundWrong.size() >= Math.max(2, targets.size() / 2 + 1);
        if (allFound || tooManyWrong) {
            completeRound(allFound);
        }
    }

    private void completeRound(boolean perfectOrComplete) {
        cancelTimers();
        inRecallPhase = false;
        totalCorrectHits += roundCorrect.size();
        totalExpectedTargets += targets.size();

        int roundPoints = (roundCorrect.size() * 30 * currentDifficulty) / 2 - (roundWrong.size() * 12);
        if (perfectOrComplete && roundWrong.isEmpty()) {
            roundPoints += 40 + (int) (remainingPhaseMs / 250L);
            tvPhase.setText("Perfect pattern!");
        } else {
            tvPhase.setText("Round complete: " + roundCorrect.size() + "/" + targets.size());
        }
        totalScore += Math.max(0, roundPoints);
        updateHud();

        boardView.configureRound(activeConfig.gridSize, targets, false, roundCorrect, roundWrong, false, true);
        handler.postDelayed(() -> {
            if (!isFinishing() && !isPaused) {
                currentRound++;
                startRound();
            }
        }, 750);
    }

    private void updateHud() {
        tvHudRound.setText(Math.min(currentRound, TOTAL_ROUNDS) + "/" + TOTAL_ROUNDS);
        tvHudScore.setText(String.valueOf(totalScore));
    }

    private void finishGame() {
        int denom = Math.max(1, totalExpectedTargets + totalWrongTaps);
        double accuracy = Math.max(0.0, Math.min(100.0, (totalCorrectHits * 100.0) / denom));
        completeAndOpenResults(totalScore, accuracy, 0L, TOTAL_ROUNDS, totalWrongTaps);
    }

    private void cancelTimers() {
        if (phaseTimer != null) {
            phaseTimer.cancel();
            phaseTimer = null;
        }
        handler.removeCallbacksAndMessages(null);
    }

    @Override
    protected void onRestartGameRequested() {
        cancelTimers();
        currentRound = 1;
        totalScore = 0;
        totalCorrectHits = 0;
        totalExpectedTargets = 0;
        totalWrongTaps = 0;
        isFinishedSession = false;
        startRound();
    }

    @Override
    protected void onPauseGame() {
        cancelTimers();
    }

    @Override
    protected void onResumeGame() {
        if (!isFinishedSession) {
            if (showingMemorizePhase || inRecallPhase) {
                startPhaseCountdown(Math.max(400L, remainingPhaseMs), showingMemorizePhase);
            } else {
                currentRound++;
                startRound();
            }
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_ROUND, currentRound);
        outState.putInt(KEY_SCORE, totalScore);
        outState.putInt(KEY_TOTAL_HITS, totalCorrectHits);
        outState.putInt(KEY_TOTAL_ATTEMPTS, totalExpectedTargets);
        outState.putInt(KEY_WRONG_TAPS, totalWrongTaps);
        outState.putInt(KEY_DIFF, currentDifficulty);
    }

    @Override
    protected void onDestroy() {
        cancelTimers();
        super.onDestroy();
    }
}
