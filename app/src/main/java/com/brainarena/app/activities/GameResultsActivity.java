package com.brainarena.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import com.brainarena.app.games.GameLauncher;
import com.brainarena.app.models.GameResultSummary;
import com.brainarena.app.models.GameType;
import com.brainarena.app.utils.DateUtils;
import com.brainarena.app.utils.MotionHelper;
import com.brainarena.app.utils.SoundFeedbackManager;
import com.example.R;
import com.google.android.material.button.MaterialButton;

public class GameResultsActivity extends BaseActivity {
    public static final String EXTRA_RESULT_SUMMARY = "extra_result_summary";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game_results);
        applySystemBarInsets(findViewById(R.id.results_root));

        GameResultSummary summary = (GameResultSummary) getIntent().getSerializableExtra(EXTRA_RESULT_SUMMARY);
        if (summary == null) {
            finish();
            return;
        }

        GameType gt = GameType.fromKey(summary.getGameTypeKey());
        TextView tvBadge = findViewById(R.id.tv_res_badge);
        TextView tvTitle = findViewById(R.id.tv_res_game_title);
        TextView tvScore = findViewById(R.id.tv_res_score);
        TextView tvAccuracy = findViewById(R.id.tv_res_accuracy);
        TextView tvTime = findViewById(R.id.tv_res_time);
        TextView tvTimeLabel = findViewById(R.id.tv_res_time_label);
        TextView tvRewards = findViewById(R.id.tv_res_rewards);
        TextView tvAiNext = findViewById(R.id.tv_res_ai_next);
        TextView tvAiReason = findViewById(R.id.tv_res_ai_reason);
        TextView tvAiAdvice = findViewById(R.id.tv_res_ai_advice);
        View cardAch = findViewById(R.id.card_res_achievements);
        TextView tvAchList = findViewById(R.id.tv_res_achievements_list);

        if (summary.getNewLevel() > summary.getPreviousLevel()) {
            tvBadge.setText("LEVEL UP! LEVEL " + summary.getNewLevel());
        } else if (summary.isPersonalBestBroken()) {
            tvBadge.setText("NEW PERSONAL BEST!");
        } else if (summary.isDailyChallengeCompletedNow()) {
            tvBadge.setText("DAILY TARGET COMPLETE");
        } else {
            tvBadge.setText("DIFFICULTY LV " + summary.getDifficultyPlayed());
        }

        tvTitle.setText(gt.getDisplayName());
        tvScore.setText(String.valueOf(summary.getScore()));
        tvAccuracy.setText(Math.round(summary.getAccuracy()) + "%");

        if (gt == GameType.REACTION_RUSH && summary.getReactionTimeMs() > 0) {
            tvTime.setText(summary.getReactionTimeMs() + " ms");
            tvTimeLabel.setText("Avg Reaction");
        } else {
            tvTime.setText(DateUtils.formatDuration(summary.getDurationMs()));
            tvTimeLabel.setText("Duration");
        }

        tvRewards.setText("+" + summary.getXpEarned() + " XP\n+" + summary.getCoinsEarned() + " coins");

        tvAiNext.setText("AI NEXT DIFFICULTY: LV " + summary.getNextRecommendedDifficulty());
        tvAiReason.setText(summary.getAiReason());
        tvAiAdvice.setText(summary.getAiFocusAdvice());

        if (!summary.getNewlyUnlockedAchievementTitles().isEmpty()) {
            cardAch.setVisibility(View.VISIBLE);
            StringBuilder sb = new StringBuilder();
            for (String title : summary.getNewlyUnlockedAchievementTitles()) {
                if (sb.length() > 0) sb.append("\n");
                sb.append("• ").append(title);
            }
            tvAchList.setText(sb.toString());
            SoundFeedbackManager.getInstance(this).playAchievement();
        }

        MotionHelper.revealSoftly(tvScore, 80);

        MaterialButton btnAgain = findViewById(R.id.btn_res_play_again);
        MaterialButton btnArena = findViewById(R.id.btn_res_back_arena);
        MotionHelper.attachSoftPressFeedback(btnAgain);
        MotionHelper.attachSoftPressFeedback(btnArena);

        btnAgain.setOnClickListener(v -> {
            startActivitySoftly(GameLauncher.createIntent(this, gt, false));
            finish();
        });
        btnArena.setOnClickListener(v -> finish());
    }
}
