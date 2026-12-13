package com.stayclean;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.List;

/** The order allowance as stored on the phone. All state is small numbers; no names of dishes or places. */
final class Orders {
    private Orders() {}

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("orders", Context.MODE_PRIVATE);
    }

    /** Network time when we have it, so moving the phone's clock does not start a new week. */
    static long now(Context c) { return Util.meterNow(c); }

    static synchronized OrderRules.State state(Context c) {
        SharedPreferences p = sp(c);
        OrderRules.State s = new OrderRules.State();
        s.week = p.getLong("week", Long.MIN_VALUE);
        s.used = p.getInt("used", 0);
        s.limit = OrderRules.clamp(p.getInt("limit", OrderRules.DEFAULT_LIMIT));
        s.nextLimit = p.getInt("nextLimit", 0);
        s.nextFrom = p.getLong("nextFrom", 0);
        s.passUntil = p.getLong("passUntil", 0);
        long before = s.week;
        OrderRules.roll(s, now(c));
        if (before != s.week) save(c, s);
        return s;
    }

    static synchronized void save(Context c, OrderRules.State s) {
        sp(c).edit().putLong("week", s.week).putInt("used", s.used).putInt("limit", s.limit)
                .putInt("nextLimit", s.nextLimit).putLong("nextFrom", s.nextFrom).putLong("passUntil", s.passUntil).apply();
    }

    private static OrderScreen.Watch watch(Context c) {
        SharedPreferences p = sp(c);
        OrderScreen.Watch w = new OrderScreen.Watch();
        w.armedAt = p.getLong("armedAt", 0);
        w.tappedAt = p.getLong("tappedAt", 0);
        w.pendingAt = p.getLong("pendingAt", 0);
        w.countedAt = p.getLong("countedAt", 0);
        return w;
    }

    private static void keep(Context c, OrderScreen.Watch w, boolean counted) {
        sp(c).edit().putLong("armedAt", w.armedAt).putLong("tappedAt", w.tappedAt)
                .putLong("pendingAt", w.pendingAt).putLong("countedAt", w.countedAt).apply();
        if (counted) {
            OrderRules.State s = state(c);
            OrderRules.count(s, now(c));
            save(c, s);
            Diag.lastAction = "Order counted: " + s.used + " this week";
        }
    }

    static synchronized void onScreen(Context c, OrderScreen.Step step) {
        OrderScreen.Watch w = watch(c);
        keep(c, w, w.screen(step, now(c)));
    }

    static synchronized void onPayTap(Context c) {
        OrderScreen.Watch w = watch(c);
        w.payTapped(now(c));
        keep(c, w, false);
    }

    static synchronized void onNotification(Context c, List<CharSequence> lines) {
        OrderScreen.Watch w = watch(c);
        for (CharSequence l : lines) if (w.notification(l, now(c))) { keep(c, w, true); return; }
    }

    static synchronized void onBankHandoff(Context c) {
        OrderScreen.Watch w = watch(c);
        w.bankHandoff(now(c));
        keep(c, w, false);
    }

    /** Is a payment waiting to be resolved? */
    static boolean pending(Context c) { return sp(c).getLong("pendingAt", 0) > 0; }

    static synchronized void settle(Context c) {
        OrderScreen.Watch w = watch(c);
        if (w.expire(now(c))) keep(c, w, true);
    }

    static synchronized OrderRules.Verdict verdict(Context c) {
        settle(c);
        return OrderRules.verdict(state(c), now(c));
    }

    static synchronized void unlockWithReason(Context c, String reason) {
        OrderRules.State s = state(c);
        s.passUntil = now(c) + OrderRules.PASS_MS;
        save(c, s);
        sp(c).edit().putString("reason", reason.length() > 300 ? reason.substring(0, 300) : reason).apply();
    }

    static String lastReason(Context c) { return sp(c).getString("reason", ""); }

    static synchronized boolean setLimit(Context c, int n) {
        OrderRules.State s = state(c);
        boolean now = OrderRules.setLimit(s, n, now(c));
        save(c, s);
        return now;
    }
}
