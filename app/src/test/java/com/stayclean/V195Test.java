package com.stayclean;

import static com.stayclean.OrderScreen.Step.*;
import static org.junit.Assert.*;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.FileInputStream;
import java.util.Arrays;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;

/** 1.9.5: the after-bank cover, the weekly order limit, and the wider adult-site filter. */
public class V195Test {

    static long ist(int y, int mo, int d, int h, int mi) {
        GregorianCalendar c = new GregorianCalendar(TimeZone.getTimeZone("Asia/Kolkata"));
        c.clear();
        c.set(y, mo - 1, d, h, mi);
        return c.getTimeInMillis();
    }

    // ---------- after the bank ----------
    @Test public void browsers_are_covered_at_once_and_everything_else_after_a_minute() {
        assertTrue(Lockdown.cover(Lockdown.Kind.RISKY, 0, 1_000, false));
        assertTrue(Lockdown.cover(Lockdown.Kind.RISKY, 1_000, 2_000, false));
        assertFalse(Lockdown.cover(Lockdown.Kind.OTHER, 1_000, 60_999, false));
        assertTrue(Lockdown.cover(Lockdown.Kind.OTHER, 1_000, 61_000, false));
    }

    @Test public void calls_banks_settings_and_home_are_never_covered() {
        for (Lockdown.Kind k : new Lockdown.Kind[]{Lockdown.Kind.OWN, Lockdown.Kind.BANK, Lockdown.Kind.PASSING, Lockdown.Kind.HOME})
            assertFalse(k.name(), Lockdown.cover(k, 1, 10_000_000, false));
    }

    @Test public void the_food_app_that_paid_gets_the_minute_and_no_more() {
        assertFalse(Lockdown.cover(Lockdown.Kind.RISKY, 1_000, 30_000, true));
        assertTrue(Lockdown.cover(Lockdown.Kind.RISKY, 1_000, 61_000, true));
    }

    @Test public void the_minute_starts_only_once_the_bank_is_left() {
        assertFalse(Lockdown.startsClock(Lockdown.Kind.BANK));
        assertFalse(Lockdown.startsClock(Lockdown.Kind.PASSING));
        assertTrue(Lockdown.startsClock(Lockdown.Kind.HOME));
        assertTrue(Lockdown.startsClock(Lockdown.Kind.OTHER));
    }

    @Test public void split_screen_keeps_both_apps_in_view() {
        FgTracker f = new FgTracker();
        f.onEvent("com.android.chrome", "a.Main", FgTracker.RESUMED);
        f.onEvent("com.some.notes", "b.Main", FgTracker.RESUMED);
        assertEquals("com.some.notes", f.current());
        assertTrue(f.visible().contains("com.android.chrome"));
        f.onEvent("com.android.chrome", "a.Main", FgTracker.PAUSED);
        assertFalse(f.visible().contains("com.android.chrome"));
        f.clear();
        assertTrue(f.visible().isEmpty());
    }

    // ---------- the weekly allowance ----------
    @Test public void three_free_the_fourth_needs_a_reason_the_fifth_is_blocked() {
        long now = ist(2026, 12, 15, 13, 0);
        OrderRules.State s = new OrderRules.State();
        OrderRules.roll(s, now);
        for (int i = 0; i < 3; i++) {
            assertEquals(OrderRules.Verdict.OPEN, OrderRules.verdict(s, now));
            OrderRules.count(s, now);
        }
        assertEquals(OrderRules.Verdict.NEEDS_REASON, OrderRules.verdict(s, now));
        s.passUntil = now + OrderRules.PASS_MS;
        assertEquals(OrderRules.Verdict.PASS, OrderRules.verdict(s, now));
        OrderRules.count(s, now);
        assertEquals(OrderRules.Verdict.BLOCKED, OrderRules.verdict(s, now));
    }

    @Test public void the_week_turns_on_monday_in_india_and_never_backwards() {
        long sunday = ist(2026, 12, 13, 23, 59), monday = ist(2026, 12, 14, 0, 0);
        assertEquals(OrderRules.weekOf(sunday) + 1, OrderRules.weekOf(monday));
        OrderRules.State s = new OrderRules.State();
        OrderRules.roll(s, monday);
        s.used = 3;
        OrderRules.roll(s, sunday);          // clock moved back: nothing resets
        assertEquals(3, s.used);
        OrderRules.roll(s, ist(2026, 12, 21, 0, 1));
        assertEquals(0, s.used);
    }

    @Test public void lowering_is_instant_raising_waits_for_monday_and_eight_is_the_ceiling() {
        long wed = ist(2026, 12, 16, 12, 0);
        OrderRules.State s = new OrderRules.State();
        assertTrue(OrderRules.setLimit(s, 2, wed));
        assertEquals(2, s.limit);
        assertFalse(OrderRules.setLimit(s, 20, wed));
        assertEquals(2, s.limit);
        OrderRules.roll(s, ist(2026, 12, 21, 9, 0));
        assertEquals(8, s.limit);
        assertEquals(8, OrderRules.ceiling(s));           // no ninth order, reason or not
    }

    @Test public void a_reason_must_be_a_real_sentence() {
        assertFalse(OrderRules.reasonIsSpecific("hungry"));
        assertFalse(OrderRules.reasonIsSpecific("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"));
        assertFalse(OrderRules.reasonIsSpecific("food food food food food food food food food food food"));
        assertTrue(OrderRules.reasonIsSpecific("My parents are visiting tonight and the gas cylinder ran out"));
    }

