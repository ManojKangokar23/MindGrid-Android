package com.brainarena.app.games.focuschallenge;

import com.example.R;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Generates Stroop color-word & accessible shape-cue trials for Focus Challenge.
 * Every color stimulus is paired with a unique geometric shape glyph so gameplay
 * does not rely solely on color perception.
 */
public final class FocusRoundGenerator {
    private static final SecureRandom RANDOM = new SecureRandom();

    public enum CueItem {
        RED("RED", "●", R.color.stroop_red),
        BLUE("BLUE", "▲", R.color.stroop_blue),
        GREEN("GREEN", "■", R.color.stroop_green),
        AMBER("AMBER", "◆", R.color.stroop_amber),
        PURPLE("PURPLE", "★", R.color.stroop_purple);

        public final String label;
        public final String symbol;
        public final int colorRes;

        CueItem(String label, String symbol, int colorRes) {
            this.label = label;
            this.symbol = symbol;
            this.colorRes = colorRes;
        }
    }

    public enum TaskMode {
        MATCH_FONT_COLOR,
        MATCH_SYMBOL_SHAPE
    }

    public static class FocusTrial {
        public final CueItem displayedWord;
        public final CueItem displayedInkAndShape;
        public final CueItem distractorCue;
        public final TaskMode mode;
        public final CueItem correctOption;
        public final List<CueItem> options;

        public FocusTrial(CueItem displayedWord, CueItem displayedInkAndShape,
                          CueItem distractorCue, TaskMode mode,
                          CueItem correctOption, List<CueItem> options) {
            this.displayedWord = displayedWord;
            this.displayedInkAndShape = displayedInkAndShape;
            this.distractorCue = distractorCue;
            this.mode = mode;
            this.correctOption = correctOption;
            this.options = options;
        }
    }

    private FocusRoundGenerator() {}

    public static FocusTrial nextTrial(int difficulty) {
        int diff = Math.max(1, Math.min(10, difficulty));
        int poolSize = diff <= 3 ? 4 : 5;
        List<CueItem> pool = new ArrayList<>();
        for (int i = 0; i < poolSize; i++) {
            pool.add(CueItem.values()[i]);
        }

        CueItem wordCue = pool.get(RANDOM.nextInt(pool.size()));
        CueItem inkCue = pool.get(RANDOM.nextInt(pool.size()));
        // Force Stroop conflict on >= 75% of rounds (higher at higher difficulty)
        if (wordCue == inkCue && RANDOM.nextInt(100) < 85) {
            inkCue = pool.get((pool.indexOf(wordCue) + 1 + RANDOM.nextInt(pool.size() - 1)) % pool.size());
        }

        CueItem distractor = pool.get(RANDOM.nextInt(pool.size()));
        if (distractor == inkCue) {
            distractor = pool.get((pool.indexOf(inkCue) + 1) % pool.size());
        }

        // At difficulty >= 4, periodically ask to match the SHAPE symbol cue (accessible selective attention)
        TaskMode mode = (diff >= 4 && RANDOM.nextInt(100) < 35)
                ? TaskMode.MATCH_SYMBOL_SHAPE
                : TaskMode.MATCH_FONT_COLOR;

        List<CueItem> options = new ArrayList<>(pool);
        Collections.shuffle(options, RANDOM);
        return new FocusTrial(wordCue, inkCue, distractor, mode, inkCue, options);
    }
}
