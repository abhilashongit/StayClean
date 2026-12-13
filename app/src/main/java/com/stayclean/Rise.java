package com.stayclean;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * The slide-to-rise screen as its own window, above whatever was just closed. It never traps the phone:
 * a ringing call or the screen going off takes it away at once.
 */
final class Rise {
    private Rise() {}

    private static final long WATCH_MS = 400, LONGEST_MS = 5 * 60_000L;
    private static final Handler H = new Handler(Looper.getMainLooper());

    private static View showing;
    private static int modeAtStart;
    private static long since;
    private static boolean risen;
    /** Run when the screen goes, so the guard can look again. */
    static Runnable after;

    static boolean isShowing() { return showing != null; }

    /** Once the slide is done the words stay until Done, a call, or the screen going off. */
    static void stay() { risen = true; }

    private static final Runnable watch = new Runnable() {
        @Override public void run() {
            View v = showing;
            if (v == null) return;
            if (shouldStepAside(v.getContext())) { hide(); return; }
            H.postDelayed(this, WATCH_MS);
        }
    };

    private static boolean shouldStepAside(Context c) {
        if (!risen && SystemClock.uptimeMillis() - since > LONGEST_MS) return true;
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        if (pm != null && !pm.isInteractive()) return true;
        int mode = mode(c);
        return mode != modeAtStart && mode != AudioManager.MODE_NORMAL;       // a call is arriving or starting
    }

    private static int mode(Context c) {
        AudioManager a = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        return a == null ? AudioManager.MODE_NORMAL : a.getMode();
    }

    /** Main thread. Returns false if the window could not be drawn. */
    static boolean show(Context c, int windowType, RiseLines.Kind kind, String why) {
        if (showing != null) return true;
        try {
            FrameLayout root = new FrameLayout(c);
            root.setBackgroundColor(Color.BLACK);
            root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);

            TextView mark = Glass.text(c, "Stay Clean", R.font.inter_semibold, 14, Glass.MUTED);
            mark.setLayoutParams(Glass.wrap(c, 14));
            Glass.Ring ring = new Glass.Ring(c, 4);
            ring.set(0.72f, Glass.AMBER);
            ring.setLayoutParams(new android.widget.LinearLayout.LayoutParams(Glass.dp(c, 40), Glass.dp(c, 40)));
            TextView note = Glass.text(c, why == null ? "" : why, R.font.inter_regular, 14, Glass.FAINT);
            note.setGravity(android.view.Gravity.CENTER);
            note.setLayoutParams(Glass.wrap(c, 8));

            View content = RiseView.build(c, new View[]{ring, mark, note}, RiseLines.next(kind), "Slide to rise", null,
                    new Runnable() { @Override public void run() { hide(); } });
            root.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, windowType,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_FULLSCREEN
                            | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                    PixelFormat.OPAQUE);
            if (Build.VERSION.SDK_INT >= 28) {
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            }
            ((WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).addView(root, lp);
            showing = root;
            risen = false;
            since = SystemClock.uptimeMillis();
            modeAtStart = mode(c);
            content.setAlpha(0f);
            content.animate().alpha(1f).setDuration(420).start();
            H.removeCallbacks(watch);
            H.postDelayed(watch, WATCH_MS);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static void hide() {
        View v = showing;
        if (v == null) return;
        showing = null;
        H.removeCallbacks(watch);
        try { ((WindowManager) v.getContext().getSystemService(Context.WINDOW_SERVICE)).removeViewImmediate(v); } catch (Throwable ignored) {}
        if (after != null) after.run();
    }
}
