package com.brainarena.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;

import java.util.List;

public class OnboardingAdapter extends RecyclerView.Adapter<OnboardingAdapter.SlideHolder> {
    public static class SlideItem {
        public final int imageRes;
        public final String title;
        public final String desc;

        public SlideItem(int imageRes, String title, String desc) {
            this.imageRes = imageRes;
            this.title = title;
            this.desc = desc;
        }
    }

    private final List<SlideItem> items;

    public OnboardingAdapter(List<SlideItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public SlideHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_onboarding_page, parent, false);
        return new SlideHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull SlideHolder holder, int position) {
        SlideItem item = items.get(position);
        holder.ivIllus.setImageResource(item.imageRes);
        holder.tvTitle.setText(item.title);
        holder.tvDesc.setText(item.desc);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class SlideHolder extends RecyclerView.ViewHolder {
        final ImageView ivIllus;
        final TextView tvTitle;
        final TextView tvDesc;

        SlideHolder(@NonNull View itemView) {
            super(itemView);
            ivIllus = itemView.findViewById(R.id.iv_onboarding_illus);
            tvTitle = itemView.findViewById(R.id.tv_onboarding_title);
            tvDesc = itemView.findViewById(R.id.tv_onboarding_desc);
        }
    }
}
