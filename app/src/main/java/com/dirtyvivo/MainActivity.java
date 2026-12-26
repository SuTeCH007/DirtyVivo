package com.dirtyvivo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.Menu;
import android.view.View;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private static final int REQ_PERM = 1001;
    private static final String KSU_PKG = "com.rifsxd.ksunext";
    private static final int C_LIME = 0xFFAEEA00;
    private static final int C_YELLOW = 0xFFFFC857;
    private static final int C_GREY = 0xFF9AA0A8;
    private static final int C_RED = 0xFFFF5A5F;

    private TextView tvStatusPill;
    private View statusDot;
    private View statusPill;
    private TextView tvHeadline;
    private TextView tvSub;
    private TextView tvDevice;
    private TextView tvBuild;
    private TextView tvKernel;
    private View stepBox;
    private TextView tvStep;
    private TextView btnRun;
    private TextView tvRunHint;
    private TextView tvKsuDesc;
    private TextView btnOpenKsu;
    private Switch swAutorun;
    private TextView tvLog;
    private ScrollView logScroll;
    private TextView btnCopyLog;
    private TextView btnClearLog;
    private ImageButton btnMenu;

    private SharedPreferences sp;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private String lastShownLog = "";
    private boolean lastRunning = false;

    private final Runnable poller = new Runnable() {
        @Override
        public void run() {
            tick();
            ui.postDelayed(this, 800);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        sp = getSharedPreferences(AutoRunService.PREFS, MODE_PRIVATE);

        tvStatusPill = findViewById(R.id.tvStatusPill);
        statusDot = findViewById(R.id.statusDot);
        statusPill = (View) tvStatusPill.getParent();
        tvHeadline = findViewById(R.id.tvHeadline);
        tvSub = findViewById(R.id.tvSub);
        tvDevice = findViewById(R.id.tvDevice);
        tvBuild = findViewById(R.id.tvBuild);
        tvKernel = findViewById(R.id.tvKernel);
        stepBox = findViewById(R.id.stepBox);
        tvStep = findViewById(R.id.tvStep);
        btnRun = findViewById(R.id.btnRun);
        tvRunHint = findViewById(R.id.tvRunHint);
        tvKsuDesc = findViewById(R.id.tvKsuDesc);
        btnOpenKsu = findViewById(R.id.btnOpenKsu);
        swAutorun = findViewById(R.id.swAutorun);
        tvLog = findViewById(R.id.tvLog);
        logScroll = findViewById(R.id.logScroll);
        btnCopyLog = findViewById(R.id.btnCopyLog);
        btnClearLog = findViewById(R.id.btnClearLog);
        btnMenu = findViewById(R.id.btnMenu);

        fillDeviceInfo();

        btnRun.setOnClickListener(v -> startFlow());
        btnOpenKsu.setOnClickListener(v -> openManager());
        statusPill.setOnClickListener(v -> {
            if (!ShizukuShell.isRunning()) {
                toast("Shizuku nebeží — spusti Shevery (bezdrôtové ladenie).");
            } else if (!ShizukuShell.isGranted()) {
                askPermission();
            }
        });
        btnCopyLog.setOnClickListener(v -> copyLog());
        btnClearLog.setOnClickListener(v -> clearLog());
        btnMenu.setOnClickListener(this::showMenu);

        swAutorun.setChecked(sp.getBoolean(AutoRunService.PREF_AUTORUN, false));
        swAutorun.setOnCheckedChangeListener((b, checked) -> {
            sp.edit().putBoolean(AutoRunService.PREF_AUTORUN, checked).apply();
            if (checked) {
                RootFlow.flog(this, "Auto-run zapnutý.");
                startService(AutoRunService.EXTRA_RUN_NOW, false);
                toast("Auto-run zapnutý — po štarte počká na Shizuku.");
            } else {
                RootFlow.flog(this, "Auto-run vypnutý.");
                stopService(new Intent(this, AutoRunService.class));
                toast("Auto-run vypnutý.");
            }
        });

        Shizuku.addRequestPermissionResultListener((requestCode, grantResult) -> runOnUiThread(() -> {
            RootFlow.flog(this, "Shizuku permission result: " + grantResult);
            updateStatus();
        }));

        if (Build.VERSION.SDK_INT >= 33) {
            try {
                if (checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                        != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2002);
                }
            } catch (Throwable ignored) {
            }
        }

        if (swAutorun.isChecked()) startService(AutoRunService.EXTRA_RUN_NOW, false);
        refreshLogFromFile();
        updateStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ui.post(poller);
    }

    @Override
    protected void onPause() {
        super.onPause();
        ui.removeCallbacks(poller);
    }

    private void fillDeviceInfo() {
        try {
            tvDevice.setText("Device: " + Build.MANUFACTURER + " " + Build.MODEL);
            tvBuild.setText("Android " + Build.VERSION.RELEASE + " · " + Build.DISPLAY);
            String k = System.getProperty("os.version", "6.6.127");
            tvKernel.setText("Kernel " + k);
        } catch (Throwable ignored) {
        }
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private void tick() {
        updateStatus();
        refreshLogFromFile();
    }

    private void updateStatus() {
        boolean running = RootFlow.isRunning();
        boolean shRun = ShizukuShell.isRunning();
        boolean granted = ShizukuShell.isGranted();
        boolean rooted = false;
        if (!running && granted) {
            try {
                rooted = RootFlow.isAlreadyRooted();
            } catch (Throwable ignored) {
            }
        }

        int color;
        String pill;
        String head;
        String sub;
        if (running) {
            color = C_LIME;
            pill = "RUNNING";
            head = "Pracujem…";
            sub = "Prebieha exploit → KernelSU. Neodchádzaj z appky (môže to trvať 2–4 min).";
        } else if (rooted) {
            color = C_LIME;
            pill = "ROOTED";
            head = "Root aktívny";
            sub = "KernelSU + su fungujú • SELinux Permissive • platí do rebootu.";
        } else if (!shRun) {
            color = C_YELLOW;
            pill = "NO SHIZUKU";
            head = "Temporary root";
            sub = "Shizuku nebeží — spusti Shevery a server cez bezdrôtové ladenie.";
        } else if (!granted) {
            color = C_YELLOW;
            pill = "PERMISSION";
            head = "Temporary root";
            sub = "DirtyVivo nemá Shizuku oprávnenie — ťukni sem alebo na RUN EXPLOIT.";
        } else {
            color = C_LIME;
            pill = "READY";
            head = "Temporary root";
            sub = "Pripravené — stlač RUN EXPLOIT (exploit → hooks_defend → KernelSU → su).";
        }

        tvStatusPill.setText(pill);
        tvStatusPill.setTextColor(color);
        statusDot.setBackgroundTintList(ColorStateList.valueOf(color));
        tvHeadline.setText(head);
        tvSub.setText(sub);

        if (running != lastRunning) {
            lastRunning = running;
            stepBox.setVisibility(running ? View.VISIBLE : View.GONE);
            btnRun.setAlpha(running ? 0.5f : 1f);
            btnRun.setEnabled(!running);
        }

        String ksuMsg;
        boolean ksuInstalled;
        try {
            getPackageManager().getPackageInfo(KSU_PKG, 0);
            ksuInstalled = true;
        } catch (Throwable t) {
            ksuInstalled = false;
        }
        if (!ksuInstalled) {
            ksuMsg = "KernelSU Next Manager (com.rifsxd.ksunext) nie je nainštalovaný.\nNainštaluj KernelSU Next v3.4.x, potom spusti RUN EXPLOIT.";
        } else if (rooted) {
            ksuMsg = "KernelSU Next Manager je nainštalovaný a aktívny.\nV záložke Superuser povoľ root appkám, ktoré ho potrebujú.";
        } else {
            ksuMsg = "KernelSU Next Manager je nainštalovaný.\nAk pred exploitom ukazuje „Not installed“, je to normálne — modul sa načíta až počas RUN EXPLOIT (krok 5/8).";
        }
        tvKsuDesc.setText(ksuMsg);
    }

    private void refreshLogFromFile() {
        try {
            File f = new File(getFilesDir(), "flow.log");
            String s;
            if (f.exists()) {
                long len = f.length();
                long start = Math.max(0, len - 16000);
                try (FileInputStream in = new FileInputStream(f)) {
                    long skipped = in.skip(start);
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    byte[] b = new byte[4096];
                    int n;
                    while ((n = in.read(b)) > 0) bo.write(b, 0, n);
                    s = new String(bo.toByteArray(), "UTF-8");
                }
            } else {
                s = sp.getString(AutoRunService.PREF_LAST_LOG, "");
            }
            if (!s.equals(lastShownLog)) {
                lastShownLog = s;
                tvLog.setText(s);
                updateStepText(s);
                logScroll.post(() -> logScroll.fullScroll(View.FOCUS_DOWN));
            }
        } catch (Throwable ignored) {
        }
    }

    private void updateStepText(String s) {
        String[] lines = s.split("\n");
        String step = null;
        for (int i = lines.length - 1; i >= 0; i--) {
            String l = lines[i].trim();
            if (l.contains("--- krok") || l.contains("krok 1b")) {
                step = l.replace("---", "").trim();
                break;
            } else if (l.startsWith("HOTOVO")) {
                step = "HOTOVO — KernelSU + su aktívne";
                break;
            } else if (l.startsWith("CHYBA") || l.startsWith("POZOR")) {
                step = l;
            }
        }
        if (step != null) tvStep.setText(step);
    }

    private void startService(String extra, boolean value) {
        try {
            Intent i = new Intent(this, AutoRunService.class);
            if (value) i.putExtra(extra, true);
            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(i);
            } else {
                startService(i);
            }
        } catch (Throwable e) {
            RootFlow.flog(this, "Service error: " + e);
            toast("Service sa nepodarilo spustiť: " + e);
        }
    }

    private void askPermission() {
        try {
            if (!Shizuku.pingBinder()) {
                toast("Shizuku nebeží — spusti Shevery (bezdrôtové ladenie).");
                return;
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                toast("Shizuku oprávnenie už je udelené.");
                updateStatus();
                return;
            }
            Shizuku.requestPermission(REQ_PERM);
        } catch (Throwable e) {
            toast("ERR: " + e);
        }
    }

    private void startFlow() {
        if (RootFlow.isRunning()) {
            toast("Beh už prebieha…");
            return;
        }
        if (!ShizukuShell.isRunning()) {
            toast("Shizuku nebeží — spusti Shevery a server (bezdrôtové ladenie).");
            return;
        }
        if (!ShizukuShell.isGranted()) {
            askPermission();
            return;
        }
        RootFlow.flog(this, "=== Štart: root + KernelSU ===");
        startService(AutoRunService.EXTRA_RUN_NOW, true);
    }

    private void openManager() {
        Intent i = getPackageManager().getLaunchIntentForPackage(KSU_PKG);
        if (i == null) {
            toast("KernelSU Next Manager nie je nainštalovaný.");
            return;
        }
        try {
            startActivity(i);
        } catch (Throwable e) {
            toast("ERR: " + e);
        }
    }

    private String currentLog() {
        return tvLog.getText() == null ? "" : tvLog.getText().toString();
    }

    private void copyLog() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("DirtyVivo log", currentLog()));
            toast("Log skopírovaný.");
        } catch (Throwable e) {
            toast("ERR: " + e);
        }
    }

    private void clearLog() {
        try {
            File f = new File(getFilesDir(), "flow.log");
            if (f.exists()) f.delete();
            sp.edit().remove(AutoRunService.PREF_LAST_LOG).apply();
            lastShownLog = "";
            tvLog.setText("");
            toast("Log vymazaný.");
        } catch (Throwable e) {
            toast("ERR: " + e);
        }
    }

    private void saveLog() {
        String log = currentLog();
        String name = "dirtyvivo-log-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date()) + ".txt";
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Downloads.DISPLAY_NAME, name);
                cv.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) throw new Exception("insert failed");
                try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                    os.write(log.getBytes("UTF-8"));
                }
                toast("Log uložený do Download/" + name);
            } else {
                File dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                File out = new File(dir, name);
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    fos.write(log.getBytes("UTF-8"));
                }
                toast("Log uložený: " + out.getAbsolutePath());
            }
        } catch (Throwable e) {
            toast("Uloženie zlyhalo: " + e);
        }
    }

    private void showMenu(View anchor) {
        PopupMenu pm = new PopupMenu(this, anchor);
        Menu m = pm.getMenu();
        m.add(0, 1, 0, "Skopírovať log");
        m.add(0, 2, 1, "Uložiť log do Download");
        m.add(0, 3, 2, "O aplikácii");
        pm.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1: copyLog(); return true;
                case 2: saveLog(); return true;
                case 3: showAbout(); return true;
            }
            return false;
        });
        pm.show();
    }

    private void showAbout() {
        String msg = "DirtyVivo v1.1\n\n"
                + "Temporary root (CVE-2026-99491) + KernelSU Next LKM pre vivo X200 Pro (V2413, 17.2.12.1).\n\n"
                + "• Root a KernelSU žijú iba do reštartu.\n"
                + "• KernelSU Next Manager (com.rifsxd.ksunext) prideľuje root appkám v záložke Superuser.\n"
                + "• Allow shell (allow_shell=1) je zapnuté, takže su funguje aj pre shell/Shizuku.\n"
                + "• Auto-run po štarte počká na Shizuku (Shevery) a všetko spustí sám.\n\n"
                + "Používaj iba na vlastnom zariadení.";
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("O aplikácii")
                .setMessage(msg)
                .setPositiveButton("OK", null)
                .show();
    }
}