    // ---------- reading food app screens ----------
    static OrderScreen.Step read(String... lines) { return OrderScreen.classify(Arrays.asList(lines)); }

    @Test public void screens_are_told_apart() {
        assertEquals(CHECKOUT, read("Bill Details", "Item Total", "Proceed to Pay"));
        assertEquals(CHECKOUT, read("UPI", "Credit & Debit Cards", "Netbanking", "Wallets"));
        assertEquals(CHECKOUT, read("To Pay", "Add address at next step", "₹ 412"));
        assertEquals(CHECKOUT, read("Slide to Pay ₹412"));
        assertEquals(PLACED, read("Order Placed!", "Sit back and relax"));
        assertEquals(PLACED, read("Your order has been placed successfully"));
        assertEquals(FAILED, read("Payment Failed", "Retry payment", "Proceed to Pay"));
        assertEquals(TRACKING, read("Preparing your order", "Track order"));
        assertEquals(OTHER, read("Biryani", "Add", "View Cart", "Order again"));
        assertEquals(OTHER, read("Delivered", "Ordered on 3 Dec", "Reorder"));
        assertEquals(OTHER, read("Your order was placed on 3 December and delivered"));
    }

    @Test public void one_order_is_counted_once() {
        OrderScreen.Watch w = new OrderScreen.Watch();
        assertFalse(w.screen(CHECKOUT, 1_000));
        assertTrue(w.screen(PLACED, 20_000));
        assertFalse(w.screen(PLACED, 21_000));
        assertFalse(w.notification("Order confirmed", 25_000));
        assertFalse(w.screen(TRACKING, 30_000));
    }

    @Test public void browsing_an_old_order_counts_nothing() {
        OrderScreen.Watch w = new OrderScreen.Watch();
        assertFalse(w.screen(TRACKING, 1_000));
        assertFalse(w.screen(PLACED, 2_000));
        assertFalse(w.screen(CHECKOUT, 3_000));
        assertFalse(w.screen(TRACKING, 4_000));       // left checkout without paying, old order still on the way
    }

    @Test public void paying_through_a_bank_app_still_counts() {
        OrderScreen.Watch w = new OrderScreen.Watch();
        w.screen(CHECKOUT, 1_000);
        w.bankHandoff(5_000);
        assertTrue(w.screen(TRACKING, 90_000));

        OrderScreen.Watch quiet = new OrderScreen.Watch();
        quiet.screen(CHECKOUT, 1_000);
        quiet.bankHandoff(5_000);
        assertFalse(quiet.expire(10 * 60_000L));
        assertTrue(quiet.expire(31 * 60_000L));       // never resolved: counts, so it is no way round

        OrderScreen.Watch failed = new OrderScreen.Watch();
        failed.screen(CHECKOUT, 1_000);
        failed.bankHandoff(5_000);
        failed.screen(FAILED, 20_000);
        assertFalse(failed.expire(60 * 60_000L));
    }

    // ---------- adult sites ----------
    @BeforeClass public static void list() throws Exception {
        AdultList.load(new FileInputStream("src/main/res/raw/adult18.bin"));
    }

    @Test public void the_list_loads_and_leaves_everyday_sites_alone() {
        assertTrue(AdultList.size() > 500_000);
        for (String u : new String[]{"google.com", "www.youtube.com", "github.com", "wikipedia.org", "swiggy.com",
                "zomato.com", "amazon.in", "flipkart.com", "onlinesbi.sbi", "hdfcbank.com", "netflix.com", "reddit.com",
                "instagram.com", "x.com", "linkedin.com", "whatsapp.com", "claude.ai", "chatgpt.com", "microsoft.com",
                "apple.com", "timesofindia.indiatimes.com", "moodle.org", "kaggle.com", "stackoverflow.com",
                "essex.ac.uk", "cosmopolitan.com", "match.com", "medium.com", "blogspot.com", "wordpress.com"})
            assertFalse(u, Adult.isAdult(u));
    }

    @Test public void searches_are_caught_and_seeking_help_is_not() {
        assertTrue(Adult.isAdultSearch("free porn"));
        assertTrue(Adult.isAdultSearch("https://www.google.com/search?q=xxx+videos"));
        assertTrue(Adult.isAdultSearch("duckduckgo.com/?q=nude%20women"));
        assertFalse(Adult.isAdultSearch("porn addiction recovery"));
        assertFalse(Adult.isAdultSearch("essex county cricket"));
        assertFalse(Adult.isAdultSearch("google.com/search?q=sex+ratio+in+india"));
        assertFalse(Adult.isAdultSearch("how to block porn"));
    }

    @Test public void a_page_no_list_knows_is_judged_by_what_it_says() {
        Adult.Page gate = new Adult.Page();
        gate.add("This website contains sexually explicit material.");
        gate.add("I am 18 or older - Enter");
        assertTrue(gate.adult());

        Adult.Page tube = new Adult.Page();
        for (String t : new String[]{"Free Porn", "Porn Videos", "XXX Movies"}) tube.add(t);
        assertTrue(tube.adult());

        Adult.Page news = new Adult.Page();
        news.add("Parliament debates whether people over 18 years of age may vote by post");
        news.add("The report on online porn videos and free porn laws runs to four hundred pages and covers much else besides.");
        assertFalse(news.adult());
    }
}
