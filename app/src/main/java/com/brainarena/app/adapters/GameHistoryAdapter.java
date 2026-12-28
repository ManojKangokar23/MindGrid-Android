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

import com.brainarena.app.database.entities.GameSessionEntity;
import com.brainarena.app.models.GameType;
import com.brainarena.app.utils.DateUtils;
import com.example.R;

import java.util.ArrayList;
import java.util.List;

public class GameHistoryAdapter extends RecyclerView.Adapter<GameHistoryAdapter.HistoryHolder> {
    private final List<GameSessionEntity> items = new ArrayList<>();

    public void submitList(List<GameSessionEntity> sessions) {
        items.clear();
        if (sessions != null) items.addAll(sessions);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HistoryHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_game_history, parent, false);
        return new HistoryHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryHolder holder, int position) {
        GameSessionEntity s = items.get(position);
        Context ctx = holder.itemView.getContext();
        GameType gt = GameType.fromKey(s.gameType);

        holder.ivIcon.setImageResource(gt.getIconRes());
        int tint = ContextCompat.getColor(ctx, gt.getAccentColorRes());
        ImageViewCompat.setImageTintList(holder.ivIcon, ColorStateList.valueOf(tint));

        holder.tvTitle.setText(gt.getDisplayName() + " • Lv " + s.difficulty);
        String extra = s.reactionTimeMs > 0 && gt == GameType.REACTION_RUSH
                ? DateUtils.formatDateTime(s.playedAt) + " • " + s.reactionTimeMs + " ms"
                : DateUtils.formatDateTime(s.playedAt) + " • " + DateUtils.formatDuration(s.durationMs);
        holder.tvMeta.setText(extra);
        holder.tvScore.setText(String.valueOf(s.score));
        holder.tvAccuracy.setText(Math.round(s.accuracy) + "%");
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class HistoryHolder extends RecyclerView.ViewHolder {
        final ImageView ivIcon;
        final TextView tvTitle, tvMeta, tvScore, tvAccuracy;

        HistoryHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_history_icon);
            tvTitle = itemView.findViewById(R.id.tv_history_title);
            tvMeta = itemView.findViewById(R.id.tv_history_meta);
            tvScore = itemView.findViewById(R.id.tv_history_score);
            tvAccuracy = itemView.findViewById(R.id.tv_history_accuracy);
        }
    }
}
