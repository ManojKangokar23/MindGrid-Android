package com.brainarena.app.activities;

import android.os.Bundle;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.brainarena.app.adapters.AchievementAdapter;
import com.brainarena.app.database.entities.AchievementEntity;
import com.brainarena.app.database.entities.UserAchievementEntity;
import com.brainarena.app.viewmodels.MainViewModel;
import com.example.R;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AchievementsActivity extends BaseActivity {
    private AchievementAdapter adapter;
    private TextView tvCountPill;
    private List<AchievementEntity> catalog = new ArrayList<>();
    private Map<String, Long> unlockedMap = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_achievements);
        applySystemBarInsets(findViewById(R.id.achievements_root));

        tvCountPill = findViewById(R.id.tv_ach_count_pill);
        RecyclerView rv = findViewById(R.id.rv_achievements);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AchievementAdapter();
        rv.setAdapter(adapter);

        findViewById(R.id.btn_ach_back).setOnClickListener(v -> finish());

        MainViewModel viewModel = new ViewModelProvider(this).get(MainViewModel.class);
        viewModel.observeAchievementCatalog().observe(this, list -> {
            catalog = list != null ? list : new ArrayList<>();
            render();
        });
        viewModel.observeUnlockedAchievements().observe(this, list -> {
            unlockedMap.clear();
            if (list != null) {
                for (UserAchievementEntity u : list) {
                    unlockedMap.put(u.achievementId, u.unlockedAt);
                }
            }
            render();
        });
    }

    private void render() {
        adapter.submitData(catalog, unlockedMap);
        tvCountPill.setText(unlockedMap.size() + " / " + catalog.size());
    }
}
