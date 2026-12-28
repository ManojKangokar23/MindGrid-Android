package com.brainarena.app.games.reactionrush;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.brainarena.app.games.BaseGameActivity;
import com.brainarena.app.models.GameType;
import com.brainarena.app.utils.SoundFeedbackManager;
import com.example.R;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

/**
 * Reaction Rush game using strict monotonic SystemClock.elapsedRealtime() timestamps
 * captured directly on stimulus presentation and MotionEvent.ACTION_DOWN.
 */
public class ReactionRushActivity extends BaseGameActivity {
    private static final int TOTAL_ROUNDS = 5;
    private static final String KEY_ROUND = "rr_round";
    private static final String KEY_FALSE_STARTS = "rr_false";
    private static final String KEY_TIMES = "rr_times";
    private static final String KEY_DIFF = "rr_diff";

    private final SecureRandom random = new SecureRandom();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ArrayList<Long> reactionTimesMs = new ArrayList<>();

    private ReactionPadView padView;
    private TextView tvBest, tvAvg;

    private int currentRound = 1;
    private int falseStarts = 0;
    private long signalShownElapsedMs = 0L;
    private ReactionPadView.PadState state = ReactionPadView.PadState.IDLE;
    private Runnable pendingSignalRunnable;

    @Override
    protected GameType getGameType() {
        return GameType.REACTION_RUSH;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reaction_rush);
        bindCommonHud(findViewById(R.id.reaction_root));

        padView = findViewById(R.id.reaction_pad_view);
        tvBest = findViewById(R.id.tv_reaction_best);
        tvAvg = findViewById(R.id.tv_reaction_avg);
        tvHudTimerLabel.setText("Last");
        tvHudTimer.setText("-- ms");

        padView.setOnPadTouchListener(this::handlePadDown);

