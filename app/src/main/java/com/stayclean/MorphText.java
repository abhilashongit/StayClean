package com.stayclean;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;

/** One line that turns into another: letters lift away on a Bezier curve while the new ones settle in. */
final class MorphText extends View {
    private static final PathInterpolator CURVE = new PathInterpolator(0.65f, 0f, 0.20f, 1f);
    private static final int BEFORE = Glass.TEXT, AFTER = 0xFFFFE9C2;
    private static final float SPREAD = 0.30f, LENGTH = 0.45f, OFFSET = 0.24f;

    private final CharSequence before, after;
    private final TextPaint paint = new TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private StaticLayout a, b;
    private float t;

    MorphText(Context c, String before, String after) {
        super(c);
        this.before = before;
        this.after = after;
        d = c.getResources().getDisplayMetrics().density;
        paint.setTextSize(27 * c.getResources().getDisplayMetrics().scaledDensity);
        try { paint.setTypeface(c.getResources().getFont(R.font.inter_semibold)); } catch (Throwable ignored) {}
        setContentDescription(before);
    }

    private StaticLayout lay(CharSequence s, int width) {
        return StaticLayout.Builder.obtain(s, 0, s.length(), paint, width)
                .setAlignment(Layout.Alignment.ALIGN_CENTER).setLineSpacing(0, 1.16f)
                .setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED).build();
    }

    @Override protected void onMeasure(int w, int h) {
        int width = Math.max(1, MeasureSpec.getSize(w));
        a = lay(before, width);
        b = lay(after, width);
        setMeasuredDimension(width, Math.max(a.getHeight(), b.getHeight()) + Math.round(24 * d));
    }

    void morph() {
        setContentDescription(after);
        announceForAccessibility(after);
        if (!Glass.motion()) { t = 1; invalidate(); return; }
        ValueAnimator v = ValueAnimator.ofFloat(0f, 1f);
        v.setDuration(1600);
        v.setInterpolator(new LinearInterpolator());
        v.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator x) { t = (Float) x.getAnimatedValue(); invalidate(); }
        });
        v.start();
    }

    @Override protected void onDraw(Canvas c) {
        if (a == null) return;
        if (t < 1) letters(c, a, before, true);
        if (t > 0) letters(c, b, after, false);
    }

    /** Both lines sit on the bottom edge, so the words stay right above the slider. */
    private void letters(Canvas c, StaticLayout l, CharSequence s, boolean leaving) {
        float top = getHeight() - l.getHeight() - 12 * d;
        int n = s.length();
        for (int i = 0; i < n; i++) {
            float local = (t - (leaving ? 0 : OFFSET) - SPREAD * i / Math.max(1, n)) / LENGTH;
            float k = CURVE.getInterpolation(Math.max(0, Math.min(1, local)));
            float alpha = leaving ? 1 - k : k;
            if (alpha <= 0.01f || s.charAt(i) == ' ' || s.charAt(i) == '\n') continue;
            int line = l.getLineForOffset(i);
            float x = l.getPrimaryHorizontal(i);
            float y = top + l.getLineBaseline(line) + (leaving ? -14 * d * k : 18 * d * (1 - k));
            paint.setColor(leaving ? BEFORE : AFTER);
            paint.setAlpha(Math.round(255 * alpha));
            c.drawText(s, i, i + 1, x, y, paint);
        }
    }
}
