package com.brainarena.app.games.mathsprint;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.SystemClock;
import android.view.View;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.brainarena.app.games.BaseGameActivity;
import com.brainarena.app.models.GameType;
import com.brainarena.app.utils.MotionHelper;
import com.brainarena.app.utils.SoundFeedbackManager;
import com.example.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;

public class MathSprintActivity extends BaseGameActivity {
    private static final long SPRINT_DURATION_MS = 60_000L;
    private static final String KEY_SCORE = "ms_score";
    private static final String KEY_SOLVED = "ms_solved";
    private static final String KEY_CORRECT = "ms_correct";
    private static final String KEY_WRONG = "ms_wrong";
    private static final String KEY_REMAINING = "ms_remaining";
    private static final String KEY_DIRECT = "ms_direct";
    private static final String KEY_DIFF = "ms_diff";

    private TextView tvExpression, tvDirectBuffer;
    private View layoutMc;
    private GridLayout keypadGrid;
    private final MaterialButton[] mcButtons = new MaterialButton[4];

    private CountDownTimer sprintTimer;
    private MathProblemGenerator.MathProblem currentProblem;
    private boolean directInputMode = false;
    private final StringBuilder directBuffer = new StringBuilder();

    private int totalScore = 0;
    private int totalAttempted = 0;
    private int correctCount = 0;
    private int wrongCount = 0;
    private int combo = 0;
    private long remainingMs = SPRINT_DURATION_MS;
    private long problemStartMs = 0L;
    private long totalResponseMs = 0L;

    @Override
    protected GameType getGameType() {
        return GameType.MATH_SPRINT;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_math_sprint);
        bindCommonHud(findViewById(R.id.math_root));

        tvExpression = findViewById(R.id.tv_math_expression);
        tvDirectBuffer = findViewById(R.id.tv_math_direct_buffer);
        layoutMc = findViewById(R.id.layout_math_mc);
        keypadGrid = findViewById(R.id.layout_math_keypad);

