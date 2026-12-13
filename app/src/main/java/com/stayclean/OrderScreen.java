package com.stayclean;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Reads a food app's screen (the visible text lines) and says which step of ordering it is, then keeps the small
 * state machine that turns those steps into "one order was placed". Pure, so it is testable off a phone.
 */
public final class OrderScreen {
    private OrderScreen() {}

    public enum Step { OTHER, CHECKOUT, PLACED, FAILED, TRACKING }

    private static final Pattern PAY_BUTTON = Pattern.compile(
            "^(place order|proceed to pay|proceed to payment|proceed to checkout|click to pay|slide to pay|swipe to pay"
            + "|slide to place order|swipe to place order|pay now|confirm order|pay (₹|rs\\.? ?)\\s?[\\d,.]+)($|[^a-z].*)");
    private static final Pattern PLACED_LINE = Pattern.compile(
            "^(yay!? )?(your )?order (has been |is |was )?(successfully )?(placed|confirmed|received)( successfully)?[ !.…]*$"
            + "|^(order successful|placing your order|we('ve| have) received your order)[ !.…]*$");
    private static final String[] FAILED = {"payment failed", "transaction failed", "order failed", "payment was unsuccessful",
            "payment unsuccessful", "payment not completed", "payment cancelled", "payment canceled", "retry payment"};
    private static final String[] TRACKING = {"track order", "track your order", "arriving in", "on the way",
            "preparing your order", "delivery partner", "order is being prepared", "live tracking"};
    private static final String[] METHODS = {"cash on delivery", "pay on delivery", "netbanking", "net banking",
            "credit & debit cards", "credit/debit card", "add new card", "upi", "wallets", "pay later"};

    public static boolean isPayButton(CharSequence t) {
        if (t == null || t.length() > 60) return false;
        return PAY_BUTTON.matcher(norm(t)).matches();
    }

    public static boolean isPlacedLine(CharSequence t) {
        if (t == null || t.length() > 60) return false;
        return PLACED_LINE.matcher(norm(t)).matches();
    }

    private static String norm(CharSequence t) {
        return t.toString().replace('\n', ' ').replace(' ', ' ').replaceAll("\\s+", " ").trim()
                .toLowerCase(Locale.ROOT).replaceAll("^[^a-z0-9₹]+|[^a-z0-9.!…]+$", "");
    }

    public static Step classify(List<? extends CharSequence> lines) {
        boolean placed = false, failed = false, pay = false, tracking = false, bill = false, address = false;
        java.util.Set<String> methods = new java.util.HashSet<>();
        for (CharSequence line : lines) {
            if (line == null || line.length() == 0 || line.length() > 200) continue;
            String s = norm(line);
            for (String f : FAILED) if (s.contains(f)) failed = true;
            if (isPlacedLine(line)) placed = true;
            if (isPayButton(line)) pay = true;
            for (String t : TRACKING) if (s.contains(t)) tracking = true;
            for (String m : METHODS) if (s.equals(m) || (s.length() < 40 && s.startsWith(m))) methods.add(m);
            if (s.equals("bill details") || s.equals("to pay") || s.equals("grand total") || s.startsWith("to pay")) bill = true;
            if (s.startsWith("add address") || s.startsWith("pay using") || s.startsWith("select address")
                    || s.startsWith("add or select address")) address = true;
        }
        if (failed) return Step.FAILED;
        if (placed) return Step.PLACED;
        if (pay || methods.size() >= 2 || (bill && address)) return Step.CHECKOUT;
        if (tracking) return Step.TRACKING;
        return Step.OTHER;
    }

    // ---------- from steps to orders ----------
    public static final long ARMED_MS = 20 * 60_000L;     // a confirmation counts only this soon after checkout
    public static final long PENDING_MS = 30 * 60_000L;   // a payment handed to a bank app and never resolved counts
    private static final long SAME_ORDER_MS = 3 * 60_000L;

    public static final class Watch {
        public long armedAt;       // last time a checkout was on screen
        public long tappedAt;      // last time a pay button was pressed
        public long pendingAt;     // payment handed to a bank app, outcome not seen yet
        public long countedAt;     // last counted order

        private boolean armed(long now) { return armedAt > 0 && now - armedAt <= ARMED_MS; }

        private boolean count(long now) {
            armedAt = 0; tappedAt = 0; pendingAt = 0;
            if (countedAt > 0 && now - countedAt < SAME_ORDER_MS) return false;   // the same order, seen twice
            countedAt = now;
            return true;
        }

        /** Returns true when this screen proves one more order was placed. */
        public boolean screen(Step step, long now) {
            if (pendingAt > 0 && now - pendingAt > PENDING_MS) return count(now);
            switch (step) {
                case CHECKOUT:
                    armedAt = now;
                    pendingAt = 0;                        // back at checkout: the payment did not go through
                    return false;
                case FAILED:
                    pendingAt = 0;
                    return false;
                case PLACED:
                    return (pendingAt > 0 || armed(now)) && count(now);
                case TRACKING:
                    return (pendingAt > 0 || (armed(now) && tappedAt > 0)) && count(now);
                default:
                    return false;
            }
        }

        public void payTapped(long now) { tappedAt = now; armedAt = now; }

        /** A confirmation arrived as a notification from the food app. */
        public boolean notification(CharSequence text, long now) {
            return isPlacedLine(text) && (pendingAt > 0 || armed(now)) && count(now);
        }

        /** A bank app opened straight from the food app. */
        public void bankHandoff(long now) { if (armed(now)) pendingAt = now; }

        /** An unresolved payment past its time counts, so closing the guard is never a way round. */
        public boolean expire(long now) { return pendingAt > 0 && now - pendingAt > PENDING_MS && count(now); }
    }
}
