package com.brainarena.app.games.focuschallenge;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.brainarena.app.games.BaseGameActivity;
import com.brainarena.app.models.GameType;
import com.brainarena.app.utils.MotionHelper;
import com.brainarena.app.utils.SoundFeedbackManager;
import com.example.R;
import com.google.android.material.button.MaterialButton;

public class FocusChallengeActivity extends BaseGameActivity {
    private static final int TOTAL_ROUNDS = 12;
    private static final String KEY_ROUND = "fc_round";
    private static final String KEY_SCORE = "fc_score";
    private static final String KEY_CORRECT = "fc_correct";
    private static final String KEY_WRONG = "fc_wrong";
    private static final String KEY_DIFF = "fc_diff";

    private TextView tvInstruction, tvDistractor, tvStimulus, tvFeedback;
    private LinearLayout optionsContainer;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private CountDownTimer trialTimer;

    private FocusRoundGenerator.FocusTrial currentTrial;
    private int currentRound = 1;
    private int totalScore = 0;
    private int correctCount = 0;
    private int wrongCount = 0;
    private long totalResponseMs = 0L;
    private long trialStartMs = 0L;
    private long remainingMs = 0L;
    private boolean accepting = false;

    @Override
    protected GameType getGameType() {
        return GameType.FOCUS_CHALLENGE;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_focus_challenge);
        bindCommonHud(findViewById(R.id.focus_root));

        tvInstruction = findViewById(R.id.tv_focus_instruction);
        tvDistractor = findViewById(R.id.tv_focus_distractor);
        tvStimulus = findViewById(R.id.tv_focus_stimulus);
        tvFeedback = findViewById(R.id.tv_focus_feedback);
        optionsContainer = findViewById(R.id.layout_focus_options);

