package com.brainarena.app.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.brainarena.app.achievements.AchievementEvaluator;
import com.brainarena.app.activities.AchievementsActivity;
import com.brainarena.app.activities.AssessmentActivity;
import com.brainarena.app.activities.MainActivity;
import com.brainarena.app.ai.models.AdaptiveAnalysis;
import com.brainarena.app.ai.recommendations.RecommendationGenerator;
import com.brainarena.app.analytics.CategoryBarChartView;
import com.brainarena.app.database.entities.AIRecommendationEntity;
import com.brainarena.app.database.entities.CognitiveScoreEntity;
import com.brainarena.app.database.entities.DailyChallengeEntity;
import com.brainarena.app.database.entities.GameSessionEntity;
import com.brainarena.app.games.GameLauncher;
import com.brainarena.app.models.CognitiveCategory;
import com.brainarena.app.models.GameType;
import com.brainarena.app.utils.AvatarHelper;
import com.brainarena.app.utils.MotionHelper;
import com.brainarena.app.viewmodels.MainViewModel;
import com.example.R;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {
    private MainViewModel viewModel;
    private List<CognitiveScoreEntity> latestScores = new ArrayList<>();
    private List<GameSessionEntity> latestSessions = new ArrayList<>();
    private List<AIRecommendationEntity> latestRecs = new ArrayList<>();
    private GameType recommendedGame = GameType.MEMORY_MATRIX;

    private TextView tvAvatar, tvGreeting, tvSubgreeting, tvStreakPill;
    private TextView tvLevel, tvCoins, tvXpDetail;
    private ProgressBar pbXp, pbDaily;
    private TextView tvDailyStatus, tvDailySummary;
    private TextView tvAiHeadline, tvAiDetail, tvAchSummary;
    private CategoryBarChartView categoryChart;
    private MaterialButton btnPlayRecommended;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        tvAvatar = view.findViewById(R.id.tv_home_avatar);
        tvGreeting = view.findViewById(R.id.tv_home_greeting);
        tvSubgreeting = view.findViewById(R.id.tv_home_subgreeting);
        tvStreakPill = view.findViewById(R.id.tv_home_streak_pill);
        tvLevel = view.findViewById(R.id.tv_home_level);
        tvCoins = view.findViewById(R.id.tv_home_coins);
        tvXpDetail = view.findViewById(R.id.tv_home_xp_detail);
        pbXp = view.findViewById(R.id.pb_home_xp);
        pbDaily = view.findViewById(R.id.pb_home_daily);
        tvDailyStatus = view.findViewById(R.id.tv_home_daily_status);
        tvDailySummary = view.findViewById(R.id.tv_home_daily_summary);
        tvAiHeadline = view.findViewById(R.id.tv_home_ai_headline);
        tvAiDetail = view.findViewById(R.id.tv_home_ai_detail);
        tvAchSummary = view.findViewById(R.id.tv_home_achievements_summary);
        categoryChart = view.findViewById(R.id.chart_home_categories);
        btnPlayRecommended = view.findViewById(R.id.btn_home_play_recommended);

        buildQuickGamesStrip(view.findViewById(R.id.layout_home_quick_games));

        view.findViewById(R.id.btn_home_continue_training).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_training);
            }
        });

        MotionHelper.attachSoftPressFeedback(btnPlayRecommended);
        btnPlayRecommended.setOnClickListener(v ->
                startActivity(GameLauncher.createIntent(requireContext(), recommendedGame, false)));

        view.findViewById(R.id.btn_home_assessment).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AssessmentActivity.class)));

        view.findViewById(R.id.btn_home_view_achievements).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AchievementsActivity.class)));

        observeData();
    }

    private void buildQuickGamesStrip(LinearLayout container) {
        container.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        for (GameType gt : GameType.values()) {
            MaterialButton chipBtn = new MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, Math.round(48f * dp));
            lp.setMarginEnd(Math.round(8f * dp));
            chipBtn.setLayoutParams(lp);
            chipBtn.setText(gt.getDisplayName());
            chipBtn.setIconResource(gt.getIconRes());
            chipBtn.setAllCaps(false);
            chipBtn.setCornerRadius(Math.round(14f * dp));
            MotionHelper.attachSoftPressFeedback(chipBtn);
            chipBtn.setOnClickListener(v ->
                    startActivity(GameLauncher.createIntent(requireContext(), gt, false)));
            container.addView(chipBtn);
        }
    }

    private void observeData() {
        viewModel.observeUser().observe(getViewLifecycleOwner(), user -> {
            if (user == null) return;
            AvatarHelper.bindAvatar(requireContext(), tvAvatar, user.displayName, user.avatarIndex);
            tvGreeting.setText("Hello, " + user.displayName);
            tvSubgreeting.setText(user.isGuest ? "Guest Arena • Saved Offline" : "@" + user.username + " • Offline Profile");
        });

        viewModel.observeProgress().observe(getViewLifecycleOwner(), progress -> {
            if (progress == null) return;
            tvStreakPill.setText(progress.currentStreak + "d streak");
            tvLevel.setText("Level " + progress.level);
            tvCoins.setText(progress.coins + " coins");

            int into = AchievementEvaluator.xpIntoCurrentLevel(progress.totalXP);
            int req = AchievementEvaluator.xpRequiredForNextLevel(progress.totalXP);
            int pct = Math.min(100, Math.round((into * 100f) / Math.max(1, req)));
            MotionHelper.animateProgress(pbXp, pct);
            tvXpDetail.setText(progress.totalXP + " Total XP • " + into + "/" + req + " to Level " + (progress.level + 1));
        });

        viewModel.observeTodayChallenges().observe(getViewLifecycleOwner(), list -> {
            if (list == null || list.isEmpty()) {
                tvDailyStatus.setText("0 / 3");
                tvDailySummary.setText("Generating today's personalized 3-game brain routine...");
                return;
            }
            int done = 0;
            String nextGame = "";
            for (DailyChallengeEntity ch : list) {
                if (ch.completed) done++;
                else if (nextGame.isEmpty()) nextGame = GameType.fromKey(ch.gameType).getDisplayName();
            }
            tvDailyStatus.setText(done + " / " + list.size());
            pbDaily.setMax(list.size());
            MotionHelper.animateProgress(pbDaily, done);
            if (done == list.size()) {
                tvDailySummary.setText("All daily challenges complete! Bonus streak XP awarded.");
            } else {
                tvDailySummary.setText("Next up: " + nextGame + " • Complete all " + list.size() + " for +100 bonus XP.");
            }
        });

        viewModel.observeCognitiveScores().observe(getViewLifecycleOwner(), scores -> {
            latestScores = scores != null ? scores : new ArrayList<>();
            renderCategoryChart();
            updateAiRecommendationCard();
        });

        viewModel.observeSessions().observe(getViewLifecycleOwner(), sessions -> {
            latestSessions = sessions != null ? sessions : new ArrayList<>();
            updateAiRecommendationCard();
        });

        viewModel.observeRecommendations().observe(getViewLifecycleOwner(), recs -> {
            latestRecs = recs != null ? recs : new ArrayList<>();
            updateAiRecommendationCard();
        });

        viewModel.observeUnlockedAchievements().observe(getViewLifecycleOwner(), unlocked -> {
            int count = unlocked != null ? unlocked.size() : 0;
            tvAchSummary.setText(count + " of 8 milestones unlocked");
        });
    }

    private void renderCategoryChart() {
        List<CategoryBarChartView.BarEntry> entries = new ArrayList<>();
        for (CognitiveCategory cat : CognitiveCategory.values()) {
            int val = 0;
            for (CognitiveScoreEntity cs : latestScores) {
                if (cat.getKey().equals(cs.category)) {
                    val = cs.score;
                    break;
                }
            }
            entries.add(new CategoryBarChartView.BarEntry(
                    cat.getDisplayName(),
                    val,
                    ContextCompat.getColor(requireContext(), cat.getColorRes())
            ));
        }
        categoryChart.setEntries(entries, 100f);
    }

    private void updateAiRecommendationCard() {
        AdaptiveAnalysis.OverallProfile profile = RecommendationGenerator.buildOverallProfile(
                latestScores, latestSessions, latestRecs);
        recommendedGame = profile.recommendedGame;
        tvAiHeadline.setText(profile.headlineRecommendation);
        tvAiDetail.setText(profile.detailedSuggestion);
        btnPlayRecommended.setText("Play " + recommendedGame.getDisplayName());
    }
}
