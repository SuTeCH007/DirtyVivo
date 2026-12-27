package com.dirtyvivo;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;

/**
 * Foreground service that runs the root+KernelSU flow (manual "run now" or
 * auto-run once Shizuku is up). Running in a foreground service prevents the
 * app process from being frozen when the SU manager is brought to the
 * foreground by ksud late-load.
 */
public class AutoRunService extends Service {
    public static final String PREFS = "dirtyvivo";
    public static final String PREF_AUTORUN = "autorun";
    public static final String PREF_LAST_LOG = "last_log";
    public static final String PREF_DISABLE_MODULES = "disable_modules";
    public static final String PREF_AUTORUN_FAILS = "autorun_fail_count";
    public static final String PREF_PARKED = "parked";
    public static final String PREF_LAST_ERROR = "last_error";
    public static final String EXTRA_RUN_NOW = "run_now";
    private static final String CHANNEL = "dirtyvivo_autorun";
    private static final int NOTIF_ID = 1001;

    private volatile boolean stop = false;
    private volatile boolean manualRequested = false;
    private Thread worker;
    private String lastNotifText = "";

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(ThemeHelper.wrap(LocaleHelper.wrap(newBase)));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        ProfileStore.init(this);
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "DirtyVivo",
                    NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(ch);
        }
    }

    private Notification.Builder builder() {
        if (Build.VERSION.SDK_INT >= 26) {
            return new Notification.Builder(this, CHANNEL);
        }
        return new Notification.Builder(this);
    }

    private Notification buildWaiting() {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        Intent openHelper = ShizukuShell.helperLaunchIntent(this);
        PendingIntent piHelper = PendingIntent.getActivity(this, 2001, openHelper, flags);
        Intent dev = new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
        PendingIntent piDev = PendingIntent.getActivity(this, 2002, dev, flags);
        return builder()
                .setContentTitle(getString(R.string.notif_waiting_title))
                .setContentText(getString(R.string.notif_waiting_text))
                .setStyle(new Notification.BigTextStyle().bigText(getString(R.string.notif_waiting_text)))
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setOngoing(true)
                .addAction(android.R.drawable.ic_menu_manage, getString(R.string.notif_action_open_shizuku), piHelper)
                .addAction(android.R.drawable.ic_menu_preferences, getString(R.string.notif_action_wireless_debug), piDev)
                .build();
    }

    private Notification build(String title, String text) {
        return builder().setContentTitle(title)
                .setContentText(text)
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setOngoing(true)
                .build();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getBooleanExtra(EXTRA_RUN_NOW, false)) {
            manualRequested = true;
        }
        SharedPreferences sp = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        boolean enabled = sp.getBoolean(PREF_AUTORUN, false);
        if (!enabled && !manualRequested) {
            stopSelf();
            return START_NOT_STICKY;
        }
        Notification n = manualRequested
                ? build(getString(R.string.notif_working_title), getString(R.string.notif_working_text))
                : buildWaiting();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, n);
        }
        if (worker == null) {
            worker = new Thread(this::loop, "dirtyvivo-worker");
            worker.setDaemon(true);
            worker.start();
        }
        return START_STICKY;
    }

    private void loop() {
        Context ctx = this;
        SharedPreferences sp = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int attempts = 0;
        while (!stop) {
            boolean manual = manualRequested;
            manualRequested = false;
            boolean enabled = sp.getBoolean(PREF_AUTORUN, false);
            if (!manual && !enabled) break;

            if (DeviceSupport.isPortPending()) {
                if (!manual) sp.edit().putBoolean(PREF_AUTORUN, false).apply();
                notifyDone(getString(R.string.notif_port_pending));
                break;
            }
            if (!DeviceSupport.isSupported()) {
                if (!manual) sp.edit().putBoolean(PREF_AUTORUN, false).apply();
                notifyDone(getString(R.string.notif_unsupported));
                break;
            }
            DeviceSupport.Profile devProf = DeviceSupport.current();
            if (!manual && devProf != null && !devProf.tested) {
                RootFlow.flog(ctx, "auto-run skipped: untested firmware profile " + devProf.id);
                notifyDone(getString(R.string.notif_untested));
                break;
            }
            if (!manual && sp.getInt(PREF_AUTORUN_FAILS, 0) >= 2) {
                sp.edit().putBoolean(PREF_AUTORUN, false).apply();
                notifyDone(getString(R.string.notif_autorun_disabled));
                break;
            }

            if (manual && !ShizukuShell.isRunning()) {
                notifyDone(getString(R.string.notif_no_shizuku));
                break;
            }
            if (manual && !ShizukuShell.isGranted()) {
                notifyDone(getString(R.string.notif_no_perm));
                break;
            }
            if (ShizukuShell.isRunning() && ShizukuShell.isGranted()) {
                if (RootFlow.isAlreadyRooted()) {
                    RootFlow.flog(ctx, "Root / KernelSU is already active — nothing to do.");
                    notifyDone(getString(R.string.notif_done_already));
                    if (!manual && enabled) {
                        break;
                    }
                    if (!enabled) break;
                    sleepQuiet(2500);
                    continue;
                }
                Preflight.Result pre = Preflight.check(ctx, devProf);
                RootFlow.flog(ctx, "preflight: " + (pre.ok ? "OK" : "FAILED"));
                for (Preflight.Gate g : pre.gates) {
                    RootFlow.flog(ctx, "  " + (g.state == Preflight.State.OK ? "OK" :
                            (g.state == Preflight.State.FAIL ? "FAIL" : "SKIP")) + " " + g.id + ": " + g.detail);
                }
                if (!pre.ok) {
                    StringBuilder err = new StringBuilder("preflight failed:");
                    for (Preflight.Gate g : pre.gates) {
                        if (g.state == Preflight.State.FAIL) err.append(" ").append(g.id);
                    }
                    sp.edit().putString(PREF_LAST_ERROR, err.toString()).apply();
                    if (!manual) sp.edit().putBoolean(PREF_AUTORUN, false).apply();
                    notifyDone(getString(R.string.notif_preflight_failed));
                    break;
                }
                attempts++;
                final StringBuilder log = new StringBuilder();
                updateNotif(getString(R.string.notif_working_title), getString(R.string.notif_working_text));
                boolean ok = RootFlow.run(ctx, s -> {
                    log.append(s).append('\n');
                    int stepRes = StepMapper.resForLog(s);
                    if (stepRes != 0) {
                        updateNotif(getString(R.string.notif_working_title), getString(stepRes));
                    }
                });
                // KernelSU/manager was brought to the foreground to receive its driver fd;
                // bring DirtyVivo back so the user sees the result (manual run only).
                if (manual) bringAppToFront(ctx);
                String fullLog = log.toString();
                if (fullLog.length() > 32768) fullLog = fullLog.substring(fullLog.length() - 32768);
                sp.edit().putString(PREF_LAST_LOG, fullLog).apply();
                if (ok) {
                    sp.edit().putInt(PREF_AUTORUN_FAILS, 0).putString(PREF_LAST_ERROR, "").apply();
                    notifyDone(getString(R.string.notif_done_rooted));
                    break;
                }
                sp.edit().putString(PREF_LAST_ERROR,
                        sp.getBoolean(PREF_PARKED, false) ? "PARKED partial root state" : "exploit run failed (see log)").apply();
                RootFlow.flog(ctx, "attempt " + attempts + " failed (manual=" + manual + ")");
                if (manual) {
                    boolean parked = sp.getBoolean(PREF_PARKED, false);
                    notifyDone(getString(parked ? R.string.notif_parked : R.string.notif_failed));
                    break;
                }
                int fails = sp.getInt(PREF_AUTORUN_FAILS, 0) + 1;
                sp.edit().putInt(PREF_AUTORUN_FAILS, fails).apply();
                if (fails >= 2 || attempts >= 2) {
                    sp.edit().putBoolean(PREF_AUTORUN, false).apply();
                    RootFlow.flog(ctx, "auto-run disabled after " + fails + " failed run(s)");
                    boolean parked = sp.getBoolean(PREF_PARKED, false);
                    notifyDone(getString(parked ? R.string.notif_parked : R.string.notif_autorun_disabled));
                    break;
                }
                sleepQuiet(15000);
                continue;
            }
            sleepQuiet(2500);
        }
        stopSelf();
    }

    /** Returns the user to DirtyVivo after the SU manager was launched for driver-fd setup. */
    private void bringAppToFront(Context ctx) {
        try {
            Intent i = new Intent(ctx, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            ctx.startActivity(i);
            RootFlow.flog(ctx, "return-to-app: launch intent sent");
        } catch (Throwable t) {
            RootFlow.flog(ctx, "return-to-app: launch intent failed: " + t);
        }
        try {
            Thread.sleep(600);
            if (ShizukuShell.isRunning() && ShizukuShell.isGranted()) {
                ShizukuShell.exec("am start -n " + ctx.getPackageName() + "/.MainActivity", 10000, null);
                RootFlow.flog(ctx, "return-to-app: shell am start sent");
            }
        } catch (Throwable t) {
            RootFlow.flog(ctx, "return-to-app: shell fallback failed: " + t);
        }
    }

    private void updateNotif(String title, String text) {
        try {
            if (text.equals(lastNotifText)) return;
            lastNotifText = text;
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            Notification n = builder().setContentTitle(title)
                    .setContentText(text)
                    .setStyle(new Notification.BigTextStyle().bigText(text))
                    .setSmallIcon(android.R.drawable.ic_lock_lock)
                    .setOngoing(true)
                    .build();
            nm.notify(NOTIF_ID, n);
        } catch (Throwable ignored) {
        }
    }

    private void sleepQuiet(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            stop = true;
        }
    }

    private void notifyDone(String text) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        Notification n = builder().setContentTitle("DirtyVivo")
                .setContentText(text)
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .build();
        nm.notify(NOTIF_ID + 1, n);
    }

    @Override
    public void onDestroy() {
        stop = true;
        if (worker != null) worker.interrupt();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
