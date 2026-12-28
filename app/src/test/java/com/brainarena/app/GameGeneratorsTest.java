package com.brainarena.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.brainarena.app.games.focuschallenge.FocusRoundGenerator;
import com.brainarena.app.games.mathsprint.MathProblemGenerator;
import com.brainarena.app.games.memorymatrix.MemoryPatternGenerator;
import com.brainarena.app.games.numbermaster.NumberPuzzleGenerator;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GameGeneratorsTest {

    @Test
    public void memoryMatrixGenerator_producesUniqueTargetsWithinGridBounds() {
        for (int diff = 1; diff <= 10; diff++) {
            MemoryPatternGenerator.GridConfig cfg = MemoryPatternGenerator.configFor(diff, 2);
            assertTrue(cfg.gridSize >= 3 && cfg.gridSize <= 6);
            assertTrue(cfg.targetCount >= 3 && cfg.targetCount <= cfg.gridSize * cfg.gridSize);

            for (int i = 0; i < 15; i++) {
                List<Integer> targets = MemoryPatternGenerator.generateUniqueTargets(cfg.gridSize, cfg.targetCount);
                assertEquals(cfg.targetCount, targets.size());
                Set<Integer> unique = new HashSet<>(targets);
                assertEquals("Duplicate target cells found", targets.size(), unique.size());
                for (int idx : targets) {
                    assertTrue(idx >= 0 && idx < cfg.gridSize * cfg.gridSize);
                }
            }
        }
    }

    @Test
    public void numberPuzzleGenerator_producesValidOptionsAndAvoidsConsecutiveRepeats() {
        NumberPuzzleGenerator generator = new NumberPuzzleGenerator();
        String previousSignature = null;
        for (int diff = 1; diff <= 10; diff++) {
            for (int round = 0; round < 10; round++) {
                NumberPuzzleGenerator.Puzzle puzzle = generator.nextPuzzle(diff);
                assertNotNull(puzzle);
                assertTrue("Invalid puzzle options", NumberPuzzleGenerator.isValid(puzzle));
                assertEquals(5, puzzle.displayTokens.length);
                int qCount = 0;
                for (String token : puzzle.displayTokens) {
                    if ("?".equals(token)) qCount++;
                }
                assertEquals(1, qCount);
                if (previousSignature != null) {
                    assertFalse("Consecutive identical puzzle signature generated",
                            previousSignature.equals(puzzle.signature));
                }
                previousSignature = puzzle.signature;
            }
        }
    }

    @Test
    public void mathProblemGenerator_neverDividesByZeroAndAnswersMatchExpressions() {
        MathProblemGenerator.OperationFilter[] filters = MathProblemGenerator.OperationFilter.values();
        for (int diff = 1; diff <= 10; diff++) {
            for (MathProblemGenerator.OperationFilter filter : filters) {
                for (int i = 0; i < 15; i++) {
                    MathProblemGenerator.MathProblem problem = MathProblemGenerator.nextProblem(diff, filter);
                    assertNotNull(problem);
                    assertFalse("Division by zero detected in: " + problem.expression,
                            problem.expression.contains("÷ 0 "));
                    assertEquals(4, new HashSet<>(problem.options).size());
                    assertTrue(problem.options.contains(problem.answer));

                    int evaluated = evaluateExpression(problem.expression);
                    assertEquals("Mismatch for expression: " + problem.expression, evaluated, problem.answer);
                }
            }
        }
    }

    @Test
    public void focusRoundGenerator_includesShapeSymbolsAndValidOptions() {
        boolean sawShapeModeAtHighDifficulty = false;
        for (int diff = 1; diff <= 10; diff++) {
            for (int i = 0; i < 15; i++) {
                FocusRoundGenerator.FocusTrial trial = FocusRoundGenerator.nextTrial(diff);
                assertNotNull(trial.displayedWord);
                assertNotNull(trial.displayedInkAndShape);
                assertNotNull(trial.displayedInkAndShape.symbol);
                assertFalse(trial.displayedInkAndShape.symbol.isEmpty());
                assertTrue(trial.options.contains(trial.correctOption));
                assertEquals(trial.displayedInkAndShape, trial.correctOption);
                if (diff >= 4 && trial.mode == FocusRoundGenerator.TaskMode.MATCH_SYMBOL_SHAPE) {
                    sawShapeModeAtHighDifficulty = true;
                }
            }
        }
        assertTrue("Expected accessible shape-matching cue mode at higher difficulties",
                sawShapeModeAtHighDifficulty);
    }

    private int evaluateExpression(String expr) {
        String clean = expr.replace(" = ?", "").trim();
        String[] parts = clean.split("\\s+");
        int a = Integer.parseInt(parts[0]);
        String op = parts[1];
        int b = Integer.parseInt(parts[2]);
        switch (op) {
            case "+": return a + b;
            case "-": return a - b;
            case "×": return a * b;
            case "÷":
                assertTrue("Divisor must be non-zero", b != 0);
                assertEquals("Division must be exact integer", 0, a % b);
                return a / b;
            default:
                throw new IllegalArgumentException("Unknown operator: " + op);
        }
    }
}
