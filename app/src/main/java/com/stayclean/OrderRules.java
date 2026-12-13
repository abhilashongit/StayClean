package com.stayclean;

/**
 * The weekly food-order allowance. Pure: the caller supplies the time and keeps the state.
 *
 * The limit (default 3, never above 8) is the number of free orders a week. One more is possible with a written
 * reason, and no week ever exceeds 8. Weeks start on Monday, 00:00 IST. Lowering the limit applies at once;
 * raising it applies from next Monday.
 */
public final class OrderRules {
    private OrderRules() {}

    public static final int DEFAULT_LIMIT = 3, MIN_LIMIT = 1, MAX_LIMIT = 8;
    public static final long PASS_MS = 30 * 60_000L;

    public static final class State {
        public long week = Long.MIN_VALUE;   // weekOf() the counts belong to
        public int used;
        public int limit = DEFAULT_LIMIT;
        public int nextLimit;                // 0 = no change waiting
        public long nextFrom;                // the week nextLimit starts
        public long passUntil;               // a given reason unlocks one order until then
    }

    public enum Verdict { OPEN, NEEDS_REASON, PASS, BLOCKED }

    /** Monday-based week number in IST. 1 January 1970 was a Thursday. */
    public static long weekOf(long epochMs) {
        long day = Math.floorDiv(epochMs + Schedule.IST_OFFSET_MS, 86_400_000L);
        return Math.floorDiv(day + 3, 7);
    }

    /** New week: counts reset and a waiting limit takes over. Time running backwards changes nothing. */
    public static void roll(State s, long now) {
        long w = weekOf(now);
        if (s.week == Long.MIN_VALUE) { s.week = w; return; }
        if (w <= s.week) return;
        s.week = w;
        s.used = 0;
        s.passUntil = 0;
        if (s.nextLimit > 0 && w >= s.nextFrom) { s.limit = clamp(s.nextLimit); s.nextLimit = 0; }
    }

    public static int clamp(int n) { return Math.max(MIN_LIMIT, Math.min(MAX_LIMIT, n)); }

    /** The most orders this week, counting the one with a reason. */
    public static int ceiling(State s) { return Math.min(MAX_LIMIT, s.limit + 1); }

    public static Verdict verdict(State s, long now) {
        if (s.used < s.limit) return Verdict.OPEN;
        if (s.used >= ceiling(s)) return Verdict.BLOCKED;
        return s.passUntil > now ? Verdict.PASS : Verdict.NEEDS_REASON;
    }

    public static void count(State s, long now) {
        roll(s, now);
        s.used++;
        s.passUntil = 0;
    }

    /** Ask for a new limit. Returns true if it applied at once. */
    public static boolean setLimit(State s, int n, long now) {
        roll(s, now);
        n = clamp(n);
        if (n <= s.limit) { s.limit = n; s.nextLimit = 0; return true; }
        s.nextLimit = n;
        s.nextFrom = s.week + 1;
        return false;
    }

    /** "A very specific reason": a real sentence, not a craving or a keyboard mash. */
    public static boolean reasonIsSpecific(CharSequence text) {
        if (text == null) return false;
        String s = text.toString().trim().toLowerCase(java.util.Locale.ROOT);
        if (s.length() < 40) return false;
        java.util.Set<String> words = new java.util.HashSet<>();
        for (String w : s.split("[^\\p{L}\\p{N}']+")) if (w.length() >= 2) words.add(w);
        if (words.size() < 7) return false;
        java.util.Set<Character> letters = new java.util.HashSet<>();
        for (char c : s.toCharArray()) if (Character.isLetter(c)) letters.add(c);
        return letters.size() >= 10;
    }
}
