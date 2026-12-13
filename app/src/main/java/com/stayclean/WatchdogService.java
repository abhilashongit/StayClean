package com.stayclean;

import android.app.AppOpsManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.WindowManager;

/**
 * Second line of defence. Always running (foreground service), re-armed by alarms and boot.
 * If the accessibility guard is not alive at night, it takes over using Usage Access + an overlay.
 */
public class WatchdogService extends Service {
    private static final String CH = "guard", CH_RESUME = "resume";
    static final String ACTION_BANK_WATCH = "com.stayclean.BANK_WATCH";
    private static final int N_RESUME = 8;
    private boolean resumeShown;
    private long lastRemind;
    private static final long REMIND_EVERY_MS = 10 * 60_000L;
    private android.content.BroadcastReceiver unlockRx;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final FgTracker fg = new FgTracker();
    private long lastQuery;
    static volatile boolean running;
    private static volatile WatchdogService self;

    /** Cancel the "switch me back on" prompt (the guard is alive again). */
    static void cancelResume(Context c) {
        try { ((NotificationManager) c.getSystemService(NOTIFICATION_SERVICE)).cancel(N_RESUME); } catch (Throwable ignored) {}
        try { new Handler(Looper.getMainLooper()).post(new Runnable() { @Override public void run() { ResumeCard.hide(); LockCover.hide(); } }); } catch (Throwable ignored) {}
    }

