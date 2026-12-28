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

import com.brainarena.app.database.entities.AchievementEntity;
import com.brainarena.app.utils.DateUtils;
import com.example.R;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AchievementAdapter extends RecyclerView.Adapter<AchievementAdapter.AchHolder> {
    private final List<AchievementEntity> catalog = new ArrayList<>();
    private final Map<String, Long> unlockedAtMap = new HashMap<>();

    public void submitData(List<AchievementEntity> all, Map<String, Long> unlockedMap) {
        catalog.clear();
        if (all != null) catalog.addAll(all);
        unlockedAtMap.clear();
        if (unlockedMap != null) unlockedAtMap.putAll(unlockedMap);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AchHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_achievement, parent, false);
        return new AchHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull AchHolder holder, int position) {
        AchievementEntity a = catalog.get(position);
        Context ctx = holder.itemView.getContext();
        Long unlockedAt = unlockedAtMap.get(a.achievementId);
        boolean unlocked = unlockedAt != null;

        holder.tvTitle.setText(a.title);
        holder.tvDesc.setText(a.description);

        if (unlocked) {
            holder.ivIcon.setImageResource(R.drawable.ic_badge_trophy);
            int gold = ContextCompat.getColor(ctx, R.color.status_success);
            ImageViewCompat.setImageTintList(holder.ivIcon, ColorStateList.valueOf(gold));
            holder.tvStatus.setTextColor(gold);
            holder.tvStatus.setText("Unlocked • +" + a.xpReward + " XP • " + DateUtils.formatDateTime(unlockedAt));
            holder.itemView.setAlpha(1.0f);
        } else {
            holder.ivIcon.setImageResource(R.drawable.ic_badge_lock);
            int muted = ContextCompat.getColor(ctx, R.color.text_secondary);
            ImageViewCompat.setImageTintList(holder.ivIcon, ColorStateList.valueOf(muted));
            holder.tvStatus.setTextColor(muted);
            holder.tvStatus.setText("Locked • Reward: +" + a.xpReward + " XP, +" + a.coinReward + " coins");
            holder.itemView.setAlpha(0.78f);
        }
    }

    @Override
    public int getItemCount() {
        return catalog.size();
    }

    static class AchHolder extends RecyclerView.ViewHolder {
        final ImageView ivIcon;
        final TextView tvTitle, tvDesc, tvStatus;

        AchHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_ach_icon);
            tvTitle = itemView.findViewById(R.id.tv_ach_title);
            tvDesc = itemView.findViewById(R.id.tv_ach_desc);
            tvStatus = itemView.findViewById(R.id.tv_ach_status);
        }
    }
}
