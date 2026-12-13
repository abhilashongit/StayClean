package com.stayclean;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Sits over a checkout screen once the week's orders are used. The rest of the food app is untouched. */
final class OrderGate {
    private OrderGate() {}

    private static View showing;
    private static OrderRules.Verdict shownFor;

    /** While one of Stay Clean's own screens is up, or about to be, the gate stays away. */
    static volatile boolean ownScreen;
    private static long quietUntil;

    static boolean isShowing() { return showing != null; }

    static void show(final AccessibilityService s, OrderRules.Verdict v, final Runnable goBack) {
        if (ownScreen || android.os.SystemClock.uptimeMillis() < quietUntil) { hide(); return; }
        if (showing != null && shownFor == v) return;
        hide();
        View view = build(s, v, Orders.state(s), goBack, new Runnable() { @Override public void run() {
            hide();
            quietUntil = android.os.SystemClock.uptimeMillis() + 6_000;      // time for the screen to open
            try {
                s.startActivity(new Intent(s, ReasonActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Throwable ignored) {}
        } });
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.OPAQUE);
        if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        try {
            ((WindowManager) s.getSystemService(Context.WINDOW_SERVICE)).addView(view, lp);
        } catch (Throwable t) { return; }
        showing = view;
        shownFor = v;
        view.setAlpha(0f);
        view.animate().alpha(1f).setDuration(180).start();
    }

    static void hide() {
        View v = showing;
        if (v == null) return;
        showing = null;
        shownFor = null;
        try { ((WindowManager) v.getContext().getSystemService(Context.WINDOW_SERVICE)).removeViewImmediate(v); } catch (Throwable ignored) {}
    }

    static View build(Context c, OrderRules.Verdict v, OrderRules.State s, final Runnable goBack, Runnable reason) {
        boolean blocked = v == OrderRules.Verdict.BLOCKED;
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_VERTICAL);
        col.setPadding(Glass.dp(c, 32), Glass.dp(c, 56), Glass.dp(c, 32), Glass.dp(c, 40));
        col.setClickable(true);
        Glass.furnish(col);

        Glass.Ring ring = new Glass.Ring(c, 6);
        ring.set(1f, Glass.AMBER);
        col.addView(ring, new LinearLayout.LayoutParams(Glass.dp(c, 72), Glass.dp(c, 72)));

        TextView h = Glass.text(c, blocked ? "That’s the week." : "You’ve had your " + s.used + ".",
                R.font.inter_semibold, 30, Glass.TEXT);
        h.setLayoutParams(Glass.wrap(c, 28));
        col.addView(h);
        String body = blocked
                ? s.used + " orders since Monday. The counter starts fresh next Monday. The rest of the app is still yours."
                : "One more is possible this week, if there is a real reason for it. Home food still counts as a win.";
        TextView b = Glass.text(c, body, R.font.inter_regular, 15, Glass.MUTED);
        b.setLayoutParams(Glass.wrap(c, 12));
        col.addView(b);

        TextView back = Glass.button(c, "Not this time", true, goBack);
        back.setLayoutParams(Glass.fill(c, 36));
        col.addView(back);
        if (!blocked) {
            TextView why = Glass.button(c, "I have a specific reason", false, reason);
            why.setLayoutParams(Glass.fill(c, 12));
            col.addView(why);
        }
        return col;
    }
}
