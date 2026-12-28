package com.dirtyvivo;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.system.Os;
import android.system.OsConstants;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Builds a shareable diagnostics bundle for testers / bug reports.
 *
 * <p>The report contains no secrets: only build/kernel/profile/Shizuku/SU-manager/preflight
 * facts, payload verification status and the tail of the flow log.</p>
 */
public final class DiagnosticsExporter {
    private static final int LOG_TAIL = 20000;

    public static final class Report {
        public final String json;
        public final String text;
        public final String fileName;
        public final String summary;

        Report(String json, String text, String fileName, String summary) {
            this.json = json;
            this.text = text;
            this.fileName = fileName;
            this.summary = summary;
        }
    }

    private DiagnosticsExporter() {}

    public static Report build(Context ctx) throws Exception {
        String now = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(new Date());
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        PackageManager pm = ctx.getPackageManager();
        String pkg = ctx.getPackageName();

        String versionName = "?";
        long versionCode = -1;
        String signer = "";
        try {
            PackageInfo pi = pm.getPackageInfo(pkg, 0);
            versionName = pi.versionName == null ? "?" : pi.versionName;
            versionCode = Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
            try {
                PackageInfo sig = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES);
                if (sig.signingInfo != null) {
                    Signature[] ss = sig.signingInfo.getApkContentsSigners();
                    if (ss != null && ss.length > 0) {
                        MessageDigest md = MessageDigest.getInstance("SHA-256");
                        byte[] h = md.digest(ss[0].toByteArray());
                        StringBuilder hx = new StringBuilder();
                        for (byte b : h) hx.append(String.format(Locale.US, "%02x", b));
                        signer = hx.toString();
                    }
                }
            } catch (Throwable ignored) {
            }
        } catch (Throwable ignored) {
        }

        long pageSize = -1;
        try {
            pageSize = Os.sysconf(OsConstants._SC_PAGESIZE);
        } catch (Throwable ignored) {
        }

