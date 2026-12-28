package com.brainarena.app.utils;

import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ProgressBar;

import androidx.interpolator.view.animation.FastOutSlowInInterpolator;

/**
 * Provides calm, gentle, non-jarring 2D motion across BrainArena UI components.
 */
public final class MotionHelper {
    private static final FastOutSlowInInterpolator SOFT_EASE = new FastOutSlowInInterpolator();
    private static final DecelerateInterpolator DECEL = new DecelerateInterpolator();

    private MotionHelper() {}

    @SuppressLint("ClickableViewAccessibility")
    public static void attachSoftPressFeedback(View view) {
        if (view == null) return;
        view.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate()
                            .scaleX(0.975f)
                            .scaleY(0.975f)
                            .setDuration(140)
                            .setInterpolator(DECEL)
                            .start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate()
                            .scaleX(1.0f)
                            .scaleY(1.0f)
                            .setDuration(190)
                            .setInterpolator(SOFT_EASE)
                            .start();
                    break;
            }
            return false;
        });
    }

    public static void revealSoftly(View view, long delayMs) {
        if (view == null) return;
        view.setAlpha(0f);
        view.setTranslationY(18f);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delayMs)
                .setDuration(280)
                .setInterpolator(SOFT_EASE)
                .start();
    }

    public static void animateProgress(ProgressBar progressBar, int targetProgress) {
        if (progressBar == null) return;
        int current = progressBar.getProgress();
        ObjectAnimator animator = ObjectAnimator.ofInt(progressBar, "progress", current, targetProgress);
        animator.setDuration(350);
        animator.setInterpolator(SOFT_EASE);
        animator.start();
    }
}
