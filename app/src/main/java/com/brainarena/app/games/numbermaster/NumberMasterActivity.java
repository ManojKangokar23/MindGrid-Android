package com.brainarena.app.games.numbermaster;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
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

public class NumberMasterActivity extends BaseGameActivity {
    private static final int TOTAL_ROUNDS = 8;
    private static final String KEY_ROUND = "nm_round";
    private static final String KEY_SCORE = "nm_score";
    private static final String KEY_CORRECT = "nm_correct";
    private static final String KEY_WRONG = "nm_wrong";
    private static final String KEY_DIFF = "nm_diff";

    private final NumberPuzzleGenerator generator = new NumberPuzzleGenerator();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private CountDownTimer roundTimer;

    private LinearLayout seqContainer;
    private TextView tvHint, tvFeedback;
    private final MaterialButton[] optButtons = new MaterialButton[4];

    private NumberPuzzleGenerator.Puzzle currentPuzzle;
    private int currentRound = 1;
    private int totalScore = 0;
    private int correctCount = 0;
    private int wrongCount = 0;
    private long totalResponseMs = 0L;
    private long roundStartElapsedMs = 0L;
    private long remainingRoundMs = 0L;
    private boolean acceptingInput = false;

    @Override
    protected GameType getGameType() {
        return GameType.NUMBER_MASTER;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_number_master);
        bindCommonHud(findViewById(R.id.number_root));

        seqContainer = findViewById(R.id.layout_number_sequence);
        tvHint = findViewById(R.id.tv_number_hint);
        tvFeedback = findViewById(R.id.tv_number_feedback);
        optButtons[0] = findViewById(R.id.btn_num_opt_0);
        optButtons[1] = findViewById(R.id.btn_num_opt_1);
        optButtons[2] = findViewById(R.id.btn_num_opt_2);
        optButtons[3] = findViewById(R.id.btn_num_opt_3);

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            MotionHelper.attachSoftPressFeedback(optButtons[i]);
            optButtons[i].setOnClickListener(v -> submitOption(idx));
        }

        if (savedInstanceState != null) {
            currentRound = savedInstanceState.getInt(KEY_ROUND, 1);
            totalScore = savedInstanceState.getInt(KEY_SCORE, 0);
            correctCount = savedInstanceState.getInt(KEY_CORRECT, 0);
            wrongCount = savedInstanceState.getInt(KEY_WRONG, 0);
            currentDifficulty = savedInstanceState.getInt(KEY_DIFF, 2);
            tvHudDifficulty.setText("Difficulty Lv " + currentDifficulty);
            loadNextPuzzle();
        } else {
            loadAdaptiveDifficultyAndStart(this::loadNextPuzzle);
        }
    }

    private void loadNextPuzzle() {
        cancelTimers();
        if (currentRound > TOTAL_ROUNDS) {
            double acc = (correctCount * 100.0) / TOTAL_ROUNDS;
            long avgResp = TOTAL_ROUNDS > 0 ? totalResponseMs / TOTAL_ROUNDS : 0L;
            completeAndOpenResults(totalScore, acc, avgResp, TOTAL_ROUNDS, wrongCount);
            return;
        }

        currentPuzzle = generator.nextPuzzle(currentDifficulty);
        acceptingInput = true;
        roundStartElapsedMs = SystemClock.elapsedRealtime();

        tvHudRound.setText(currentRound + "/" + TOTAL_ROUNDS);
        tvHudScore.setText(String.valueOf(totalScore));
        tvHint.setText(currentPuzzle.ruleHint);
        tvFeedback.setText("Select the missing value");
        tvFeedback.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

        renderSequenceTokens(currentPuzzle.displayTokens);
        for (int i = 0; i < 4; i++) {
            optButtons[i].setText(String.valueOf(currentPuzzle.options.get(i)));
            optButtons[i].setEnabled(true);
        }

        long roundDuration = Math.max(12000L, 22000L - currentDifficulty * 900L);
        startTimer(roundDuration);
    }

    private void renderSequenceTokens(String[] tokens) {
        seqContainer.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        for (String tok : tokens) {
            TextView tv = new TextView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Math.round(52f * dp), 1f);
            lp.setMargins(Math.round(4f * dp), 0, Math.round(4f * dp), 0);
            tv.setLayoutParams(lp);
            tv.setGravity(Gravity.CENTER);
            tv.setText(tok);
            tv.setTextSize(17f);
            tv.setBackgroundResource(R.drawable.bg_panel_subtle);
            boolean isMissing = "?".equals(tok);
            tv.setTextColor(ContextCompat.getColor(this,
                    isMissing ? R.color.accent_primary : R.color.text_primary));
            seqContainer.addView(tv);
        }
    }

    private void startTimer(long durationMs) {
        cancelTimers();
        remainingRoundMs = durationMs;
        roundTimer = new CountDownTimer(durationMs, 100) {
            @Override
            public void onTick(long millisUntilFinished) {
                remainingRoundMs = millisUntilFinished;
                tvHudTimer.setText(String.format("%.0fs", Math.ceil(millisUntilFinished / 1000.0)));
            }

            @Override
            public void onFinish() {
                remainingRoundMs = 0L;
                handleTimeout();
            }
        }.start();
    }

    private void submitOption(int idx) {
        if (!acceptingInput || isPaused || isFinishedSession) return;
        acceptingInput = false;
        cancelTimers();
        totalResponseMs += Math.max(200L, SystemClock.elapsedRealtime() - roundStartElapsedMs);

        int chosen = currentPuzzle.options.get(idx);
        if (chosen == currentPuzzle.answer) {
            correctCount++;
            int bonus = (int) (remainingRoundMs / 350L);
            totalScore += 55 + currentDifficulty * 10 + bonus;
            SoundFeedbackManager.getInstance(this).playCorrect();
            tvFeedback.setText("Correct! Answer: " + currentPuzzle.answer);
            tvFeedback.setTextColor(ContextCompat.getColor(this, R.color.status_success));
        } else {
            wrongCount++;
            SoundFeedbackManager.getInstance(this).playWrong();
            tvFeedback.setText("Not quite — answer was " + currentPuzzle.answer);
            tvFeedback.setTextColor(ContextCompat.getColor(this, R.color.status_error));
        }
        tvHudScore.setText(String.valueOf(totalScore));
        handler.postDelayed(() -> {
            if (!isFinishing() && !isPaused) {
                currentRound++;
                loadNextPuzzle();
            }
        }, 650);
    }

    private void handleTimeout() {
        if (!acceptingInput) return;
        acceptingInput = false;
        wrongCount++;
        totalResponseMs += Math.max(1000L, SystemClock.elapsedRealtime() - roundStartElapsedMs);
        SoundFeedbackManager.getInstance(this).playWrong();
        tvFeedback.setText("Time up! Answer was " + currentPuzzle.answer);
        tvFeedback.setTextColor(ContextCompat.getColor(this, R.color.status_warning));
        handler.postDelayed(() -> {
            if (!isFinishing() && !isPaused) {
                currentRound++;
                loadNextPuzzle();
            }
        }, 700);
    }

    private void cancelTimers() {
        if (roundTimer != null) {
            roundTimer.cancel();
            roundTimer = null;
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
        loadNextPuzzle();
    }

    @Override
    protected void onPauseGame() {
        cancelTimers();
    }

    @Override
    protected void onResumeGame() {
        if (!isFinishedSession && acceptingInput) {
            startTimer(Math.max(1000L, remainingRoundMs));
        } else if (!isFinishedSession) {
            currentRound++;
            loadNextPuzzle();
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
