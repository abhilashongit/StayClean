package com.stayclean;

/** The feel of the slide: the knob trails the finger, holds back, then gives way. Pure maths, so it is testable. */
final class Resist {
    private Resist() {}

    /** How far along the track the finger has to push before it gives way. */
    static final float BREAK = 0.86f;
    /** The furthest the knob creeps before that. The rest it covers in one rush. */
    static final float HELD = 0.74f;
    static final int STEPS = 12;

    static float knob(float finger) {
        if (finger <= 0) return 0;
        if (finger >= BREAK) return 1;
        return HELD * (float) Math.pow(finger / BREAK, 1.55);
    }

    /** Which haptic notch the finger is on. */
    static int step(float finger) {
        return Math.max(0, Math.min(STEPS, (int) (finger / BREAK * STEPS)));
    }

    /** Harder the further you push: 80 to 255. */
    static int strength(float finger) {
        float f = Math.max(0, Math.min(1, finger / BREAK));
        return 80 + Math.round(175 * f);
    }
}
