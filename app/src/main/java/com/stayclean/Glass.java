package com.stayclean;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The look: near-black, hairlines, and panes of glass with a lit rim. No libraries, no images. */
final class Glass {
    private Glass() {}

    static final int BG = 0xFF08090A, TEXT = 0xFFF4F5F6, MUTED = 0xFF9A9EA6, FAINT = 0xFF5C616A,
            LINE = 0x17FFFFFF, AMBER = 0xFFE8A15A;
    static final PathInterpolator EASE = new PathInterpolator(0.32f, 0.72f, 0f, 1f);

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static boolean motion() {
        try { return ValueAnimator.areAnimatorsEnabled(); } catch (Throwable t) { return true; }
    }

    static TextView text(Context c, CharSequence s, int font, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(sp);
        t.setIncludeFontPadding(false);
        t.setLineSpacing(0, 1.18f);
        try { t.setTypeface(c.getResources().getFont(font)); } catch (Throwable ignored) {}
        t.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    static LinearLayout.LayoutParams fill(Context c, float top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(c, top);
        return p;
    }

    static LinearLayout.LayoutParams wrap(Context c, float top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(c, top);
        return p;
    }

    /** A pane of glass: a faint body, light catching the top-left rim and leaving by the bottom-right. */
    static final class Pane extends Drawable {
        private final float radius, stroke;
        private final int top, bottom;
        private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private int alpha = 255;

        Pane(Context c, float radiusDp) { this(c, radiusDp, 0x17FFFFFF, 0x09FFFFFF); }

        Pane(Context c, float radiusDp, int top, int bottom) {
            radius = radiusDp * c.getResources().getDisplayMetrics().density;
            stroke = Math.max(1f, c.getResources().getDisplayMetrics().density);
            this.top = top;
            this.bottom = bottom;
            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeWidth(stroke);
        }

        @Override protected void onBoundsChange(android.graphics.Rect b) {
            r.set(b);
            r.inset(stroke / 2, stroke / 2);
            body.setShader(new LinearGradient(0, r.top, 0, r.bottom, top, bottom, Shader.TileMode.CLAMP));
            rim.setShader(new LinearGradient(r.left, r.top, r.left + r.width() * 0.6f, r.bottom + r.width() * 0.25f,
                    new int[]{0x6BFFFFFF, 0x12FFFFFF, 0x0AFFFFFF, 0x38FFFFFF}, new float[]{0f, 0.32f, 0.7f, 1f}, Shader.TileMode.CLAMP));
        }

        @Override public void draw(Canvas canvas) {
            if (r.isEmpty()) return;
            float rad = Math.min(radius, r.height() / 2);
            body.setAlpha(alpha);
            rim.setAlpha(alpha);
            canvas.drawRoundRect(r, rad, rad, body);
            canvas.drawRoundRect(r, rad, rad, rim);
        }

        @Override public void getOutline(android.graphics.Outline o) {
            o.setRoundRect(getBounds(), Math.min(radius, getBounds().height() / 2f));
        }
        @Override public void setAlpha(int a) { alpha = a; invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    static LinearLayout card(Context c, float top) {
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setBackground(new Pane(c, 28));
        v.setPadding(dp(c, 20), dp(c, 8), dp(c, 20), dp(c, 8));
        v.setLayoutParams(fill(c, top));
        return v;
    }

    static View hairline(Context c) {
        View v = new View(c);
        v.setBackgroundColor(LINE);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.7f))));
        return v;
    }

    /** Pill button. Bright is the solid white lens used for the one thing we hope you do. */
    static TextView button(Context c, String label, boolean bright, final Runnable action) {
        TextView t = text(c, label, R.font.inter_semibold, 15, bright ? 0xFF0B0C0E : TEXT);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, 48));
        t.setPadding(dp(c, 22), dp(c, 12), dp(c, 22), dp(c, 12));
        t.setBackground(bright ? new Pane(c, 40, 0xFFFFFFFF, 0xFFD9DCE1) : new Pane(c, 40));
        t.setClickable(true);
        press(t);
        t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { action.run(); } });
        return t;
    }

    /** Glass gives a little under a finger. */
    static void press(View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View view, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) view.animate().scaleX(0.965f).scaleY(0.965f).setDuration(120).start();
                else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL)
                    view.animate().scaleX(1f).scaleY(1f).setDuration(320).setInterpolator(EASE).start();
                return false;
            }
        });
    }

    /** The mark: a ring of glass, optionally filled part of the way round. */
    static final class Ring extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private float fraction = 1f;
        private int color = TEXT;
        private final float widthDp;

        Ring(Context c, float widthDp) { super(c); this.widthDp = widthDp; }

        void set(float fraction, int color) { this.fraction = fraction; this.color = color; invalidate(); }

        @Override protected void onDraw(Canvas canvas) {
            float w = widthDp * getResources().getDisplayMetrics().density;
            r.set(w / 2 + 1, w / 2 + 1, getWidth() - w / 2 - 1, getHeight() - w / 2 - 1);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(w);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setShader(null);
            p.setColor(0x1FFFFFFF);
            canvas.drawOval(r, p);
            if (fraction <= 0) return;
            p.setColor(color);
            canvas.drawArc(r, -90, 360 * Math.min(1f, fraction), false, p);
        }
    }

    /**
     * The room behind the glass: near-black, two very soft lights that drift so slowly you only notice
     * the panes changing, and two hairlines with a small ring where they begin.
     */
    static final class Room extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float density;
        private float t;

        Room(Context c) { density = c.getResources().getDisplayMetrics().density; }

        void setTime(float t) { this.t = t; invalidateSelf(); }

        private void light(Canvas c, float x, float y, float radius, int color) {
            p.setStyle(Paint.Style.FILL);
            p.setShader(new RadialGradient(x, y, radius, color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, radius, p);
            p.setShader(null);
        }

        @Override public void draw(Canvas c) {
            android.graphics.Rect b = getBounds();
            float w = b.width(), h = b.height();
            c.drawColor(BG);
            double a = t * 2 * Math.PI;
            light(c, w * (0.88f + 0.08f * (float) Math.cos(a)), h * (0.10f + 0.05f * (float) Math.sin(a)), w * 0.85f, 0x30E8A15A);
            light(c, w * (0.08f + 0.08f * (float) Math.sin(a)), h * (0.62f + 0.06f * (float) Math.cos(a)), w * 0.9f, 0x225A7DB8);
            float x = 10 * density;
            p.setColor(LINE);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(density);
            c.drawLine(x, 0, x, h, p);
            c.drawLine(w - x, 0, w - x, h, p);
            float y = 44 * density, rr = 3.2f * density;
            p.setStyle(Paint.Style.FILL);
            p.setColor(BG);
            c.drawCircle(x, y, rr, p);
            c.drawCircle(w - x, y, rr, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0x55FFFFFF);
            c.drawCircle(x, y, rr, p);
            c.drawCircle(w - x, y, rr, p);
        }

        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    /** Puts the room behind a view and lets its lights drift while the view is on screen. */
    static void furnish(final View v) {
        final Room room = new Room(v.getContext());
        v.setBackground(room);
        if (!motion()) return;
        final ValueAnimator drift = ValueAnimator.ofFloat(0f, 1f);
        drift.setDuration(48_000);
        drift.setRepeatCount(ValueAnimator.INFINITE);
        drift.setInterpolator(new android.view.animation.LinearInterpolator());
        drift.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            private long last;
            @Override public void onAnimationUpdate(ValueAnimator a) {
                long now = android.os.SystemClock.uptimeMillis();
                if (now - last < 80) return;          // twelve frames a second is plenty for light this slow
                last = now;
                room.setTime((Float) a.getAnimatedValue());
            }
        });
        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) { drift.start(); }
            @Override public void onViewDetachedFromWindow(View view) { drift.cancel(); }
        });
        if (v.isAttachedToWindow()) drift.start();
    }

    static int alpha(int color, float a) { return Color.argb(Math.round(255 * a), Color.red(color), Color.green(color), Color.blue(color)); }
}
