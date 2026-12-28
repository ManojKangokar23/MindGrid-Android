package com.brainarena.app.games.reactionrush;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.R;

/**
 * Custom 2D reaction target pad.
 * Captures monotonic SystemClock.elapsedRealtime() directly inside ACTION_DOWN
 * before any visual transition so animations never distort reaction timing.
 */
public class ReactionPadView extends View {
    public enum PadState {
        IDLE,
        WAITING,
        READY,
        ROUND_RESULT,
        FALSE_START
    }

    public interface OnPadTouchListener {
        void onPadPressed(long monotonicDownMillis);
    }

    private PadState state = PadState.IDLE;
    private String headline = "Tap to Begin";
    private String subtext = "Round 1 of 5";
    private OnPadTouchListener touchListener;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint headlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subtextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF cardRect = new RectF();

    public ReactionPadView(Context context) {
        super(context);
        init(context);
    }

    public ReactionPadView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ReactionPadView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        float dp = context.getResources().getDisplayMetrics().density;
        fillPaint.setStyle(Paint.Style.FILL);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(2f * dp);

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(4f * dp);

        headlinePaint.setTextAlign(Paint.Align.CENTER);
        headlinePaint.setTextSize(26f * dp);
        headlinePaint.setFakeBoldText(true);

        subtextPaint.setTextAlign(Paint.Align.CENTER);
        subtextPaint.setTextSize(15f * dp);
    }

    public void setOnPadTouchListener(OnPadTouchListener listener) {
        this.touchListener = listener;
    }

    public void setPadState(PadState state, String headline, String subtext) {
        this.state = state;
        this.headline = headline != null ? headline : "";
        this.subtext = subtext != null ? subtext : "";
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float dp = getResources().getDisplayMetrics().density;
        Context ctx = getContext();

        int bgColor;
        int strokeColor;
        int titleColor;
        int descColor;

        switch (state) {
            case WAITING:
                bgColor = ContextCompat.getColor(ctx, R.color.accent_primary_soft);
                strokeColor = ContextCompat.getColor(ctx, R.color.accent_primary);
                titleColor = ContextCompat.getColor(ctx, R.color.text_primary);
                descColor = ContextCompat.getColor(ctx, R.color.text_secondary);
                break;
            case READY:
                bgColor = ContextCompat.getColor(ctx, R.color.status_success);
                strokeColor = ContextCompat.getColor(ctx, R.color.status_success);
                titleColor = ContextCompat.getColor(ctx, R.color.text_on_accent);
                descColor = ContextCompat.getColor(ctx, R.color.text_on_accent);
                break;
            case FALSE_START:
                bgColor = ContextCompat.getColor(ctx, R.color.status_warning_soft);
                strokeColor = ContextCompat.getColor(ctx, R.color.status_warning);
                titleColor = ContextCompat.getColor(ctx, R.color.status_warning);
                descColor = ContextCompat.getColor(ctx, R.color.text_primary);
                break;
            case ROUND_RESULT:
                bgColor = ContextCompat.getColor(ctx, R.color.accent_secondary_soft);
                strokeColor = ContextCompat.getColor(ctx, R.color.accent_secondary);
                titleColor = ContextCompat.getColor(ctx, R.color.accent_secondary);
                descColor = ContextCompat.getColor(ctx, R.color.text_primary);
                break;
            case IDLE:
            default:
                bgColor = ContextCompat.getColor(ctx, R.color.bg_card);
                strokeColor = ContextCompat.getColor(ctx, R.color.border_subtle);
                titleColor = ContextCompat.getColor(ctx, R.color.text_primary);
                descColor = ContextCompat.getColor(ctx, R.color.text_secondary);
                break;
        }

        float pad = 4f * dp;
        cardRect.set(pad, pad, w - pad, h - pad);
        fillPaint.setColor(bgColor);
        borderPaint.setColor(strokeColor);
        canvas.drawRoundRect(cardRect, 28f * dp, 28f * dp, fillPaint);
        canvas.drawRoundRect(cardRect, 28f * dp, 28f * dp, borderPaint);

        // Clean 2D target ring cue above text
        float cx = w / 2f;
        float cy = h * 0.35f;
        ringPaint.setColor(state == PadState.READY ? titleColor : strokeColor);
        canvas.drawCircle(cx, cy, 34f * dp, ringPaint);
        if (state == PadState.READY) {
            Paint inner = new Paint(Paint.ANTI_ALIAS_FLAG);
            inner.setColor(titleColor);
            canvas.drawCircle(cx, cy, 16f * dp, inner);
        }

        headlinePaint.setColor(titleColor);
        subtextPaint.setColor(descColor);
        canvas.drawText(headline, cx, h * 0.62f, headlinePaint);
        canvas.drawText(subtext, cx, h * 0.72f, subtextPaint);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            long downTime = SystemClock.elapsedRealtime();
            if (touchListener != null) {
                touchListener.onPadPressed(downTime);
            }
            return true;
        }
        return super.onTouchEvent(event);
    }
}
