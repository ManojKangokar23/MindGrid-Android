package com.brainarena.app.games.memorymatrix;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.R;

import java.util.HashSet;
import java.util.Set;

/**
 * Custom 2D Memory Matrix board supporting 3x3 through 6x6 grids.
 * Uses soft flat 2D rounded tiles with distinct geometric cues for accessibility.
 */
public class MemoryMatrixBoardView extends View {
    public interface OnCellTapListener {
        void onCellTapped(int cellIndex);
    }

    private int gridSize = 3;
    private boolean showPattern = false;
    private boolean inputEnabled = false;
    private final Set<Integer> targetCells = new HashSet<>();
    private final Set<Integer> correctCells = new HashSet<>();
    private final Set<Integer> wrongCells = new HashSet<>();
    private OnCellTapListener listener;

    private final Paint idlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint targetPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint correctPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wrongPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint missedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint symbolPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF cellRect = new RectF();
    private boolean revealMissed = false;

    public MemoryMatrixBoardView(Context context) {
        super(context);
        init(context);
    }

    public MemoryMatrixBoardView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public MemoryMatrixBoardView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        float dp = context.getResources().getDisplayMetrics().density;
        idlePaint.setColor(ContextCompat.getColor(context, R.color.tile_idle));
        idlePaint.setStyle(Paint.Style.FILL);

        borderPaint.setColor(ContextCompat.getColor(context, R.color.tile_border));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(1.5f * dp);

        targetPaint.setColor(ContextCompat.getColor(context, R.color.accent_primary));
        targetPaint.setStyle(Paint.Style.FILL);

        correctPaint.setColor(ContextCompat.getColor(context, R.color.status_success));
        correctPaint.setStyle(Paint.Style.FILL);

        wrongPaint.setColor(ContextCompat.getColor(context, R.color.status_error));
        wrongPaint.setStyle(Paint.Style.FILL);

        missedPaint.setColor(ContextCompat.getColor(context, R.color.status_warning));
        missedPaint.setStyle(Paint.Style.FILL);

        symbolPaint.setColor(ContextCompat.getColor(context, R.color.text_on_accent));
        symbolPaint.setStyle(Paint.Style.STROKE);
        symbolPaint.setStrokeWidth(2.6f * dp);
        symbolPaint.setStrokeCap(Paint.Cap.ROUND);
        symbolPaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setOnCellTapListener(OnCellTapListener listener) {
        this.listener = listener;
    }

    public void configureRound(int gridSize, Set<Integer> targets, boolean showPattern,
                               Set<Integer> correct, Set<Integer> wrong, boolean inputEnabled,
                               boolean revealMissed) {
        this.gridSize = Math.max(3, Math.min(6, gridSize));
        this.targetCells.clear();
        if (targets != null) this.targetCells.addAll(targets);
        this.correctCells.clear();
        if (correct != null) this.correctCells.addAll(correct);
        this.wrongCells.clear();
        if (wrong != null) this.wrongCells.addAll(wrong);
        this.showPattern = showPattern;
        this.inputEnabled = inputEnabled;
        this.revealMissed = revealMissed;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int h = MeasureSpec.getSize(heightMeasureSpec);
        int size = (h > 0) ? Math.min(w, h) : w;
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float dp = getResources().getDisplayMetrics().density;
        float gap = (gridSize >= 5 ? 7f : 10f) * dp;
        float boardSize = Math.min(w, h);
        float cellSize = (boardSize - gap * (gridSize + 1)) / gridSize;
        float radius = (gridSize >= 5 ? 10f : 14f) * dp;

        for (int row = 0; row < gridSize; row++) {
            for (int col = 0; col < gridSize; col++) {
                int idx = row * gridSize + col;
                float left = gap + col * (cellSize + gap);
                float top = gap + row * (cellSize + gap);
                cellRect.set(left, top, left + cellSize, top + cellSize);

                if (showPattern && targetCells.contains(idx)) {
                    canvas.drawRoundRect(cellRect, radius, radius, targetPaint);
                    canvas.drawCircle(cellRect.centerX(), cellRect.centerY(), cellSize * 0.16f, symbolPaint);
                } else if (correctCells.contains(idx)) {
                    canvas.drawRoundRect(cellRect, radius, radius, correctPaint);
                    float cx = cellRect.centerX();
                    float cy = cellRect.centerY();
                    float r = cellSize * 0.18f;
                    canvas.drawLine(cx - r, cy, cx - r * 0.2f, cy + r * 0.7f, symbolPaint);
                    canvas.drawLine(cx - r * 0.2f, cy + r * 0.7f, cx + r, cy - r * 0.6f, symbolPaint);
                } else if (wrongCells.contains(idx)) {
                    canvas.drawRoundRect(cellRect, radius, radius, wrongPaint);
                    float cx = cellRect.centerX();
                    float cy = cellRect.centerY();
                    float r = cellSize * 0.16f;
                    canvas.drawLine(cx - r, cy - r, cx + r, cy + r, symbolPaint);
                    canvas.drawLine(cx + r, cy - r, cx - r, cy + r, symbolPaint);
                } else if (revealMissed && targetCells.contains(idx)) {
                    canvas.drawRoundRect(cellRect, radius, radius, missedPaint);
                } else {
                    canvas.drawRoundRect(cellRect, radius, radius, idlePaint);
                    canvas.drawRoundRect(cellRect, radius, radius, borderPaint);
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!inputEnabled || event.getActionMasked() != MotionEvent.ACTION_DOWN) {
            return super.onTouchEvent(event);
        }
        float dp = getResources().getDisplayMetrics().density;
        float gap = (gridSize >= 5 ? 7f : 10f) * dp;
        float boardSize = Math.min(getWidth(), getHeight());
        float cellSize = (boardSize - gap * (gridSize + 1)) / gridSize;

        float x = event.getX();
        float y = event.getY();
        for (int row = 0; row < gridSize; row++) {
            for (int col = 0; col < gridSize; col++) {
                float left = gap + col * (cellSize + gap);
                float top = gap + row * (cellSize + gap);
                if (x >= left && x <= left + cellSize && y >= top && y <= top + cellSize) {
                    int idx = row * gridSize + col;
                    if (listener != null) {
                        listener.onCellTapped(idx);
                    }
                    return true;
                }
            }
        }
        return true;
    }
}
