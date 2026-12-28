package com.brainarena.app.games.numbermaster;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Algorithmic puzzle generator for Number Master.
 * Generates verified sequences, missing-number puzzles, and multi-rule arithmetic/geometric patterns
 * while preventing recently repeated puzzle signatures.
 */
public class NumberPuzzleGenerator {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Set<String> recentSignatures = new LinkedHashSet<>();

    public static class Puzzle {
        public final String[] displayTokens; // e.g. ["4", "9", "?", "19", "24"]
        public final int answer;
        public final List<Integer> options; // 4 unique choices containing answer
        public final String ruleHint;
        public final String signature;

        public Puzzle(String[] displayTokens, int answer, List<Integer> options, String ruleHint, String signature) {
            this.displayTokens = displayTokens;
            this.answer = answer;
            this.options = options;
            this.ruleHint = ruleHint;
            this.signature = signature;
        }
    }

    public Puzzle nextPuzzle(int difficulty) {
        int diff = Math.max(1, Math.min(10, difficulty));
        for (int attempt = 0; attempt < 25; attempt++) {
            Puzzle candidate = generateByDifficulty(diff);
            if (isValid(candidate) && !recentSignatures.contains(candidate.signature)) {
                rememberSignature(candidate.signature);
                return candidate;
            }
        }
        Puzzle fallback = generateArithmeticPuzzle(diff, false);
        rememberSignature(fallback.signature);
        return fallback;
    }

    private void rememberSignature(String sig) {
        recentSignatures.add(sig);
        if (recentSignatures.size() > 30) {
            String first = recentSignatures.iterator().next();
            recentSignatures.remove(first);
        }
    }

    private Puzzle generateByDifficulty(int diff) {
        int typeRoll = RANDOM.nextInt(100);
        if (diff <= 2) {
            return generateArithmeticPuzzle(diff, RANDOM.nextBoolean());
        } else if (diff <= 4) {
            if (typeRoll < 45) return generateArithmeticPuzzle(diff, true);
            if (typeRoll < 80) return generateIncreasingStepPuzzle(diff);
            return generateGeometricPuzzle(diff);
        } else if (diff <= 7) {
            if (typeRoll < 30) return generateIncreasingStepPuzzle(diff);
            if (typeRoll < 60) return generateAlternatingPuzzle(diff);
            if (typeRoll < 85) return generateGeometricPuzzle(diff);
            return generateFibonacciStylePuzzle(diff);
        } else {
            if (typeRoll < 30) return generateAlternatingPuzzle(diff);
            if (typeRoll < 60) return generateSquaredDiffPuzzle(diff);
            if (typeRoll < 85) return generateFibonacciStylePuzzle(diff);
            return generateTwoStepEquationPuzzle(diff);
        }
    }

    private Puzzle generateArithmeticPuzzle(int diff, boolean missingMiddle) {
        int step = (RANDOM.nextBoolean() ? 1 : -1) * (2 + RANDOM.nextInt(3 + diff * 2));
        int start = step > 0 ? (2 + RANDOM.nextInt(18)) : (50 + RANDOM.nextInt(40));
        int[] seq = new int[5];
        for (int i = 0; i < 5; i++) {
            seq[i] = start + i * step;
        }
        int missingIdx = missingMiddle ? (1 + RANDOM.nextInt(3)) : 4;
        String hint = step > 0 ? "Constant addition sequence" : "Constant subtraction sequence";
        return buildPuzzleFromSeq(seq, missingIdx, hint, "ARITH:" + start + ":" + step + ":" + missingIdx);
    }

    private Puzzle generateIncreasingStepPuzzle(int diff) {
        int start = 2 + RANDOM.nextInt(12);
        int baseStep = 1 + RANDOM.nextInt(3 + diff);
        int delta = 1 + RANDOM.nextInt(2 + diff / 3);
        int[] seq = new int[5];
        seq[0] = start;
        for (int i = 1; i < 5; i++) {
            seq[i] = seq[i - 1] + baseStep + (i - 1) * delta;
        }
        int missingIdx = RANDOM.nextBoolean() ? 4 : (2 + RANDOM.nextInt(2));
        return buildPuzzleFromSeq(seq, missingIdx, "Growing difference pattern", "INC:" + start + ":" + baseStep + ":" + delta + ":" + missingIdx);
    }

