package com.brainarena.app.analytics;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Interactive 2D Canvas line & area trend chart backed by real database metrics.
 * Supports touch-to-inspect tooltips on data points.
 */
public class LineTrendChartView extends View {
    public static class Point {
        public final String label;
        public final float value;

        public Point(String label, float value) {
            this.label = label;
            this.value = value;
        }
    }

    private final List<Point> points = new ArrayList<>();
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tooltipBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tooltipTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();
    private final Path fillPath = new Path();
    private final RectF tooltipRect = new RectF();
    private float maxValue = 100f;
    private int selectedIndex = -1;

    public LineTrendChartView(Context context) {
        super(context);
        init(context);
    }

    public LineTrendChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public LineTrendChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        float dp = context.getResources().getDisplayMetrics().density;
        int primary = ContextCompat.getColor(context, R.color.accent_primary);
        int softFill = ContextCompat.getColor(context, R.color.accent_primary_soft);
        int secondary = ContextCompat.getColor(context, R.color.accent_secondary);
        int border = ContextCompat.getColor(context, R.color.border_subtle);
        int secondaryText = ContextCompat.getColor(context, R.color.text_secondary);

        linePaint.setColor(primary);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(3f * dp);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        fillPaint.setColor(softFill);
        fillPaint.setAlpha(140);
        fillPaint.setStyle(Paint.Style.FILL);

        dotPaint.setColor(secondary);
        dotPaint.setStyle(Paint.Style.FILL);

        haloPaint.setColor(primary);
        haloPaint.setAlpha(75);
        haloPaint.setStyle(Paint.Style.FILL);

        gridPaint.setColor(border);
        gridPaint.setStrokeWidth(1f * dp);

        textPaint.setColor(secondaryText);
        textPaint.setTextSize(11f * dp);
        textPaint.setTextAlign(Paint.Align.CENTER);

        tooltipBgPaint.setColor(ContextCompat.getColor(context, R.color.bg_elevated));
        tooltipBgPaint.setStyle(Paint.Style.FILL);

        tooltipTextPaint.setColor(ContextCompat.getColor(context, R.color.text_primary));
        tooltipTextPaint.setTextSize(11.5f * dp);
        tooltipTextPaint.setFakeBoldText(true);
        tooltipTextPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(List<Point> newPoints, float maxScale) {
        points.clear();
        if (newPoints != null) {
            points.addAll(newPoints);
        }
        this.maxValue = Math.max(1f, maxScale);
        this.selectedIndex = -1;
        invalidate();
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (points.isEmpty()) return super.onTouchEvent(event);
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            int nearest = findNearestPointIndex(event.getX());
            if (nearest != selectedIndex) {
                selectedIndex = nearest;
                invalidate();
            }
            if (action == MotionEvent.ACTION_DOWN) {
                performClick();
            }
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private int findNearestPointIndex(float touchX) {
        float w = getWidth();
        float dp = getResources().getDisplayMetrics().density;
        float padLeft = 18f * dp;
        float padRight = 18f * dp;
        float chartW = Math.max(1f, w - padLeft - padRight);
        int n = points.size();
        if (n <= 1) return 0;
        int bestIdx = 0;
        float bestDist = Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            float x = padLeft + (chartW * i / (n - 1f));
            float dist = Math.abs(touchX - x);
            if (dist < bestDist) {
                bestDist = dist;
                bestIdx = i;
            }
        }
        return bestIdx;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float dp = getResources().getDisplayMetrics().density;
        float padLeft = 18f * dp;
        float padRight = 18f * dp;
        float padTop = 24f * dp;
        float padBottom = 26f * dp;

        float chartW = Math.max(1f, w - padLeft - padRight);
        float chartH = Math.max(1f, h - padTop - padBottom);

        for (int i = 0; i <= 3; i++) {
            float y = padTop + (chartH * i / 3f);
            canvas.drawLine(padLeft, y, w - padRight, y, gridPaint);
        }

        if (points.isEmpty()) {
            canvas.drawText("Play sessions to populate trend chart", w / 2f, padTop + chartH / 2f, textPaint);
            return;
        }

        linePath.reset();
        fillPath.reset();

        int n = points.size();
        for (int i = 0; i < n; i++) {
            float x = (n == 1) ? padLeft + chartW / 2f : padLeft + (chartW * i / (n - 1f));
            float norm = Math.max(0f, Math.min(1f, points.get(i).value / maxValue));
            float y = padTop + chartH * (1f - norm);

            if (i == 0) {
                linePath.moveTo(x, y);
                fillPath.moveTo(x, padTop + chartH);
                fillPath.lineTo(x, y);
            } else {
                linePath.lineTo(x, y);
                fillPath.lineTo(x, y);
            }
        }
        float lastX = (n == 1) ? padLeft + chartW / 2f : padLeft + chartW;
        fillPath.lineTo(lastX, padTop + chartH);
        fillPath.close();

        if (n > 1) {
            canvas.drawPath(fillPath, fillPaint);
            canvas.drawPath(linePath, linePaint);
        }

        int labelStep = Math.max(1, n / 6);
        float selectedX = 0f;
        float selectedY = 0f;
        for (int i = 0; i < n; i++) {
            float x = (n == 1) ? padLeft + chartW / 2f : padLeft + (chartW * i / (n - 1f));
            float norm = Math.max(0f, Math.min(1f, points.get(i).value / maxValue));
            float y = padTop + chartH * (1f - norm);
            if (i == selectedIndex) {
                selectedX = x;
                selectedY = y;
                canvas.drawCircle(x, y, 10f * dp, haloPaint);
                canvas.drawCircle(x, y, 5.5f * dp, dotPaint);
            } else {
                canvas.drawCircle(x, y, 4.0f * dp, dotPaint);
            }
            if (i % labelStep == 0 || i == n - 1) {
                canvas.drawText(points.get(i).label, x, h - 6f * dp, textPaint);
            }
        }

        if (selectedIndex >= 0 && selectedIndex < n) {
            Point p = points.get(selectedIndex);
            String tip = p.label + ": " + Math.round(p.value);
            float textWidth = tooltipTextPaint.measureText(tip);
            float boxW = textWidth + 18f * dp;
            float boxH = 22f * dp;
            float cx = Math.max(padLeft + boxW / 2f, Math.min(w - padRight - boxW / 2f, selectedX));
            float top = Math.max(2f * dp, selectedY - boxH - 10f * dp);
            tooltipRect.set(cx - boxW / 2f, top, cx + boxW / 2f, top + boxH);
            canvas.drawRoundRect(tooltipRect, 8f * dp, 8f * dp, tooltipBgPaint);
            canvas.drawRoundRect(tooltipRect, 8f * dp, 8f * dp, gridPaint);
            canvas.drawText(tip, cx, top + 15f * dp, tooltipTextPaint);
        }
    }
}
