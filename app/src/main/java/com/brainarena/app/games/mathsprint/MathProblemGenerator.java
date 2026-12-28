package com.brainarena.app.games.mathsprint;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Algorithmic arithmetic generator for Math Sprint.
 * Guarantees exact integer division and strictly prevents division by zero.
 */
public final class MathProblemGenerator {
    private static final SecureRandom RANDOM = new SecureRandom();

    public enum OperationFilter {
        MIXED,
        ADDITION,
        SUBTRACTION,
        MULTIPLICATION,
        DIVISION
    }

    public static class MathProblem {
        public final String expression;
        public final int answer;
        public final List<Integer> options;

        public MathProblem(String expression, int answer, List<Integer> options) {
            this.expression = expression;
            this.answer = answer;
            this.options = options;
        }
    }

    private MathProblemGenerator() {}

    public static MathProblem nextProblem(int difficulty, OperationFilter filter) {
        int diff = Math.max(1, Math.min(10, difficulty));
        OperationFilter chosen = filter;
        if (chosen == null || chosen == OperationFilter.MIXED) {
            int roll = RANDOM.nextInt(4);
            chosen = OperationFilter.values()[roll + 1];
        }

        int a, b, answer;
        String expr;
        switch (chosen) {
            case ADDITION: {
                int max = 12 + diff * 12;
                a = 2 + RANDOM.nextInt(max);
                b = 2 + RANDOM.nextInt(max);
                answer = a + b;
                expr = a + " + " + b + " = ?";
                break;
            }
            case SUBTRACTION: {
                int max = 15 + diff * 14;
                a = 8 + RANDOM.nextInt(max);
                b = 1 + RANDOM.nextInt(Math.max(2, a - 1));
                if (diff >= 7 && RANDOM.nextInt(100) < 30) {
                    // Allow occasional clean negative difference on high difficulty
                    b = 5 + RANDOM.nextInt(max);
                }
                answer = a - b;
                expr = a + " - " + b + " = ?";
                break;
            }
            case MULTIPLICATION: {
                int maxA = 4 + diff * 2;
                int maxB = 3 + diff + (diff >= 6 ? 4 : 0);
                a = 2 + RANDOM.nextInt(maxA);
                b = 2 + RANDOM.nextInt(maxB);
                answer = a * b;
                expr = a + " × " + b + " = ?";
                break;
            }
            case DIVISION:
            default: {
                int divisor = 2 + RANDOM.nextInt(4 + diff);
                int quotient = 2 + RANDOM.nextInt(5 + diff * 2);
                a = divisor * quotient;
                b = divisor; // strictly >= 2, never zero
                answer = quotient;
                expr = a + " ÷ " + b + " = ?";
                break;
            }
        }

        List<Integer> options = buildOptions(answer);
        return new MathProblem(expr, answer, options);
    }

    private static List<Integer> buildOptions(int answer) {
        Set<Integer> set = new HashSet<>();
        set.add(answer);
        int spread = Math.max(5, Math.abs(answer) / 3 + 4);
        int guard = 0;
        while (set.size() < 4 && guard < 100) {
            guard++;
            int delta = 1 + RANDOM.nextInt(spread);
            int candidate = RANDOM.nextBoolean() ? answer + delta : answer - delta;
            if (candidate != answer) {
                set.add(candidate);
            }
        }
        List<Integer> list = new ArrayList<>(set);
        Collections.shuffle(list, RANDOM);
        return list;
    }
}
