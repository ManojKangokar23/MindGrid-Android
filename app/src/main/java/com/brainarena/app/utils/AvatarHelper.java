package com.brainarena.app.utils;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.R;

public final class AvatarHelper {
    private static final int[] AVATAR_COLORS = {
            R.color.accent_primary,
            R.color.accent_secondary,
            R.color.status_success,
            R.color.status_warning,
            R.color.game_math_tint,
            R.color.stroop_purple
    };

    private AvatarHelper() {}

    public static void bindAvatar(Context context, TextView avatarView, String displayName, int avatarIndex) {
        if (avatarView == null) return;
        int colorRes = AVATAR_COLORS[Math.abs(avatarIndex) % AVATAR_COLORS.length];
        int color = ContextCompat.getColor(context, colorRes);

        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(color);
        avatarView.setBackground(circle);

        String initials = "BA";
        if (displayName != null && !displayName.trim().isEmpty()) {
            String[] parts = displayName.trim().split("\\s+");
            if (parts.length >= 2) {
                initials = ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
            } else {
                String p = parts[0];
                initials = p.substring(0, Math.min(2, p.length())).toUpperCase();
            }
        }
        avatarView.setText(initials);
    }
}
