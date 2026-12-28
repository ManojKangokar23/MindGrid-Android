package com.brainarena.app.activities;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.brainarena.app.ai.engine.AdaptiveEngine;
import com.brainarena.app.analytics.RadarChartView;
import com.brainarena.app.database.entities.AssessmentHistoryEntity;
import com.brainarena.app.database.entities.GameSessionEntity;
import com.brainarena.app.games.focuschallenge.FocusRoundGenerator;
import com.brainarena.app.games.mathsprint.MathProblemGenerator;
import com.brainarena.app.games.memorymatrix.MemoryMatrixBoardView;
import com.brainarena.app.games.memorymatrix.MemoryPatternGenerator;
import com.brainarena.app.games.numbermaster.NumberPuzzleGenerator;
import com.brainarena.app.games.reactionrush.ReactionPadView;
import com.brainarena.app.models.CognitiveCategory;
import com.brainarena.app.utils.DateUtils;
import com.brainarena.app.utils.SoundFeedbackManager;
import com.brainarena.app.viewmodels.MainViewModel;
import com.example.R;
import com.google.android.material.button.MaterialButton;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Multi-round 5-domain Brain Assessment.
 * Evaluates 3 calibrated trials per cognitive domain (15 trials total) for reliable baseline scoring.
 */
public class AssessmentActivity extends BaseActivity {
    private static final int TRIALS_PER_DOMAIN = 3;

    private MainViewModel viewModel;
    private View overviewLayout, runnerCard;
    private TextView tvOverall, tvSummary, tvHistoryList;
    private TextView tvStageLabel, tvPrompt;
    private FrameLayout interactiveContainer;
    private RadarChartView radarChart;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SecureRandom random = new SecureRandom();
    private final NumberPuzzleGenerator numberGenerator = new NumberPuzzleGenerator();

