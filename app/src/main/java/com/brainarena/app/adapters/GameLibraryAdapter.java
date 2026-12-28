package com.brainarena.app.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.brainarena.app.models.GameType;
import com.brainarena.app.utils.MotionHelper;
import com.example.R;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class GameLibraryAdapter extends RecyclerView.Adapter<GameLibraryAdapter.GameHolder> {
    public static class GameCardItem {
        public final GameType gameType;
        public final int currentDifficulty;
        public final int bestScore;
        public final double recentAccuracy;

        public GameCardItem(GameType gameType, int currentDifficulty, int bestScore, double recentAccuracy) {
            this.gameType = gameType;
            this.currentDifficulty = currentDifficulty;
            this.bestScore = bestScore;
            this.recentAccuracy = recentAccuracy;
        }
    }

    public interface OnGameActionListener {
        void onPlayClicked(GameType gameType);
        void onInfoClicked(GameType gameType);
    }

    private final List<GameCardItem> items = new ArrayList<>();
    private final OnGameActionListener listener;

    public GameLibraryAdapter(OnGameActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<GameCardItem> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public GameHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_game_card, parent, false);
        return new GameHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull GameHolder holder, int position) {
        GameCardItem item = items.get(position);
        Context ctx = holder.itemView.getContext();
        GameType gt = item.gameType;

        holder.ivIcon.setImageResource(gt.getIconRes());
        int tint = ContextCompat.getColor(ctx, gt.getAccentColorRes());
        ImageViewCompat.setImageTintList(holder.ivIcon, ColorStateList.valueOf(tint));

        holder.tvName.setText(gt.getDisplayName());
        holder.tvCategory.setText(gt.getCategory().getDisplayName());
        holder.tvDescription.setText(gt.getDescription());
        holder.tvDifficulty.setText("Lv " + item.currentDifficulty);

        String stats = item.bestScore > 0
                ? "Best: " + item.bestScore + " • Recent: " + Math.round(item.recentAccuracy) + "%"
                : "Not played yet • Ready at Lv " + item.currentDifficulty;
        holder.tvStats.setText(stats);

        MotionHelper.attachSoftPressFeedback(holder.btnPlay);
        holder.btnPlay.setOnClickListener(v -> listener.onPlayClicked(gt));
        holder.btnInfo.setOnClickListener(v -> listener.onInfoClicked(gt));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class GameHolder extends RecyclerView.ViewHolder {
        final ImageView ivIcon;
        final TextView tvName, tvCategory, tvDifficulty, tvDescription, tvStats;
        final MaterialButton btnPlay, btnInfo;

        GameHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_game_icon);
            tvName = itemView.findViewById(R.id.tv_game_name);
            tvCategory = itemView.findViewById(R.id.tv_game_category);
            tvDifficulty = itemView.findViewById(R.id.tv_difficulty_badge);
            tvDescription = itemView.findViewById(R.id.tv_game_description);
            tvStats = itemView.findViewById(R.id.tv_game_stats);
            btnPlay = itemView.findViewById(R.id.btn_game_play);
            btnInfo = itemView.findViewById(R.id.btn_game_info);
        }
    }
}
