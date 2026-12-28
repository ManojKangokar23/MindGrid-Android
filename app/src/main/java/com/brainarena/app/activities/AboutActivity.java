package com.brainarena.app.activities;

import android.os.Bundle;
import android.widget.TextView;

import com.example.BuildConfig;
import com.example.R;

public class AboutActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
        applySystemBarInsets(findViewById(R.id.about_root));

        findViewById(R.id.btn_about_back).setOnClickListener(v -> finish());
        TextView tvVer = findViewById(R.id.tv_about_version);
        tvVer.setText("Version " + BuildConfig.VERSION_NAME + " • Offline MCA Project");
    }
}
