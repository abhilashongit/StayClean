package com.stayclean;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

/** A switch whose knob swells into a clear lens while it crosses the track, then settles solid. */
final class GlassSwitch extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private boolean on;
    private float at;       // 0 off .. 1 on
    private float swell;    // 0 solid .. 1 lens

    GlassSwitch(Context c, boolean on) {
        super(c);
        this.on = on;
        at = on ? 1 : 0;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(Glass.dp(getContext(), 58), Glass.dp(getContext(), 36)); }

    boolean isOn() { return on; }

    void setOn(boolean next, boolean animate) {
        if (next == on) return;
        on = next;
        if (!animate || !Glass.motion()) { at = on ? 1 : 0; swell = 0; invalidate(); return; }
        final float from = at, to = on ? 1 : 0;
        ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(420);
        a.setInterpolator(Glass.EASE);
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator v) {
                float f = (Float) v.getAnimatedValue();
                at = from + (to - from) * f;
                swell = (float) Math.sin(Math.PI * Math.min(1f, f));
                invalidate();
            }
        });
        a.start();
    }

    @Override protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        float w = getWidth(), h = getHeight(), inset = 4 * d;
        r.set(d, inset, w - d, h - inset);
        float rad = r.height() / 2;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(mix(0x26FFFFFF, Glass.AMBER, at));
        c.drawRoundRect(r, rad, rad, p);

        float kw = 30 * d, kh = r.height() - 4 * d;
        float cx = r.left + 2 * d + kw / 2 + at * (r.width() - 4 * d - kw);
        float cy = h / 2;
        float gw = kw * (1 + 0.28f * swell), gh = kh * (1 + 0.5f * swell);
        RectF k = new RectF(cx - gw / 2, cy - gh / 2, cx + gw / 2, cy + gh / 2);
        float kr = gh / 2;
        p.setShader(new LinearGradient(0, k.top, 0, k.bottom,
                mix(0xFFFFFFFF, 0x55FFFFFF, swell), mix(0xFFE4E6EA, 0x14FFFFFF, swell), Shader.TileMode.CLAMP));
        c.drawRoundRect(k, kr, kr, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(d);
        p.setColor(mix(0x00FFFFFF, 0xB0FFFFFF, swell));
        c.drawRoundRect(k, kr, kr, p);
    }

    private static int mix(int a, int b, float f) {
        int out = 0;
        for (int s = 0; s <= 24; s += 8) {
            int x = (a >>> s) & 0xFF, y = (b >>> s) & 0xFF;
            out |= (Math.round(x + (y - x) * f) & 0xFF) << s;
        }
        return out;
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i) {
        super.onInitializeAccessibilityNodeInfo(i);
        i.setClassName("android.widget.Switch");
        i.setCheckable(true);
        i.setChecked(on);
    }
}
