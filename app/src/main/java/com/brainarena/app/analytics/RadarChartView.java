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

/**
 * Interactive 2D pentagon radar chart displaying the 5 cognitive categories (0..100).
 * Supports tapping vertices to inspect domain breakdown.
 */
public class RadarChartView extends View {
    private final float[] values = new float[]{0f, 0f, 0f, 0f, 0f};
    private final String[] labels = new String[]{"Memory", "Logic", "Speed", "Focus", "Math"};

    private final Paint webPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tooltipBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tooltipTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path webPath = new Path();
    private final Path dataPath = new Path();
    private final RectF tooltipRect = new RectF();
    private int selectedIndex = -1;

    public RadarChartView(Context context) {
        super(context);
        init(context);
    }

    public RadarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public RadarChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        float dp = context.getResources().getDisplayMetrics().density;
        int primary = ContextCompat.getColor(context, R.color.accent_primary);
        webPaint.setColor(ContextCompat.getColor(context, R.color.border_subtle));
        webPaint.setStyle(Paint.Style.STROKE);
        webPaint.setStrokeWidth(1.2f * dp);

        fillPaint.setColor(primary);
        fillPaint.setAlpha(60);
        fillPaint.setStyle(Paint.Style.FILL);

        strokePaint.setColor(primary);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(2.5f * dp);

        dotPaint.setColor(ContextCompat.getColor(context, R.color.accent_secondary));
        dotPaint.setStyle(Paint.Style.FILL);

        haloPaint.setColor(primary);
        haloPaint.setAlpha(80);
        haloPaint.setStyle(Paint.Style.FILL);

        labelPaint.setColor(ContextCompat.getColor(context, R.color.text_primary));
        labelPaint.setTextSize(11.5f * dp);
        labelPaint.setTextAlign(Paint.Align.CENTER);

        tooltipBgPaint.setColor(ContextCompat.getColor(context, R.color.bg_elevated));
        tooltipBgPaint.setStyle(Paint.Style.FILL);

        tooltipTextPaint.setColor(ContextCompat.getColor(context, R.color.text_primary));
        tooltipTextPaint.setTextSize(11.5f * dp);
        tooltipTextPaint.setFakeBoldText(true);
        tooltipTextPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setScores(int memory, int logic, int speed, int focus, int math) {
        values[0] = clamp(memory);
        values[1] = clamp(logic);
        values[2] = clamp(speed);
        values[3] = clamp(focus);
        values[4] = clamp(math);
        selectedIndex = -1;
        invalidate();
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    private float clamp(int v) {
        return Math.max(0f, Math.min(100f, v));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return super.onTouchEvent(event);
            float dp = getResources().getDisplayMetrics().density;
            float cx = w / 2f;
            float cy = h / 2f + 4f * dp;
            float radius = Math.min(w, h) * 0.34f;

            int bestIdx = -1;
            float bestDist = Float.MAX_VALUE;
            for (int i = 0; i < 5; i++) {
                double angle = -Math.PI / 2.0 + (2.0 * Math.PI * i / 5);
                float r = radius * 0.72f;
                float vx = cx + (float) (r * Math.cos(angle));
                float vy = cy + (float) (r * Math.sin(angle));
                float d = (float) Math.hypot(event.getX() - vx, event.getY() - vy);
                if (d < bestDist) {
                    bestDist = d;
                    bestIdx = i;
                }
            }
            selectedIndex = (selectedIndex == bestIdx) ? -1 : bestIdx;
            invalidate();
            performClick();
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float dp = getResources().getDisplayMetrics().density;
        float cx = w / 2f;
        float cy = h / 2f + 4f * dp;
        float radius = Math.min(w, h) * 0.34f;
        int sides = 5;

        for (int ring = 1; ring <= 4; ring++) {
            float r = radius * (ring / 4f);
            webPath.reset();
            for (int i = 0; i < sides; i++) {
                double angle = -Math.PI / 2.0 + (2.0 * Math.PI * i / sides);
                float x = cx + (float) (r * Math.cos(angle));
                float y = cy + (float) (r * Math.sin(angle));
                if (i == 0) webPath.moveTo(x, y);
                else webPath.lineTo(x, y);
            }
            webPath.close();
            canvas.drawPath(webPath, webPaint);
        }

        for (int i = 0; i < sides; i++) {
            double angle = -Math.PI / 2.0 + (2.0 * Math.PI * i / sides);
            float ex = cx + (float) (radius * Math.cos(angle));
            float ey = cy + (float) (radius * Math.sin(angle));
            canvas.drawLine(cx, cy, ex, ey, webPaint);

            float lx = cx + (float) ((radius + 20f * dp) * Math.cos(angle));
            float ly = cy + (float) ((radius + 16f * dp) * Math.sin(angle)) + 4f * dp;
            labelPaint.setFakeBoldText(i == selectedIndex);
            canvas.drawText(labels[i] + " " + Math.round(values[i]), lx, ly, labelPaint);
        }

        dataPath.reset();
        for (int i = 0; i < sides; i++) {
            double angle = -Math.PI / 2.0 + (2.0 * Math.PI * i / sides);
            float r = radius * Math.max(0.06f, values[i] / 100f);
            float x = cx + (float) (r * Math.cos(angle));
            float y = cy + (float) (r * Math.sin(angle));
            if (i == 0) dataPath.moveTo(x, y);
            else dataPath.lineTo(x, y);
        }
        dataPath.close();
        canvas.drawPath(dataPath, fillPaint);
        canvas.drawPath(dataPath, strokePaint);

        for (int i = 0; i < sides; i++) {
            double angle = -Math.PI / 2.0 + (2.0 * Math.PI * i / sides);
            float r = radius * Math.max(0.06f, values[i] / 100f);
            float x = cx + (float) (r * Math.cos(angle));
            float y = cy + (float) (r * Math.sin(angle));
            if (i == selectedIndex) {
                canvas.drawCircle(x, y, 10f * dp, haloPaint);
                canvas.drawCircle(x, y, 5.5f * dp, dotPaint);
            } else {
                canvas.drawCircle(x, y, 4.5f * dp, dotPaint);
            }
        }

        if (selectedIndex >= 0 && selectedIndex < sides) {
            String tip = labels[selectedIndex] + ": " + Math.round(values[selectedIndex]) + " / 100";
            float boxW = tooltipTextPaint.measureText(tip) + 20f * dp;
            float boxH = 22f * dp;
            tooltipRect.set(cx - boxW / 2f, cy - boxH / 2f, cx + boxW / 2f, cy + boxH / 2f);
            canvas.drawRoundRect(tooltipRect, 9f * dp, 9f * dp, tooltipBgPaint);
            canvas.drawRoundRect(tooltipRect, 9f * dp, 9f * dp, webPaint);
            canvas.drawText(tip, cx, cy + 4f * dp, tooltipTextPaint);
        }
    }
}