    private Puzzle generateGeometricPuzzle(int diff) {
        int ratio = diff <= 4 ? 2 : (RANDOM.nextBoolean() ? 2 : 3);
        int start = 1 + RANDOM.nextInt(diff <= 4 ? 5 : 4);
        int[] seq = new int[5];
        seq[0] = start;
        for (int i = 1; i < 5; i++) {
            seq[i] = seq[i - 1] * ratio;
        }
        int missingIdx = RANDOM.nextBoolean() ? 4 : (2 + RANDOM.nextInt(2));
        return buildPuzzleFromSeq(seq, missingIdx, "Multiplicative sequence", "GEO:" + start + ":" + ratio + ":" + missingIdx);
    }

    private Puzzle generateAlternatingPuzzle(int diff) {
        int start = 3 + RANDOM.nextInt(15);
        int addA = 2 + RANDOM.nextInt(4 + diff);
        int subB = 1 + RANDOM.nextInt(3 + diff / 2);
        if (addA == subB) addA += 2;
        int[] seq = new int[5];
        seq[0] = start;
        for (int i = 1; i < 5; i++) {
            seq[i] = (i % 2 == 1) ? seq[i - 1] + addA : seq[i - 1] - subB;
        }
        int missingIdx = 3 + RANDOM.nextInt(2);
        return buildPuzzleFromSeq(seq, missingIdx, "Alternating two-step rule", "ALT:" + start + ":" + addA + ":" + subB + ":" + missingIdx);
    }

    private Puzzle generateFibonacciStylePuzzle(int diff) {
        int a = 1 + RANDOM.nextInt(4 + diff / 2);
        int b = 2 + RANDOM.nextInt(5 + diff / 2);
        int[] seq = new int[5];
        seq[0] = a;
        seq[1] = b;
        for (int i = 2; i < 5; i++) {
            seq[i] = seq[i - 1] + seq[i - 2];
        }
        int missingIdx = RANDOM.nextBoolean() ? 4 : 3;
        return buildPuzzleFromSeq(seq, missingIdx, "Sum of previous two terms", "FIB:" + a + ":" + b + ":" + missingIdx);
    }

    private Puzzle generateSquaredDiffPuzzle(int diff) {
        int offset = RANDOM.nextInt(6 + diff);
        int base = 1 + RANDOM.nextInt(4);
        int[] seq = new int[5];
        for (int i = 0; i < 5; i++) {
            int n = base + i;
            seq[i] = n * n + offset;
        }
        int missingIdx = 2 + RANDOM.nextInt(3);
        return buildPuzzleFromSeq(seq, missingIdx, "Square progression + offset", "SQR:" + base + ":" + offset + ":" + missingIdx);
    }

    private Puzzle generateTwoStepEquationPuzzle(int diff) {
        int start = 2 + RANDOM.nextInt(5);
        int mult = 2;
        int add = 1 + RANDOM.nextInt(3 + diff / 2);
        int[] seq = new int[5];
        seq[0] = start;
        for (int i = 1; i < 5; i++) {
            seq[i] = seq[i - 1] * mult + add;
        }
        return buildPuzzleFromSeq(seq, 4, "Double and shift pattern", "2STEP:" + start + ":" + add);
    }

    private Puzzle buildPuzzleFromSeq(int[] seq, int missingIdx, String hint, String signature) {
        String[] tokens = new String[seq.length];
        for (int i = 0; i < seq.length; i++) {
            tokens[i] = (i == missingIdx) ? "?" : String.valueOf(seq[i]);
        }
        int answer = seq[missingIdx];
        List<Integer> options = buildDistinctOptions(answer);
        return new Puzzle(tokens, answer, options, hint, signature);
    }

    private List<Integer> buildDistinctOptions(int answer) {
        Set<Integer> unique = new HashSet<>();
        unique.add(answer);
        int spread = Math.max(4, Math.abs(answer) / 4 + 3);
        int guard = 0;
        while (unique.size() < 4 && guard < 100) {
            guard++;
            int delta = 1 + RANDOM.nextInt(spread);
            int candidate = RANDOM.nextBoolean() ? answer + delta : answer - delta;
            if (candidate != answer) {
                unique.add(candidate);
            }
        }
        List<Integer> list = new ArrayList<>(unique);
        Collections.shuffle(list, RANDOM);
        return list;
    }

    public static boolean isValid(Puzzle puzzle) {
        if (puzzle == null || puzzle.options == null || puzzle.options.size() != 4) {
            return false;
        }
        Set<Integer> distinct = new HashSet<>(puzzle.options);
        return distinct.size() == 4 && distinct.contains(puzzle.answer);
    }
}
