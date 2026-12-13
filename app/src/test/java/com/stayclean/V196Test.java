package com.stayclean;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** 1.9.6: slide to rise. */
public class V196Test {

    @Test public void theKnobHoldsBackThenGivesWay() {
        assertEquals(0f, Resist.knob(0f), 0f);
        assertEquals(0f, Resist.knob(-1f), 0f);
        for (float u = 0.05f; u < Resist.BREAK; u += 0.05f) assertTrue("trails the finger at " + u, Resist.knob(u) < u);
        assertTrue(Resist.knob(Resist.BREAK - 0.001f) <= Resist.HELD);
        assertEquals(1f, Resist.knob(Resist.BREAK), 0f);
        float last = 0;
        for (float u = 0; u <= 1f; u += 0.01f) { assertTrue(Resist.knob(u) >= last); last = Resist.knob(u); }
    }

    @Test public void hapticsGrowAsYouPush() {
        assertEquals(0, Resist.step(0f));
        assertEquals(Resist.STEPS, Resist.step(1f));
        assertEquals(80, Resist.strength(0f));
        assertEquals(255, Resist.strength(Resist.BREAK));
        assertEquals(255, Resist.strength(1f));
        assertTrue(Resist.strength(0.2f) < Resist.strength(0.6f));
    }

    @Test public void everyLineHasBothHalves() {
        for (RiseLines.Kind k : RiseLines.Kind.values()) {
            for (String s : RiseLines.pool(k)) {
                String[] p = s.split("\\|");
                assertEquals(s, 2, p.length);
                assertTrue(s, p[0].trim().length() > 8 && p[1].trim().length() > 8);
                assertTrue(s, p[0].length() <= 48 && p[1].length() <= 48);
            }
            String[] next = RiseLines.next(k);
            assertEquals(2, next.length);
        }
    }
}