        if (savedInstanceState != null) {
            currentRound = savedInstanceState.getInt(KEY_ROUND, 1);
            falseStarts = savedInstanceState.getInt(KEY_FALSE_STARTS, 0);
            currentDifficulty = savedInstanceState.getInt(KEY_DIFF, 2);
            long[] saved = savedInstanceState.getLongArray(KEY_TIMES);
            if (saved != null) {
                for (long v : saved) reactionTimesMs.add(v);
            }
            tvHudDifficulty.setText("Difficulty Lv " + currentDifficulty);
            showIdleRound();
        } else {
            loadAdaptiveDifficultyAndStart(this::showIdleRound);
        }
    }

    private void showIdleRound() {
        cancelPendingSignal();
        if (currentRound > TOTAL_ROUNDS) {
            finishSession();
            return;
        }
        state = ReactionPadView.PadState.IDLE;
        updateStatsDisplay();
        padView.setPadState(
                ReactionPadView.PadState.IDLE,
                "Tap Pad to Start",
                "Round " + currentRound + " of " + TOTAL_ROUNDS
        );
    }

    private void armWaitingSignal() {
        cancelPendingSignal();
        state = ReactionPadView.PadState.WAITING;
        padView.setPadState(
                ReactionPadView.PadState.WAITING,
                "Wait for Emerald...",
                "Do not tap before the signal appears"
        );
        int minDelay = Math.max(950, 1500 - currentDifficulty * 50);
        int span = Math.max(1500, 2600 - currentDifficulty * 80);
        long delayMs = minDelay + random.nextInt(span);

        pendingSignalRunnable = () -> {
            if (isFinishing() || isPaused) return;
            state = ReactionPadView.PadState.READY;
            signalShownElapsedMs = SystemClock.elapsedRealtime();
            padView.setPadState(
                    ReactionPadView.PadState.READY,
                    "TAP NOW!",
                    "Respond immediately"
            );
        };
        handler.postDelayed(pendingSignalRunnable, delayMs);
    }

    private void handlePadDown(long monotonicDownMillis) {
        if (isPaused || isFinishedSession) return;
        switch (state) {
            case IDLE:
                SoundFeedbackManager.getInstance(this).playTap();
                armWaitingSignal();
                break;

            case WAITING:
                cancelPendingSignal();
                falseStarts++;
                state = ReactionPadView.PadState.FALSE_START;
                SoundFeedbackManager.getInstance(this).playWrong();
                padView.setPadState(
                        ReactionPadView.PadState.FALSE_START,
                        "False Start!",
                        "Tap to retry Round " + currentRound
                );
                break;

            case FALSE_START:
            case ROUND_RESULT:
                armWaitingSignal();
                break;

            case READY:
                long reactionMs = Math.max(60L, monotonicDownMillis - signalShownElapsedMs);
                reactionTimesMs.add(reactionMs);
                SoundFeedbackManager.getInstance(this).playCorrect();
                tvHudTimer.setText(reactionMs + " ms");
                currentRound++;
                updateStatsDisplay();

                if (currentRound > TOTAL_ROUNDS) {
                    finishSession();
                } else {
                    state = ReactionPadView.PadState.ROUND_RESULT;
                    padView.setPadState(
                            ReactionPadView.PadState.ROUND_RESULT,
                            reactionMs + " ms",
                            "Tap pad for Round " + currentRound + " of " + TOTAL_ROUNDS
                    );
                }
                break;
        }
    }

    private void updateStatsDisplay() {
        tvHudRound.setText(Math.min(currentRound, TOTAL_ROUNDS) + "/" + TOTAL_ROUNDS);
        if (reactionTimesMs.isEmpty()) {
            tvHudScore.setText("0");
            tvBest.setText("Best: -- ms");
            tvAvg.setText("Avg: -- ms");
            return;
        }
        long sum = 0;
        long best = Long.MAX_VALUE;
        for (long rt : reactionTimesMs) {
            sum += rt;
            if (rt < best) best = rt;
        }
        long avg = sum / reactionTimesMs.size();
        int runningScore = computeScore(avg, falseStarts, currentDifficulty);
        tvHudScore.setText(String.valueOf(runningScore));
        tvBest.setText("Best: " + best + " ms");
        tvAvg.setText("Avg: " + avg + " ms");
    }

    private int computeScore(long avgMs, int falseStartCount, int difficulty) {
        int speedBase = (int) Math.max(120, 760 - avgMs);
        int diffBonus = difficulty * 25;
        int penalty = falseStartCount * 45;
        return Math.max(50, speedBase + diffBonus - penalty);
    }

    private void finishSession() {
        cancelPendingSignal();
        long sum = 0;
        for (long rt : reactionTimesMs) sum += rt;
        long avgMs = reactionTimesMs.isEmpty() ? 450L : sum / reactionTimesMs.size();
        int finalScore = computeScore(avgMs, falseStarts, currentDifficulty);
        double accuracy = Math.max(20.0, Math.min(100.0,
                (TOTAL_ROUNDS * 100.0) / (TOTAL_ROUNDS + falseStarts)));
        completeAndOpenResults(finalScore, accuracy, avgMs, TOTAL_ROUNDS, falseStarts);
    }

    private void cancelPendingSignal() {
        if (pendingSignalRunnable != null) {
            handler.removeCallbacks(pendingSignalRunnable);
            pendingSignalRunnable = null;
        }
    }

    @Override
    protected void onRestartGameRequested() {
        cancelPendingSignal();
        reactionTimesMs.clear();
        currentRound = 1;
        falseStarts = 0;
        isFinishedSession = false;
        tvHudTimer.setText("-- ms");
        showIdleRound();
    }

    @Override
    protected void onPauseGame() {
        cancelPendingSignal();
        if (state == ReactionPadView.PadState.WAITING || state == ReactionPadView.PadState.READY) {
            state = ReactionPadView.PadState.IDLE;
        }
    }

    @Override
    protected void onResumeGame() {
        if (!isFinishedSession && state == ReactionPadView.PadState.IDLE) {
            showIdleRound();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_ROUND, currentRound);
        outState.putInt(KEY_FALSE_STARTS, falseStarts);
        outState.putInt(KEY_DIFF, currentDifficulty);
        long[] arr = new long[reactionTimesMs.size()];
        for (int i = 0; i < reactionTimesMs.size(); i++) arr[i] = reactionTimesMs.get(i);
        outState.putLongArray(KEY_TIMES, arr);
    }

    @Override
    protected void onDestroy() {
        cancelPendingSignal();
        super.onDestroy();
    }
}