        String procVersion = "";
        try (FileInputStream in = new FileInputStream("/proc/version")) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[1024];
            int n;
            while ((n = in.read(buf)) > 0 && bo.size() < 4096) bo.write(buf, 0, n);
            procVersion = new String(bo.toByteArray(), "UTF-8").trim();
        } catch (Throwable ignored) {
        }

        DeviceSupport.Profile prof = DeviceSupport.current();

        JSONObject root = new JSONObject();
        root.put("schema", 1);
        root.put("generated_at", now);
        root.put("report_url", "https://github.com/SuTeCH007/DirtyVivo/issues");

        JSONObject app = new JSONObject();
        app.put("package", pkg);
        app.put("version_name", versionName);
        app.put("version_code", versionCode);
        app.put("signer_sha256", signer);
        app.put("locale", LocaleHelper.getLanguage(ctx));
        app.put("theme", ThemeHelper.isLight(ctx) ? "light"
                : (ThemeHelper.isAmoled(ctx) ? "amoled" : "dark"));
        root.put("app", app);

        JSONObject device = new JSONObject();
        device.put("manufacturer", Build.MANUFACTURER);
        device.put("brand", Build.BRAND);
        device.put("model", Build.MODEL);
        device.put("device", Build.DEVICE);
        device.put("product", Build.PRODUCT);
        device.put("board", Build.BOARD);
        device.put("hardware", Build.HARDWARE);
        JSONArray abis = new JSONArray();
        for (String a : Build.SUPPORTED_ABIS) abis.put(a);
        device.put("abis", abis);
        device.put("page_size", pageSize);
        root.put("device", device);

        JSONObject android = new JSONObject();
        android.put("release", Build.VERSION.RELEASE);
        android.put("sdk_int", Build.VERSION.SDK_INT);
        android.put("build_display", Build.DISPLAY);
        android.put("build_id", Build.ID);
        android.put("incremental", Build.VERSION.INCREMENTAL);
        android.put("fingerprint", Build.FINGERPRINT);
        android.put("security_patch", Build.VERSION.SDK_INT >= 23 ? Build.VERSION.SECURITY_PATCH : "");
        android.put("build_type", Build.TYPE);
        android.put("tags", Build.TAGS);
        root.put("android", android);

        JSONObject kernel = new JSONObject();
        kernel.put("release", DeviceSupport.kernelRelease());
        kernel.put("proc_version", procVersion);
        root.put("kernel", kernel);

        JSONObject profile = new JSONObject();
        if (prof == null) {
            profile.put("matched", false);
            profile.put("mismatch", DeviceSupport.mismatchSummary());
        } else {
            profile.put("matched", true);
            profile.put("id", prof.id);
            profile.put("display_name", prof.displayName);
            profile.put("models", new JSONArray(prof.models));
            profile.put("builds", new JSONArray(prof.builds));
            profile.put("kernel_release", prof.kernelRelease);
            profile.put("backend", prof.backend);
            profile.put("tested", prof.tested);
            profile.put("exploit_ready", prof.exploitReady);
            profile.put("supported", DeviceSupport.isSupported());
            profile.put("port_pending", DeviceSupport.isPortPending());
            profile.put("note", prof.note);
            profile.put("payload_problems", new JSONArray(ProfileStore.describePayloadProblems(ctx, prof)));
            if (!prof.payloads.isEmpty()) {
                JSONObject payloads = new JSONObject();
                for (Map.Entry<String, String> e : prof.payloads.entrySet()) {
                    String p = ProfileStore.payloadPath(ctx, prof, e.getKey());
                    JSONObject item = new JSONObject();
                    item.put("sha256", e.getValue());
                    item.put("resolved", p == null ? "bundled" : p);
                    payloads.put(e.getKey(), item);
                }
                profile.put("payloads", payloads);
            } else {
                profile.put("payloads", "bundled APK assets");
            }
        }
        JSONArray allProfiles = new JSONArray();
        for (DeviceSupport.Profile p : DeviceSupport.profiles()) {
            JSONObject pj = new JSONObject();
            pj.put("id", p.id);
            pj.put("display_name", p.displayName);
            pj.put("models", new JSONArray(p.models));
            pj.put("builds", new JSONArray(p.builds));
            pj.put("kernel_release", p.kernelRelease);
            pj.put("backend", p.backend);
            pj.put("tested", p.tested);
            pj.put("exploit_ready", p.exploitReady);
            allProfiles.put(pj);
        }
        profile.put("all_profiles", allProfiles);
        root.put("profile", profile);

        JSONObject shizuku = new JSONObject();
        boolean shRun = ShizukuShell.isRunning();
        boolean shGranted = ShizukuShell.isGranted();
        String helperPkg = ShizukuShell.helperPackage(ctx);
        shizuku.put("running", shRun);
        shizuku.put("granted", shGranted);
        shizuku.put("helper_package", helperPkg == null ? "" : helperPkg);
        String helperLabel = ShizukuShell.helperAppLabel(ctx);
        shizuku.put("helper_label", helperLabel == null ? "" : helperLabel);
        String helperVersion = "";
        if (helperPkg != null) {
            try {
                helperVersion = pm.getPackageInfo(helperPkg, 0).versionName;
            } catch (Throwable ignored) {
            }
        }
        shizuku.put("helper_version", helperVersion == null ? "" : helperVersion);
        root.put("shizuku", shizuku);

        JSONObject su = new JSONObject();
        List<SuManager.Entry> scanned = SuManager.scan(ctx);
        JSONArray scannedArr = new JSONArray();
        for (SuManager.Entry e : scanned) {
            JSONObject ej = new JSONObject();
            ej.put("package", e.packageName);
            ej.put("label", e.label);
            ej.put("lib", e.libPath);
            ej.put("lib_readable", new File(e.libPath).canRead());
            scannedArr.put(ej);
        }
        su.put("scanned", scannedArr);
        su.put("saved_package", SuManager.savedPackage(ctx));
        SuManager.Entry selected = SuManager.selected(ctx);
        if (selected != null) {
            JSONObject sj = new JSONObject();
            sj.put("package", selected.packageName);
            sj.put("label", selected.label);
            sj.put("lib", selected.libPath);
            sj.put("lib_readable", new File(selected.libPath).canRead());
            sj.put("official_lkm", SuManager.usesOfficialLkm(selected.packageName));
            sj.put("known", SuManager.isKnownManager(selected.packageName));
            sj.put("supported", SuManager.isSupportedManager(selected.packageName));
            su.put("selected", sj);
        }
        su.put("count", scanned.size());
        root.put("su_manager", su);

        JSONObject rootState = new JSONObject();
        rootState.put("flow_running", RootFlow.isRunning());
        rootState.put("rooted", (shRun && shGranted) && RootFlow.isAlreadyRooted());
        root.put("root", rootState);

        Preflight.Result pf = Preflight.check(ctx, prof);
        JSONObject preflight = new JSONObject();
        preflight.put("ok", pf.ok);
        JSONArray gates = new JSONArray();
        for (Preflight.Gate g : pf.gates) {
            JSONObject gj = new JSONObject();
            gj.put("id", g.id);
            gj.put("state", g.state.name());
            gj.put("detail", g.detail);
            gates.put(gj);
        }
        preflight.put("gates", gates);
        root.put("preflight", preflight);

        SharedPreferences sp = ctx.getSharedPreferences(AutoRunService.PREFS, Context.MODE_PRIVATE);
        root.put("last_error", sp.getString(AutoRunService.PREF_LAST_ERROR, ""));

        String logTail = "";
        try {
            File f = new File(ctx.getFilesDir(), "flow.log");
            if (f.exists()) {
                try (FileInputStream in = new FileInputStream(f)) {
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    byte[] b = new byte[4096];
                    int n;
                    while ((n = in.read(b)) > 0) bo.write(b, 0, n);
                    String all = new String(bo.toByteArray(), "UTF-8");
                    logTail = all.length() > LOG_TAIL ? all.substring(all.length() - LOG_TAIL) : all;
                }
            }
        } catch (Throwable ignored) {
        }
        root.put("log_tail", logTail);

        // Human-readable text for the share sheet / GitHub issue.
        StringBuilder t = new StringBuilder();
        t.append("DirtyVivo diagnostics\n");
        t.append("Generated: ").append(now).append('\n');
        t.append("App: ").append(versionName).append(" (").append(versionCode).append(")  locale=")
                .append(app.optString("locale")).append("  theme=").append(app.optString("theme")).append('\n');
        t.append("Signer SHA-256: ").append(signer).append('\n');
        t.append("Device: ").append(Build.MANUFACTURER).append(' ').append(Build.BRAND).append(' ')
                .append(Build.MODEL).append(" (").append(Build.DEVICE).append(" / ").append(Build.PRODUCT)
                .append(" / ").append(Build.BOARD).append(" / ").append(Build.HARDWARE).append(")\n");
        t.append("ABIs: ").append(abis.toString()).append("  page_size=").append(pageSize).append('\n');
        t.append("Android: ").append(Build.VERSION.RELEASE).append(" SDK ").append(Build.VERSION.SDK_INT)
                .append("  build=").append(Build.DISPLAY).append("  incremental=").append(Build.VERSION.INCREMENTAL)
                .append('\n');
        t.append("Fingerprint: ").append(Build.FINGERPRINT).append('\n');
        t.append("Security patch: ").append(android.optString("security_patch")).append("  type=")
                .append(Build.TYPE).append("  tags=").append(Build.TAGS).append('\n');
        t.append("Kernel: ").append(DeviceSupport.kernelRelease()).append('\n');
        if (!procVersion.isEmpty()) t.append("Proc version: ").append(procVersion).append('\n');
        if (prof == null) {
            t.append("Profile: none matched (").append(DeviceSupport.mismatchSummary()).append(")\n");
        } else {
            t.append("Profile: ").append(prof.id).append("  backend=").append(prof.backend)
                    .append("  tested=").append(prof.tested).append("  exploit_ready=").append(prof.exploitReady)
                    .append("  supported=").append(DeviceSupport.isSupported())
                    .append("  port_pending=").append(DeviceSupport.isPortPending()).append('\n');
            t.append("Profile payload problems: ")
                    .append(ProfileStore.describePayloadProblems(ctx, prof)).append('\n');
        }
        t.append("Shizuku: running=").append(shRun).append(" granted=").append(shGranted)
                .append(" helper=").append(helperPkg == null ? "" : helperPkg)
                .append(" (").append(helperLabel == null ? "" : helperLabel).append(' ')
                .append(helperVersion == null ? "" : helperVersion).append(")\n");
        if (selected == null) {
            t.append("SU manager: none (scanned ").append(scanned.size()).append(")\n");
        } else {
            t.append("SU manager: ").append(selected.label).append(" (").append(selected.packageName)
                    .append(")  official_lkm=").append(SuManager.usesOfficialLkm(selected.packageName))
                    .append("  lib=").append(selected.libPath)
                    .append("  readable=").append(new File(selected.libPath).canRead()).append('\n');
        }
        t.append("Rooted: ").append(rootState.optBoolean("rooted")).append('\n');
        t.append('\n').append("--- Preflight ---\n").append(pf.toText()).append('\n');
        String lastErr = root.optString("last_error", "");
        if (!lastErr.isEmpty()) t.append('\n').append("Last recorded error:\n").append(lastErr).append('\n');
        t.append('\n').append("--- flow.log tail ---\n").append(logTail);
        t.append('\n').append("Report issues: https://github.com/SuTeCH007/DirtyVivo/issues\n");

        String json = root.toString(2);
        String fileName = "dirtyvivo-diagnostics-" + stamp + ".json";
        String summary = versionName + " " + Build.MODEL + " " + DeviceSupport.kernelRelease()
                + (prof == null ? " no-profile" : " profile=" + prof.id);
        return new Report(json, t.toString(), fileName, summary);
    }

    /** Saves the JSON report to Download/ and returns a display name/path. */
    public static String save(Context ctx, Report r) throws Exception {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Downloads.DISPLAY_NAME, r.fileName);
            cv.put(MediaStore.Downloads.MIME_TYPE, "application/json");
            Uri uri = ctx.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) throw new Exception("insert failed");
            try (OutputStream os = ctx.getContentResolver().openOutputStream(uri)) {
                os.write(r.json.getBytes("UTF-8"));
            }
            return "Download/" + r.fileName;
        }
        File dir = ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        File out = new File(dir, r.fileName);
        try (FileOutputStream fos = new FileOutputStream(out)) {
            fos.write(r.json.getBytes("UTF-8"));
        }
        return out.getAbsolutePath();
    }
}
