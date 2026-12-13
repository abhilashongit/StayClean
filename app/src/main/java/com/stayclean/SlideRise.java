package com.stayclean;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.MotionEvent;
import android.view.View;

/**
 * A heavy white knob in a dark pill. It holds back while you push, ticks harder the further you go,
 * then gives way all at once.
 */
final class SlideRise extends View {
    private static final float STIFFNESS = 320f, DAMPING = 27f;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), words = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path pill = new Path();
    private final Matrix slide = new Matrix();
    private final String label;
    private final Runnable through;
    private final float d;
    private final boolean motion;
    private final Vibrator buzz;

    private float finger, at, speed, grab;
    private boolean dragging, fired;
    private int notch;
    private long frame;
    private LinearGradient shine;

    SlideRise(Context c, String label, Runnable through) {
        super(c);
        this.label = label;
        this.through = through;
        d = c.getResources().getDisplayMetrics().density;
        motion = Glass.motion();
        buzz = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
        words.setTextAlign(Paint.Align.CENTER);
        words.setTextSize(18 * c.getResources().getDisplayMetrics().scaledDensity);
        try { words.setTypeface(c.getResources().getFont(R.font.inter_medium)); } catch (Throwable ignored) {}
        setContentDescription(label);
        setFocusable(true);
        setClickable(true);
    }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), Math.round(78 * d));
    }

    private float pad() { return 5 * d; }
    private float knob() { return getHeight() - 2 * pad(); }
    private float travel() { return Math.max(1, getWidth() - knob() - 2 * pad()); }
    boolean isThrough() { return fired; }

    /** One step of a weighted spring, so the knob has mass instead of sticking to the finger. */
    private void step() {
        long now = SystemClock.uptimeMillis();
        float dt = frame == 0 ? 0.016f : Math.min(0.032f, (now - frame) / 1000f);
        frame = now;
        float target = fired ? 1f : dragging ? Resist.knob(finger) : 0f;
        if (!motion) { at = target; return; }
        speed += ((target - at) * STIFFNESS - speed * DAMPING) * dt;
        at += speed * dt;
        if (at < -0.012f) { at = -0.012f; speed = -speed * 0.3f; }
        if (at > 1f) { at = 1f; speed = 0; }
    }

    @Override protected void onDraw(Canvas c) {
        step();
        float w = getWidth(), h = getHeight(), size = knob(), rad = h / 2;
        float strain = fired ? 1f : Math.max(0, Math.min(1, dragging ? finger / Resist.BREAK : at / Resist.HELD));
        float left = pad() + at * travel(), cx = left + size / 2, cy = h / 2;

        // the track, warming to gold behind the knob
        r.set(0, 0, w, h);
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(0xFF1F2023);
        c.drawRoundRect(r, rad, rad, p);
        pill.reset();
        pill.addRoundRect(r, rad, rad, Path.Direction.CW);       // nothing glows past the pill
        if (strain > 0.01f) {
            r.set(0, 0, Math.min(w, left + size + pad()), h);
            p.setShader(new LinearGradient(0, 0, r.right, 0, 0x00E9B45C,
                    Glass.alpha(0xFFE9B45C, 0.48f * strain), Shader.TileMode.CLAMP));
            c.drawRoundRect(r, rad, rad, p);
            p.setShader(null);
        }

        // the words, with a light passing along them
        float tx = (size + pad() + w) / 2f, ty = cy - (words.ascent() + words.descent()) / 2;
        float half = words.measureText(label) / 2;
        if (shine == null) shine = new LinearGradient(0, 0, 90 * d, 0,
                new int[]{0xFF707277, 0xFFF4F5F6, 0xFF707277}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
        float phase = motion ? (SystemClock.uptimeMillis() % 2600) / 2600f : 0.2f;
        slide.setTranslate(tx - half - 90 * d + phase * (half * 2 + 180 * d), 0);
        shine.setLocalMatrix(slide);
        words.setShader(shine);
        words.setAlpha(Math.round(255 * Math.max(0f, 1 - strain * 1.5f)));
        c.drawText(label, tx, ty, words);

        // the knob: it flattens a little while it holds back
        float held = dragging && !fired ? Math.max(0, finger - at) : 0;
        float rx = size / 2 * (1 - 0.16f * held), ry = size / 2 * (1 + 0.04f * held);
        if (strain > 0.01f) {
            float glow = size * (0.62f + 0.34f * strain);
            c.save();
            c.clipPath(pill);
            p.setShader(new RadialGradient(cx, cy, glow, new int[]{Glass.alpha(0xFFFFCF73, 0.55f * strain), 0x00FFCF73},
                    new float[]{0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, glow, p);
            c.restore();
        }
        r.set(cx - rx, cy - ry, cx + rx, cy + ry);
        p.setShader(new RadialGradient(cx, cy, size / 2, new int[]{0xFFFFFFFF, 0xFFFFFFFF, 0xFFE4E5E8},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        c.drawOval(r, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.4f * d);
        p.setColor(0xFFFFFFFF);
        r.inset(1.2f * d, 1.2f * d);
        c.drawOval(r, p);

        p.setStrokeWidth(3.4f * d);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(0xFF161719);
        float a = 8 * d;
        c.drawLine(cx - a * 0.45f, cy - a, cx + a * 0.55f, cy, p);
        c.drawLine(cx + a * 0.55f, cy, cx - a * 0.45f, cy + a, p);
        p.setStrokeCap(Paint.Cap.BUTT);

        if (motion && getVisibility() == VISIBLE && getAlpha() > 0) postInvalidateOnAnimation();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (fired || e.getX() > pad() + at * travel() + knob() * 1.5f) return false;
                dragging = true;
                grab = e.getX();
                finger = 0;
                notch = 0;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                pulse(34, 210);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging || fired) return dragging;
                finger = Math.max(0, Math.min(1, (e.getX() - grab) / travel()));
                int now = Resist.step(finger);
                if (now > notch) pulse(14 + now, Resist.strength(finger));
                notch = now;
                if (finger >= Resist.BREAK) giveWay();
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (!dragging) return false;
                dragging = false;
                if (!fired && finger > 0.08f) pulse(22, 100);
                finger = 0;
                invalidate();
                return true;
            default:
                return false;
        }
    }

    private void giveWay() {
        if (fired) return;
        fired = true;
        play(VibrationEffect.createWaveform(new long[]{0, 55, 70, 110}, new int[]{0, 255, 0, 255}, -1));
        through.run();
    }

    private void pulse(long ms, int strength) {
        int amp = buzz != null && buzz.hasAmplitudeControl() ? Math.max(1, Math.min(255, strength)) : VibrationEffect.DEFAULT_AMPLITUDE;
        play(VibrationEffect.createOneShot(ms, amp));
    }

    @SuppressWarnings("deprecation")
    private void play(VibrationEffect effect) {
        if (buzz == null || !buzz.hasVibrator()) return;
        try {
            // Hardware-feedback usage, so Android still plays it while another app is in front.
            if (Build.VERSION.SDK_INT >= 33) buzz.vibrate(effect,
                    VibrationAttributes.createForUsage(VibrationAttributes.USAGE_HARDWARE_FEEDBACK));
            else buzz.vibrate(effect);
        } catch (Throwable ignored) {}
    }

    /** With a screen reader, one double tap does the whole push. */
    @Override public boolean performClick() {
        super.performClick();
        android.view.accessibility.AccessibilityManager m =
                (android.view.accessibility.AccessibilityManager) getContext().getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (m != null && m.isTouchExplorationEnabled()) { giveWay(); invalidate(); }
        return true;
    }
}