    /** Check right now (the guard just stopped), without restarting the service. */
    static void poke() {
        final WatchdogService w = self;
        if (w != null) w.h.post(new Runnable() { @Override public void run() { w.h.removeCallbacks(w.tick); w.h.post(w.tick); } });
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long delay = 10_000;
            try {
                boolean paused = BankGuard.isPaused(WatchdogService.this);
                boolean gap = GuardGap.open(WatchdogService.this);          // set up, but accessibility is off
                Schedule.Phase ph = Util.phaseNow(WatchdogService.this);
                if (ph != Schedule.Phase.ACTIVE && !paused && !gap) { LockCover.hide(); stopSelf(); return; }

                if (paused) delay = bankWatch();
                if (gap) delay = Math.min(delay, lockdown());
                else {
                    LockCover.hide();
                    if (Util.accessibilityEnabled(WatchdogService.this)) GuardGap.close(WatchdogService.this);
                }

                if (ph == Schedule.Phase.ACTIVE && GuardService.alive && !paused && !gap) {
                    delay = 60_000;                           // primary is healthy: a rare liveness check
                } else if (ph == Schedule.Phase.ACTIVE && !GuardService.alive && !LockCover.isShowing()
                        && (Util.blockedNow(WatchdogService.this) || Util.socialNightNow(WatchdogService.this))) {
                    PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
                    if (pm.isInteractive()) { fallback(); delay = Math.min(delay, 800); } else delay = Math.min(delay, 30_000);
                }
            } catch (Throwable ignored) {}
            h.postDelayed(this, delay);
        }
    };

    /**
     * While the guard is off: browsers and guarded apps are covered at once, and after one minute everything
     * except calls, messages, banks and Settings. Needs usage access and "display over other apps".
     */
    private long lockdown() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null && !pm.isInteractive()) {
            GuardGap.start(this);                  // the screen is off: whatever the bank needed is done
            LockCover.hide();
            return 4_000;
        }
        updateForeground();
        String cur = fg.current();
        String handoff = GuardGap.handoff(this);
        Lockdown.Kind kind = cur == null ? Lockdown.Kind.OWN : Apps.kind(this, cur);
        for (String p : fg.visible())                       // split screen must not hide a browser
            if (!p.equals(handoff) && Apps.kind(this, p) == Lockdown.Kind.RISKY) { kind = Lockdown.Kind.RISKY; cur = p; }

        boolean wasRunning = GuardGap.since(this) != 0;
        if (Lockdown.startsClock(kind)) GuardGap.start(this);
        long since = GuardGap.since(this), now = SystemClock.elapsedRealtime();
        boolean cover = Lockdown.cover(kind, since, now, cur != null && cur.equals(handoff));
        if (cover) LockCover.show(this, since != 0 && now - since >= Lockdown.GRACE_MS);
        else LockCover.hide();
        if (!wasRunning && since != 0) { resumeShown = true; remind(!cover); }   // the notification counts the minute down
        return 500;
    }

    /** While Bank Pass has the guard switched off: notice when you leave the bank app, then prompt to resume. */
    private long bankWatch() {
        try {
            updateForeground();
            String cur = fg.current();
            String bank = BankGuard.pausedFor(WatchdogService.this);
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            boolean screenOff = pm != null && !pm.isInteractive();
            boolean leftBank = cur != null && !cur.isEmpty() && !cur.equals(bank) && !cur.equals(getPackageName());
            boolean timeout = System.currentTimeMillis() - BankGuard.pausedSince(WatchdogService.this) > 10 * 60_000L;
            boolean inBank = cur != null && BankGuard.isBank(WatchdogService.this, cur);
            if (!resumeShown && (leftBank || screenOff || timeout)) {
                resumeShown = true;
                remind(!screenOff);
            } else if (resumeShown && !screenOff && !inBank
                    && System.currentTimeMillis() - lastRemind >= REMIND_EVERY_MS) {
                remind(true);
            }
        } catch (Throwable ignored) {}
        return resumeShown ? 5_000 : 1_500;
    }

    /** A fresh, gentle nudge: the notification re-alerts with a new line, and (card) the calm card rises. */
    private void remind(boolean card) {
        lastRemind = System.currentTimeMillis();
        String text = "Browsers are covered until it is back. Everything else follows after a minute.\n" + ResumeCard.line();
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(CH_RESUME, "Resume protection", NotificationManager.IMPORTANCE_HIGH);
            ch.setSound(null, (android.media.AudioAttributes) null);
            ch.enableVibration(true);
            ch.setVibrationPattern(new long[]{0, 35, 90, 35});
            nm.createNotificationChannel(ch);
            PendingIntent pi = PendingIntent.getActivity(this, 1, ResumeCard.switchIntent(this),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification.Builder b = new Notification.Builder(this, CH_RESUME);
            long since = GuardGap.since(this);
            long left = since == 0 ? 0 : Lockdown.GRACE_MS - (SystemClock.elapsedRealtime() - since);
            if (left > 0) {                                   // a live countdown to the full cover
                b.setUsesChronometer(true).setChronometerCountDown(true).setShowWhen(true)
                        .setWhen(System.currentTimeMillis() + left);
            }
            Notification n = b
                    .setSmallIcon(R.drawable.ic_stat)
                    .setContentTitle("Stay Clean is paused")
                    .setContentText(text)
                    .setStyle(new Notification.BigTextStyle().bigText(text))
                    .setColor(0xFFE8A15A)
                    .setOngoing(true)
                    .setOnlyAlertOnce(false)
                    .setContentIntent(pi)
                    .addAction(new Notification.Action.Builder(null, "Switch back on", pi).build())
                    .build();
            nm.notify(N_RESUME, n);
        } catch (Throwable ignored) {}
        if (card && !LockCover.isShowing()) { try { ResumeCard.show(this, text); } catch (Throwable ignored) {} }
    }

    @Override public void onCreate() {
        super.onCreate();
        running = true;
        self = this;
        goForeground();
        unlockRx = new android.content.BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                try {
                    if (!BankGuard.isPaused(WatchdogService.this) || !resumeShown) return;
                    updateForeground();
                    if (BankGuard.isBank(WatchdogService.this, fg.current())) return;   // never interrupt banking
                    remind(true);
                } catch (Throwable ignored) {}
            }
        };
        try { registerReceiver(unlockRx, new android.content.IntentFilter(Intent.ACTION_USER_PRESENT)); } catch (Throwable ignored) {}
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        goForeground();
        if (Util.phaseNow(this) != Schedule.Phase.ACTIVE && !BankGuard.isPaused(this) && !GuardGap.open(this)) {
            stopSelf(); return START_NOT_STICKY;
        }
        h.removeCallbacks(tick);
        h.post(tick);
        return START_STICKY;
    }

    private void goForeground() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(CH, "Guard", NotificationManager.IMPORTANCE_MIN));
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(this, CH)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("Stay Clean")
                .setContentText(GuardGap.open(this) ? "Covering until Stay Clean is back on" : "On duty until 5 am IST")
                .setOngoing(true)
                .setContentIntent(open)
                .build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(7, n);
    }

    private void fallback() {
        boolean usage = hasUsageAccess();
        boolean overlay = Settings.canDrawOverlays(this);
        Targets.Enforcer e = Targets.chooseEnforcer(false, usage, overlay);
        if (e == Targets.Enforcer.NONE) return;
        updateForeground();
        final String pkg = fg.current();
        boolean food = Targets.isBlockedApp(pkg) && Util.blockedNow(this);
        boolean social = Targets.isSocialApp(pkg) && Util.socialNightNow(this);
        if (social && Emergency.allowsNow(this)) { social = Emergency.sample(this, true) <= 0; } else Emergency.idle(this);
        if (!food && !social) return;
        if (e == Targets.Enforcer.FALLBACK_OVERLAY) {
            Overlay.show(this, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, pkg,
                    social ? RiseLines.Kind.SOCIAL : RiseLines.Kind.FOOD,
                    social ? "Resting until morning." : "Food apps rest until morning.", new Runnable() {
                @Override public void run() { goHome(); }
            });
        } else {
            goHome();
            Overlay.killApp(this, pkg);
        }
    }

    private void updateForeground() {
        UsageStatsManager u = (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);
        long now = System.currentTimeMillis();
        long from = lastQuery == 0 ? now - 2 * 3_600_000L : Math.min(lastQuery, now) - 1000;
        UsageEvents ev = u.queryEvents(from, now);
        UsageEvents.Event e = new UsageEvents.Event();
        while (ev != null && ev.hasNextEvent()) {
            ev.getNextEvent(e);
            fg.onEvent(e.getPackageName(), e.getClassName(), e.getEventType());
        }
        lastQuery = now;
    }

    private boolean hasUsageAccess() {
        try {
            AppOpsManager a = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
            return a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), getPackageName())
                    == AppOpsManager.MODE_ALLOWED;
        } catch (Throwable t) { return false; }
    }

    private void goHome() {
        try {
            startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Throwable ignored) {}
    }

    @Override public void onTaskRemoved(Intent rootIntent) {
        if (Util.phaseNow(this) == Schedule.Phase.ACTIVE || GuardGap.open(this)) Util.armAlarm(this, 1000);
        super.onTaskRemoved(rootIntent);
    }

    @Override public void onDestroy() {
        try { if (unlockRx != null) unregisterReceiver(unlockRx); } catch (Throwable ignored) {}
        ResumeCard.hide();
        LockCover.hide();
        running = false;
        self = null;
        h.removeCallbacks(tick);
        if (Util.phaseNow(this) == Schedule.Phase.ACTIVE || GuardGap.open(this)) Util.armAlarm(this, 1500);   // died early: come back
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
