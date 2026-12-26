package com.dirtyvivo;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Full temporary-root + KernelSU pipeline:
 *  1. permissive SELinux (and restore selinux initialized)
 *  2. neutralize vr.ko sys_exit killer
 *  3. find hooks_defend.ko hooks via kprobe-based kernel read
 *  4. zero them + module notifier + panic_on_oops
 *  5. load kernelsu.ko (LKM) via init_module
 *  6. permissive again, ksud late-load, crown manager
 */
public final class RootFlow {
    private RootFlow() {}

    public static synchronized boolean isAlreadyRooted() {
        try {
            if (!ShizukuShell.isRunning() || !ShizukuShell.isGranted()) return false;
            String out = ShizukuShell.exec("/system/bin/su -c id", 8000, null);
            return out.contains("uid=0");
        } catch (Throwable t) {
            return false;
        }
    }

    public static void flog(Context ctx, String s) {
        try {
            File f = new File(ctx.getFilesDir(), "flow.log");
            FileOutputStream fo = new FileOutputStream(f, true);
            PrintWriter pw = new PrintWriter(new OutputStreamWriter(fo, "UTF-8"), true);
            String ts = new java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.US).format(new java.util.Date());
            pw.println(ts + " " + s);
            pw.close();
            fo.close();
        } catch (Throwable ignored) {
        }
    }

    public static boolean run(Context ctx, ShizukuShell.Logger log) {
        synchronized (RootFlow.class) {
            if (running) {
                log.log("A run is already in progress…");
                return false;
            }
            running = true;
        }
        ShizukuShell.Logger fl = s -> {
            flog(ctx, s);
            log.log(s);
        };
        try {
            flog(ctx, "=== start run ===");
            return runLocked(ctx, fl);
        } catch (Throwable t) {
            flog(ctx, "EXCEPTION: " + t);
            log.log("ERR: " + t);
            return false;
        } finally {
            flog(ctx, "=== end run ===");
            running = false;
        }
    }

    private static volatile boolean running = false;

    public static boolean isRunning() { return running; }

    private static String rootShell(String exp, String cmd, long timeoutMs, ShizukuShell.Logger log) throws Exception {
        String esc = cmd.replace("'", "'\\''");
        String sh = "printf '%s\\n' '" + esc + "' 'exit' | FIXEDFIRST=1 ZEROEUID=1 ROOTSH=1 " + exp;
        return ShizukuShell.exec(sh, timeoutMs, log);
    }

    private static String strip0x(String hex) {
        return hex.startsWith("0x") || hex.startsWith("0X") ? hex.substring(2) : hex;
    }

    private static String runtimeHex(long staticAddr, String slideHex) {
        long slide = Long.parseUnsignedLong(strip0x(slideHex), 16);
        return "0x" + Long.toHexString(staticAddr + slide);
    }

    private static boolean verifiedNonZero(String out, String marker) {
        // looks for "<marker> ... verified=<n>" with n > 0 on a line
        for (String line : out.split("\n")) {
            if (line.contains(marker)) {
                Matcher m = Pattern.compile("verified=(\\d+)").matcher(line);
                if (m.find() && !"0".equals(m.group(1))) return true;
            }
        }
        return false;
    }

    private static boolean runLocked(Context ctx, ShizukuShell.Logger log) throws Exception {
        if (!ShizukuShell.isRunning()) {
            log.log("Shizuku is not running — start Shevery (wireless debugging) and try again.");
            return false;
        }
        if (!ShizukuShell.isGranted()) {
            log.log("Missing Shizuku permission — allow it in DirtyVivo.");
            return false;
        }
        if (isAlreadyRooted()) {
            log.log("KernelSU/su is already active in this boot — nothing to do.");
            return true;
        }

        String tag = Long.toString(System.currentTimeMillis() & 0xffffffffL, 36);
        String exp = "/data/local/tmp/dv_exp_" + tag;
        String loader = "/data/local/tmp/dv_ksl_" + tag;
        String probe = "/data/local/tmp/dv_hkd_" + tag;
        String ko = "/data/local/tmp/dv_ksu_" + tag + ".ko";
        String ksud = "/data/local/tmp/dv_ksud_" + tag;
        String setmgr = "/data/local/tmp/dv_setmgr_" + tag;
        String trig = "/data/local/tmp/dv_trig_" + tag;

        log.log("--- preparing files ---");
        ShizukuShell.pushAsset(ctx, "vivo_exp", exp, true);
        ShizukuShell.pushAsset(ctx, "ksloader", loader, true);
        ShizukuShell.pushAsset(ctx, "hkdprobe", probe, true);
        ShizukuShell.pushAsset(ctx, "setmgr", setmgr, true);
        ShizukuShell.pushAsset(ctx, "trig", trig, true);
        ShizukuShell.pushAsset(ctx, "kernelsu.ko", ko, false);
        ShizukuShell.pushAsset(ctx, "ksud", ksud, true);

        String slide = null;

        log.log("--- step 1: SELinux → Permissive ---");
        boolean ok1 = false;
        for (int attempt = 1; attempt <= 4 && !ok1; attempt++) {
            String out = ShizukuShell.exec("FIXEDFIRST=1 SCAN=1 SCAND=0 FIXINIT=1 " + exp, 180000, log);
            Matcher m = Pattern.compile("slide=(0x[0-9a-fA-F]+)").matcher(out);
            if (m.find()) slide = m.group(1);
            boolean fixOk = verifiedNonZero(out, "fixinit");
            String svc = ShizukuShell.exec("service list 2>/dev/null | head -1", 15000, null);
            if (svc.contains("Found 0 services") || !fixOk) {
                log.log("WARNING: step 1 not verified (fixinit=" + fixOk + ", attempt " + attempt + "/4), retrying");
            } else {
                ok1 = true;
            }
        }
        if (!ok1) {
            log.log("ERROR: step 1 failed.");
            return false;
        }
        if (slide == null) {
            log.log("ERROR: failed to determine KASLR slide.");
            return false;
        }
        log.log("KASLR slide = " + slide);
        String slideHex = strip0x(slide);

        log.log("--- step 1b: panic_on_oops → 0 (reboot safety on oops) ---");
        String pan = runtimeHex(0xffffffc08214a8b8L, slideHex);
        boolean panOk = false;
        for (int attempt = 1; attempt <= 3 && !panOk; attempt++) {
            String o = ShizukuShell.exec("FIXEDFIRST=1 POKEZERO=" + pan + " " + exp, 180000, log);
            panOk = verifiedNonZero(o, "[pz]");
            if (!panOk) log.log("WARNING: panic_on_oops write not verified, retrying (" + attempt + "/3)");
        }
        if (!panOk) log.log("WARNING: could not verify panic_on_oops=0 (continuing)");

        log.log("--- step 2: disabling vr.ko sys_exit probe ---");
        boolean ok2 = false;
        for (int attempt = 1; attempt <= 4 && !ok2; attempt++) {
            String o2 = ShizukuShell.exec("FIXEDFIRST=1 SCAN=1 SCAND=0xfffffffffff59540 " + exp, 180000, log);
            ok2 = verifiedNonZero(o2, "[scan]");
            if (!ok2) log.log("WARNING: vr.ko write not verified (verified=0), retrying (" + attempt + "/4)");
        }
        if (!ok2) {
            log.log("ERROR: failed to disable vr.ko sys_exit probe.");
            return false;
        }

        log.log("--- step 3: finding hooks_defend hooks (kprobe read) ---");
        String probeOut = "";
        Matcher nm = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            probeOut = rootShell(exp,
                    "KSSLIDE=" + slideHex + " TRIG=" + trig + " " + probe + " neut", 240000, log);
            nm = Pattern.compile("NEUT=([0-9a-fA-F,]+)").matcher(probeOut);
            if (nm.find()) break;
            log.log("WARNING: hkdprobe neut failed (" + attempt + "/3), opakujem");
        }
        if (nm == null || !nm.find(0)) {
            log.log("ERROR: failed to obtain hook list (NEUT).");
            return false;
        }
        List<String> remaining = new ArrayList<>();
        for (String t : nm.group(1).split(",")) {
            if (!t.isEmpty()) remaining.add("0x" + t);
        }
        log.log("targets to neutralize: " + remaining.size());

        log.log("--- step 4: neutralizing hooks_defend + preparing module ---");
        for (int round = 0; round < 4 && !remaining.isEmpty(); round++) {
            String joint = String.join(",", remaining);
            String out = ShizukuShell.exec("FIXEDFIRST=1 POKEZERO=" + joint + " " + exp, 240000, log);
            List<String> failed = new ArrayList<>();
            Matcher pm = Pattern.compile("\\[pz\\] tgt=(0x[0-9a-fA-F]+) verified=(\\d+)").matcher(out);
            int seen = 0;
            while (pm.find()) {
                seen++;
                if ("0".equals(pm.group(2))) failed.add(pm.group(1));
            }
            if (seen == 0) {
                failed.addAll(remaining);
            }
            remaining = failed;
            if (!remaining.isEmpty()) log.log("retrying write for " + remaining.size() + " addresses…");
        }
        if (!remaining.isEmpty()) {
            log.log("WARNING: " + remaining.size() + " writes were not confirmed (continuing).");
        }

        log.log("--- step 5: loading KernelSU (kernelsu.ko) ---");
        String loadOut = rootShell(exp,
                "KSSLIDE=" + slideHex + " " + loader + " " + ko + " allow_shell=1", 180000, log);
        if (!loadOut.contains("init_module=0")) {
            log.log("ERROR: init_module failed.");
            return false;
        }
        log.log("KernelSU module loaded.");

        log.log("--- step 6: Permissive again (for ksud late-load) ---");
        boolean ok6 = false;
        for (int attempt = 1; attempt <= 5 && !ok6; attempt++) {
            String out6 = ShizukuShell.exec("FIXEDFIRST=1 SCAN=1 SCAND=0 FIXINIT=1 " + exp, 180000, log);
            Matcher m6 = Pattern.compile("slide=(0x[0-9a-fA-F]+)").matcher(out6);
            if (m6.find()) slide = m6.group(1);
            boolean fixOk6 = verifiedNonZero(out6, "fixinit");
            String svc6 = ShizukuShell.exec("service list 2>/dev/null | head -1", 15000, null);
            if (svc6.contains("Found 0 services") || !fixOk6) {
                log.log("WARNING: step 6 not verified (fixinit=" + fixOk6 + ", services: " + svc6.trim()
                        + "), retrying (" + attempt + "/5)");
            } else {
                ok6 = true;
            }
        }
        if (!ok6) {
            log.log("ERROR: failed to restore selinux initialized in step 6.");
            return false;
        }

        log.log("--- step 7: ksud late-load (KernelSU setup) ---");
        rootShell(exp, ksud + " late-load --package-name com.rifsxd.ksunext", 90000, null);
        Thread.sleep(3000);

        log.log("--- step 8: KernelSU Next Manager ---");
        String pkgs = ShizukuShell.exec("pm list packages -U | grep com.rifsxd.ksunext", 15000, null);
        Matcher um = Pattern.compile("uid:(\\d+)").matcher(pkgs);
        if (um.find()) {
            String uid = um.group(1);
            rootShell(exp, setmgr + " " + uid, 30000, log);
            ShizukuShell.exec("am force-stop com.rifsxd.ksunext; am start -n com.rifsxd.ksunext/.ui.MainActivity",
                    15000, null);
            log.log("Manager uid " + uid + " set.");
        } else {
            log.log("WARNING: KernelSU Next Manager is not installed (com.rifsxd.ksunext).");
        }

        log.log("--- verification ---");
        String chk = ShizukuShell.exec("/system/bin/su -c id", 15000, log);
        boolean rootOk = chk.contains("uid=0");
        String enf;
        try {
            enf = ShizukuShell.exec("getenforce", 10000, null).trim();
        } catch (Throwable t) {
            enf = "?";
        }
        log.log("getenforce = " + enf + " ; su: " + (rootOk ? "OK" : "NO"));
        if (rootOk) {
            log.log("DONE: KernelSU + su active (until reboot).");
        } else {
            log.log("ERROR: su does not work.");
        }
        return rootOk;
    }
}
