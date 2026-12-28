package com.brainarena.app.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.brainarena.app.activities.GameHistoryActivity;
import com.brainarena.app.analytics.CategoryBarChartView;
import com.brainarena.app.analytics.LineTrendChartView;
import com.brainarena.app.analytics.RadarChartView;
import com.brainarena.app.database.entities.CognitiveScoreEntity;
import com.brainarena.app.database.entities.GameSessionEntity;
import com.brainarena.app.models.CognitiveCategory;
import com.brainarena.app.models.GameType;
import com.brainarena.app.utils.DateUtils;
import com.brainarena.app.viewmodels.MainViewModel;
import com.example.R;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AnalyticsFragment extends Fragment {
    private MainViewModel viewModel;
    private TextView tvGames, tvAccuracy, tvPlaytime, tvBest;
    private LineTrendChartView chartAccuracyTrend, chartDailyActivity;
    private RadarChartView chartRadar;
    private CategoryBarChartView chartGameComparison;

    private List<GameSessionEntity> allSessions = new ArrayList<>();
    private List<CognitiveScoreEntity> allCognitiveScores = new ArrayList<>();
    private int timeframeDays = 1; // 1=Daily (last 10), 7=Weekly, 30=Monthly

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_analytics, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        tvGames = view.findViewById(R.id.tv_kpi_games);
        tvAccuracy = view.findViewById(R.id.tv_kpi_accuracy);
        tvPlaytime = view.findViewById(R.id.tv_kpi_playtime);
        tvBest = view.findViewById(R.id.tv_kpi_best);
        chartAccuracyTrend = view.findViewById(R.id.chart_accuracy_trend);
        chartDailyActivity = view.findViewById(R.id.chart_daily_activity);
        chartRadar = view.findViewById(R.id.chart_analytics_radar);
        chartGameComparison = view.findViewById(R.id.chart_game_comparison);

        view.findViewById(R.id.btn_analytics_history).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), GameHistoryActivity.class)));

        ChipGroup tfGroup = view.findViewById(R.id.chip_group_timeframe);
        tfGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chip_tf_weekly) timeframeDays = 7;
            else if (id == R.id.chip_tf_monthly) timeframeDays = 30;
            else timeframeDays = 1;
            renderCharts();
        });

        viewModel.observeSessions().observe(getViewLifecycleOwner(), list -> {
            allSessions = list != null ? list : new ArrayList<>();
            renderCharts();
        });

        viewModel.observeCognitiveScores().observe(getViewLifecycleOwner(), list -> {
            allCognitiveScores = list != null ? list : new ArrayList<>();
            renderRadar();
        });
    }

    private void renderRadar() {
        Map<String, Integer> map = new HashMap<>();
        for (CognitiveScoreEntity cs : allCognitiveScores) {
            map.put(cs.category, cs.score);
        }
        chartRadar.setScores(
                map.getOrDefault(CognitiveCategory.VISUAL_MEMORY.getKey(), 0),
                map.getOrDefault(CognitiveCategory.LOGICAL_REASONING.getKey(), 0),
                map.getOrDefault(CognitiveCategory.REACTION_SPEED.getKey(), 0),
                map.getOrDefault(CognitiveCategory.CONCENTRATION.getKey(), 0),
                map.getOrDefault(CognitiveCategory.NUMERICAL_ABILITY.getKey(), 0)
        );
    }

    private void renderCharts() {
        long cutoff = timeframeDays == 1
                ? 0L
                : System.currentTimeMillis() - (timeframeDays * 86_400_000L);

        List<GameSessionEntity> filtered = new ArrayList<>();
        for (GameSessionEntity s : allSessions) {
            if (timeframeDays == 1 || s.playedAt >= cutoff) {
                filtered.add(s);
            }
        }

        int total = filtered.size();
        double accSum = 0;
        long playtime = 0;
        int best = 0;
        Map<String, Integer> bestByGame = new HashMap<>();
        for (GameSessionEntity s : filtered) {
            accSum += s.accuracy;
            playtime += s.durationMs;
            if (s.score > best) best = s.score;
            int prev = bestByGame.getOrDefault(s.gameType, 0);
            if (s.score > prev) bestByGame.put(s.gameType, s.score);
        }

        tvGames.setText(String.valueOf(total));
        tvAccuracy.setText(total > 0 ? Math.round(accSum / total) + "%" : "0%");
        tvPlaytime.setText(DateUtils.formatPlaytimeHoursOrMinutes(playtime));
        tvBest.setText(String.valueOf(best));

        // Accuracy trend (chronological up to last 12 sessions in timeframe)
        List<LineTrendChartView.Point> trendPoints = new ArrayList<>();
        int count = Math.min(12, filtered.size());
        for (int i = count - 1; i >= 0; i--) {
            GameSessionEntity s = filtered.get(i);
            trendPoints.add(new LineTrendChartView.Point("#" + (count - i), (float) s.accuracy));
        }
        chartAccuracyTrend.setData(trendPoints, 100f);

        // Best score comparison across 5 games
        List<CategoryBarChartView.BarEntry> gameBars = new ArrayList<>();
        float maxGameScore = 100f;
        for (GameType gt : GameType.values()) {
            int val = bestByGame.getOrDefault(gt.getKey(), 0);
            if (val > maxGameScore) maxGameScore = val;
            gameBars.add(new CategoryBarChartView.BarEntry(
                    gt.getDisplayName(), val,
                    ContextCompat.getColor(requireContext(), gt.getAccentColorRes())));
        }
        chartGameComparison.setEntries(gameBars, maxGameScore);

        // 7-day activity chart
        Map<String, Integer> countByDay = new HashMap<>();
        for (GameSessionEntity s : allSessions) {
            String key = DateUtils.dateKeyForMillis(s.playedAt);
            countByDay.put(key, countByDay.getOrDefault(key, 0) + 1);
        }
        List<LineTrendChartView.Point> activityPoints = new ArrayList<>();
        float maxDaily = 3f;
        for (int d = 6; d >= 0; d--) {
            String key = DateUtils.daysAgoKey(d);
            int c = countByDay.getOrDefault(key, 0);
            if (c > maxDaily) maxDaily = c;
            activityPoints.add(new LineTrendChartView.Point(DateUtils.shortDayLabel(d), c));
        }
        chartDailyActivity.setData(activityPoints, maxDaily);
    }
}
