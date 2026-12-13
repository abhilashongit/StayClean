package com.stayclean;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

/**
 * The stretch where accessibility is off although Stay Clean has been set up. Remembers when it began
 * (in time-since-boot, so changing the phone's clock does nothing, and a restart counts as time up).
 */
final class GuardGap {
    private GuardGap() {}

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("gap", Context.MODE_PRIVATE);
    }

    /** The guard has been on at least once, so being off is now a gap rather than "not set up yet". */
    static void arm(Context c) { if (!sp(c).getBoolean("armed", false)) sp(c).edit().putBoolean("armed", true).apply(); }

    static boolean armed(Context c) { return sp(c).getBoolean("armed", false) || BankGuard.isPaused(c); }

    static boolean open(Context c) { return armed(c) && !Util.accessibilityEnabled(c); }

    /** Time-since-boot when the minute began, or 0 if it has not. */
    static long since(Context c) {
        SharedPreferences p = sp(c);
        long at = p.getLong("offAt", 0);
        if (at == 0) return 0;
        if (p.getLong("boot", -1) != Util.bootId(c)) return 1 - Lockdown.GRACE_MS;   // restarted: the minute is over
        return at;
    }

    static void start(Context c) {
        if (sp(c).getLong("offAt", 0) != 0) return;
        sp(c).edit().putLong("offAt", Math.max(1, SystemClock.elapsedRealtime())).putLong("boot", Util.bootId(c)).apply();
    }

    static String handoff(Context c) { return sp(c).getString("handoff", ""); }

    static void setHandoff(Context c, String pkg) { sp(c).edit().putString("handoff", pkg == null ? "" : pkg).apply(); }

    /** The guard is back. */
    static void close(Context c) { sp(c).edit().remove("offAt").remove("boot").remove("handoff").apply(); }
}
