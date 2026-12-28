package com.brainarena.app.activities;

import android.content.Intent;
import android.os.Bundle;

import com.brainarena.app.database.entities.UserEntity;
import com.brainarena.app.repositories.UserRepository;
import com.brainarena.app.utils.MotionHelper;
import com.example.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class GuestEntryActivity extends BaseActivity {
    private TextInputEditText etNickname;
    private MaterialButton btnEnter;
    private UserRepository userRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_guest_entry);
        applySystemBarInsets(findViewById(R.id.guest_root));

        userRepository = new UserRepository(this);
        etNickname = findViewById(R.id.et_guest_nickname);
        btnEnter = findViewById(R.id.btn_guest_enter);

        MotionHelper.attachSoftPressFeedback(btnEnter);
        btnEnter.setOnClickListener(v -> {
            btnEnter.setEnabled(false);
            String nick = etNickname.getText() != null ? etNickname.getText().toString() : "";
            userRepository.continueAsGuest(nick, 1, new UserRepository.AuthCallback() {
                @Override
                public void onSuccess(UserEntity user) {
                    Intent intent = new Intent(GuestEntryActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivitySoftly(intent);
                }

                @Override
                public void onError(String message) {
                    btnEnter.setEnabled(true);
                }
            });
        });

        findViewById(R.id.btn_guest_to_login).setOnClickListener(v ->
                startActivitySoftly(new Intent(this, LoginActivity.class)));

        findViewById(R.id.btn_guest_to_register).setOnClickListener(v ->
                startActivitySoftly(new Intent(this, RegisterActivity.class)));
    }
}
