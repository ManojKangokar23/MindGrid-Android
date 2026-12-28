package com.brainarena.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import com.brainarena.app.database.entities.UserEntity;
import com.brainarena.app.repositories.UserRepository;
import com.brainarena.app.utils.MotionHelper;
import com.example.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends BaseActivity {
    private TextInputEditText etUsername, etPassword;
    private TextView tvError;
    private MaterialButton btnLogin;
    private UserRepository userRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        applySystemBarInsets(findViewById(R.id.login_root));

        userRepository = new UserRepository(this);
        etUsername = findViewById(R.id.et_login_username);
        etPassword = findViewById(R.id.et_login_password);
        tvError = findViewById(R.id.tv_login_error);
        btnLogin = findViewById(R.id.btn_login_submit);

        MotionHelper.attachSoftPressFeedback(btnLogin);
        btnLogin.setOnClickListener(v -> attemptLogin());

        findViewById(R.id.btn_login_go_register).setOnClickListener(v ->
                startActivitySoftly(new Intent(this, RegisterActivity.class)));

        findViewById(R.id.btn_login_go_guest).setOnClickListener(v ->
                startActivitySoftly(new Intent(this, GuestEntryActivity.class)));
    }

    private void attemptLogin() {
        tvError.setVisibility(View.GONE);
        String username = etUsername.getText() != null ? etUsername.getText().toString() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        btnLogin.setEnabled(false);
        userRepository.login(username, password, new UserRepository.AuthCallback() {
            @Override
            public void onSuccess(UserEntity user) {
                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivitySoftly(intent);
            }

            @Override
            public void onError(String message) {
                btnLogin.setEnabled(true);
                tvError.setText(message);
                tvError.setVisibility(View.VISIBLE);
            }
        });
    }
}
