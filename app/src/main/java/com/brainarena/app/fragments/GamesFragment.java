package com.brainarena.app.fragments;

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

import com.brainarena.app.adapters.GameLibraryAdapter;
import com.brainarena.app.ai.models.AdaptiveAnalysis;
import com.brainarena.app.ai.recommendations.RecommendationGenerator;
import com.brainarena.app.database.entities.AIRecommendationEntity;
import com.brainarena.app.database.entities.CognitiveScoreEntity;
import com.brainarena.app.database.entities.GameSessionEntity;
import com.brainarena.app.games.GameLauncher;
import com.brainarena.app.models.CognitiveCategory;
import com.brainarena.app.models.GameType;
import com.brainarena.app.viewmodels.MainViewModel;
import com.example.R;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

public class GamesFragment extends Fragment {
    private MainViewModel viewModel;
    private GameLibraryAdapter adapter;
    private TextView tvRecommendedBanner;
    private CognitiveCategory selectedFilter = null; // null = All

    private List<AIRecommendationEntity> recs = new ArrayList<>();
    private List<GameSessionEntity> sessions = new ArrayList<>();
    private List<CognitiveScoreEntity> scores = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_games, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);
        tvRecommendedBanner = view.findViewById(R.id.tv_games_recommended_banner);

        RecyclerView rv = view.findViewById(R.id.rv_game_library);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new GameLibraryAdapter(new GameLibraryAdapter.OnGameActionListener() {
            @Override
            public void onPlayClicked(GameType gameType) {
                startActivity(GameLauncher.createIntent(requireContext(), gameType, false));
            }

            @Override
            public void onInfoClicked(GameType gameType) {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(gameType.getDisplayName() + " • " + gameType.getCategory().getDisplayName())
                        .setMessage(gameType.getInstructions())
                        .setPositiveButton("Play Now", (d, w) ->
                                startActivity(GameLauncher.createIntent(requireContext(), gameType, false)))
                        .setNegativeButton("Close", null)
                        .show();
            }
        });
        rv.setAdapter(adapter);

        ChipGroup chips = view.findViewById(R.id.chip_group_categories);
        chips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chip_cat_memory) selectedFilter = CognitiveCategory.VISUAL_MEMORY;
            else if (id == R.id.chip_cat_logic) selectedFilter = CognitiveCategory.LOGICAL_REASONING;
            else if (id == R.id.chip_cat_reaction) selectedFilter = CognitiveCategory.REACTION_SPEED;
            else if (id == R.id.chip_cat_focus) selectedFilter = CognitiveCategory.CONCENTRATION;
            else if (id == R.id.chip_cat_math) selectedFilter = CognitiveCategory.NUMERICAL_ABILITY;
            else selectedFilter = null;
            refreshList();
        });

        viewModel.observeRecommendations().observe(getViewLifecycleOwner(), list -> {
            recs = list != null ? list : new ArrayList<>();
            refreshList();
        });
        viewModel.observeSessions().observe(getViewLifecycleOwner(), list -> {
            sessions = list != null ? list : new ArrayList<>();
            refreshList();
        });
        viewModel.observeCognitiveScores().observe(getViewLifecycleOwner(), list -> {
            scores = list != null ? list : new ArrayList<>();
            refreshList();
        });
    }

    private void refreshList() {
        AdaptiveAnalysis.OverallProfile profile = RecommendationGenerator.buildOverallProfile(scores, sessions, recs);
        tvRecommendedBanner.setText("Recommended: " + profile.recommendedGame.getDisplayName()
                + " • " + profile.headlineRecommendation);

        List<GameLibraryAdapter.GameCardItem> cardItems = new ArrayList<>();
        for (GameType gt : GameType.values()) {
            if (selectedFilter != null && gt.getCategory() != selectedFilter) {
                continue;
            }
            int diff = 2;
            for (AIRecommendationEntity r : recs) {
                if (gt.getKey().equals(r.gameType)) {
                    diff = r.recommendedDifficulty;
                    break;
                }
            }
            int bestScore = 0;
            double recentAccSum = 0;
            int count = 0;
            for (GameSessionEntity s : sessions) {
                if (gt.getKey().equals(s.gameType)) {
                    if (s.score > bestScore) bestScore = s.score;
                    if (count < 5) {
                        recentAccSum += s.accuracy;
                        count++;
                    }
                }
            }
            double recentAcc = count > 0 ? (recentAccSum / count) : 0.0;
            cardItems.add(new GameLibraryAdapter.GameCardItem(gt, diff, bestScore, recentAcc));
        }
        adapter.submitList(cardItems);
    }
}
