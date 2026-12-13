package com.stayclean;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.AlarmClock;
import android.provider.Settings;
import android.provider.Telephony;
import android.telecom.TelecomManager;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** What kind of app is this, on this phone? Browsers and everyday essentials are looked up, not guessed. */
final class Apps {
    private Apps() {}

    static final String GOOGLE_APP = "com.google.android.googlequicksearchbox";

    private static volatile Set<String> browsers, homes, passing, keyboards;
    private static volatile long loadedAt;
    private static final long REFRESH_MS = 60_000L;

    private static synchronized void refresh(Context c) {
        long now = android.os.SystemClock.elapsedRealtime();
        if (browsers != null && now - loadedAt < REFRESH_MS) return;
        PackageManager pm = c.getPackageManager();
        String own = c.getPackageName();

        Set<String> b = new HashSet<>(Targets.BROWSERS);
        Intent web = new Intent(Intent.ACTION_VIEW, Uri.parse("http://www.example.com/")).addCategory(Intent.CATEGORY_BROWSABLE);
        addAll(b, pm, web, PackageManager.MATCH_ALL);
        b.remove(own);
        b.remove("android");

        Set<String> h = new HashSet<>();
        addAll(h, pm, new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY);

        Set<String> p = new HashSet<>();
        p.add("android");
        p.add("com.android.systemui");
        p.add("com.whatsapp");
        p.add("com.whatsapp.w4b");
        addAll(p, pm, new Intent(Settings.ACTION_SETTINGS), PackageManager.MATCH_DEFAULT_ONLY);
        addAll(p, pm, new Intent(Intent.ACTION_DIAL), PackageManager.MATCH_DEFAULT_ONLY);
        addAll(p, pm, new Intent(AlarmClock.ACTION_SHOW_ALARMS), PackageManager.MATCH_DEFAULT_ONLY);
        Set<String> k = new HashSet<>();
        try {
            InputMethodManager im = (InputMethodManager) c.getSystemService(Context.INPUT_METHOD_SERVICE);
            List<InputMethodInfo> l = im.getInputMethodList();
            if (l != null) for (InputMethodInfo i : l) k.add(i.getPackageName());
        } catch (Throwable ignored) {}
        // Voice typing lives inside the Google app, which is also a place to search: never treat it as a keyboard.
        k.remove(GOOGLE_APP);
        k.removeAll(b);
        p.addAll(k);
        try {
            TelecomManager t = (TelecomManager) c.getSystemService(Context.TELECOM_SERVICE);
            if (t != null && t.getDefaultDialerPackage() != null) p.add(t.getDefaultDialerPackage());
        } catch (Throwable ignored) {}
        try {
            String sms = Telephony.Sms.getDefaultSmsPackage(c);
            if (sms != null) p.add(sms);
        } catch (Throwable ignored) {}
        p.removeAll(b);
        p.remove(GOOGLE_APP);

        keyboards = k;
        browsers = b;
        homes = h;
        passing = p;
        loadedAt = now;
    }

    private static void addAll(Set<String> out, PackageManager pm, Intent i, int flags) {
        try {
            for (ResolveInfo r : pm.queryIntentActivities(i, flags))
                if (r.activityInfo != null) out.add(r.activityInfo.packageName);
        } catch (Throwable ignored) {}
    }

    /** Any app that opens ordinary web links counts, so an unfamiliar browser is not a way round. */
    static boolean isBrowser(Context c, String pkg) {
        if (pkg == null) return false;
        if (Targets.isBrowser(pkg)) return true;
        refresh(c);
        return browsers.contains(pkg);
    }

    static Set<String> allBrowsers(Context c) { refresh(c); return Collections.unmodifiableSet(browsers); }

    private static final String[] PASSING_HINTS = {"packageinstaller", "permissioncontroller", "incallui", "dialer",
            "telecom", "inputmethod", "keyboard", "cellbroadcast", "emergency", "deskclock"};

    static Lockdown.Kind kind(Context c, String pkg) {
        if (pkg == null || pkg.isEmpty() || pkg.equals(c.getPackageName())) return Lockdown.Kind.OWN;
        if (BankGuard.isBank(c, pkg)) return Lockdown.Kind.BANK;
        refresh(c);
        if (Targets.isBlockedApp(pkg) || Targets.isSocialApp(pkg) || RedditGuard.isRedditApp(pkg)
                || GOOGLE_APP.equals(pkg) || isBrowser(c, pkg)) return Lockdown.Kind.RISKY;
        if (homes.contains(pkg) && !passing.contains(pkg)) return Lockdown.Kind.HOME;
        if (passing.contains(pkg)) return Lockdown.Kind.PASSING;
        String p = pkg.toLowerCase(Locale.ROOT);
        for (String h : PASSING_HINTS) if (p.contains(h)) return Lockdown.Kind.PASSING;
        return Lockdown.Kind.OTHER;
    }

    /** Windows that float over an app (keyboard, shade, dialogs) and must not make the guard look away. */
    static boolean isTransient(Context c, String pkg) {
        if (pkg == null) return true;
        if (pkg.equals("android") || pkg.equals("com.android.systemui")) return true;
        refresh(c);                                   // cached: this runs on every window event
        if (keyboards.contains(pkg)) return true;
        String p = pkg.toLowerCase(Locale.ROOT);
        return p.contains("inputmethod") || p.contains("keyboard") || p.contains("honeyboard")
                || p.contains("swiftkey") || p.contains("permissioncontroller");
    }
}
