package com.dirtyvivo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.SubMenu;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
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
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private static final int REQ_PERM = 1001;
    private static final int REQ_IMPORT_PROFILE = 3003;
    private static final String PREF_LOG_STEPS = "log_steps_only";

    private TextView tvStatusPill;
    private View statusDot;
    private View statusPill;
    private TextView tvHeadline;
    private TextView tvSub;
    private TextView tvLabelAndroid;
    private TextView tvDevice;
    private TextView tvBuild;
    private TextView tvKernel;
    private TextView tvProfile;
    private View devicePanel;
    private View stepBox;
    private TextView tvStep;
    private TextView tvStepPercent;
    private TextView tvStepTimer;
    private ProgressBar progressBar;
    private int lastStepRes = 0;
    private int lastPercent = 0;
    private TextView btnRun;
    private TextView tvKsuDesc;
    private View managerPanel;
    private ImageView ivManagerIcon;
    private TextView tvManagerCaption;
    private TextView tvManagerName;
    private TextView tvManagerPkg;
    private TextView tvManagerLkm;
    private TextView tvManagerMissing;
    private View btnOpenKsu;
    private View btnPickManager;
    private View cardQuickActions;
    private View cardHero, cardManager, cardBehaviour, cardLog;
    private View cardShizukuSetup;
    private TextView tvSetupTitle, tvSetupDesc, btnSetupOpen, btnSetupGrant, btnSetupDev;
    private String helperLabel = "Shizuku";
    private int savedRootScrollY = -1;
    private ScrollView rootScroll;
    private View btnQaOpen, btnQaCopyCmd, btnQaCleanTemp, btnQaCleanKsu;
    private EditText etLogFilter;
    private TextView btnLogMode;
    private boolean logStepsOnly = false;
    private String lastRawLog = "";
    private boolean cachedRooted = false;
    private long lastRootCheckMs = 0;
    private boolean parkedDialogShown = false;
    private boolean preflightBusy = false;
    private Switch swAutorun;
    private Switch swDisableModules;
    private SuManager.Entry suManager;
    private TextView tvLog;
    private ScrollView logScroll;
    private TextView btnCopyLog;
    private TextView btnClearLog;
    private ImageButton btnMenu;
    private ImageButton btnTheme;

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
        super.attachBaseContext(ThemeHelper.wrap(LocaleHelper.wrap(newBase)));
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
        tvLabelAndroid = findViewById(R.id.tvLabelAndroid);
        tvDevice = findViewById(R.id.tvDevice);
        tvBuild = findViewById(R.id.tvBuild);
        tvKernel = findViewById(R.id.tvKernel);
        tvProfile = findViewById(R.id.tvProfile);
        devicePanel = findViewById(R.id.devicePanel);
        stepBox = findViewById(R.id.stepBox);
        tvStep = findViewById(R.id.tvStep);
        tvStepPercent = findViewById(R.id.tvStepPercent);
        tvStepTimer = findViewById(R.id.tvStepTimer);
        progressBar = findViewById(R.id.progressBar);
        btnRun = findViewById(R.id.btnRun);
        tvKsuDesc = findViewById(R.id.tvKsuDesc);
        managerPanel = findViewById(R.id.managerPanel);
        ivManagerIcon = findViewById(R.id.ivManagerIcon);
        tvManagerCaption = findViewById(R.id.tvManagerCaption);
        tvManagerName = findViewById(R.id.tvManagerName);
        tvManagerPkg = findViewById(R.id.tvManagerPkg);
        tvManagerLkm = findViewById(R.id.tvManagerLkm);
        tvManagerMissing = findViewById(R.id.tvManagerMissing);
        btnOpenKsu = findViewById(R.id.btnOpenKsu);
        btnPickManager = findViewById(R.id.btnPickManager);
        cardQuickActions = findViewById(R.id.cardQuickActions);
        cardHero = findViewById(R.id.cardHero);
        cardManager = findViewById(R.id.cardManager);
        cardBehaviour = findViewById(R.id.cardBehaviour);
        cardLog = findViewById(R.id.cardLog);
        rootScroll = findViewById(R.id.rootScroll);
        btnQaOpen = findViewById(R.id.btnQaOpen);
        btnQaCopyCmd = findViewById(R.id.btnQaCopyCmd);
        btnQaCleanTemp = findViewById(R.id.btnQaCleanTemp);
        btnQaCleanKsu = findViewById(R.id.btnQaCleanKsu);
        etLogFilter = findViewById(R.id.etLogFilter);
        btnLogMode = findViewById(R.id.btnLogMode);
        swAutorun = findViewById(R.id.swAutorun);
        swDisableModules = findViewById(R.id.swDisableModules);
        tvLog = findViewById(R.id.tvLog);
        logScroll = findViewById(R.id.logScroll);
        btnCopyLog = findViewById(R.id.btnCopyLog);
        btnClearLog = findViewById(R.id.btnClearLog);
        btnMenu = findViewById(R.id.btnMenu);
        btnTheme = findViewById(R.id.btnTheme);
        cardShizukuSetup = findViewById(R.id.cardShizukuSetup);
        tvSetupTitle = findViewById(R.id.tvSetupTitle);
        tvSetupDesc = findViewById(R.id.tvSetupDesc);
        btnSetupOpen = findViewById(R.id.btnSetupOpen);
        btnSetupGrant = findViewById(R.id.btnSetupGrant);
        btnSetupDev = findViewById(R.id.btnSetupDev);

        ProfileStore.init(this);
        helperLabel = ShizukuShell.helperAppLabel(this);
        rootScroll.setFocusableInTouchMode(true);
        rootScroll.requestFocus();
        fillDeviceInfo();

        applyTheme();
        btnRun.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            startFlow();
        });
        btnOpenKsu.setOnClickListener(v -> openManager());
        managerPanel.setOnClickListener(v -> openManager());
        tvManagerMissing.setOnClickListener(v -> openManager());
        btnPickManager.setOnClickListener(v -> showManagerDialog());
        btnQaOpen.setOnClickListener(v -> openManager());
        btnQaCopyCmd.setOnClickListener(v -> copyText("su -c id", getString(R.string.qa_copied)));
        btnQaCleanTemp.setOnClickListener(v -> cleanTempFiles());
        btnQaCleanKsu.setOnClickListener(v -> confirmCleanKsuData());
        logStepsOnly = sp.getBoolean(PREF_LOG_STEPS, false);
        btnLogMode.setText(logStepsOnly ? R.string.log_mode_steps : R.string.log_mode_full);
        btnLogMode.setOnClickListener(v -> {
            logStepsOnly = !logStepsOnly;
            sp.edit().putBoolean(PREF_LOG_STEPS, logStepsOnly).apply();
            btnLogMode.setText(logStepsOnly ? R.string.log_mode_steps : R.string.log_mode_full);
            applyLogFilter();
        });
        etLogFilter.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int s, int e, int a) {}
            @Override public void onTextChanged(CharSequence c, int s, int e, int a) {}
            @Override public void afterTextChanged(Editable e) { applyLogFilter(); }
        });
        statusPill.setOnClickListener(v -> {
            if (!ShizukuShell.isRunning()) {
                openShizukuHelper();
            } else if (!ShizukuShell.isGranted()) {
                askPermission();
            }
        });
        tvSub.setOnClickListener(v -> {
            if (!ShizukuShell.isRunning()) openShizukuHelper();
        });
        btnSetupOpen.setOnClickListener(v -> openShizukuHelper());
        btnSetupGrant.setOnClickListener(v -> askPermission());
        btnSetupDev.setOnClickListener(v -> openDeveloperSettings());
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
        lastRootCheckMs = 0;
        parkedDialogShown = false;
        helperLabel = ShizukuShell.helperAppLabel(this);
        refreshManager();
        if (savedRootScrollY >= 0 && rootScroll != null) {
            final int restoreY = savedRootScrollY;
            rootScroll.post(() -> {
                if (rootScroll != null) rootScroll.scrollTo(0, restoreY);
            });
        }
        ui.post(poller);
    }

    @Override
    protected void onPause() {
        if (rootScroll != null) savedRootScrollY = rootScroll.getScrollY();
        super.onPause();
        ui.removeCallbacks(poller);
    }

    private void fillDeviceInfo() {
        try {
            tvDevice.setText(Build.MANUFACTURER + " " + Build.MODEL);
            tvLabelAndroid.setText(getString(R.string.label_android_fmt, Build.VERSION.RELEASE));
            tvBuild.setText(Build.DISPLAY);
            tvKernel.setText(System.getProperty("os.version", "6.6.127"));
            DeviceSupport.Profile prof = DeviceSupport.current();
            String pv;
            if (prof == null) {
                pv = getString(R.string.profile_unsupported_value);
            } else if (!prof.exploitReady) {
                pv = prof.id + " (" + getString(R.string.profile_port_pending_value) + ")";
            } else if ("x300pro".equals(prof.id)) {
                pv = getString(R.string.profile_x300_value);
            } else if ("x500promax".equals(prof.id)) {
                pv = getString(R.string.profile_x500_value);
            } else {
                pv = getString(prof.tested ? R.string.profile_new_value : R.string.profile_old_value);
            }
            tvProfile.setText(pv);
        } catch (Throwable ignored) {
        }
    }

    /** Label stays white; only the value part is highlighted yellow. */
    private CharSequence highlightValue(String full, String value) {
        SpannableString ss = new SpannableString(full);
        int idx = value == null || value.isEmpty() ? -1 : full.indexOf(value);
        if (idx < 0) {
            ss.setSpan(new ForegroundColorSpan(getColor(R.color.text_primary)), 0, full.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            return ss;
        }
        if (idx > 0) ss.setSpan(new ForegroundColorSpan(getColor(R.color.text_primary)), 0, idx, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ss.setSpan(new ForegroundColorSpan(getColor(R.color.yellow)), idx, idx + value.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return ss;
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private void tick() {
        updateStatus();
        refreshLogFromFile();
        updateRunTimer();
        maybeShowParkedDialog();
    }

    private void updateRunTimer() {
        if (RootFlow.isRunning() && RootFlow.runStartMs() > 0) {
            long sec = Math.max(0, (System.currentTimeMillis() - RootFlow.runStartMs()) / 1000);
            tvStepTimer.setText(String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60));
        } else {
            tvStepTimer.setText("00:00");
        }
    }

    private void refreshManager() {
        suManager = SuManager.selected(this);
        if (suManager == null) {
            managerPanel.setVisibility(View.GONE);
            tvManagerMissing.setVisibility(View.VISIBLE);
            tvManagerMissing.setText(R.string.manager_not_found);
            return;
        }
        managerPanel.setVisibility(View.VISIBLE);
        tvManagerMissing.setVisibility(View.GONE);
        boolean official = SuManager.usesOfficialLkm(suManager.packageName);
        SuManager.ManagerInfo mi = SuManager.info(suManager.packageName);
        boolean supported = mi != null && !mi.experimental;
        String lkm = getString(official ? R.string.lkm_official_label
                : (supported ? R.string.lkm_next_label
                : (mi != null ? R.string.lkm_experimental_label : R.string.lkm_untested_label)));
        Drawable icon = loadAppIcon(suManager.packageName);
        if (icon != null) {
            ivManagerIcon.setImageTintList(null);
            ivManagerIcon.setImageDrawable(icon);
        } else {
            ivManagerIcon.setImageResource(R.drawable.ic_manager);
            ivManagerIcon.setImageTintList(ColorStateList.valueOf(getColor(supported ? R.color.lime : R.color.yellow)));
        }
        tvManagerCaption.setText(R.string.active_manager_caption);
        tvManagerName.setText(suManager.label);
        tvManagerPkg.setText(suManager.packageName);
        tvManagerLkm.setText(lkm);
        tvManagerLkm.setTextColor(getColor(supported ? R.color.chip_lime_text : R.color.yellow));
    }

    private Drawable loadAppIcon(String pkg) {
        try {
            return getPackageManager().getApplicationIcon(pkg);
        } catch (Throwable t) {
            return null;
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private int dialogTheme() {
        return ThemeHelper.isLight(this)
                ? android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
                : android.R.style.Theme_DeviceDefault_Dialog_Alert;
    }

    private void showManagerDialog() {
        List<SuManager.Entry> list = SuManager.scan(this);
        if (list.isEmpty()) {
            toast(getString(R.string.manager_not_found));
            return;
        }
        String cur = suManager == null ? "" : suManager.packageName;
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(6);
        container.setPadding(pad, pad, pad, pad);
        LayoutInflater inflater = LayoutInflater.from(this);
        AlertDialog dialog = new AlertDialog.Builder(this, dialogTheme())
                .setTitle(R.string.manager_dialog_title)
                .setView(container)
                .setNegativeButton(R.string.cancel, null)
                .create();
        for (SuManager.Entry e : list) {
            View row = inflater.inflate(R.layout.dialog_manager_item, container, false);
            ImageView iv = row.findViewById(R.id.ivItemIcon);
            Drawable icon = loadAppIcon(e.packageName);
            if (icon != null) {
                iv.setImageTintList(null);
                iv.setImageDrawable(icon);
            }
            ((TextView) row.findViewById(R.id.tvItemLabel)).setText(e.label);
            ((TextView) row.findViewById(R.id.tvItemPackage)).setText(e.packageName);
            row.findViewById(R.id.ivItemCheck).setVisibility(
                    e.packageName.equals(cur) ? View.VISIBLE : View.INVISIBLE);
            row.setOnClickListener(v -> {
                SuManager.setSelectedPackage(this, e.packageName);
                refreshManager();
                updateStatus();
                dialog.dismiss();
            });
            container.addView(row);
        }
        dialog.show();
    }

    private void updateStatus() {
        boolean supported = DeviceSupport.isSupported();
        boolean running = RootFlow.isRunning();
        boolean shRun = ShizukuShell.isRunning();
        boolean granted = ShizukuShell.isGranted();
        boolean rooted = false;
        if (!running && granted && supported) {
            long now = System.currentTimeMillis();
            if (lastRootCheckMs == 0 || now - lastRootCheckMs > 5000) {
                try {
                    cachedRooted = RootFlow.isAlreadyRooted();
                } catch (Throwable ignored) {
                    cachedRooted = false;
                }
                lastRootCheckMs = now;
            }
            rooted = cachedRooted;
        } else {
            cachedRooted = false;
        }

        int color;
        String pill;
        String head;
        String sub;
        DeviceSupport.Profile curProf = DeviceSupport.current();
        if (!supported && curProf != null && !curProf.exploitReady) {
            color = getColor(R.color.yellow);
            pill = getString(R.string.pill_port_pending);
            head = getString(R.string.headline_port_pending);
            sub = getString(R.string.sub_port_pending);
        } else if (!supported) {
            color = getColor(R.color.red);
            pill = getString(R.string.pill_unsupported);
            head = getString(R.string.headline_unsupported);
            sub = getString(R.string.sub_unsupported);
        } else if (curProf != null && !curProf.tested && !running && !rooted) {
            color = getColor(R.color.yellow);
            pill = getString(R.string.pill_untested);
            head = getString(R.string.headline_untested);
            sub = getString(R.string.sub_untested);
        } else if (running) {
            color = getColor(R.color.lime);
            pill = getString(R.string.pill_running);
            head = getString(R.string.headline_working);
            sub = getString(R.string.sub_working);
        } else if (rooted) {
            color = getColor(R.color.lime);
            pill = getString(R.string.pill_rooted);
            head = getString(R.string.headline_rooted);
            sub = getString(R.string.sub_rooted);
        } else if (!shRun) {
            color = getColor(R.color.yellow);
            pill = getString(R.string.pill_no_shizuku);
            head = getString(R.string.headline_temp);
            sub = getString(R.string.sub_no_shizuku);
        } else if (!granted) {
            color = getColor(R.color.yellow);
            pill = getString(R.string.pill_permission);
            head = getString(R.string.headline_temp);
            sub = getString(R.string.sub_permission);
        } else {
            color = getColor(R.color.lime);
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
            lastRootCheckMs = 0;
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
                tvStepTimer.setText("00:00");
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
        cardQuickActions.setVisibility(rooted && supported ? View.VISIBLE : View.GONE);
        updateSetupBanner(supported, running, rooted, shRun, granted);
    }

    private void updateSetupBanner(boolean supported, boolean running, boolean rooted,
                                   boolean shRun, boolean granted) {
        if (cardShizukuSetup == null) return;
        boolean show = supported && !running && !rooted && (!shRun || !granted);
        if (!show) {
            if (cardShizukuSetup.getVisibility() != View.GONE) {
                cardShizukuSetup.setVisibility(View.GONE);
            }
            return;
        }
        if (cardShizukuSetup.getVisibility() != View.VISIBLE) {
            cardShizukuSetup.setVisibility(View.VISIBLE);
        }
        String helper = helperLabel == null || helperLabel.isEmpty() ? "Shizuku" : helperLabel;
        if (!shRun) {
            tvSetupTitle.setText(R.string.setup_title_norun);
            tvSetupDesc.setText(getString(R.string.setup_desc_norun, helper));
            btnSetupOpen.setText(getString(R.string.setup_open_btn, helper));
            btnSetupOpen.setBackgroundResource(R.drawable.bg_pill_primary);
            btnSetupOpen.setTextColor(getColor(R.color.button_text));
            btnSetupGrant.setVisibility(View.GONE);
            btnSetupDev.setVisibility(View.VISIBLE);
        } else {
            tvSetupTitle.setText(R.string.setup_title_noperm);
            tvSetupDesc.setText(getString(R.string.setup_desc_noperm, helper));
            btnSetupOpen.setText(getString(R.string.setup_open_btn, helper));
            btnSetupOpen.setBackgroundResource(R.drawable.bg_pill_grey);
            btnSetupOpen.setTextColor(getColor(R.color.text_primary));
            btnSetupGrant.setVisibility(View.VISIBLE);
            btnSetupGrant.setBackgroundResource(R.drawable.bg_pill_primary);
            btnSetupGrant.setTextColor(getColor(R.color.button_text));
            btnSetupDev.setVisibility(View.GONE);
        }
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
                lastRawLog = s;
                applyLogFilter();
                updateStepText(s);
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
            tvStep.setTextColor(getColor(R.color.red));
            tvStepPercent.setTextColor(getColor(R.color.red));
        } else {
            tvStep.setTextColor(0xFFF2F3F5);
            tvStepPercent.setTextColor(getColor(R.color.lime));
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
                showShizukuRequiredDialog();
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

    private void openShizukuHelper() {
        try {
            startActivity(ShizukuShell.helperLaunchIntent(this));
        } catch (Throwable e) {
            toast(getString(R.string.toast_err, String.valueOf(e)));
        }
    }

    private void openDeveloperSettings() {
        try {
            startActivity(ShizukuShell.developerSettingsIntent());
        } catch (Throwable e) {
            toast(getString(R.string.toast_err, String.valueOf(e)));
        }
    }

    private void showShizukuRequiredDialog() {
        String helper = helperLabel == null || helperLabel.isEmpty() ? "Shizuku" : helperLabel;
        final int keepY = rootScroll == null ? -1 : rootScroll.getScrollY();
        AlertDialog d = new AlertDialog.Builder(this, dialogTheme())
                .setTitle(R.string.setup_title_norun)
                .setMessage(getString(R.string.setup_msg_required, helper))
                .setPositiveButton(getString(R.string.setup_open_btn, helper), (di, w) -> openShizukuHelper())
                .setNeutralButton(R.string.setup_dev_btn, (di, w) -> openDeveloperSettings())
                .setNegativeButton(R.string.cancel, null)
                .create();
        d.setOnDismissListener(di -> {
            if (rootScroll != null && keepY >= 0) rootScroll.post(() -> rootScroll.scrollTo(0, keepY));
        });
        d.show();
    }

    private void showShizukuPermissionDialog() {
        String helper = helperLabel == null || helperLabel.isEmpty() ? "Shizuku" : helperLabel;
        final int keepY = rootScroll == null ? -1 : rootScroll.getScrollY();
        AlertDialog d = new AlertDialog.Builder(this, dialogTheme())
                .setTitle(R.string.setup_title_noperm)
                .setMessage(getString(R.string.setup_msg_permission, helper))
                .setPositiveButton(R.string.setup_grant_btn, (di, w) -> askPermission())
                .setNeutralButton(getString(R.string.setup_open_btn, helper), (di, w) -> openShizukuHelper())
                .setNegativeButton(R.string.cancel, null)
                .create();
        d.setOnDismissListener(di -> {
            if (rootScroll != null && keepY >= 0) rootScroll.post(() -> rootScroll.scrollTo(0, keepY));
        });
        d.show();
    }

    private void startFlow() {
        if (DeviceSupport.isPortPending()) {
            toast(getString(R.string.toast_port_pending));
            return;
        }
        if (!DeviceSupport.isSupported()) {
            toast(getString(R.string.toast_unsupported));
            return;
        }
        if (RootFlow.isRunning()) {
            toast(getString(R.string.toast_run_in_progress));
            return;
        }
        if (!ShizukuShell.isRunning()) {
            showShizukuRequiredDialog();
            return;
        }
        if (!ShizukuShell.isGranted()) {
            showShizukuPermissionDialog();
            return;
        }
        if (preflightBusy) return;
        DeviceSupport.Profile prof = DeviceSupport.current();
        if (prof != null && !prof.tested) {
            int title = R.string.untested_title;
            int msg = R.string.untested_msg;
            if ("x300pro".equals(prof.id)) {
                title = R.string.x300_untested_title;
                msg = R.string.x300_untested_msg;
            } else if ("x500promax".equals(prof.id)) {
                title = R.string.x500_untested_title;
                msg = R.string.x500_untested_msg;
            }
            new AlertDialog.Builder(this, dialogTheme())
                    .setTitle(title)
                    .setMessage(msg)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.untested_continue,
                            (d, w) -> confirmManagerThen(() -> runPreflightThen(this::doStartFlow)))
                    .show();
            return;
        }
        confirmManagerThen(() -> runPreflightThen(this::doStartFlow));
    }

    private void confirmManagerThen(Runnable next) {
        if (suManager == null || SuManager.isSupportedManager(suManager.packageName)) {
            next.run();
            return;
        }
        SuManager.ManagerInfo mi = SuManager.info(suManager.packageName);
        String detail = mi != null ? mi.note : getString(R.string.manager_unknown_note);
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle(R.string.untested_manager_title)
                .setMessage(getString(R.string.untested_manager_msg, suManager.label, detail))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.untested_continue, (d, w) -> next.run())
                .show();
    }

    private void runPreflightThen(Runnable onOk) {
        if (preflightBusy) return;
        preflightBusy = true;
        toast(getString(R.string.preflight_running));
        new Thread(() -> {
            DeviceSupport.Profile prof = DeviceSupport.current();
            Preflight.Result res = Preflight.check(getApplicationContext(), prof);
            runOnUiThread(() -> {
                preflightBusy = false;
                if (res.ok) {
                    if (onOk != null) onOk.run();
                } else {
                    showPreflightDialog(res);
                }
            });
        }, "dv-preflight").start();
    }

    private void showPreflightDiagnostics() {
        if (preflightBusy) return;
        preflightBusy = true;
        toast(getString(R.string.preflight_running));
        new Thread(() -> {
            DeviceSupport.Profile prof = DeviceSupport.current();
            Preflight.Result res = Preflight.check(getApplicationContext(), prof);
            runOnUiThread(() -> {
                preflightBusy = false;
                showPreflightDialog(res);
            });
        }, "dv-preflight-diag").start();
    }

    private String describeGateFailure(Preflight.Gate g) {
        String helper = helperLabel == null || helperLabel.isEmpty() ? "Shizuku" : helperLabel;
        switch (g.id) {
            case "profile_ready": {
                DeviceSupport.Profile prof = DeviceSupport.current();
                if (prof != null && !prof.exploitReady) {
                    return getString(R.string.prefl_fail_profile_pending, prof.id);
                }
                return getString(R.string.prefl_fail_profile_unsupported);
            }
            case "backend": {
                DeviceSupport.Profile prof = DeviceSupport.current();
                return getString(R.string.prefl_fail_backend, prof == null ? "?" : prof.backend);
            }
            case "model":
                return getString(R.string.prefl_fail_model, Build.MODEL);
            case "build":
                return getString(R.string.prefl_fail_build, Build.DISPLAY);
            case "kernel":
                return getString(R.string.prefl_fail_kernel, DeviceSupport.kernelRelease());
            case "page_size":
                return getString(R.string.prefl_fail_page_size, g.detail);
            case "shizuku":
                if (!ShizukuShell.isRunning()) return getString(R.string.prefl_fail_shizuku_norun, helper);
                if (!ShizukuShell.isGranted()) return getString(R.string.prefl_fail_shizuku_noperm, helper);
                return g.detail;
            case "shell_uhid":
                return getString(R.string.prefl_fail_shell_uhid);
            case "tracefs":
                return getString(R.string.prefl_fail_tracefs);
            case "symbols": {
                String missing = g.detail;
                int idx = missing.indexOf("missing: ");
                if (idx >= 0) missing = missing.substring(idx + "missing: ".length());
                return getString(R.string.prefl_fail_symbols, missing);
            }
            case "manager": {
                if (g.detail.startsWith("no SU manager")) return getString(R.string.prefl_fail_manager_missing);
                return getString(R.string.prefl_fail_manager_lib, g.detail);
            }
            case "payloads": {
                String detail = g.detail;
                int idx = detail.indexOf("missing/invalid: ");
                if (idx >= 0) detail = detail.substring(idx + "missing/invalid: ".length());
                return getString(R.string.prefl_fail_payloads, detail);
            }
            default:
                return getString(R.string.prefl_fail_generic, g.id, g.detail);
        }
    }

    private void showPreflightDialog(Preflight.Result res) {
        final String fullTable = res.toText();
        final String helper = helperLabel == null || helperLabel.isEmpty() ? "Shizuku" : helperLabel;
        final int keepY = rootScroll == null ? -1 : rootScroll.getScrollY();
        AlertDialog.Builder b = new AlertDialog.Builder(this, dialogTheme())
                .setNegativeButton(R.string.prefl_close, null);

        if (res.ok) {
            int passed = res.gates.size();
            String msg = getString(R.string.preflight_ok)
                    + "\n\n" + getString(R.string.prefl_passed_summary, passed);
            b.setTitle(R.string.preflight_title)
                    .setMessage(msg)
                    .setPositiveButton(R.string.preflight_copy, (d, w) ->
                            copyText(fullTable, getString(R.string.preflight_copied)));
        } else {
            StringBuilder msg = new StringBuilder(getString(R.string.prefl_intro)).append("\n\n");
            boolean failShizukuNoRun = false;
            boolean failShizukuNoPerm = false;
            boolean failPayloads = false;
            int passed = 0;
            for (Preflight.Gate g : res.gates) {
                if (g.state == Preflight.State.FAIL) {
                    msg.append("• ").append(describeGateFailure(g)).append('\n');
                    if ("shizuku".equals(g.id)) {
                        if (!ShizukuShell.isRunning()) failShizukuNoRun = true;
                        else if (!ShizukuShell.isGranted()) failShizukuNoPerm = true;
                    }
                    if ("payloads".equals(g.id)) failPayloads = true;
                } else {
                    passed++;
                }
            }
            msg.append('\n').append(getString(R.string.prefl_passed_summary, passed));
            b.setTitle(R.string.prefl_missing_title).setMessage(msg.toString().trim());
            if (failShizukuNoRun) {
                b.setPositiveButton(getString(R.string.setup_open_btn, helper), (d, w) -> openShizukuHelper());
                b.setNeutralButton(R.string.setup_dev_btn, (d, w) -> openDeveloperSettings());
            } else if (failShizukuNoPerm) {
                b.setPositiveButton(R.string.setup_grant_btn, (d, w) -> askPermission());
                b.setNeutralButton(getString(R.string.setup_open_btn, helper), (d, w) -> openShizukuHelper());
            } else if (failPayloads) {
                b.setPositiveButton(R.string.menu_profiles_update, (d, w) -> updateProfilesFromFeed());
                b.setNeutralButton(R.string.preflight_copy, (d, w) ->
                        copyText(fullTable, getString(R.string.preflight_copied)));
            } else {
                b.setPositiveButton(R.string.preflight_copy, (d, w) ->
                        copyText(fullTable, getString(R.string.preflight_copied)));
            }
        }
        AlertDialog d = b.create();
        d.setOnDismissListener(di -> {
            if (rootScroll != null && keepY >= 0) rootScroll.post(() -> rootScroll.scrollTo(0, keepY));
        });
        d.show();
    }

    private void updateProfilesFromFeed() {
        toast(getString(R.string.preflight_running));
        new Thread(() -> {
            try {
                ProfileStore.UpdateResult r = ProfileStore.updateFromFeed(
                        getApplicationContext(), ProfileStore.DEFAULT_FEED_BASE);
                runOnUiThread(() -> {
                    fillDeviceInfo();
                    refreshManager();
                    updateStatus();
                    String msg = getString(R.string.toast_profiles_updated, r.count);
                    if (!r.note.isEmpty()) msg = msg + "\n" + r.note;
                    toast(msg);
                });
            } catch (Throwable t) {
                runOnUiThread(() -> toast(getString(R.string.toast_profiles_failed, String.valueOf(t.getMessage()))));
            }
        }, "dv-profiles-update").start();
    }

    private void confirmImportProfile() {
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle(R.string.profile_import_title)
                .setMessage(R.string.profile_import_msg)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.ok, (d, w) -> {
                    try {
                        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                        i.addCategory(Intent.CATEGORY_OPENABLE);
                        i.setType("*/*");
                        startActivityForResult(i, REQ_IMPORT_PROFILE);
                    } catch (Throwable e) {
                        toast(getString(R.string.toast_profile_import_failed, String.valueOf(e)));
                    }
                })
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_IMPORT_PROFILE || resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        final Uri uri = data.getData();
        new Thread(() -> {
            try {
                ProfileStore.UpdateResult r = ProfileStore.importFromUri(getApplicationContext(), uri);
                runOnUiThread(() -> {
                    fillDeviceInfo();
                    refreshManager();
                    updateStatus();
                    String msg = getString(R.string.toast_profile_imported, r.count);
                    if (!r.note.isEmpty()) msg = msg + "\n" + r.note;
                    toast(msg);
                });
            } catch (Throwable t) {
                runOnUiThread(() -> toast(getString(R.string.toast_profile_import_failed, String.valueOf(t.getMessage()))));
            }
        }, "dv-profile-import").start();
    }

    private void doStartFlow() {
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

    private void maybeShowParkedDialog() {
        if (parkedDialogShown || RootFlow.isRunning()) return;
        if (!sp.getBoolean(AutoRunService.PREF_PARKED, false)) {
            parkedDialogShown = false;
            return;
        }
        parkedDialogShown = true;
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle(R.string.parked_title)
                .setMessage(R.string.parked_msg)
                .setPositiveButton(R.string.parked_repair, (d, w) -> {
                    parkedDialogShown = false;
                    RootFlow.requestRepair();
                    startFlow();
                })
                .setNeutralButton(R.string.parked_open_manager, (d, w) -> openManager())
                .setNegativeButton(R.string.parked_later, null)
                .show();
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
            lastRawLog = "";
            applyLogFilter();
            toast(getString(R.string.toast_log_cleared));
        } catch (Throwable e) {
            toast(getString(R.string.toast_err, String.valueOf(e)));
        }
    }

    private void saveLog() {
        String log = lastRawLog != null && !lastRawLog.isEmpty() ? lastRawLog : currentLog();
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

    private void applyLogFilter() {
        if (tvLog == null) return;
        String raw = lastRawLog == null ? "" : lastRawLog;
        String q = etLogFilter == null || etLogFilter.getText() == null ? ""
                : etLogFilter.getText().toString().trim().toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder();
        for (String line : raw.split("\n")) {
            if (logStepsOnly && !isStepLine(line)) continue;
            if (!q.isEmpty() && !line.toLowerCase(Locale.ROOT).contains(q)) continue;
            out.append(line).append('\n');
        }
        tvLog.setText(out.length() == 0 ? (raw.isEmpty() ? "" : getString(R.string.log_steps_empty)) : out.toString());
        scrollLogToBottom();
    }

    /** Scrolls only the inner log view (no focus request, so the outer ScrollView never jumps). */
    private void scrollLogToBottom() {
        if (logScroll == null) return;
        logScroll.post(() -> {
            if (logScroll == null || logScroll.getChildCount() == 0) return;
            View child = logScroll.getChildAt(0);
            int target = Math.max(0, child.getHeight() - logScroll.getHeight());
            logScroll.scrollTo(0, target);
        });
    }

    private static boolean isStepLine(String line) {
        String l = line.toLowerCase(Locale.ROOT);
        return l.contains("--- step") || l.contains("--- repair") || l.contains("=== start run")
                || l.contains("=== end run") || l.contains("done:") || l.contains("error:")
                || l.contains("warning:") || l.contains("root shell") || l.contains("targets to neutralize")
                || l.contains("selinux permissive") || l.contains("kernelsu module loaded")
                || l.contains("su manager:") || l.contains("profile:") || l.contains("lkm:")
                || l.contains("getenforce") || l.contains("[loader]") || l.contains("retrying write");
    }

    private void applyTheme() {
        boolean light = ThemeHelper.isLight(this);
        boolean amoled = !light && ThemeHelper.isAmoled(this);
        btnTheme.setImageResource(light ? R.drawable.ic_dark : R.drawable.ic_light);
        btnTheme.setImageTintList(ColorStateList.valueOf(getColor(R.color.text_primary)));
        if (Build.VERSION.SDK_INT >= 23) {
            View decor = getWindow().getDecorView();
            int flags = decor.getSystemUiVisibility();
            if (light) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            } else {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= 26) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            decor.setSystemUiVisibility(flags);
        }
        btnTheme.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            boolean nextLight = !ThemeHelper.isLight(this);
            ThemeHelper.setLight(this, nextLight);
            if (nextLight) ThemeHelper.setAmoled(this, false);
            recreate();
        });
        if (!amoled) return;
        rootScroll.setBackgroundColor(0xFF000000);
        for (View v : new View[]{cardHero, cardManager, cardQuickActions, cardBehaviour, cardLog,
                devicePanel, managerPanel, tvManagerMissing, ivManagerIcon}) {
            if (v != null && v.getBackground() != null) v.getBackground().mutate().setTint(0xFF000000);
        }
        if (logScroll.getBackground() != null) logScroll.getBackground().mutate().setTint(0xFF000000);
        if (stepBox.getBackground() != null) stepBox.getBackground().mutate().setTint(0xFF080808);
        if (etLogFilter.getBackground() != null) etLogFilter.getBackground().mutate().setTint(0xFF060606);
    }

    private void copyText(String text, String toastText) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("DirtyVivo", text));
            toast(toastText);
        } catch (Throwable e) {
            toast(getString(R.string.toast_err, String.valueOf(e)));
        }
    }

    private void cleanTempFiles() {
        if (!ShizukuShell.isRunning() || !ShizukuShell.isGranted()) {
            toast(getString(R.string.toast_shizuku_not_running));
            return;
        }
        new Thread(() -> {
            boolean ok = RootFlow.cleanupOldTmp();
            runOnUiThread(() -> toast(getString(ok ? R.string.qa_temp_cleaned : R.string.qa_temp_clean_failed)));
        }, "dv-clean-temp").start();
    }

    private void confirmCleanKsuData() {
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle(R.string.qa_ksu_confirm_title)
                .setMessage(R.string.qa_ksu_confirm_msg)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.ok, (d, w) -> cleanKsuData())
                .show();
    }

    private void cleanKsuData() {
        if (!ShizukuShell.isRunning() || !ShizukuShell.isGranted()) {
            toast(getString(R.string.toast_shizuku_not_running));
            return;
        }
        new Thread(() -> {
            boolean ok;
            try {
                String out = ShizukuShell.exec("/system/bin/su -c 'rm -rf /data/adb/ksu /data/adb/ksud; echo done'", 15000, null);
                ok = out.contains("done");
            } catch (Throwable t) {
                ok = false;
            }
            final boolean res = ok;
            runOnUiThread(() -> toast(getString(res ? R.string.qa_ksu_cleaned : R.string.qa_ksu_clean_failed)));
        }, "dv-clean-ksu").start();
    }

    private String currentVersionName() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionName == null ? getString(R.string.version) : pi.versionName;
        } catch (Throwable t) {
            return getString(R.string.version);
        }
    }

    private String loadRawLog() {
        if (lastRawLog != null && !lastRawLog.isEmpty()) return lastRawLog;
        try {
            File f = new File(getFilesDir(), "flow.log");
            if (f.exists()) {
                try (FileInputStream in = new FileInputStream(f)) {
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    byte[] b = new byte[4096];
                    int n;
                    while ((n = in.read(b)) > 0) bo.write(b, 0, n);
                    return new String(bo.toByteArray(), "UTF-8");
                }
            }
        } catch (Throwable ignored) {
        }
        return "";
    }

    private boolean diagBusy = false;

    private void exportDiagnostics() {
        if (diagBusy) return;
        diagBusy = true;
        toast(getString(R.string.diag_exporting));
        new Thread(() -> {
            try {
                DiagnosticsExporter.Report r = DiagnosticsExporter.build(getApplicationContext());
                String saved = DiagnosticsExporter.save(getApplicationContext(), r);
                runOnUiThread(() -> {
                    diagBusy = false;
                    toast(getString(R.string.diag_export_saved, saved));
                    Intent send = new Intent(Intent.ACTION_SEND);
                    send.setType("text/plain");
                    send.putExtra(Intent.EXTRA_SUBJECT, "DirtyVivo diagnostics report");
                    send.putExtra(Intent.EXTRA_TEXT, r.text);
                    try {
                        startActivity(Intent.createChooser(send, getString(R.string.share_diag_title)));
                    } catch (Throwable e) {
                        toast(getString(R.string.toast_err, String.valueOf(e)));
                    }
                });
            } catch (Throwable t) {
                runOnUiThread(() -> {
                    diagBusy = false;
                    toast(getString(R.string.diag_export_failed, String.valueOf(t)));
                });
            }
        }, "dv-diag-export").start();
    }

    private void checkUpdates() {
        final String current = currentVersionName();
        new Thread(() -> {
            try {
                URL url = new URL("https://api.github.com/repos/SuTeCH007/DirtyVivo/releases/latest");
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                c.setRequestProperty("User-Agent", "DirtyVivo/" + current);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                String body;
                try (InputStream in = c.getInputStream()) {
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    byte[] b = new byte[4096];
                    int n;
                    while ((n = in.read(b)) > 0) bo.write(b, 0, n);
                    body = new String(bo.toByteArray(), "UTF-8");
                } finally {
                    c.disconnect();
                }
                Matcher tm = Pattern.compile("\"tag_name\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
                Matcher hm = Pattern.compile("\"html_url\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
                if (!tm.find()) throw new Exception("no tag_name");
                final String latest = tm.group(1);
                final String html = hm.find() ? hm.group(1) : "https://github.com/SuTeCH007/DirtyVivo/releases/latest";
                runOnUiThread(() -> {
                    if (VersionUtil.compareVersions(latest, current) > 0) {
                        new AlertDialog.Builder(this, dialogTheme())
                                .setTitle(R.string.update_available_title)
                                .setMessage(getString(R.string.update_available_msg, latest, current))
                                .setNegativeButton(R.string.cancel, null)
                                .setPositiveButton(R.string.update_open, (d, w) -> {
                                    try {
                                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(html)));
                                    } catch (Throwable e) {
                                        toast(getString(R.string.toast_err, String.valueOf(e)));
                                    }
                                }).show();
                    } else {
                        toast(getString(R.string.update_up_to_date, current));
                    }
                });
            } catch (Throwable t) {
                runOnUiThread(() -> toast(getString(R.string.update_check_failed, String.valueOf(t))));
            }
        }, "dv-update-check").start();
    }

    private void showCleanupGuide() {
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle(R.string.cleanup_guide_title)
                .setMessage(R.string.cleanup_guide_msg)
                .setNeutralButton(R.string.qa_clean_temp, (d, w) -> cleanTempFiles())
                .setPositiveButton(R.string.cleanup_open_app_info, (d, w) -> {
                    try {
                        Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                    } catch (Throwable e) {
                        toast(getString(R.string.toast_err, String.valueOf(e)));
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showMenu(View anchor) {
        boolean light = ThemeHelper.isLight(this);
        boolean amoledActive = !light && ThemeHelper.isAmoled(this);
        PopupMenu pm = new PopupMenu(this, anchor);
        Menu m = pm.getMenu();
        m.add(0, 1, 0, getString(R.string.menu_copy_log));
        m.add(0, 2, 1, getString(R.string.menu_save_log));

        SubMenu profiles = m.addSubMenu(0, 100, 2, getString(R.string.menu_profiles_group));
        profiles.add(1, 20, 0, getString(R.string.menu_back));
        profiles.add(0, 10, 1, getString(R.string.menu_profiles_update));
        profiles.add(0, 11, 2, getString(R.string.menu_profile_import));

        SubMenu diag = m.addSubMenu(0, 101, 3, getString(R.string.menu_diag_group));
        diag.add(1, 20, 0, getString(R.string.menu_back));
        diag.add(0, 12, 1, getString(R.string.menu_diagnostics));
        diag.add(0, 3, 2, getString(R.string.menu_export_diag));

        SubMenu settings = m.addSubMenu(0, 102, 4, getString(R.string.menu_settings_group));
        settings.add(1, 20, 0, getString(R.string.menu_back));
        settings.add(0, 4, 1, getString(R.string.menu_language));
        settings.add(0, 6, 2, getString(R.string.menu_amoled))
                .setCheckable(true).setChecked(amoledActive);
        settings.add(0, 9, 3, getString(R.string.menu_light_theme))
                .setCheckable(true).setChecked(light);
        settings.add(0, 5, 4, getString(R.string.menu_check_updates));

        m.add(0, 7, 5, getString(R.string.menu_cleanup_guide));
        m.add(0, 8, 6, getString(R.string.menu_about));
        pm.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 20: {
                    pm.dismiss();
                    anchor.post(() -> showMenu(anchor));
                    return true;
                }
                case 1: copyLog(); return true;
                case 2: saveLog(); return true;
                case 3: exportDiagnostics(); return true;
                case 4: showLanguageDialog(); return true;
                case 5: checkUpdates(); return true;
                case 6: {
                    if (light) {
                        // AMOLED is a dark-theme mode: switch to dark + AMOLED.
                        ThemeHelper.setLight(this, false);
                        ThemeHelper.setAmoled(this, true);
                        toast(getString(R.string.toast_amoled_on));
                    } else {
                        boolean on = !amoledActive;
                        ThemeHelper.setAmoled(this, on);
                        toast(getString(on ? R.string.toast_amoled_on : R.string.toast_amoled_off));
                    }
                    recreate();
                    return true;
                }
                case 9: {
                    boolean newLight = !light;
                    ThemeHelper.setLight(this, newLight);
                    if (newLight) ThemeHelper.setAmoled(this, false);
                    recreate();
                    return true;
                }
                case 10: updateProfilesFromFeed(); return true;
                case 11: confirmImportProfile(); return true;
                case 12: showPreflightDiagnostics(); return true;
                case 7: showCleanupGuide(); return true;
                case 8: showAbout(); return true;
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
        new AlertDialog.Builder(this, dialogTheme())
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
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle(R.string.about_title)
                .setMessage(getString(R.string.about_message))
                .setPositiveButton(R.string.ok, null)
                .show();
    }
}
