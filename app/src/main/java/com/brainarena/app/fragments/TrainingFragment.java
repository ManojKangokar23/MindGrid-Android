package com.brainarena.app.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.brainarena.app.activities.AssessmentActivity;
import com.brainarena.app.adapters.DailyChallengeAdapter;
import com.brainarena.app.database.entities.DailyChallengeEntity;
import com.brainarena.app.games.GameLauncher;
import com.brainarena.app.models.GameType;
import com.brainarena.app.utils.DateUtils;
import com.brainarena.app.viewmodels.MainViewModel;
import com.example.R;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TrainingFragment extends Fragment {
    private MainViewModel viewModel;
    private DailyChallengeAdapter adapter;
    private TextView tvDateLabel, tvStreak, tvBonusNote, tvProgressCount, tvHistorySummary;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_training, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        tvDateLabel = view.findViewById(R.id.tv_training_date_label);
        tvStreak = view.findViewById(R.id.tv_training_streak);
        tvBonusNote = view.findViewById(R.id.tv_training_bonus_note);
        tvProgressCount = view.findViewById(R.id.tv_training_progress_count);
        tvHistorySummary = view.findViewById(R.id.tv_training_history_summary);

        tvDateLabel.setText("Local Date: " + DateUtils.todayKey() + " • Adaptive 3-Game Routine");

        RecyclerView rv = view.findViewById(R.id.rv_daily_challenges);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new DailyChallengeAdapter(challenge ->
                startActivity(GameLauncher.createIntent(requireContext(), GameType.fromKey(challenge.gameType), true)));
        rv.setAdapter(adapter);

        view.findViewById(R.id.btn_training_open_assessment).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AssessmentActivity.class)));

        viewModel.observeProgress().observe(getViewLifecycleOwner(), progress -> {
            if (progress == null) return;
            tvStreak.setText(progress.currentStreak + " Day Streak");
            tvBonusNote.setText("Longest streak: " + progress.longestStreak + " days • +100 XP full routine bonus");
        });

        viewModel.observeTodayChallenges().observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            int done = 0;
            int total = list != null ? list.size() : 0;
            if (list != null) {
                for (DailyChallengeEntity ch : list) {
                    if (ch.completed) done++;
                }
            }
            tvProgressCount.setText(done + "/" + total);
            loadTrainingHistory();
        });
    }

    private void loadTrainingHistory() {
        viewModel.getRepository().getRecentChallenges(viewModel.getUserId(), list -> {
            if (!isAdded()) return;
            if (list == null || list.isEmpty()) {
                tvHistorySummary.setText("Complete today's daily challenges to build your training log.");
                return;
            }
            Map<String, int[]> byDate = new LinkedHashMap<>();
            for (DailyChallengeEntity ch : list) {
                int[] counts = byDate.computeIfAbsent(ch.dateKey, k -> new int[]{0, 0});
                counts[1]++;
                if (ch.completed) counts[0]++;
            }
            StringBuilder sb = new StringBuilder();
            int shown = 0;
            for (Map.Entry<String, int[]> entry : byDate.entrySet()) {
                if (shown > 0) sb.append("\n");
                sb.append(entry.getKey()).append(": ")
                        .append(entry.getValue()[0]).append("/").append(entry.getValue()[1])
                        .append(" challenges completed");
                shown++;
                if (shown >= 5) break;
            }
            tvHistorySummary.setText(sb.toString());
        });
    }
}
