package com.brainarena.app.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.brainarena.app.activities.AboutActivity;
import com.brainarena.app.activities.AchievementsActivity;
import com.brainarena.app.activities.AssessmentActivity;
import com.brainarena.app.activities.GameHistoryActivity;
import com.brainarena.app.activities.LoginActivity;
import com.brainarena.app.activities.SettingsActivity;
import com.brainarena.app.database.entities.UserEntity;
import com.brainarena.app.repositories.UserRepository;
import com.brainarena.app.utils.AvatarHelper;
import com.brainarena.app.viewmodels.MainViewModel;
import com.example.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class ProfileFragment extends Fragment {
    private MainViewModel viewModel;
    private UserEntity currentUser;

    private TextView tvAvatar, tvName, tvUsername, tvBio;
    private TextView tvLevel, tvXp, tvCoins, tvBestStreak;
    private View cardUpgradeGuest;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MainViewModel.class);

        tvAvatar = view.findViewById(R.id.tv_profile_avatar);
        tvName = view.findViewById(R.id.tv_profile_name);
        tvUsername = view.findViewById(R.id.tv_profile_username);
        tvBio = view.findViewById(R.id.tv_profile_bio);
        tvLevel = view.findViewById(R.id.tv_profile_level);
        tvXp = view.findViewById(R.id.tv_profile_xp);
        tvCoins = view.findViewById(R.id.tv_profile_coins);
        tvBestStreak = view.findViewById(R.id.tv_profile_best_streak);
        cardUpgradeGuest = view.findViewById(R.id.card_upgrade_guest);

        view.findViewById(R.id.btn_profile_edit).setOnClickListener(v -> showEditProfileDialog());
        view.findViewById(R.id.btn_profile_upgrade_guest).setOnClickListener(v -> showUpgradeGuestDialog());

        view.findViewById(R.id.btn_profile_achievements).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AchievementsActivity.class)));
        view.findViewById(R.id.btn_profile_assessment).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AssessmentActivity.class)));
        view.findViewById(R.id.btn_profile_history).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), GameHistoryActivity.class)));
        view.findViewById(R.id.btn_profile_settings).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));
        view.findViewById(R.id.btn_profile_about).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AboutActivity.class)));

        view.findViewById(R.id.btn_profile_logout).setOnClickListener(v -> {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Log Out")
                    .setMessage("Your offline progress remains saved in this device's database. Switch or sign out now?")
                    .setPositiveButton("Log Out", (d, w) -> {
                        viewModel.getUserRepository().logout();
                        Intent intent = new Intent(requireContext(), LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        viewModel.observeUser().observe(getViewLifecycleOwner(), user -> {
            currentUser = user;
            if (user == null) return;
            AvatarHelper.bindAvatar(requireContext(), tvAvatar, user.displayName, user.avatarIndex);
            tvName.setText(user.displayName);
            tvUsername.setText(user.isGuest ? "Guest Mode (Local)" : "@" + user.username);
            tvBio.setText(user.bio != null && !user.bio.isEmpty() ? user.bio : "MindGrid Player");
            cardUpgradeGuest.setVisibility(user.isGuest ? View.VISIBLE : View.GONE);
        });

        viewModel.observeProgress().observe(getViewLifecycleOwner(), p -> {
            if (p == null) return;
            tvLevel.setText(String.valueOf(p.level));
            tvXp.setText(String.valueOf(p.totalXP));
            tvCoins.setText(String.valueOf(p.coins));
            tvBestStreak.setText(p.longestStreak + "d");
        });
    }

    private void showEditProfileDialog() {
        if (currentUser == null) return;
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20f * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);

        EditText etName = new EditText(requireContext());
        etName.setHint("Display Name");
        etName.setText(currentUser.displayName);
        box.addView(etName);

        EditText etBio = new EditText(requireContext());
        etBio.setHint("Short Bio");
        etBio.setText(currentUser.bio);
        box.addView(etBio);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Edit Profile")
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    String newName = etName.getText().toString();
                    String newBio = etBio.getText().toString();
                    int nextAvatar = (currentUser.avatarIndex + 1) % 6;
                    viewModel.getUserRepository().updateProfile(
                            currentUser.userId, newName, newBio, currentUser.avatarIndex,
                            (ok, msg) -> Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                    );
                })
                .setNeutralButton("Cycle Avatar", (d, w) -> {
                    int nextAvatar = (currentUser.avatarIndex + 1) % 6;
                    viewModel.getUserRepository().updateProfile(
                            currentUser.userId, currentUser.displayName, currentUser.bio, nextAvatar,
                            (ok, msg) -> Toast.makeText(requireContext(), "Avatar updated", Toast.LENGTH_SHORT).show()
                    );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showUpgradeGuestDialog() {
        if (currentUser == null) return;
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20f * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);

        EditText etUser = new EditText(requireContext());
        etUser.setHint("Choose Username");
        box.addView(etUser);

        EditText etDisplay = new EditText(requireContext());
        etDisplay.setHint("Display Name");
        etDisplay.setText(currentUser.displayName);
        box.addView(etDisplay);

        EditText etPass = new EditText(requireContext());
        etPass.setHint("Password (min 6 chars)");
        etPass.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        box.addView(etPass);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Upgrade Guest Profile")
                .setView(box)
                .setPositiveButton("Create Account", (d, w) ->
                        viewModel.getUserRepository().upgradeGuestToAccount(
                                currentUser.userId,
                                etUser.getText().toString(),
                                etDisplay.getText().toString(),
                                etPass.getText().toString(),
                                new UserRepository.AuthCallback() {
                                    @Override
                                    public void onSuccess(UserEntity user) {
                                        Toast.makeText(requireContext(), "Account upgraded!", Toast.LENGTH_SHORT).show();
                                    }

                                    @Override
                                    public void onError(String message) {
                                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                                    }
                                }))
                .setNegativeButton("Cancel", null)
                .show();
    }
}
