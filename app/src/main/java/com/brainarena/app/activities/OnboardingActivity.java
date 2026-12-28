package com.brainarena.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.brainarena.app.adapters.OnboardingAdapter;
import com.brainarena.app.utils.MotionHelper;
import com.brainarena.app.utils.SessionManager;
import com.example.R;
import com.google.android.material.button.MaterialButton;

import java.util.Arrays;
import java.util.List;

public class OnboardingActivity extends BaseActivity {
    private ViewPager2 viewPager;
    private LinearLayout dotsLayout;
    private MaterialButton btnNext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);
        applySystemBarInsets(findViewById(R.id.onboarding_root));

        viewPager = findViewById(R.id.vp_onboarding);
        dotsLayout = findViewById(R.id.layout_onboarding_dots);
        btnNext = findViewById(R.id.btn_onboarding_next);
        MaterialButton btnSkip = findViewById(R.id.btn_onboarding_skip);

        List<OnboardingAdapter.SlideItem> slides = Arrays.asList(
                new OnboardingAdapter.SlideItem(
                        R.drawable.illus_onboarding_1,
                        getString(R.string.onboarding_title_1),
                        getString(R.string.onboarding_desc_1)),
                new OnboardingAdapter.SlideItem(
                        R.drawable.illus_onboarding_2,
                        getString(R.string.onboarding_title_2),
                        getString(R.string.onboarding_desc_2)),
                new OnboardingAdapter.SlideItem(
                        R.drawable.illus_onboarding_3,
                        getString(R.string.onboarding_title_3),
                        getString(R.string.onboarding_desc_3))
        );

        viewPager.setAdapter(new OnboardingAdapter(slides));
        renderDots(0, slides.size());

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                renderDots(position, slides.size());
                btnNext.setText(position == slides.size() - 1
                        ? getString(R.string.onboarding_get_started)
                        : getString(R.string.onboarding_next));
            }
        });

        MotionHelper.attachSoftPressFeedback(btnNext);
        btnNext.setOnClickListener(v -> {
            int cur = viewPager.getCurrentItem();
            if (cur < slides.size() - 1) {
                viewPager.setCurrentItem(cur + 1, true);
            } else {
                completeOnboarding();
            }
        });

        btnSkip.setOnClickListener(v -> completeOnboarding());
    }

    private void renderDots(int activeIndex, int count) {
        dotsLayout.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        for (int i = 0; i < count; i++) {
            View dot = new View(this);
            int width = Math.round((i == activeIndex ? 22f : 8f) * dp);
            int height = Math.round(8f * dp);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(width, height);
            lp.setMargins(Math.round(4f * dp), 0, Math.round(4f * dp), 0);
            dot.setLayoutParams(lp);
            dot.setBackgroundResource(R.drawable.bg_pill_soft);
            dot.getBackground().setTint(ContextCompat.getColor(
                    this, i == activeIndex ? R.color.accent_primary : R.color.border_subtle));
            dotsLayout.addView(dot);
        }
    }

    private void completeOnboarding() {
        new SessionManager(this).setOnboardingCompleted(true);
        startActivitySoftly(new Intent(this, GuestEntryActivity.class));
        finish();
    }
}