        mcButtons[0] = findViewById(R.id.btn_math_opt_0);
        mcButtons[1] = findViewById(R.id.btn_math_opt_1);
        mcButtons[2] = findViewById(R.id.btn_math_opt_2);
        mcButtons[3] = findViewById(R.id.btn_math_opt_3);
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            MotionHelper.attachSoftPressFeedback(mcButtons[i]);
            mcButtons[i].setOnClickListener(v -> submitMcOption(idx));
        }

        buildDirectKeypad();

        ChipGroup modeGroup = findViewById(R.id.chip_group_math_mode);
        modeGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            directInputMode = checkedIds.get(0) == R.id.chip_math_direct;
            applyInputModeVisibility();
        });

        if (savedInstanceState != null) {
            totalScore = savedInstanceState.getInt(KEY_SCORE, 0);
            totalAttempted = savedInstanceState.getInt(KEY_SOLVED, 0);
            correctCount = savedInstanceState.getInt(KEY_CORRECT, 0);
            wrongCount = savedInstanceState.getInt(KEY_WRONG, 0);
            remainingMs = savedInstanceState.getLong(KEY_REMAINING, SPRINT_DURATION_MS);
            directInputMode = savedInstanceState.getBoolean(KEY_DIRECT, false);
            currentDifficulty = savedInstanceState.getInt(KEY_DIFF, 2);
            tvHudDifficulty.setText("Difficulty Lv " + currentDifficulty);
            modeGroup.check(directInputMode ? R.id.chip_math_direct : R.id.chip_math_mc);
            startSprint();
        } else {
            loadAdaptiveDifficultyAndStart(this::startSprint);
        }
    }

    private void buildDirectKeypad() {
        keypadGrid.removeAllViews();
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "-", "0", "⌫", "Clear", "OK"};
        float dp = getResources().getDisplayMetrics().density;
        for (String key : keys) {
            MaterialButton btn = new MaterialButton(this, null,
                    "OK".equals(key)
                            ? com.google.android.material.R.attr.materialButtonStyle
                            : com.google.android.material.R.attr.materialButtonOutlinedStyle);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.height = Math.round(52f * dp);
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, "OK".equals(key) ? 2f : 1f);
            lp.setMargins(Math.round(4f * dp), Math.round(4f * dp), Math.round(4f * dp), Math.round(4f * dp));
            btn.setLayoutParams(lp);
            btn.setText(key);
            btn.setTextSize(17f);
            btn.setAllCaps(false);
            btn.setCornerRadius(Math.round(12f * dp));
            MotionHelper.attachSoftPressFeedback(btn);
            btn.setOnClickListener(v -> onKeypadPress(key));
            keypadGrid.addView(btn);
        }
    }

    private void onKeypadPress(String key) {
        if (isPaused || isFinishedSession) return;
        if ("Clear".equals(key)) {
            directBuffer.setLength(0);
        } else if ("⌫".equals(key)) {
            if (directBuffer.length() > 0) {
                directBuffer.deleteCharAt(directBuffer.length() - 1);
            }
        } else if ("-".equals(key)) {
            if (directBuffer.length() == 0) {
                directBuffer.append("-");
            }
        } else if ("OK".equals(key)) {
            if (directBuffer.length() == 0 || "-".contentEquals(directBuffer)) return;
            try {
                int val = Integer.parseInt(directBuffer.toString());
                evaluateAnswer(val);
            } catch (NumberFormatException ignored) {}
            return;
        } else {
            if (directBuffer.length() < 6) {
                directBuffer.append(key);
            }
        }
        tvDirectBuffer.setText(directBuffer.length() == 0 ? "?" : directBuffer.toString());
    }

    private void applyInputModeVisibility() {
        layoutMc.setVisibility(directInputMode ? View.GONE : View.VISIBLE);
        keypadGrid.setVisibility(directInputMode ? View.VISIBLE : View.GONE);
        tvDirectBuffer.setVisibility(directInputMode ? View.VISIBLE : View.GONE);
        directBuffer.setLength(0);
        tvDirectBuffer.setText("?");
    }

    private void startSprint() {
        applyInputModeVisibility();
        nextProblem();
        startTimer(remainingMs);
    }

    private void nextProblem() {
        currentProblem = MathProblemGenerator.nextProblem(currentDifficulty, MathProblemGenerator.OperationFilter.MIXED);
        problemStartMs = SystemClock.elapsedRealtime();
        tvExpression.setText(currentProblem.expression);
        directBuffer.setLength(0);
        tvDirectBuffer.setText("?");

        for (int i = 0; i < 4; i++) {
            mcButtons[i].setText(String.valueOf(currentProblem.options.get(i)));
        }
        tvHudRound.setText(String.valueOf(totalAttempted));
        tvHudScore.setText(String.valueOf(totalScore));
    }

    private void submitMcOption(int idx) {
        if (isPaused || isFinishedSession || currentProblem == null) return;
        evaluateAnswer(currentProblem.options.get(idx));
    }

    private void evaluateAnswer(int value) {
        totalAttempted++;
        totalResponseMs += Math.max(150L, SystemClock.elapsedRealtime() - problemStartMs);
        if (value == currentProblem.answer) {
            correctCount++;
            combo++;
            totalScore += 35 + currentDifficulty * 6 + Math.min(25, combo * 3);
            SoundFeedbackManager.getInstance(this).playCorrect();
        } else {
            wrongCount++;
            combo = 0;
            SoundFeedbackManager.getInstance(this).playWrong();
        }
        nextProblem();
    }

    private void startTimer(long durationMs) {
        cancelTimer();
        remainingMs = durationMs;
        sprintTimer = new CountDownTimer(durationMs, 100) {
            @Override
            public void onTick(long millisUntilFinished) {
                remainingMs = millisUntilFinished;
                tvHudTimer.setText(String.format("%.0fs", Math.ceil(millisUntilFinished / 1000.0)));
            }

            @Override
            public void onFinish() {
                remainingMs = 0L;
                double acc = totalAttempted > 0 ? (correctCount * 100.0) / totalAttempted : 0.0;
                long avgMs = totalAttempted > 0 ? totalResponseMs / totalAttempted : 0L;
                completeAndOpenResults(totalScore, acc, avgMs, Math.max(1, totalAttempted), wrongCount);
            }
        }.start();
    }

    private void cancelTimer() {
        if (sprintTimer != null) {
            sprintTimer.cancel();
            sprintTimer = null;
        }
    }

    @Override
    protected void onRestartGameRequested() {
        cancelTimer();
        totalScore = 0;
        totalAttempted = 0;
        correctCount = 0;
        wrongCount = 0;
        combo = 0;
        totalResponseMs = 0L;
        remainingMs = SPRINT_DURATION_MS;
        isFinishedSession = false;
        startSprint();
    }

    @Override
    protected void onPauseGame() {
        cancelTimer();
    }

    @Override
    protected void onResumeGame() {
        if (!isFinishedSession) {
            startTimer(Math.max(1000L, remainingMs));
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_SCORE, totalScore);
        outState.putInt(KEY_SOLVED, totalAttempted);
        outState.putInt(KEY_CORRECT, correctCount);
        outState.putInt(KEY_WRONG, wrongCount);
        outState.putLong(KEY_REMAINING, remainingMs);
        outState.putBoolean(KEY_DIRECT, directInputMode);
        outState.putInt(KEY_DIFF, currentDifficulty);
    }

    @Override
    protected void onDestroy() {
        cancelTimer();
        super.onDestroy();
    }
}
