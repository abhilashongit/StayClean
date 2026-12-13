package com.stayclean;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/**
 * For things worth doing on purpose: drag the glass thumb to the end. Let go early and it springs home.
 * The thumb is a lens, so the words under it grow as it passes over them.
 */
final class SlideConfirm extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), words = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF track = new RectF();
    private final Path lens = new Path();
    private final Glass.Pane pane;
    private final String label;
    private final Runnable done;
    private float x, grab;
    private boolean dragging, fired;
    private ValueAnimator back;

    SlideConfirm(Context c, String label, Runnable done) {
        super(c);
        this.label = label;
        this.done = done;
        pane = new Glass.Pane(c, 40);
        words.setColor(Glass.MUTED);
        words.setTextAlign(Paint.Align.CENTER);
        words.setTextSize(15 * c.getResources().getDisplayMetrics().scaledDensity);
        try { words.setTypeface(c.getResources().getFont(R.font.inter_medium)); } catch (Throwable ignored) {}
        setContentDescription(label);
        setFocusable(true);
    }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), Glass.dp(getContext(), 60));
    }

    private float thumb() { return getHeight() - Glass.dp(getContext(), 8); }
    private float travel() { return Math.max(1, getWidth() - thumb() - Glass.dp(getContext(), 8)); }
    float progress() { return Math.min(1f, x / travel()); }

    @Override protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        float h = getHeight(), size = thumb(), pad = 4 * d;
        pane.setBounds(0, 0, getWidth(), getHeight());
        pane.draw(c);
        float ty = h / 2 - (words.ascent() + words.descent()) / 2, tx = getWidth() / 2f + size / 4;
        words.setAlpha(Math.round(255 * Math.max(0.15f, 1 - progress() * 1.1f)));
        c.drawText(label, tx, ty, words);

        float cx = pad + x + size / 2, cy = h / 2;
        float swell = dragging ? 1.08f : 1f, rad = size / 2 * swell;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, cy - rad, 0, cy + rad,
                dragging ? 0x66FFFFFF : 0xFFFFFFFF, dragging ? 0x26FFFFFF : 0xFFD6D9DF, Shader.TileMode.CLAMP));
        if (dragging) {
            lens.reset();
            lens.addCircle(cx, cy, rad, Path.Direction.CW);
            c.save();
            c.clipPath(lens);
            c.drawColor(Glass.BG);
            c.scale(1.3f, 1.3f, cx, cy);                  // the words, magnified through the glass
            words.setAlpha(255);
            c.drawText(label, tx, ty, words);
            c.restore();
        }
        c.drawCircle(cx, cy, rad, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f * d);
        p.setColor(0xC0FFFFFF);
        c.drawCircle(cx, cy, rad - d / 2, p);
        p.setStrokeWidth(2.2f * d);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(dragging ? Glass.TEXT : 0xFF14161A);
        float a = 4.5f * d;
        c.drawLine(cx - a / 2, cy - a, cx + a / 2, cy, p);
        c.drawLine(cx + a / 2, cy, cx - a / 2, cy + a, p);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float pad = Glass.dp(getContext(), 4);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (fired || e.getX() > pad + x + thumb() * 1.3f) return false;
                if (back != null) back.cancel();
                dragging = true;
                grab = e.getX() - x;
                getParent().requestDisallowInterceptTouchEvent(true);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging) return false;
                x = Math.max(0, Math.min(travel(), e.getX() - grab));
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (!dragging) return false;
                dragging = false;
                if (e.getActionMasked() == MotionEvent.ACTION_UP && progress() >= 0.92f) fire();
                else springBack();
                invalidate();
                return true;
            default:
                return false;
        }
    }

    private void fire() {
        fired = true;
        x = travel();
        try { performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); } catch (Throwable ignored) {}
        done.run();
    }

    /** Send the thumb home so it can be tried again. */
    void reset() { fired = false; springBack(); }

    private void springBack() {
        back = ValueAnimator.ofFloat(x, 0);
        back.setDuration(380);
        back.setInterpolator(Glass.EASE);
        back.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) { x = (Float) a.getAnimatedValue(); invalidate(); }
        });
        back.start();
    }

    /** For screen readers and tests: the whole gesture in one action. */
    @Override public boolean performClick() {
        super.performClick();
        android.view.accessibility.AccessibilityManager m =
                (android.view.accessibility.AccessibilityManager) getContext().getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (m != null && m.isTouchExplorationEnabled() && !fired) fire();
        return true;
    }
}
