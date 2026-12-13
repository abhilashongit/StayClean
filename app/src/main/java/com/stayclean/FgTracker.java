package com.stayclean;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Tracks what is in front from a stream of UsageEvents (the path used when accessibility is off). */
public final class FgTracker {
    public static final int RESUMED = 1;   // UsageEvents.Event.MOVE_TO_FOREGROUND / ACTIVITY_RESUMED
    public static final int PAUSED = 2;    // UsageEvents.Event.MOVE_TO_BACKGROUND / ACTIVITY_PAUSED
    public static final int STOPPED = 23;  // ACTIVITY_STOPPED

    private String fg, fgClass;
    /** Every activity currently resumed, so split screen cannot hide one app behind another. */
    private final Map<String, String> live = new LinkedHashMap<>();   // "pkg/class" -> pkg

    public void onEvent(String pkg, int type) { onEvent(pkg, null, type); }

    public void onEvent(String pkg, String cls, int type) {
        if (pkg == null) return;
        String key = pkg + "/" + (cls == null ? "" : cls);
        if (type == RESUMED) {
            fg = pkg;
            fgClass = cls;
            live.remove(key);
            live.put(key, pkg);
            while (live.size() > 4) live.remove(live.keySet().iterator().next());
        } else if (type == PAUSED || type == STOPPED) {
            live.remove(key);
            if (pkg.equals(fg) && (cls == null || fgClass == null || cls.equals(fgClass))) { fg = null; fgClass = null; }
        }
    }

    /** Pretend we just sent the user Home. */
    public void clear() { fg = null; fgClass = null; live.clear(); }

    public String current() { return fg; }

    public String currentClass() { return fgClass; }

    public Set<String> visible() {
        Set<String> out = new LinkedHashSet<>(live.values());
        if (fg != null) out.add(fg);
        return out;
    }
}
