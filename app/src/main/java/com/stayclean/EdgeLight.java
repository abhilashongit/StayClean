package com.stayclean;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.view.RoundedCorner;
import android.view.View;
import android.view.WindowInsets;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;

/**
 * Gold light that brushes slowly up both edges of the screen, meets at the top, and stays as a soft rim.
 */
final class EdgeLight extends View {
    private static final PathInterpolator BRUSH = new PathInterpolator(0.45f, 0.05f, 0.20f, 1f);
    private static final long SWEEP_MS = 3400, TOTAL_MS = 5000;
    // width in dp, strength: wide and faint outside, a thin bright thread inside
    private static final float[][] LAYERS = {
            {44, 0.035f}, {34, 0.05f}, {26, 0.07f}, {19, 0.10f}, {13, 0.14f}, {8, 0.24f}, {4.5f, 0.55f}, {2, 1f}};

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Matrix move = new Matrix();
    private final float d;
    private float ms = -1;

    EdgeLight(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        p.setStyle(Paint.Style.STROKE);
    }

    void brush() {
        if (!Glass.motion()) { ms = TOTAL_MS; invalidate(); return; }
        ValueAnimator v = ValueAnimator.ofFloat(0, TOTAL_MS);
        v.setDuration(TOTAL_MS);
        v.setInterpolator(new LinearInterpolator());
        v.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator x) { ms = (Float) x.getAnimatedValue(); invalidate(); }
        });
        v.start();
    }

    private float corner() {
        if (Build.VERSION.SDK_INT >= 31) {
            WindowInsets in = getRootWindowInsets();
            RoundedCorner rc = in == null ? null : in.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT);
            if (rc != null && rc.getRadius() > 0) return rc.getRadius();
        }
        return 30 * d;
    }

    @Override protected void onDraw(Canvas c) {
        if (ms < 0) return;
        float w = getWidth(), h = getHeight(), soft = h * 0.14f, tail = h * 0.42f;
        float k = BRUSH.getInterpolation(Math.min(1f, ms / SWEEP_MS));
        float head = h + soft - k * (h + soft * 2.2f);          // from below the screen to above it
        float settle = Math.max(0, Math.min(1, (ms - SWEEP_MS * 0.85f) / (TOTAL_MS - SWEEP_MS * 0.85f)));
        float overall = 1f - 0.58f * settle;

        LinearGradient g = new LinearGradient(0, 0, 0, soft + tail,
                new int[]{0x00F2C46D, 0xFFFFF0C9, 0xFFEDB65A, 0xC4D99A3E},
                new float[]{0f, soft / (soft + tail), 0.55f, 1f}, Shader.TileMode.CLAMP);
        move.setTranslate(0, head - soft);
        g.setLocalMatrix(move);
        p.setShader(g);
        float radius = corner();
        for (float[] layer : LAYERS) {
            float width = layer[0] * d;
            p.setStrokeWidth(width);
            p.setAlpha(Math.round(255 * layer[1] * overall));
            r.set(0, 0, w, h);
            r.inset(d, d);
            c.drawRoundRect(r, radius, radius, p);
        }
        p.setShader(null);
    }
}
