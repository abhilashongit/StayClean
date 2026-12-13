package com.stayclean;

import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shown while accessibility is off: a calm full screen with the way back, a way to call, and a way Home. */
final class LockCover {
    private LockCover() {}

    private static View showing;
    private static boolean shownFull;

    static boolean isShowing() { return showing != null; }

    /** @param everything true once the minute is over and the whole phone is resting, not only browsers. */
    static void show(final Context c, boolean everything) {
        if (showing != null && shownFull == everything) return;
        hide();
        final View v = build(c, everything, new Runnable() { @Override public void run() {
            hide();
            start(c, ResumeCard.switchIntent(c));
        } }, new Runnable() { @Override public void run() {
            hide();
            start(c, new Intent(Intent.ACTION_DIAL, Uri.parse("tel:")));
        } }, new Runnable() { @Override public void run() {
            hide();
            start(c, new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME));
        } });
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.OPAQUE);      // focusable: it takes the input
        if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        try { ((WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).addView(v, lp); }
        catch (Throwable t) { return; }
        showing = v;
        shownFull = everything;
        quiet(c, true);
    }

    static void hide() {
        View v = showing;
        if (v == null) return;
        showing = null;
        try { ((WindowManager) v.getContext().getSystemService(Context.WINDOW_SERVICE)).removeViewImmediate(v); } catch (Throwable ignored) {}
        quiet(v.getContext(), false);
    }

    /** Pause whatever is playing behind the cover. */
    @SuppressWarnings("deprecation")
    private static void quiet(Context c, boolean on) {
        try {
            AudioManager a = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (on) a.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT);
            else a.abandonAudioFocus(null);
        } catch (Throwable ignored) {}
    }

    private static void start(Context c, Intent i) {
        try { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Throwable ignored) {}
    }

    static View build(Context c, boolean everything, Runnable on, Runnable call, Runnable home) {
        LinearLayout col = new LinearLayout(c) {
            @Override public boolean dispatchKeyEvent(KeyEvent e) {
                return e.getKeyCode() == KeyEvent.KEYCODE_BACK || super.dispatchKeyEvent(e);
            }
        };
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_VERTICAL);
        col.setPadding(Glass.dp(c, 32), Glass.dp(c, 56), Glass.dp(c, 32), Glass.dp(c, 40));
        col.setClickable(true);
        col.setFocusable(true);
        Glass.furnish(col);

        Glass.Ring ring = new Glass.Ring(c, 6);
        ring.set(0.72f, Glass.AMBER);
        col.addView(ring, new LinearLayout.LayoutParams(Glass.dp(c, 72), Glass.dp(c, 72)));
        TextView h = Glass.text(c, "Switch Stay Clean back on", R.font.inter_semibold, 29, Glass.TEXT);
        h.setLayoutParams(Glass.wrap(c, 28));
        col.addView(h);
        TextView b = Glass.text(c, everything
                ? "It has been off for a minute, so the phone is resting too. Calls, messages, your bank and Settings still work."
                : "Browsers and guarded apps wait while protection is off. One tap and you carry on.",
                R.font.inter_regular, 15, Glass.MUTED);
        b.setLayoutParams(Glass.wrap(c, 12));
        col.addView(b);

        col.addView(Glass.button(c, "Switch back on", true, on), Glass.fill(c, 36));
        LinearLayout row = new LinearLayout(c);
        row.addView(Glass.button(c, "Call", false, call), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        second.leftMargin = Glass.dp(c, 12);
        row.addView(Glass.button(c, "Home", false, home), second);
        col.addView(row, Glass.fill(c, 12));
        return col;
    }
}
