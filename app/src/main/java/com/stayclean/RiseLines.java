package com.stayclean;

import java.util.Random;

/** A line to push with, and what it turns into once you have. Written as "before|after". */
final class RiseLines {
    private RiseLines() {}

    enum Kind { FOOD, SOCIAL, ADULT, SETTINGS, ORDER, GENERAL }

    static final String[] FOOD = {
            "The craving is loud. You can be louder.|That craving lost. Well done, you.",
            "Hunger passes. Pride stays.|Light body, proud heart.",
            "One push, and sleep wins.|Rest is yours. Well chosen.",
            "Tonight's you gets to choose.|And you chose kindly.",
    };
    static final String[] SOCIAL = {
            "The feed never ends. Your night can.|You got your night back.",
            "Your life is on this side of the screen.|Welcome back to it.",
            "Scroll less. Feel a little more.|Look at you, choosing yourself.",
            "Push past the pull.|The pull has let go. So have you.",
    };
    static final String[] ADULT = {
            "An urge is a wave. You can stay standing.|The wave passed. You are still standing.",
            "You are more than this moment.|That was strength, quietly done.",
            "Take back the wheel.|It is yours again. Drive on.",
            "This is the second that counts.|And you made it count.",
            "Push forward. Come back to yourself.|There you are. Good to have you back.",
    };
    static final String[] SETTINGS = {
            "You set this up for a reason. Stand by it.|Past you and present you, on the same side.",
            "Hold the line a little longer.|You held it. That is real.",
    };
    static final String[] ORDER = {
            "The order can wait. Your goal cannot.|Money saved, body thanked. Lovely.",
            "Home food is closer than you think.|Good call. Your kitchen is proud.",
            "Let this one pass you by.|It passed. You stayed in charge.",
    };
    static final String[] GENERAL = {
            "This moment does not get to decide.|You decided. Beautifully.",
            "Push through. Your better self is right there.|And just like that, you are back.",
    };

    static String[] pool(Kind k) {
        switch (k) {
            case FOOD: return FOOD;
            case SOCIAL: return SOCIAL;
            case ADULT: return ADULT;
            case SETTINGS: return SETTINGS;
            case ORDER: return ORDER;
            default: return GENERAL;
        }
    }

    private static final Phrases[] BAGS = new Phrases[Kind.values().length];

    /** {before, after}. Every pair of a kind is used once before any repeats. */
    static synchronized String[] next(Kind k) {
        if (BAGS[k.ordinal()] == null) BAGS[k.ordinal()] = new Phrases(pool(k), new Random());
        return BAGS[k.ordinal()].next().split("\\|", 2);
    }
}
