package com.brainarena.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.brainarena.app.utils.SoundFeedbackManager;
import com.example.R;

public abstract class BaseActivity extends AppCompatActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
    }

    protected void applySystemBarInsets(View rootView) {
        if (rootView == null) return;
        final int padLeft = rootView.getPaddingLeft();
        final int padTop = rootView.getPaddingTop();
        final int padRight = rootView.getPaddingRight();
        final int padBottom = rootView.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(padLeft + bars.left, padTop + bars.top, padRight + bars.right, padBottom + bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    protected void applyTopInsetsOnly(View view) {
        if (view == null) return;
        final int padTop = view.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), padTop + bars.top, v.getPaddingRight(), v.getPaddingBottom());
            return windowInsets;
        });
    }

    protected void startActivitySoftly(Intent intent) {
        startActivity(intent);
        overridePendingTransition(R.anim.fade_in_soft, R.anim.fade_out_soft);
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.fade_in_soft, R.anim.fade_out_soft);
    }

    @Override
    protected void onResume() {
        super.onResume();
        SoundFeedbackManager.getInstance(this).updateAmbientState();
    }
}
