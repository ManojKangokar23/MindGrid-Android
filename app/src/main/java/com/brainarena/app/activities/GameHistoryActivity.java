package com.brainarena.app.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.brainarena.app.adapters.GameHistoryAdapter;
import com.brainarena.app.database.entities.GameSessionEntity;
import com.brainarena.app.models.GameType;
import com.brainarena.app.utils.DateUtils;
import com.brainarena.app.viewmodels.MainViewModel;
import com.example.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class GameHistoryActivity extends BaseActivity {
    public enum SortMode {
        NEWEST("Sort: Newest"),
        HIGHEST_SCORE("Sort: Top Score"),
        BEST_ACCURACY("Sort: Accuracy");

        public final String label;

        SortMode(String label) {
            this.label = label;
        }
    }

    private GameHistoryAdapter adapter;
    private View emptyView;
    private RecyclerView recyclerView;
    private TextView tvSummary;
    private MaterialButton btnSort;

    private List<GameSessionEntity> allSessions = new ArrayList<>();
    private String selectedGameFilter = null;
    private int rangeDays = -1; // -1=All Time, 0=Today, 7=7d, 30=30d
    private SortMode sortMode = SortMode.NEWEST;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game_history);
        applySystemBarInsets(findViewById(R.id.history_root));

        emptyView = findViewById(R.id.layout_history_empty);
        recyclerView = findViewById(R.id.rv_game_history);
        tvSummary = findViewById(R.id.tv_history_summary);
        btnSort = findViewById(R.id.btn_history_sort);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new GameHistoryAdapter();
        recyclerView.setAdapter(adapter);

        findViewById(R.id.btn_history_back).setOnClickListener(v -> finish());

        btnSort.setOnClickListener(v -> {
            SortMode[] values = SortMode.values();
            sortMode = values[(sortMode.ordinal() + 1) % values.length];
            btnSort.setText(sortMode.label);
            applyFilter();
        });

        ChipGroup gameChips = findViewById(R.id.chip_group_history_filter);
        gameChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chip_hist_memory) selectedGameFilter = GameType.MEMORY_MATRIX.getKey();
            else if (id == R.id.chip_hist_number) selectedGameFilter = GameType.NUMBER_MASTER.getKey();
            else if (id == R.id.chip_hist_reaction) selectedGameFilter = GameType.REACTION_RUSH.getKey();
            else if (id == R.id.chip_hist_focus) selectedGameFilter = GameType.FOCUS_CHALLENGE.getKey();
            else if (id == R.id.chip_hist_math) selectedGameFilter = GameType.MATH_SPRINT.getKey();
            else selectedGameFilter = null;
            applyFilter();
        });

        ChipGroup rangeChips = findViewById(R.id.chip_group_history_range);
        rangeChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chip_range_today) rangeDays = 0;
            else if (id == R.id.chip_range_7d) rangeDays = 7;
            else if (id == R.id.chip_range_30d) rangeDays = 30;
            else rangeDays = -1;
            applyFilter();
        });

        MainViewModel viewModel = new ViewModelProvider(this).get(MainViewModel.class);
        viewModel.observeSessions().observe(this, list -> {
            allSessions = list != null ? list : new ArrayList<>();
            applyFilter();
        });
    }

    private void applyFilter() {
        String todayKey = DateUtils.todayKey();
        long cutoffMillis = rangeDays > 0 ? System.currentTimeMillis() - (rangeDays * 86_400_000L) : 0L;

        List<GameSessionEntity> filtered = new ArrayList<>();
        for (GameSessionEntity s : allSessions) {
            if (selectedGameFilter != null && !selectedGameFilter.equals(s.gameType)) {
                continue;
            }
            if (rangeDays == 0 && !todayKey.equals(DateUtils.dateKeyForMillis(s.playedAt))) {
                continue;
            }
            if (rangeDays > 0 && s.playedAt < cutoffMillis) {
                continue;
            }
            filtered.add(s);
        }

        Comparator<GameSessionEntity> comparator;
        switch (sortMode) {
            case HIGHEST_SCORE:
                comparator = (a, b) -> Integer.compare(b.score, a.score);
                break;
            case BEST_ACCURACY:
                comparator = (a, b) -> Double.compare(b.accuracy, a.accuracy);
                break;
            case NEWEST:
            default:
                comparator = (a, b) -> Long.compare(b.playedAt, a.playedAt);
                break;
        }
        Collections.sort(filtered, comparator);

        double accSum = 0.0;
        for (GameSessionEntity s : filtered) {
            accSum += s.accuracy;
        }
        String avgText = filtered.isEmpty() ? "0%" : Math.round(accSum / filtered.size()) + "%";
        tvSummary.setText(filtered.size() + " session" + (filtered.size() == 1 ? "" : "s") + " • Avg Accuracy " + avgText);

        adapter.submitList(filtered);
        boolean isEmpty = filtered.isEmpty();
        emptyView.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }
}
