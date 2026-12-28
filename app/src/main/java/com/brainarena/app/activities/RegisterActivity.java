package com.brainarena.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.brainarena.app.database.entities.UserEntity;
import com.brainarena.app.repositories.UserRepository;
import com.brainarena.app.utils.AvatarHelper;
import com.brainarena.app.utils.MotionHelper;
import com.example.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class RegisterActivity extends BaseActivity {
    private TextInputEditText etDisplayName, etUsername, etPassword, etConfirm;
    private TextView tvError;
    private MaterialButton btnSubmit;
    private LinearLayout avatarsLayout;
    private int selectedAvatar = 0;
    private UserRepository userRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        applySystemBarInsets(findViewById(R.id.register_root));

        userRepository = new UserRepository(this);
        etDisplayName = findViewById(R.id.et_reg_display_name);
        etUsername = findViewById(R.id.et_reg_username);
        etPassword = findViewById(R.id.et_reg_password);
        etConfirm = findViewById(R.id.et_reg_confirm_password);
        tvError = findViewById(R.id.tv_reg_error);
        btnSubmit = findViewById(R.id.btn_reg_submit);
        avatarsLayout = findViewById(R.id.layout_register_avatars);

        renderAvatarChoices();
        MotionHelper.attachSoftPressFeedback(btnSubmit);
        btnSubmit.setOnClickListener(v -> attemptRegister());
        findViewById(R.id.btn_reg_go_login).setOnClickListener(v -> finish());
    }

    private void renderAvatarChoices() {
        avatarsLayout.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        int size = Math.round(48f * dp);
        for (int i = 0; i < 6; i++) {
            final int index = i;
            TextView tv = new TextView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(Math.round(5f * dp), 0, Math.round(5f * dp), 0);
            tv.setLayoutParams(lp);
            tv.setGravity(Gravity.CENTER);
            tv.setTextColor(ContextCompat.getColor(this, R.color.text_on_accent));
            tv.setTextSize(14f);
            AvatarHelper.bindAvatar(this, tv, "B" + (i + 1), i);
            tv.setAlpha(i == selectedAvatar ? 1.0f : 0.45f);
            tv.setScaleX(i == selectedAvatar ? 1.08f : 0.94f);
            tv.setScaleY(i == selectedAvatar ? 1.08f : 0.94f);
            tv.setOnClickListener(v -> {
                selectedAvatar = index;
                renderAvatarChoices();
            });
            avatarsLayout.addView(tv);
        }
    }

    private void attemptRegister() {
        tvError.setVisibility(View.GONE);
        String displayName = etDisplayName.getText() != null ? etDisplayName.getText().toString() : "";
        String username = etUsername.getText() != null ? etUsername.getText().toString() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";
        String confirm = etConfirm.getText() != null ? etConfirm.getText().toString() : "";

        if (!password.equals(confirm)) {
            tvError.setText(R.string.error_password_mismatch);
            tvError.setVisibility(View.VISIBLE);
            return;
        }

        btnSubmit.setEnabled(false);
        userRepository.register(username, displayName, password, selectedAvatar, new UserRepository.AuthCallback() {
            @Override
            public void onSuccess(UserEntity user) {
                Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivitySoftly(intent);
            }

            @Override
            public void onError(String message) {
                btnSubmit.setEnabled(true);
                tvError.setText(message);
                tvError.setVisibility(View.VISIBLE);
            }
        });
    }
}
