package com.dirtyvivo;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

/**
 * Foreground service that runs the root+KernelSU flow (manual "run now" or
 * auto-run once Shizuku is up).  Running in a foreground service prevents the
 * app process from being frozen when KernelSU Next Manager is brought to the
 * foreground by ksud late-load.
 */
public class AutoRunService extends Service {
    public static final String PREFS = "dirtyvivo";
    public static final String PREF_AUTORUN = "autorun";
    public static final String PREF_LAST_LOG = "last_log";
    public static final String EXTRA_RUN_NOW = "run_now";
    private static final String CHANNEL = "dirtyvivo_autorun";
    private static final int NOTIF_ID = 1001;

    private volatile boolean stop = false;
    private volatile boolean manualRequested = false;
    private Thread worker;
    private String lastNotifText = "";

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "DirtyVivo",
                    NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(ch);
        }
    }

    private Notification build(String title, String text) {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(this, CHANNEL);
        } else {
            b = new Notification.Builder(this);
        }
        return b.setContentTitle(title)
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
                ? build("DirtyVivo pracuje…", "Spúšťam kroky (root + KernelSU)")
                : build("DirtyVivo čaká na Shizuku…", "Spusti Shevery → bezdrôtové ladenie");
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

            if (manual && !ShizukuShell.isRunning()) {
                notifyDone("Shizuku nebeží — spusti Shevery (bezdrôtové ladenie)");
                break;
            }
            if (manual && !ShizukuShell.isGranted()) {
                notifyDone("Chýba Shizuku oprávnenie — otvor DirtyVivo a povoľ ho");
                break;
            }
            if (ShizukuShell.isRunning() && ShizukuShell.isGranted()) {
                if (RootFlow.isAlreadyRooted()) {
                    notifyDone("Root / KernelSU je už aktívne");
                    if (!manual && enabled) {
                        break;
                    }
                    if (!enabled) break;
                    sleepQuiet(2500);
                    continue;
                }
                attempts++;
                final StringBuilder log = new StringBuilder();
                updateNotif("DirtyVivo pracuje…", "Spúšťam kroky (root + KernelSU)");
                boolean ok = RootFlow.run(ctx, s -> {
                    log.append(s).append('\n');
                    String step = extractStep(s);
                    if (step != null) updateNotif("DirtyVivo pracuje…", step);
                });
                sp.edit().putString(PREF_LAST_LOG, log.toString()).apply();
                if (ok) {
                    notifyDone("Root + KernelSU sú aktívne");
                    break;
                }
                RootFlow.flog(ctx, "attempt " + attempts + " failed (manual=" + manual + ")");
                if (manual || attempts >= 2) {
                    notifyDone("Zlyhalo — otvor DirtyVivo a pozri log");
                    break;
                }
                sleepQuiet(15000);
                continue;
            }
            sleepQuiet(2500);
        }
        if (!manualRequested && !stop) {
            // nothing pending; stop foreground
        }
        stopSelf();
    }

    private void updateNotif(String title, String text) {
        try {
            if (text.equals(lastNotifText)) return;
            lastNotifText = text;
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                b = new Notification.Builder(this, CHANNEL);
            } else {
                b = new Notification.Builder(this);
            }
            Notification n = b.setContentTitle(title)
                    .setContentText(text)
                    .setStyle(new Notification.BigTextStyle().bigText(text))
                    .setSmallIcon(android.R.drawable.ic_lock_lock)
                    .setOngoing(true)
                    .build();
            nm.notify(NOTIF_ID, n);
        } catch (Throwable ignored) {
        }
    }

    private static String extractStep(String s) {
        String[] lines = s.split("\n");
        String best = null;
        for (String l0 : lines) {
            String l = l0.trim();
            if (l.contains("--- krok")) {
                String t = l.replace("---", "").trim();
                if (t.startsWith("krok ")) {
                    t = "Krok " + t.substring(5);
                }
                best = t;
            } else if (l.startsWith("HOTOVO")) {
                best = "HOTOVO — KernelSU + su aktívne";
            } else if (l.startsWith("CHYBA") || l.startsWith("ERR:") || l.startsWith("EXCEPTION")) {
                best = l;
            } else if (l.startsWith("POZOR")) {
                best = l;
            }
        }
        return best;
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
        Notification n;
        if (Build.VERSION.SDK_INT >= 26) {
            n = new Notification.Builder(this, CHANNEL)
                    .setContentTitle("DirtyVivo")
                    .setContentText(text)
                    .setSmallIcon(android.R.drawable.ic_lock_lock)
                    .build();
        } else {
            n = new Notification.Builder(this)
                    .setContentTitle("DirtyVivo")
                    .setContentText(text)
                    .setSmallIcon(android.R.drawable.ic_lock_lock)
                    .build();
        }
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
