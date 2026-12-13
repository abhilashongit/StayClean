package com.stayclean;

import android.Manifest;
import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.app.AppOpsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** One quiet screen: how the week looks, what is held tonight, and whether the protection is whole. */
public class MainActivity extends Activity {
    private LimitSheet limitSheet;
    private OrderSheet orderSheet;
    private ScrollView scroller;
    private int cards;
    private boolean entered;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Glass.BG);
        getWindow().setNavigationBarColor(Glass.BG);
        Util.applyPhase(this);
        Util.syncIfStale(this);
    }

    @Override protected void onResume() {
        super.onResume();
        if (limitSheet != null) limitSheet.abort();     // the screen is rebuilt below
        if (orderSheet != null) orderSheet.abort();
        Notes.armWindDown(this);
        render();
    }

    @Override protected void onStart() {
        super.onStart();
        OrderGate.ownScreen = true;
        OrderGate.hide();
    }

    @Override protected void onStop() {
        OrderGate.ownScreen = false;
        super.onStop();
    }

    @Override public void onBackPressed() {
        if (limitSheet != null && limitSheet.isOpen()) limitSheet.dismiss();
        else if (orderSheet != null && orderSheet.isOpen()) orderSheet.dismiss();
        else super.onBackPressed();
    }

    private void render() {
        final Context c = this;
        final int y = scroller == null ? 0 : scroller.getScrollY();
        cards = 0;
        ScrollView sv = new ScrollView(c);
        scroller = sv;
        sv.setVerticalScrollBarEnabled(false);
        Glass.furnish(sv);
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        int side = Glass.dp(c, 22);
        col.setPadding(side, Glass.dp(c, 30), side, Glass.dp(c, 44));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        header(col);
        hero(col);

        section(col, "TONIGHT");
        LinearLayout tonight = card(col);
        toggleRow(tonight);
        divide(tonight);
        limitRow(tonight, Social.Svc.IG);
        divide(tonight);
        limitRow(tonight, Social.Svc.X);
        divide(tonight);
        emergency(tonight);

        section(col, "FOOD");
        food(card(col));

        section(col, "PROTECTION");
        protection(col);

        footer(col);
        setContentView(sv);
        if (y > 0) sv.post(new Runnable() { @Override public void run() { if (scroller != null) scroller.scrollTo(0, y); } });
        entered = true;
    }

    private void header(LinearLayout col) {
        Context c = this;
        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        Glass.Ring mark = new Glass.Ring(c, 2.4f);
        bar.addView(mark, new LinearLayout.LayoutParams(Glass.dp(c, 18), Glass.dp(c, 18)));
        TextView name = Glass.text(c, "STAY CLEAN", R.font.inter_semibold, 13, Glass.TEXT);
        name.setLetterSpacing(0.32f);
        name.setPadding(Glass.dp(c, 10), 0, 0, 0);
        bar.addView(name);
        col.addView(bar, Glass.fill(c, 0));
        TextView a = Glass.text(c, "I\u2019m proud of you.", R.font.inter_semibold, 29, Glass.TEXT);
        a.setLayoutParams(Glass.wrap(c, 30));
        col.addView(a);
        TextView k = Glass.text(c, "Keep rising.", R.font.inter_light, 29, Glass.MUTED);
        k.setLayoutParams(Glass.wrap(c, 2));
        col.addView(k);
    }

    /** The week at a glance: orders used as an arc of glass, and the state of the guard in words. */
    private void hero(LinearLayout col) {
        Context c = this;
        OrderRules.State s = Orders.state(c);
        boolean full = s.used >= s.limit;
        LinearLayout card = card(col);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Glass.dp(c, 20), Glass.dp(c, 20), Glass.dp(c, 20), Glass.dp(c, 20));
        ((LinearLayout.LayoutParams) card.getLayoutParams()).topMargin = Glass.dp(c, 26);

        FrameLayout dial = new FrameLayout(c);
        Glass.Ring ring = new Glass.Ring(c, 7);
        ring.set(Math.min(1f, s.used / (float) s.limit), full ? Glass.AMBER : Glass.TEXT);
        dial.addView(ring, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        TextView n = Glass.text(c, s.used + "/" + s.limit, R.font.inter_light, 23, Glass.TEXT);
        dial.addView(n, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        dial.setContentDescription(s.used + " of " + s.limit + " food orders used this week");
        card.addView(dial, new LinearLayout.LayoutParams(Glass.dp(c, 96), Glass.dp(c, 96)));

        LinearLayout words = new LinearLayout(c);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(Glass.dp(c, 20), 0, 0, 0);
        boolean guard = Util.accessibilityEnabled(c);
        boolean night = Util.blockedNow(c);
        String state = !guard ? "Needs you" : night ? "Locked for the night" : "On guard";
        words.addView(Glass.text(c, state, R.font.inter_semibold, 18, guard ? Glass.TEXT : Glass.AMBER));
        String line = !guard ? "Turn on Guard below to begin."
                : full ? "Orders are done for the week. Kitchen\u2019s open."
                : s.used == 0 ? "No food orders yet this week."
                : (s.limit - s.used) + " food " + (s.limit - s.used == 1 ? "order" : "orders") + " left this week.";
        TextView l = Glass.text(c, line, R.font.inter_regular, 13, Glass.MUTED);
        l.setLayoutParams(Glass.wrap(c, 8));
        words.addView(l);
        card.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    }

    private void section(LinearLayout col, String title) {
        TextView t = Glass.text(this, title, R.font.inter_medium, 11, Glass.FAINT);
        t.setLetterSpacing(0.22f);
        t.setLayoutParams(Glass.wrap(this, 30));
        ((LinearLayout.LayoutParams) t.getLayoutParams()).leftMargin = Glass.dp(this, 6);
        col.addView(t);
    }

    /** A pane that rises into place the first time the screen opens. */
    private LinearLayout card(LinearLayout col) {
        LinearLayout v = Glass.card(this, 12);
        col.addView(v);
        if (!entered && Glass.motion()) {
            v.setAlpha(0f);
            v.setTranslationY(Glass.dp(this, 18));
            v.animate().alpha(1f).translationY(0).setStartDelay(60L * cards++).setDuration(520).setInterpolator(Glass.EASE).start();
        }
        return v;
    }

    private void divide(LinearLayout card) { card.addView(Glass.hairline(this)); }

    /** Label and a soft second line on the left, one thing on the right. */
    private LinearLayout row(LinearLayout parent, String label, String desc, View end) {
        Context c = this;
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, Glass.dp(c, 15), 0, Glass.dp(c, 15));
        r.setMinimumHeight(Glass.dp(c, 66));
        LinearLayout mid = new LinearLayout(c);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.addView(Glass.text(c, label, R.font.inter_medium, 16, Glass.TEXT));
        TextView d = Glass.text(c, desc, R.font.inter_regular, 12.5f, Glass.MUTED);
        d.setLayoutParams(Glass.wrap(c, 5));
        mid.addView(d);
        r.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (end != null) {
            LinearLayout.LayoutParams p = end.getLayoutParams() instanceof LinearLayout.LayoutParams
                    ? (LinearLayout.LayoutParams) end.getLayoutParams()
                    : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            p.leftMargin = Glass.dp(c, 14);
            r.addView(end, p);
        }
        parent.addView(r);
        return r;
    }

    private TextView value(String s, boolean strong) {
        return Glass.text(this, s, strong ? R.font.inter_semibold : R.font.inter_regular, 14, strong ? Glass.TEXT : Glass.FAINT);
    }

    private void switchRow(LinearLayout parent, String label, String desc, boolean on, final Runnable flip, final boolean allowed) {
        final GlassSwitch sw = new GlassSwitch(this, on);
        sw.setContentDescription(label);
        LinearLayout r = row(parent, label, desc, sw);
        View.OnClickListener l = new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!allowed) return;
                sw.setOn(!sw.isOn(), true);
                flip.run();
                sw.postDelayed(new Runnable() { @Override public void run() { render(); } }, 440);
            }
        };
        r.setOnClickListener(l);
        sw.setOnClickListener(l);
    }

    /** Night lock for Instagram + X: switch on any time, off only between 6 am and 11 pm. */
    private void toggleRow(LinearLayout parent) {
        final Context c = this;
        final boolean on = Util.socialOn(c);
        final boolean canOff = Util.canDisableSocial(c);
        String desc = on && !canOff ? "Instagram and X, held until morning" : "Instagram and X, 11 pm to 5 am";
        switchRow(parent, "Night lock", desc, on, new Runnable() { @Override public void run() {
            if (!on) Util.setSocialOn(c, true); else if (Util.canDisableSocial(c)) Util.setSocialOn(c, false);
        } }, !on || canOff);
    }

    private void limitRow(LinearLayout parent, final Social.Svc svc) {
        boolean usedToday = Util.socialLimitChangedToday(this, svc);
        LinearLayout r = row(parent, svc.label + " time", SocialLimit.label(Util.socialLimitMs(this, svc)) + " in every 30",
                value(usedToday ? "Changed today" : "Change", !usedToday));
        r.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (Util.socialLimitChangedToday(MainActivity.this, svc)) {
                    Toast.makeText(MainActivity.this, "Already changed today. Back tomorrow.", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (limitSheet == null) limitSheet = new LimitSheet(MainActivity.this, new Runnable() { @Override public void run() { render(); } });
                limitSheet.show(svc);
            }
        });
    }

    /** Emergency access: 5 minutes for the night, Instagram and X together. A slide to start, on purpose. */
    private void emergency(LinearLayout parent) {
        final Context c = this;
        boolean on = Emergency.allowsNow(c), can = Emergency.canStart(c), night = Util.socialNightNow(c);
        long left = Emergency.remainingMs(c);
        String desc;
        TextView end;
        if (on) { desc = "Running, for Instagram and X together"; end = value(Emergency.clock(left) + " left", true); }
        else if (night && left <= 0) { desc = "Used for tonight. Rest well."; end = value("Used", false); }
        else if (night) { desc = Emergency.clock(left) + " for the night, counted only while open"; end = null; }
        else { desc = "5 minutes during quiet hours"; end = value("From 11 pm", false); }
        row(parent, "Emergency access", desc, end);
        if (!on && night && can && left > 0) {
            SlideConfirm slide = new SlideConfirm(c, "Slide to start", new Runnable() { @Override public void run() {
                Emergency.start(c);
                getWindow().getDecorView().postDelayed(new Runnable() { @Override public void run() { render(); } }, 250);
            } });
            LinearLayout.LayoutParams p = Glass.fill(c, 0);
            p.bottomMargin = Glass.dp(c, 12);
            parent.addView(slide, p);
        }
    }

    private void food(LinearLayout parent) {
        final Context c = this;
        OrderRules.State s = Orders.state(c);
        String desc = s.nextLimit > 0 ? s.nextLimit + " a week from Monday"
                : s.limit >= OrderRules.MAX_LIMIT ? "The most the app allows"
                : "One more opens with a written reason";
        LinearLayout r = row(parent, "Weekly orders", desc, value(s.limit + " a week", true));
        r.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (orderSheet == null) orderSheet = new OrderSheet(MainActivity.this, new Runnable() { @Override public void run() { render(); } });
                orderSheet.show();
            }
        });
        divide(parent);
        row(parent, "Night kitchen", "Swiggy and Zomato stay closed 12 to 5 am", value("Always", false));
    }

    /** Bank Pass plus the six switches Android needs. Order matters: the lock-in starts once Guard is on. */
    private void protection(LinearLayout col) {
        final Context c = this;
        final boolean bank = BankGuard.enabled(c);
        boolean cover = Settings.canDrawOverlays(c), usage = hasUsage();

        if (bank && (!cover || !usage)) {
            LinearLayout warn = card(col);
            TextView w = Glass.text(c, "Turn on Cover screen and Backup guard. Without them the phone stays open after a bank app.",
                    R.font.inter_medium, 13, Glass.AMBER);
            w.setPadding(0, Glass.dp(c, 10), 0, Glass.dp(c, 10));
            warn.addView(w);
        }

        LinearLayout pass = card(col);
        switchRow(pass, "Bank Pass", bank ? "Steps aside for banks, then covers browsers at once and the rest in a minute"
                : "Off, so banks may refuse to open", bank, new Runnable() { @Override public void run() {
            BankGuard.setEnabled(c, !bank);
            GuardService.refilter();
        } }, true);

        LinearLayout setup = card(col);
        // Order matters: the lock-in of this app's settings pages starts once Guard is on.
        if (Build.VERSION.SDK_INT >= 33) {
            step(setup, "Notifications", "Keeps the guard visible and alive",
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == 0,
                    new Runnable() { public void run() { requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1); } });
            divide(setup);
        }
        step(setup, "Cover screen", "Display over other apps", cover,
                new Runnable() { public void run() { open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); } });
        divide(setup);
        step(setup, "Backup guard", "Usage access, takes over if Guard is off", usage,
                new Runnable() { public void run() { open(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)); } });
        divide(setup);
        final DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE);
        final ComponentName admin = new ComponentName(c, AdminReceiver.class);
        step(setup, "Lock uninstall", "Device admin must be removed first", dpm.isAdminActive(admin),
                new Runnable() { public void run() {
                    open(new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                            .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Stops Stay Clean from being uninstalled on a whim."));
                } });
        divide(setup);
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        step(setup, "Stay alive", "Battery: unrestricted", pm.isIgnoringBatteryOptimizations(getPackageName()),
                new Runnable() { public void run() { open(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))); } });
        divide(setup);
        boolean acc = Util.accessibilityEnabled(c);
        step(setup, "Guard", "Accessibility, does the closing and counting", acc,
                new Runnable() { public void run() { open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); } });

        if (!acc && Build.VERSION.SDK_INT >= 33) note(col, "If Guard is greyed out: Settings, Apps, Stay Clean, three dots, Allow restricted settings.");
    }

    private void step(LinearLayout parent, String label, String desc, boolean ok, final Runnable action) {
        TextView end;
        if (ok) end = value("On", false);
        else {
            end = Glass.button(this, "Set up", true, action);
            end.setTextSize(13);
            end.setMinHeight(Glass.dp(this, 36));
            end.setPadding(Glass.dp(this, 16), Glass.dp(this, 8), Glass.dp(this, 16), Glass.dp(this, 8));
        }
        LinearLayout r = row(parent, label, desc, end);
        if (!ok) r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { action.run(); } });
    }

    private void note(LinearLayout col, String s) {
        TextView t = Glass.text(this, s, R.font.inter_regular, 12, Glass.FAINT);
        t.setLayoutParams(Glass.wrap(this, 14));
        ((LinearLayout.LayoutParams) t.getLayoutParams()).leftMargin = Glass.dp(this, 6);
        col.addView(t);
    }

    private void footer(LinearLayout col) {
        note(col, "From 11 pm to 6 am, this app\u2019s settings pages stay shut. Updates install any time.");
        TextView chai = Glass.button(this, "Buy me a chai \u00b7 \u20b910", false, new Runnable() { @Override public void run() { supportChai(); } });
        chai.setTextSize(13);
        col.addView(chai, Glass.wrap(this, 22));
        note(col, diagText());
    }

    private String diagText() {
        String v = "";
        try { v = "v" + getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Throwable ignored) {}
        StringBuilder s = new StringBuilder(v);
        if (Diag.reads == 0 && Diag.misses == 0) s.append("\nBrowser check: no browser seen yet");
        else if (Diag.reads > 0) s.append("\nBrowser check: reading (").append(Diag.reads).append(")");
        else s.append("\nBrowser check: cannot read the address bar (").append(Diag.misses).append(")");
        if (Diag.foodLooks > 0) s.append("\nFood check: ").append(Diag.foodLooks).append(" looks, ")
                .append(Diag.foodCheckouts).append(" checkouts, ").append(Diag.foodPlaced).append(" orders seen");
        if (Diag.redditScans > 0) s.append("\nReddit check: ").append(Diag.redditScans).append(" looks, ")
                .append(Diag.redditPages).append(" community pages, ").append(Diag.redditClosed).append(" closed, ")
                .append(Diag.redditSearches).append(" searches stopped");
        if (Diag.bankPauses > 0) s.append("\nBank Pass: stepped aside ").append(Diag.bankPauses).append("x");
        if (!Diag.redditScreens.isEmpty()) s.append("\nReddit screens seen:").append(Diag.redditScreensText());
        if (Diag.morningShown > 0) s.append("\nMorning glow: shown ").append(Diag.morningShown).append("x");
        if (Diag.lastAction.length() > 0) s.append("\nLast close: ").append(Diag.lastAction);
        return s.toString();
    }

    private void supportChai() {
        Uri u = Uri.parse("upi://pay?pa=theabhilashkar@okhdfcbank&pn=Stay%20Clean&am=10.00&cu=INR&tn=Stay%20Clean%20support");
        try {
            startActivity(Intent.createChooser(new Intent(Intent.ACTION_VIEW, u), "Pay \u20b910 with"));
        } catch (Throwable t) {
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(android.content.ClipData.newPlainText("UPI ID", "theabhilashkar@okhdfcbank"));
                android.widget.Toast.makeText(this, "UPI ID copied", android.widget.Toast.LENGTH_SHORT).show();
            } catch (Throwable ignored) {}
        }
    }

    private void open(Intent i) {
        try { startActivity(i); } catch (Throwable t) {
            try { startActivity(new Intent(Settings.ACTION_SETTINGS)); } catch (Throwable ignored) {}
        }
    }

    private boolean hasUsage() {
        try {
            AppOpsManager a = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
            return a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), getPackageName())
                    == AppOpsManager.MODE_ALLOWED;
        } catch (Throwable t) { return false; }
    }
}
