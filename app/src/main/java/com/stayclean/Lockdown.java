package com.stayclean;

/**
 * What is covered while Stay Clean's accessibility guard is off (after a bank app, or switched off any other way).
 * Pure rules, so they can be tested off a phone.
 *
 * Browsers and guarded apps are covered at once. Everything else gets one minute, then it is covered too.
 * Calls, messages, banks, Settings and the home screen are never covered.
 */
public final class Lockdown {
    private Lockdown() {}

    public static final long GRACE_MS = 60_000L;

    public enum Kind {
        OWN,        // Stay Clean itself
        BANK,       // bank and UPI apps: never touched
        PASSING,    // keyboard, system UI, calls, messages, Settings: never covered, and they don't start the minute
        HOME,       // the home screen: never covered, but leaving the bank for it does start the minute
        RISKY,      // browsers and guarded apps
        OTHER
    }

    /** Does this foreground app mean the person is done with the bank? */
    public static boolean startsClock(Kind k) { return k == Kind.HOME || k == Kind.RISKY || k == Kind.OTHER; }

    /**
     * @param offSince  when the person was first seen outside the bank with the guard off; 0 if not yet
     * @param handoff   this is the food app that opened the payment, so it may show the result within the minute
     */
    public static boolean cover(Kind k, long offSince, long now, boolean handoff) {
        if (k == Kind.OWN || k == Kind.BANK || k == Kind.PASSING || k == Kind.HOME) return false;
        if (offSince > 0 && now - offSince >= GRACE_MS) return true;
        return k == Kind.RISKY && !handoff;
    }

    /** Seconds left before everything else is covered. */
    public static int secondsLeft(long offSince, long now) {
        if (offSince <= 0) return (int) (GRACE_MS / 1000);
        return (int) Math.max(0, (GRACE_MS - (now - offSince) + 999) / 1000);
    }
}
