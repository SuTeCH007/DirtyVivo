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
import android.widget.ProgressBar;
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
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private static final int REQ_PERM = 1001;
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
    private TextView tvStepPercent;
    private ProgressBar progressBar;
    private int lastStepRes = 0;
    private int lastPercent = 0;
    private TextView btnRun;
    private TextView tvKsuDesc;
    private TextView tvManagerInfo;
    private TextView btnOpenKsu;
    private TextView btnPickManager;
    private Switch swAutorun;
    private Switch swDisableModules;
    private SuManager.Entry suManager;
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
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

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
        tvStepPercent = findViewById(R.id.tvStepPercent);
        progressBar = findViewById(R.id.progressBar);
        btnRun = findViewById(R.id.btnRun);
        tvKsuDesc = findViewById(R.id.tvKsuDesc);
        tvManagerInfo = findViewById(R.id.tvManagerInfo);
        btnOpenKsu = findViewById(R.id.btnOpenKsu);
        btnPickManager = findViewById(R.id.btnPickManager);
        swAutorun = findViewById(R.id.swAutorun);
        swDisableModules = findViewById(R.id.swDisableModules);
        tvLog = findViewById(R.id.tvLog);
        logScroll = findViewById(R.id.logScroll);
        btnCopyLog = findViewById(R.id.btnCopyLog);
        btnClearLog = findViewById(R.id.btnClearLog);
        btnMenu = findViewById(R.id.btnMenu);

        fillDeviceInfo();

        btnRun.setOnClickListener(v -> startFlow());
        btnOpenKsu.setOnClickListener(v -> openManager());
        btnPickManager.setOnClickListener(v -> showManagerDialog());
        statusPill.setOnClickListener(v -> {
            if (!ShizukuShell.isRunning()) {
                toast(getString(R.string.toast_shizuku_not_running));
            } else if (!ShizukuShell.isGranted()) {
                askPermission();
            }
        });
        btnCopyLog.setOnClickListener(v -> copyLog());
        btnClearLog.setOnClickListener(v -> clearLog());
        btnMenu.setOnClickListener(this::showMenu);

        swAutorun.setChecked(sp.getBoolean(AutoRunService.PREF_AUTORUN, false));
        swAutorun.setOnCheckedChangeListener((b, checked) -> {
            sp.edit().putBoolean(AutoRunService.PREF_AUTORUN, checked)
                    .putInt(AutoRunService.PREF_AUTORUN_FAILS, 0).apply();
            if (checked) {
                RootFlow.flog(this, "Auto-run enabled.");
                startService(AutoRunService.EXTRA_RUN_NOW, false);
                toast(getString(R.string.toast_autorun_on));
            } else {
                RootFlow.flog(this, "Auto-run disabled.");
                stopService(new Intent(this, AutoRunService.class));
                toast(getString(R.string.toast_autorun_off));
            }
        });

        swDisableModules.setChecked(sp.getBoolean(AutoRunService.PREF_DISABLE_MODULES, false));
        swDisableModules.setOnCheckedChangeListener((b, checked) -> {
            sp.edit().putBoolean(AutoRunService.PREF_DISABLE_MODULES, checked).apply();
            RootFlow.flog(this, "Disable KernelSU modules: " + checked);
            toast(getString(checked ? R.string.toast_modules_on : R.string.toast_modules_off));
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

        refreshManager();
        if (swAutorun.isChecked()) startService(AutoRunService.EXTRA_RUN_NOW, false);
        refreshLogFromFile();
        updateStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshManager();
        ui.post(poller);
    }

    @Override
    protected void onPause() {
        super.onPause();
        ui.removeCallbacks(poller);
    }

    private void fillDeviceInfo() {
        try {
            tvDevice.setText(getString(R.string.device_fmt, Build.MANUFACTURER, Build.MODEL));
            tvBuild.setText(getString(R.string.build_fmt, Build.VERSION.RELEASE, Build.DISPLAY));
            String k = System.getProperty("os.version", "6.6.127");
            tvKernel.setText(getString(R.string.kernel_fmt, k));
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

    private void refreshManager() {
        suManager = SuManager.selected(this);
        if (suManager == null) {
            tvManagerInfo.setTextColor(C_YELLOW);
            tvManagerInfo.setText(R.string.manager_not_found);
        } else {
            boolean official = SuManager.usesOfficialLkm(suManager.packageName);
            String lkm = getString(official ? R.string.lkm_official_label : R.string.lkm_next_label);
            tvManagerInfo.setTextColor(C_LIME);
            tvManagerInfo.setText(getString(R.string.manager_badge_fmt,
                    suManager.label, suManager.packageName, lkm));
        }
    }

    private void showManagerDialog() {
        List<SuManager.Entry> list = SuManager.scan(this);
        if (list.isEmpty()) {
            toast(getString(R.string.manager_not_found));
            return;
        }
        String[] labels = new String[list.size()];
        int checked = 0;
        String cur = suManager == null ? "" : suManager.packageName;
        for (int i = 0; i < list.size(); i++) {
            SuManager.Entry e = list.get(i);
            labels[i] = e.label + " (" + e.packageName + ")";
            if (e.packageName.equals(cur)) checked = i;
        }
        final int[] selected = {checked};
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.manager_dialog_title)
                .setSingleChoiceItems(labels, checked, (d, which) -> selected[0] = which)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.ok, (d, which) -> {
                    SuManager.setSelectedPackage(this, list.get(selected[0]).packageName);
                    refreshManager();
                    updateStatus();
                })
                .show();
    }

    private void updateStatus() {
        boolean supported = DeviceSupport.isSupported();
        boolean running = RootFlow.isRunning();
        boolean shRun = ShizukuShell.isRunning();
        boolean granted = ShizukuShell.isGranted();
        boolean rooted = false;
        if (!running && granted && supported) {
            try {
                rooted = RootFlow.isAlreadyRooted();
            } catch (Throwable ignored) {
            }
        }

        int color;
        String pill;
        String head;
        String sub;
        if (!supported) {
            color = C_RED;
            pill = getString(R.string.pill_unsupported);
            head = getString(R.string.headline_unsupported);
            sub = getString(R.string.sub_unsupported);
        } else if (running) {
            color = C_LIME;
            pill = getString(R.string.pill_running);
            head = getString(R.string.headline_working);
            sub = getString(R.string.sub_working);
        } else if (rooted) {
            color = C_LIME;
            pill = getString(R.string.pill_rooted);
            head = getString(R.string.headline_rooted);
            sub = getString(R.string.sub_rooted);
        } else if (!shRun) {
            color = C_YELLOW;
            pill = getString(R.string.pill_no_shizuku);
            head = getString(R.string.headline_temp);
            sub = getString(R.string.sub_no_shizuku);
        } else if (!granted) {
            color = C_YELLOW;
            pill = getString(R.string.pill_permission);
            head = getString(R.string.headline_temp);
            sub = getString(R.string.sub_permission);
        } else {
            color = C_LIME;
            pill = getString(R.string.pill_ready);
            head = getString(R.string.headline_temp);
            sub = getString(R.string.sub_ready);
        }

        tvStatusPill.setText(pill);
        tvStatusPill.setTextColor(color);
        statusDot.setBackgroundTintList(ColorStateList.valueOf(color));
        tvHeadline.setText(head);
        tvSub.setText(sub);

        if (running != lastRunning) {
            lastRunning = running;
            if (running) {
                lastStepRes = 0;
                lastPercent = 0;
                tvStep.animate().cancel();
                tvStep.setText(R.string.step_working);
                tvStep.setAlpha(1f);
                tvStepPercent.animate().cancel();
                tvStepPercent.setText("0%");
                tvStepPercent.setAlpha(1f);
                progressBar.setProgress(0);
                stepBox.animate().cancel();
                stepBox.setVisibility(View.VISIBLE);
                stepBox.setAlpha(0f);
                stepBox.animate().alpha(1f).setDuration(220).start();
            } else {
                final View box = stepBox;
                box.animate().cancel();
                box.animate().alpha(0f).setDuration(450).withEndAction(() -> {
                    if (!lastRunning) box.setVisibility(View.GONE);
                }).start();
            }
        }
        boolean canRun = supported && !running;
        btnRun.setEnabled(canRun);
        btnRun.setAlpha(canRun ? 1f : 0.45f);

        String ksuMsg;
        boolean ksuInstalled = suManager != null;
        if (!ksuInstalled) {
            ksuMsg = getString(R.string.ksu_msg_missing);
        } else if (rooted) {
            ksuMsg = getString(R.string.ksu_msg_active);
        } else {
            ksuMsg = getString(R.string.ksu_msg_installed);
        }
        tvKsuDesc.setText(ksuMsg);
    }

    private void refreshLogFromFile() {
        try {
            File f = new File(getFilesDir(), "flow.log");
            String s;
            if (f.exists()) {
                long len = f.length();
                long start = Math.max(0, len - 65536);
                try (FileInputStream in = new FileInputStream(f)) {
                    in.skip(start);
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
        int res = StepMapper.resForLog(s);
        if (res == 0 || res == lastStepRes) return;
        lastStepRes = res;
        int pct = StepMapper.percentForRes(res);
        tvStep.animate().cancel();
        tvStep.setAlpha(0f);
        tvStep.setText(res);
        tvStep.animate().alpha(1f).setDuration(220).start();
        if (pct >= 0) {
            lastPercent = pct;
            tvStepPercent.animate().cancel();
            tvStepPercent.setAlpha(0f);
            tvStepPercent.setText(pct + "%");
            tvStepPercent.animate().alpha(1f).setDuration(220).start();
            progressBar.setProgress(pct, true);
        }
        if (res == R.string.step_failed) {
            tvStep.setTextColor(C_RED);
            tvStepPercent.setTextColor(C_RED);
        } else {
            tvStep.setTextColor(0xFFF2F3F5);
            tvStepPercent.setTextColor(C_LIME);
        }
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
            toast(getString(R.string.toast_service_failed, String.valueOf(e)));
        }
    }

    private void askPermission() {
        try {
            if (!Shizuku.pingBinder()) {
                toast(getString(R.string.toast_shizuku_not_running));
                return;
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                toast(getString(R.string.toast_perm_granted));
                updateStatus();
                return;
            }
            Shizuku.requestPermission(REQ_PERM);
        } catch (Throwable e) {
            toast(getString(R.string.toast_err, String.valueOf(e)));
        }
    }

    private void startFlow() {
        if (!DeviceSupport.isSupported()) {
            toast(getString(R.string.toast_unsupported));
            return;
        }
        if (RootFlow.isRunning()) {
            toast(getString(R.string.toast_run_in_progress));
            return;
        }
        if (suManager == null) {
            toast(getString(R.string.manager_not_found));
            return;
        }
        if (!ShizukuShell.isRunning()) {
            toast(getString(R.string.toast_shizuku_not_running));
            return;
        }
        if (!ShizukuShell.isGranted()) {
            askPermission();
            return;
        }
        RootFlow.flog(this, "=== Run started: root + KernelSU ===");
        startService(AutoRunService.EXTRA_RUN_NOW, true);
    }

    private void openManager() {
        if (suManager == null) {
            toast(getString(R.string.manager_not_found));
            return;
        }
        Intent i = getPackageManager().getLaunchIntentForPackage(suManager.packageName);
        if (i == null) {
            toast(getString(R.string.toast_ksu_not_installed));
            return;
        }
        try {
            startActivity(i);
        } catch (Throwable e) {
            toast(getString(R.string.toast_err, String.valueOf(e)));
        }
    }

    private String currentLog() {
        return tvLog.getText() == null ? "" : tvLog.getText().toString();
    }

    private void copyLog() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("DirtyVivo log", currentLog()));
            toast(getString(R.string.toast_log_copied));
        } catch (Throwable e) {
            toast(getString(R.string.toast_err, String.valueOf(e)));
        }
    }

    private void clearLog() {
        try {
            File f = new File(getFilesDir(), "flow.log");
            if (f.exists()) f.delete();
            sp.edit().remove(AutoRunService.PREF_LAST_LOG).apply();
            lastShownLog = "";
            tvLog.setText("");
            toast(getString(R.string.toast_log_cleared));
        } catch (Throwable e) {
            toast(getString(R.string.toast_err, String.valueOf(e)));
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
                toast(getString(R.string.toast_log_saved_dl, name));
            } else {
                File dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                File out = new File(dir, name);
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    fos.write(log.getBytes("UTF-8"));
                }
                toast(getString(R.string.toast_log_saved_path, out.getAbsolutePath()));
            }
        } catch (Throwable e) {
            toast(getString(R.string.toast_save_failed, String.valueOf(e)));
        }
    }

    private void showMenu(View anchor) {
        PopupMenu pm = new PopupMenu(this, anchor);
        Menu m = pm.getMenu();
        m.add(0, 1, 0, getString(R.string.menu_copy_log));
        m.add(0, 2, 1, getString(R.string.menu_save_log));
        m.add(0, 3, 2, getString(R.string.menu_language));
        m.add(0, 4, 3, getString(R.string.menu_about));
        pm.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1: copyLog(); return true;
                case 2: saveLog(); return true;
                case 3: showLanguageDialog(); return true;
                case 4: showAbout(); return true;
            }
            return false;
        });
        pm.show();
    }

    private void showLanguageDialog() {
        String[] labels = new String[LocaleHelper.SUPPORTED_TAGS.length + 1];
        labels[0] = getString(R.string.lang_system);
        System.arraycopy(LocaleHelper.LANGUAGE_NAMES, 0, labels, 1, LocaleHelper.LANGUAGE_NAMES.length);
        final int[] selected = {LocaleHelper.dialogIndex(this)};
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.lang_dialog_title)
                .setSingleChoiceItems(labels, selected[0], (dialog, which) -> selected[0] = which)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.ok, (dialog, which) -> {
                    String code = LocaleHelper.codeAtDialogIndex(selected[0]);
                    if (!code.equals(LocaleHelper.getLanguage(this))) {
                        LocaleHelper.setLanguage(this, code);
                        recreate();
                    }
                })
                .show();
    }

    private void showAbout() {
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.about_title)
                .setMessage(getString(R.string.about_message))
                .setPositiveButton(R.string.ok, null)
                .show();
    }
}
