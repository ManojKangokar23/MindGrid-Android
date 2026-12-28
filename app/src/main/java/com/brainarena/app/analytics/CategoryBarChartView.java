package com.brainarena.app.analytics;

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

import java.util.ArrayList;
import java.util.List;

/**
 * Interactive 2D horizontal bar chart for Category Scores & Game Performance Comparisons.
 * Supports tapping rows to highlight and inspect exact metric percentage vs top scale.
 */
public class CategoryBarChartView extends View {
    public static class BarEntry {
        public final String label;
        public final float value;
        public final int color;

        public BarEntry(String label, float value, int color) {
            this.label = label;
            this.value = value;
            this.color = color;
        }
    }

    private final List<BarEntry> entries = new ArrayList<>();
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint highlightStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float maxScale = 100f;
    private int selectedIndex = -1;

    public CategoryBarChartView(Context context) {
        super(context);
        init(context);
    }

    public CategoryBarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public CategoryBarChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        float dp = context.getResources().getDisplayMetrics().density;
        trackPaint.setColor(ContextCompat.getColor(context, R.color.bg_elevated));
        trackPaint.setStyle(Paint.Style.FILL);

        highlightStrokePaint.setColor(ContextCompat.getColor(context, R.color.accent_primary));
        highlightStrokePaint.setStyle(Paint.Style.STROKE);
        highlightStrokePaint.setStrokeWidth(1.5f * dp);

        labelPaint.setColor(ContextCompat.getColor(context, R.color.text_primary));
        labelPaint.setTextSize(12f * dp);

        valuePaint.setColor(ContextCompat.getColor(context, R.color.text_secondary));
        valuePaint.setTextSize(12f * dp);
        valuePaint.setTextAlign(Paint.Align.RIGHT);
    }

    public void setEntries(List<BarEntry> items, float maxScale) {
        entries.clear();
        if (items != null) {
            entries.addAll(items);
        }
        this.maxScale = Math.max(1f, maxScale);
        this.selectedIndex = -1;
        invalidate();
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (entries.isEmpty() || getHeight() <= 0) return super.onTouchEvent(event);
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            float rowHeight = (float) getHeight() / entries.size();
            int idx = Math.max(0, Math.min(entries.size() - 1, (int) (event.getY() / rowHeight)));
            selectedIndex = (selectedIndex == idx) ? -1 : idx;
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
        if (w <= 0 || h <= 0 || entries.isEmpty()) return;

        float dp = getResources().getDisplayMetrics().density;
        float rowHeight = h / entries.size();
        float barHeight = 9f * dp;
        float radius = 5f * dp;

        for (int i = 0; i < entries.size(); i++) {
            BarEntry e = entries.get(i);
            float top = i * rowHeight + 4f * dp;
            boolean isSelected = (i == selectedIndex);
            labelPaint.setFakeBoldText(isSelected);
            valuePaint.setFakeBoldText(isSelected);
            canvas.drawText(e.label, 0f, top + 12f * dp, labelPaint);

            String valueLabel = isSelected
                    ? Math.round(e.value) + " (" + Math.round((e.value * 100f) / maxScale) + "% of peak)"
                    : String.valueOf(Math.round(e.value));
            canvas.drawText(valueLabel, w, top + 12f * dp, valuePaint);

            float barTop = top + 18f * dp;
            rect.set(0f, barTop, w, barTop + barHeight);
            canvas.drawRoundRect(rect, radius, radius, trackPaint);

            float ratio = Math.max(0f, Math.min(1f, e.value / maxScale));
            if (ratio > 0f) {
                barPaint.setColor(e.color);
                rect.set(0f, barTop, Math.max(barHeight, w * ratio), barTop + barHeight);
                canvas.drawRoundRect(rect, radius, radius, barPaint);
            }
            if (isSelected) {
                rect.set(0.5f * dp, barTop - 1f * dp, w - 0.5f * dp, barTop + barHeight + 1f * dp);
                canvas.drawRoundRect(rect, radius, radius, highlightStrokePaint);
            }
        }
    }
}