        if (savedInstanceState != null) {
            currentRound = savedInstanceState.getInt(KEY_ROUND, 1);
            totalScore = savedInstanceState.getInt(KEY_SCORE, 0);
            correctCount = savedInstanceState.getInt(KEY_CORRECT, 0);
            wrongCount = savedInstanceState.getInt(KEY_WRONG, 0);
            currentDifficulty = savedInstanceState.getInt(KEY_DIFF, 2);
            tvHudDifficulty.setText("Difficulty Lv " + currentDifficulty);
            loadNextTrial();
        } else {
            loadAdaptiveDifficultyAndStart(this::loadNextTrial);
        }
    }

    private void loadNextTrial() {
        cancelTimers();
        if (currentRound > TOTAL_ROUNDS) {
            double acc = (correctCount * 100.0) / TOTAL_ROUNDS;
            long avgMs = totalResponseMs / TOTAL_ROUNDS;
            completeAndOpenResults(totalScore, acc, avgMs, TOTAL_ROUNDS, wrongCount);
            return;
        }

        currentTrial = FocusRoundGenerator.nextTrial(currentDifficulty);
        accepting = true;
        trialStartMs = SystemClock.elapsedRealtime();

        tvHudRound.setText(currentRound + "/" + TOTAL_ROUNDS);
        tvHudScore.setText(String.valueOf(totalScore));

        if (currentTrial.mode == FocusRoundGenerator.TaskMode.MATCH_SYMBOL_SHAPE) {
            tvInstruction.setText("Match the SHAPE SYMBOL (" + currentTrial.displayedInkAndShape.symbol + ")");
        } else {
            tvInstruction.setText("Match the FONT COLOR & SHAPE, ignore the word");
        }

        tvDistractor.setText("Distractor: " + currentTrial.distractorCue.symbol + " " + currentTrial.distractorCue.label);
        tvStimulus.setText(currentTrial.displayedInkAndShape.symbol + "  " + currentTrial.displayedWord.label);
        tvStimulus.setTextColor(ContextCompat.getColor(this, currentTrial.displayedInkAndShape.colorRes));
        tvFeedback.setText("Accessible cues: Circle ●, Triangle ▲, Square ■, Diamond ◆, Star ★");

        renderOptions();
        long trialMs = Math.max(3200L, 6800L - currentDifficulty * 320L);
        startTimer(trialMs);
    }

    private void renderOptions() {
        optionsContainer.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        for (FocusRoundGenerator.CueItem item : currentTrial.options) {
            MaterialButton btn = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Math.round(52f * dp));
            lp.setMargins(0, 0, 0, Math.round(8f * dp));
            btn.setLayoutParams(lp);
            btn.setText(item.symbol + "   " + item.label);
            btn.setTextColor(ContextCompat.getColor(this, item.colorRes));
            btn.setTextSize(16f);
            btn.setCornerRadius(Math.round(14f * dp));
            MotionHelper.attachSoftPressFeedback(btn);
            btn.setOnClickListener(v -> onOptionSelected(item));
            optionsContainer.addView(btn);
        }
    }

    private void startTimer(long durationMs) {
        cancelTimers();
        remainingMs = durationMs;
        trialTimer = new CountDownTimer(durationMs, 80) {
            @Override
            public void onTick(long millisUntilFinished) {
                remainingMs = millisUntilFinished;
                tvHudTimer.setText(String.format("%.1fs", millisUntilFinished / 1000f));
            }

            @Override
            public void onFinish() {
                remainingMs = 0L;
                handleTimeout();
            }
        }.start();
    }

    private void onOptionSelected(FocusRoundGenerator.CueItem selected) {
        if (!accepting || isPaused || isFinishedSession) return;
        accepting = false;
        cancelTimers();
        long elapsed = Math.max(150L, SystemClock.elapsedRealtime() - trialStartMs);
        totalResponseMs += elapsed;

        if (selected == currentTrial.correctOption) {
            correctCount++;
            int speedBonus = (int) Math.max(0, (remainingMs / 150L));
            totalScore += 40 + currentDifficulty * 6 + speedBonus;
            SoundFeedbackManager.getInstance(this).playCorrect();
            tvFeedback.setText("Sharp focus! (" + elapsed + " ms)");
        } else {
            wrongCount++;
            SoundFeedbackManager.getInstance(this).playWrong();
            tvFeedback.setText("Mismatch — target was " + currentTrial.correctOption.symbol + " " + currentTrial.correctOption.label);
        }
        tvHudScore.setText(String.valueOf(totalScore));
        handler.postDelayed(() -> {
            if (!isFinishing() && !isPaused) {
                currentRound++;
                loadNextTrial();
            }
        }, 420);
    }

    private void handleTimeout() {
        if (!accepting) return;
        accepting = false;
        wrongCount++;
        totalResponseMs += Math.max(1000L, SystemClock.elapsedRealtime() - trialStartMs);
        SoundFeedbackManager.getInstance(this).playWrong();
        tvFeedback.setText("Time up! Target was " + currentTrial.correctOption.symbol + " " + currentTrial.correctOption.label);
        handler.postDelayed(() -> {
            if (!isFinishing() && !isPaused) {
                currentRound++;
                loadNextTrial();
            }
        }, 500);
    }

    private void cancelTimers() {
        if (trialTimer != null) {
            trialTimer.cancel();
            trialTimer = null;
        }
        handler.removeCallbacksAndMessages(null);
    }

    @Override
    protected void onRestartGameRequested() {
        cancelTimers();
        currentRound = 1;
        totalScore = 0;
        correctCount = 0;
        wrongCount = 0;
        totalResponseMs = 0L;
        isFinishedSession = false;
        loadNextTrial();
    }

    @Override
    protected void onPauseGame() {
        cancelTimers();
    }

    @Override
    protected void onResumeGame() {
        if (!isFinishedSession && accepting) {
            startTimer(Math.max(800L, remainingMs));
        } else if (!isFinishedSession) {
            currentRound++;
            loadNextTrial();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_ROUND, currentRound);
        outState.putInt(KEY_SCORE, totalScore);
        outState.putInt(KEY_CORRECT, correctCount);
        outState.putInt(KEY_WRONG, wrongCount);
        outState.putInt(KEY_DIFF, currentDifficulty);
    }

    @Override
    protected void onDestroy() {
        cancelTimers();
        super.onDestroy();
    }
}
