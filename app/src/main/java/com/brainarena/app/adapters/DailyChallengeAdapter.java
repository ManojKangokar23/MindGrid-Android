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

import com.brainarena.app.database.entities.DailyChallengeEntity;
import com.brainarena.app.models.GameType;
import com.brainarena.app.utils.MotionHelper;
import com.example.R;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class DailyChallengeAdapter extends RecyclerView.Adapter<DailyChallengeAdapter.DailyHolder> {
    public interface OnChallengeClickListener {
        void onStartChallenge(DailyChallengeEntity challenge);
    }

    private final List<DailyChallengeEntity> items = new ArrayList<>();
    private final OnChallengeClickListener listener;

    public DailyChallengeAdapter(OnChallengeClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<DailyChallengeEntity> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DailyHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_daily_challenge, parent, false);
        return new DailyHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull DailyHolder holder, int position) {
        DailyChallengeEntity item = items.get(position);
        Context ctx = holder.itemView.getContext();
        GameType gt = GameType.fromKey(item.gameType);

        holder.ivIcon.setImageResource(item.completed ? R.drawable.ic_check_circle : gt.getIconRes());
        int tint = ContextCompat.getColor(ctx, item.completed ? R.color.status_success : gt.getAccentColorRes());
        ImageViewCompat.setImageTintList(holder.ivIcon, ColorStateList.valueOf(tint));

        holder.tvTitle.setText("Step " + item.slotOrder + ": " + gt.getDisplayName());
        holder.tvTarget.setText(item.completed
                ? "Completed • +" + item.xpBonus + " XP earned"
                : "Target: " + item.targetScore + " pts or " + item.targetAccuracy + "% • +" + item.xpBonus + " XP");

        holder.btnStart.setText(item.completed ? "Replay" : "Start");
        MotionHelper.attachSoftPressFeedback(holder.btnStart);
        holder.btnStart.setOnClickListener(v -> listener.onStartChallenge(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class DailyHolder extends RecyclerView.ViewHolder {
        final ImageView ivIcon;
        final TextView tvTitle, tvTarget;
        final MaterialButton btnStart;

        DailyHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_daily_icon);
            tvTitle = itemView.findViewById(R.id.tv_daily_title);
            tvTarget = itemView.findViewById(R.id.tv_daily_target);
            btnStart = itemView.findViewById(R.id.btn_daily_start);
        }
    }
}