    private int visualScore, logicalScore, reactionScore, concentrationScore, numericalScore;
    private List<GameSessionEntity> allSessions = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_assessment);
        applySystemBarInsets(findViewById(R.id.assessment_root));

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);
        overviewLayout = findViewById(R.id.layout_assessment_overview);
        runnerCard = findViewById(R.id.card_assessment_runner);
        tvOverall = findViewById(R.id.tv_assess_overall);
        tvSummary = findViewById(R.id.tv_assess_summary);
        tvHistoryList = findViewById(R.id.tv_assess_history_list);
        tvStageLabel = findViewById(R.id.tv_assess_stage_label);
        tvPrompt = findViewById(R.id.tv_assess_prompt);
        interactiveContainer = findViewById(R.id.assess_interactive_container);
        radarChart = findViewById(R.id.chart_assessment_radar);

        findViewById(R.id.btn_assessment_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_assess_start_new).setOnClickListener(v -> startGuidedAssessment());
        findViewById(R.id.btn_assess_compute_from_history).setOnClickListener(v -> computeSnapshotFromHistory());

        viewModel.observeSessions().observe(this, list -> allSessions = list != null ? list : new ArrayList<>());
        viewModel.observeAssessments().observe(this, history -> {
            if (history == null || history.isEmpty()) {
                tvOverall.setText("-- / 100");
                tvSummary.setText("No assessment recorded yet. Run the 5-domain evaluation to establish your baseline.");
                tvHistoryList.setText("No previous assessments saved.");
                radarChart.setScores(0, 0, 0, 0, 0);
                return;
            }
            AssessmentHistoryEntity latest = history.get(0);
            tvOverall.setText(latest.overallScore + " / 100");
            tvSummary.setText(latest.summaryNote);
            radarChart.setScores(
                    latest.visualMemoryScore,
                    latest.logicalReasoningScore,
                    latest.reactionSpeedScore,
                    latest.concentrationScore,
                    latest.numericalAbilityScore
            );
            StringBuilder sb = new StringBuilder();
            int limit = Math.min(6, history.size());
            for (int i = 0; i < limit; i++) {
                AssessmentHistoryEntity a = history.get(i);
                if (i > 0) sb.append("\n");
                sb.append(DateUtils.formatDateTime(a.assessedAt))
                        .append(" • Overall ").append(a.overallScore).append("/100")
                        .append(" (Strength: ").append(a.strengthCategory).append(")");
            }
            tvHistoryList.setText(sb.toString());
        });
    }

    private void computeSnapshotFromHistory() {
        if (allSessions.isEmpty()) {
            Toast.makeText(this, "Play at least one game or run the 5-domain evaluation first.", Toast.LENGTH_SHORT).show();
            return;
        }
        AdaptiveEngine engine = new AdaptiveEngine();
        int mem = categoryFromSessions(engine, CognitiveCategory.VISUAL_MEMORY);
        int log = categoryFromSessions(engine, CognitiveCategory.LOGICAL_REASONING);
        int spd = categoryFromSessions(engine, CognitiveCategory.REACTION_SPEED);
        int foc = categoryFromSessions(engine, CognitiveCategory.CONCENTRATION);
        int mth = categoryFromSessions(engine, CognitiveCategory.NUMERICAL_ABILITY);
        viewModel.getRepository().saveAssessmentResult(viewModel.getUserId(), mem, log, spd, foc, mth,
                result -> Toast.makeText(this, "Assessment snapshot saved (" + result.overallScore + "/100).", Toast.LENGTH_SHORT).show());
    }

    private int categoryFromSessions(AdaptiveEngine engine, CognitiveCategory category) {
        List<GameSessionEntity> filtered = new ArrayList<>();
        for (GameSessionEntity s : allSessions) {
            if (category.getKey().equals(s.category)) {
                filtered.add(s);
            }
        }
        return engine.computeCategoryScore(filtered);
    }

    private void startGuidedAssessment() {
        handler.removeCallbacksAndMessages(null);
        visualScore = 0;
        logicalScore = 0;
        reactionScore = 0;
        concentrationScore = 0;
        numericalScore = 0;
        overviewLayout.setVisibility(View.GONE);
        runnerCard.setVisibility(View.VISIBLE);
        runStage1VisualMemory(0, 0);
    }

    private void runStage1VisualMemory(int trialIdx, int accumulatedScore) {
        if (trialIdx >= TRIALS_PER_DOMAIN) {
            visualScore = Math.round(accumulatedScore / (float) TRIALS_PER_DOMAIN);
            runStage2Logical(0, 0);
            return;
        }

        int gridSize = trialIdx == 2 ? 4 : 3;
        int targetCount = trialIdx == 0 ? 3 : (trialIdx == 1 ? 4 : 5);
        tvStageLabel.setText("DOMAIN 1 OF 5 • VISUAL MEMORY (" + (trialIdx + 1) + "/" + TRIALS_PER_DOMAIN + ")");
        tvPrompt.setText("Memorize the " + targetCount + " highlighted tiles, then recall them.");
        interactiveContainer.removeAllViews();

        MemoryMatrixBoardView board = new MemoryMatrixBoardView(this);
        int size = Math.round(250f * getResources().getDisplayMetrics().density);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size, size);
        lp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        board.setLayoutParams(lp);
        interactiveContainer.addView(board);

        List<Integer> targetsList = MemoryPatternGenerator.generateUniqueTargets(gridSize, targetCount);
        Set<Integer> targets = new HashSet<>(targetsList);
        Set<Integer> correct = new HashSet<>();
        Set<Integer> wrong = new HashSet<>();
        board.configureRound(gridSize, targets, true, correct, wrong, false, false);

        handler.postDelayed(() -> {
            if (isFinishing()) return;
            tvPrompt.setText("Tap the " + targetCount + " tiles you remember:");
            board.configureRound(gridSize, targets, false, correct, wrong, true, false);
            board.setOnCellTapListener(idx -> {
                if (correct.contains(idx) || wrong.contains(idx)) return;
                if (targets.contains(idx)) {
                    correct.add(idx);
                    SoundFeedbackManager.getInstance(this).playCorrect();
                } else {
                    wrong.add(idx);
                    SoundFeedbackManager.getInstance(this).playWrong();
                }
                board.configureRound(gridSize, targets, false, correct, wrong, true, false);
                if (correct.size() + wrong.size() >= targets.size()) {
                    board.configureRound(gridSize, targets, false, correct, wrong, false, true);
                    int trialScore = Math.max(20, Math.round((correct.size() * 100f) / targets.size()) - wrong.size() * 10);
                    handler.postDelayed(() -> runStage1VisualMemory(trialIdx + 1, accumulatedScore + trialScore), 550);
                }
            });
        }, 1900L + (trialIdx * 250L));
    }

    private void runStage2Logical(int trialIdx, int accumulatedScore) {
        if (trialIdx >= TRIALS_PER_DOMAIN) {
            logicalScore = Math.round(accumulatedScore / (float) TRIALS_PER_DOMAIN);
            runStage3Reaction(0, 0);
            return;
        }

        int difficulty = 2 + trialIdx * 2; // 2, 4, 6
        tvStageLabel.setText("DOMAIN 2 OF 5 • LOGICAL REASONING (" + (trialIdx + 1) + "/" + TRIALS_PER_DOMAIN + ")");
        interactiveContainer.removeAllViews();

        NumberPuzzleGenerator.Puzzle puzzle = numberGenerator.nextPuzzle(difficulty);
        tvPrompt.setText("Find the missing number:\n" + String.join("   ", puzzle.displayTokens));
        long startMs = SystemClock.elapsedRealtime();

        LinearLayout optionsBox = new LinearLayout(this);
        optionsBox.setOrientation(LinearLayout.VERTICAL);
        for (int opt : puzzle.options) {
            MaterialButton btn = new MaterialButton(this);
            btn.setText(String.valueOf(opt));
            btn.setOnClickListener(v -> {
                long elapsed = SystemClock.elapsedRealtime() - startMs;
                int trialScore;
                if (opt == puzzle.answer) {
                    SoundFeedbackManager.getInstance(this).playCorrect();
                    trialScore = elapsed < 4500 ? 96 : (elapsed < 9000 ? 84 : 72);
                } else {
                    SoundFeedbackManager.getInstance(this).playWrong();
                    trialScore = 36;
                }
                runStage2Logical(trialIdx + 1, accumulatedScore + trialScore);
            });
            optionsBox.addView(btn);
        }
        interactiveContainer.addView(optionsBox);
    }

    private void runStage3Reaction(int trialIdx, int accumulatedScore) {
        if (trialIdx >= TRIALS_PER_DOMAIN) {
            reactionScore = Math.round(accumulatedScore / (float) TRIALS_PER_DOMAIN);
            runStage4Focus(0, 0);
            return;
        }

        tvStageLabel.setText("DOMAIN 3 OF 5 • REACTION SPEED (" + (trialIdx + 1) + "/" + TRIALS_PER_DOMAIN + ")");
        tvPrompt.setText("Tap the pad below as soon as it turns green.");
        interactiveContainer.removeAllViews();

        ReactionPadView pad = new ReactionPadView(this);
        int h = Math.round(220f * getResources().getDisplayMetrics().density);
        pad.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, h));
        interactiveContainer.addView(pad);

        final long[] readyTime = {0L};
        final boolean[] armed = {true};
        final boolean[] active = {false};
        pad.setPadState(ReactionPadView.PadState.WAITING, "Wait...", "Do not tap yet");

        long waitMs = 1300 + random.nextInt(1600);
        Runnable goTask = () -> {
            if (isFinishing()) return;
            armed[0] = false;
            active[0] = true;
            readyTime[0] = SystemClock.elapsedRealtime();
            pad.setPadState(ReactionPadView.PadState.READY, "TAP NOW!", "React immediately");
        };
        handler.postDelayed(goTask, waitMs);

        pad.setOnPadTouchListener(downTime -> {
            if (armed[0]) {
                handler.removeCallbacks(goTask);
                armed[0] = false;
                SoundFeedbackManager.getInstance(this).playWrong();
                pad.setPadState(ReactionPadView.PadState.FALSE_START, "Too Early!", "Next trial...");
                handler.postDelayed(() -> runStage3Reaction(trialIdx + 1, accumulatedScore + 40), 600);
            } else if (active[0]) {
                active[0] = false;
                long rt = Math.max(100L, downTime - readyTime[0]);
                SoundFeedbackManager.getInstance(this).playCorrect();
                int trialScore = (int) Math.max(25, Math.min(99, 125 - (rt / 5)));
                pad.setPadState(ReactionPadView.PadState.ROUND_RESULT, rt + " ms", "Great reaction!");
                handler.postDelayed(() -> runStage3Reaction(trialIdx + 1, accumulatedScore + trialScore), 600);
            }
        });
    }

    private void runStage4Focus(int trialIdx, int accumulatedScore) {
        if (trialIdx >= TRIALS_PER_DOMAIN) {
            concentrationScore = Math.round(accumulatedScore / (float) TRIALS_PER_DOMAIN);
            runStage5Math(0, 0);
            return;
        }

        int difficulty = 3 + trialIdx * 2; // 3, 5, 7
        tvStageLabel.setText("DOMAIN 4 OF 5 • CONCENTRATION (" + (trialIdx + 1) + "/" + TRIALS_PER_DOMAIN + ")");
        interactiveContainer.removeAllViews();

        FocusRoundGenerator.FocusTrial trial = FocusRoundGenerator.nextTrial(difficulty);
        if (trial.mode == FocusRoundGenerator.TaskMode.MATCH_SYMBOL_SHAPE) {
            tvPrompt.setText("Match the SHAPE SYMBOL (" + trial.displayedInkAndShape.symbol + "), ignore the word:");
        } else {
            tvPrompt.setText("Tap the FONT COLOR (and paired symbol), not the word:");
        }

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);

        TextView stimulus = new TextView(this);
        stimulus.setText(trial.displayedInkAndShape.symbol + "  " + trial.displayedWord.label);
        stimulus.setTextSize(30f);
        stimulus.setGravity(android.view.Gravity.CENTER);
        stimulus.setPadding(0, 16, 0, 24);
        stimulus.setTextColor(ContextCompat.getColor(this, trial.displayedInkAndShape.colorRes));
        container.addView(stimulus);

        long startMs = SystemClock.elapsedRealtime();
        for (FocusRoundGenerator.CueItem opt : trial.options) {
            MaterialButton btn = new MaterialButton(this);
            btn.setText(opt.symbol + "  " + opt.label);
            btn.setOnClickListener(v -> {
                long elapsed = SystemClock.elapsedRealtime() - startMs;
                int trialScore;
                if (opt == trial.correctOption) {
                    SoundFeedbackManager.getInstance(this).playCorrect();
                    trialScore = elapsed < 2200 ? 96 : (elapsed < 4000 ? 84 : 72);
                } else {
                    SoundFeedbackManager.getInstance(this).playWrong();
                    trialScore = 38;
                }
                runStage4Focus(trialIdx + 1, accumulatedScore + trialScore);
            });
            container.addView(btn);
        }
        interactiveContainer.addView(container);
    }

    private void runStage5Math(int trialIdx, int accumulatedScore) {
        if (trialIdx >= TRIALS_PER_DOMAIN) {
            numericalScore = Math.round(accumulatedScore / (float) TRIALS_PER_DOMAIN);
            finishAssessment();
            return;
        }

        int difficulty = 2 + trialIdx * 2; // 2, 4, 6
        tvStageLabel.setText("DOMAIN 5 OF 5 • NUMERICAL ABILITY (" + (trialIdx + 1) + "/" + TRIALS_PER_DOMAIN + ")");
        interactiveContainer.removeAllViews();

        MathProblemGenerator.MathProblem problem = MathProblemGenerator.nextProblem(
                difficulty, MathProblemGenerator.OperationFilter.MIXED);
        tvPrompt.setText("Solve quickly:\n" + problem.expression);
        long startMs = SystemClock.elapsedRealtime();

        LinearLayout optionsBox = new LinearLayout(this);
        optionsBox.setOrientation(LinearLayout.VERTICAL);
        for (int opt : problem.options) {
            MaterialButton btn = new MaterialButton(this);
            btn.setText(String.valueOf(opt));
            btn.setOnClickListener(v -> {
                long elapsed = SystemClock.elapsedRealtime() - startMs;
                int trialScore;
                if (opt == problem.answer) {
                    SoundFeedbackManager.getInstance(this).playCorrect();
                    trialScore = elapsed < 3500 ? 96 : (elapsed < 7000 ? 84 : 72);
                } else {
                    SoundFeedbackManager.getInstance(this).playWrong();
                    trialScore = 40;
                }
                runStage5Math(trialIdx + 1, accumulatedScore + trialScore);
            });
            optionsBox.addView(btn);
        }
        interactiveContainer.addView(optionsBox);
    }

    private void finishAssessment() {
        runnerCard.setVisibility(View.GONE);
        overviewLayout.setVisibility(View.VISIBLE);
        viewModel.getRepository().saveAssessmentResult(
                viewModel.getUserId(),
                visualScore, logicalScore, reactionScore, concentrationScore, numericalScore,
                result -> Toast.makeText(this, "5-Domain (15-Trial) Assessment complete: " + result.overallScore + "/100", Toast.LENGTH_LONG).show()
        );
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
