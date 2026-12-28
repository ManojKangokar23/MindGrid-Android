package com.brainarena.app.games;

import android.content.Context;
import android.content.Intent;

import com.brainarena.app.games.focuschallenge.FocusChallengeActivity;
import com.brainarena.app.games.mathsprint.MathSprintActivity;
import com.brainarena.app.games.memorymatrix.MemoryMatrixActivity;
import com.brainarena.app.games.numbermaster.NumberMasterActivity;
import com.brainarena.app.games.reactionrush.ReactionRushActivity;
import com.brainarena.app.models.GameType;

public final class GameLauncher {
    public static final String EXTRA_IS_DAILY = "extra_is_daily";
    public static final String EXTRA_IS_ASSESSMENT = "extra_is_assessment";
    public static final String EXTRA_DIFFICULTY = "extra_difficulty";

    private GameLauncher() {}

    public static Intent createIntent(Context context, GameType type, boolean isDaily) {
        Class<?> target;
        switch (type) {
            case NUMBER_MASTER: target = NumberMasterActivity.class; break;
            case REACTION_RUSH: target = ReactionRushActivity.class; break;
            case FOCUS_CHALLENGE: target = FocusChallengeActivity.class; break;
            case MATH_SPRINT: target = MathSprintActivity.class; break;
            case MEMORY_MATRIX:
            default: target = MemoryMatrixActivity.class; break;
        }
        Intent intent = new Intent(context, target);
        intent.putExtra(EXTRA_IS_DAILY, isDaily);
        return intent;
    }
}
