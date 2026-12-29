package com.dirtyvivo;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileInputStream;
import java.io.RandomAccessFile;
import java.util.ArrayList;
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

    private static boolean usesOfficialLkm(SuManager.Entry mgr) {
        return mgr != null && SuManager.usesOfficialLkm(mgr.packageName);
    }

    public static synchronized boolean isAlreadyRooted() {
        try {
            if (!ShizukuShell.isRunning() || !ShizukuShell.isGranted()) return false;
            String out = ShizukuShell.exec("/system/bin/su -c id", 8000, null);
            return out.contains("uid=0");
        } catch (Throwable t) {
            return false;
        }
    }

    private static final long LOG_MAX_BYTES = 256 * 1024;
    private static final long LOG_KEEP_BYTES = 128 * 1024;

    public static void flog(Context ctx, String s) {
        synchronized (RootFlow.class) {
            try {
                File f = new File(ctx.getFilesDir(), "flow.log");
                RandomAccessFile raf = new RandomAccessFile(f, "rw");
                try {
                    if (raf.length() > LOG_MAX_BYTES) {
                        long keep = Math.min(raf.length(), LOG_KEEP_BYTES);
                        byte[] tail = new byte[(int) keep];
                        raf.seek(raf.length() - keep);
                        raf.readFully(tail);
                        raf.setLength(0);
                        raf.write(tail);
                    }
                    raf.seek(raf.length());
                    String ts = new java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.US)
                            .format(new java.util.Date());
                    raf.write((ts + " " + s + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                } finally {
                    raf.close();
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static volatile boolean forceRepairRequested = false;

    public static void requestRepair() {
        forceRepairRequested = true;
    }

    public static boolean run(Context ctx, ShizukuShell.Logger log) {
        synchronized (RootFlow.class) {
            if (running) {
                log.log("A run is already in progress…");
                return false;
            }
            running = true;
            runStartMs = System.currentTimeMillis();
        }
        ShizukuShell.Logger fl = s -> {
            flog(ctx, s);
            log.log(s);
        };
        boolean ok = false;
        try {
            flog(ctx, "=== start run ===");
            ok = runLocked(ctx, fl);
            return ok;
        } catch (Throwable t) {
            flog(ctx, "EXCEPTION: " + t);
            log.log("ERR: " + t);
            return false;
        } finally {
            SharedPreferences sp = ctx.getSharedPreferences(AutoRunService.PREFS, Context.MODE_PRIVATE);
            boolean parked = !ok && ShizukuShell.isRunning() && moduleLoaded();
            sp.edit().putBoolean(AutoRunService.PREF_PARKED, parked).apply();
            if (parked) flog(ctx, "PARKED: module is loaded but bootstrap/manager is incomplete — do not reboot, run repair.");
            else if (ok) flog(ctx, "PARKED cleared: root + manager active.");
            flog(ctx, "=== end run ===");
            running = false;
            runStartMs = 0;
            // Leave no staged binaries, /data/local/tmp/ksud copy or legacy debug files behind.
            cleanupOldTmp();
        }
    }

    private static volatile boolean running = false;
    private static volatile long runStartMs = 0;

    public static boolean isRunning() { return running; }

    public static long runStartMs() { return runStartMs; }

    /** Runs a command as real root through KernelSU's su (allow_shell=1). */
    private static String suRoot(String cmd, long timeoutMs, ShizukuShell.Logger log) throws Exception {
        String esc = cmd.replace("'", "'\\''");
        return ShizukuShell.exec("/system/bin/su -c '" + esc + "'", timeoutMs, log);
    }

    private static String rootShell(String exp, String cmd, long timeoutMs, ShizukuShell.Logger log) throws Exception {
        String esc = cmd.replace("'", "'\\''");
        String sh = "printf '%s\\n' '" + esc + "' 'exit' | FIXEDFIRST=1 ZEROEUID=1 ROOTSH=1 " + exp;
        return ShizukuShell.exec(sh, timeoutMs, log);
    }

    /** Push an external profile payload (hash-verified) if present, else the bundled APK asset. */
    private static void pushPayload(Context ctx, DeviceSupport.Profile prof, String asset,
                                    String remote, boolean executable, ShizukuShell.Logger log) throws Exception {
        String local = ProfileStore.payloadPath(ctx, prof, asset);
        if (local != null) {
            if (log != null) log.log("payload " + asset + ": external profile file");
            ShizukuShell.pushFile(ctx, local, remote, executable);
        } else {
            ShizukuShell.pushAsset(ctx, asset, remote, executable);
        }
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

    private static boolean moduleLoaded() {
        try {
            String out = ShizukuShell.exec("grep -c '^kernelsu ' /proc/modules 2>/dev/null", 10000, null);
            String t = out.trim();
            return !t.isEmpty() && !t.startsWith("0");
        } catch (Throwable t) {
            return false;
        }
    }

    private static String managerUid(String pkg) throws Exception {
        String pkgs = ShizukuShell.exec("pm list packages -U | grep " + pkg, 15000, null);
        Matcher um = Pattern.compile("uid:(\\d+)").matcher(pkgs);
        return um.find() ? um.group(1) : null;
    }

    /** True when the running manager process actually owns an anon_inode:[ksu_driver] fd. */
    private static boolean managerHasDriverFd(String pkg) {
        try {
            String script = "for p in $(pidof " + pkg + "); do "
                    + "if ls -l /proc/$p/fd 2>/dev/null | grep -q 'ksu_driver'; then echo FOUND:$p; fi; done";
            String out = suRoot(script, 15000, null);
            return out.contains("FOUND:");
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean waitManagerFd(String pkg, long timeoutMs) {
        long end = System.currentTimeMillis() + timeoutMs;
        do {
            if (managerHasDriverFd(pkg)) return true;
            try { Thread.sleep(1000); } catch (InterruptedException e) { return false; }
        } while (System.currentTimeMillis() < end);
        return false;
    }

    private static void restartManager(String pkg, ShizukuShell.Logger log) throws Exception {
        // Try the package's launcher intent first; fall back to a known manager activity.
        String cmd = "monkey -p " + pkg + " -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1 "
                + "|| am start -n " + pkg + "/.ui.MainActivity >/dev/null 2>&1";
        ShizukuShell.exec("am force-stop " + pkg + "; " + cmd, 15000, null);
    }

    private static void disableKsuModules(ShizukuShell.Logger log) throws Exception {
        String cmd = "for d in /data/adb/modules/*; do [ -d \"$d\" ] && touch \"$d/disable\"; done; "
                + "ls -d /data/adb/modules/*/disable 2>/dev/null | wc -l";
        String out = suRoot(cmd, 15000, log);
        log.log("KernelSU modules disabled: " + out.trim());
    }

    /** Removes staged /data/local/tmp files and legacy debug artifacts; returns true on success. */
    public static boolean cleanupOldTmp() {
        try {
            ShizukuShell.exec("rm -f /data/local/tmp/dv_* "
                    + "/data/local/tmp/kslide /data/local/tmp/raw_dump.bin "
                    + "/data/local/tmp/child_state.txt /data/local/tmp/root_result.txt "
                    + "/data/local/tmp/trace_dump.txt /data/local/tmp/audit_x "
                    + "/data/local/tmp/boot_a.bin", 15000, null);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean runLocked(Context ctx, ShizukuShell.Logger log) throws Exception {
        DeviceSupport.Profile prof = DeviceSupport.current();
        if (!DeviceSupport.isSupported() || prof == null) {
            if (prof != null && !prof.exploitReady) {
                log.log("ERROR: profile " + prof.id + " recognized (" + prof.displayName + "), "
                        + "but the exploit/LKM port is pending — nothing was run.");
            } else {
                log.log("ERROR: unsupported device/build (" + DeviceSupport.mismatchSummary() + "). "
                        + "Profiles: " + DeviceSupport.supportedSummary() + ".");
            }
            return false;
        }
        log.log("Profile: " + prof.id + " (" + prof.kernelRelease + ")"
                + (prof.tested ? "" : " [UNTESTED]")
                + (prof.exploitReady ? "" : " [PORT PENDING]"));
        RootBackend backend = RootBackends.get(prof.backend);
        if (backend == null) {
            log.log("ERROR: no backend '" + prof.backend + "' for this profile — nothing was run.");
            return false;
        }
        log.log("Backend: " + backend.id());
        return backend.run(ctx, prof, log);
    }

    /** Entry point used by {@link VivoExpBackend} (kept here to preserve the proven flow). */
    static boolean runVivoExpBackend(Context ctx, DeviceSupport.Profile prof, ShizukuShell.Logger log) throws Exception {
        if (!ShizukuShell.isRunning()) {
            log.log("Shizuku is not running — start Shevery (wireless debugging) and try again.");
            return false;
        }
        if (!ShizukuShell.isGranted()) {
            log.log("Missing Shizuku permission — allow it in DirtyVivo.");
            return false;
        }
        boolean forceRepair = forceRepairRequested;
        forceRepairRequested = false;
        if (isAlreadyRooted() && !forceRepair) {
            log.log("KernelSU/su is already active in this boot — nothing to do.");
            return true;
        }

        SuManager.Entry mgr = SuManager.selected(ctx);
        if (mgr == null) {
            log.log("ERROR: no SU manager with libksud.so found. Install KernelSU v3.3.x or KernelSU Next v3.4.x.");
            return false;
        }
        log.log("SU manager: " + mgr.label + " (" + mgr.packageName + ")");
        boolean official = usesOfficialLkm(mgr);
        SuManager.ManagerInfo mgrInfo = SuManager.info(mgr.packageName);
        boolean supportedManager = mgrInfo != null && !mgrInfo.experimental;
        String lkmType = SuManager.lkmTypeId(mgr.packageName);
        String koAsset = ProfileAssets.koAsset(prof, official);
        log.log("LKM: " + (official ? "KernelSU official kernel module" : "KernelSU Next kernel module"));
        if (!supportedManager) {
            String kind = mgrInfo != null ? "experimental manager " : "untested SU manager ";
            log.log("WARNING: " + kind + mgr.packageName
                    + (mgrInfo != null && !mgrInfo.note.isEmpty() ? " (" + mgrInfo.note + ")" : "")
                    + " — using the KernelSU Next LKM; compatibility is not guaranteed.");
        }
        SharedPreferences sp = ctx.getSharedPreferences(AutoRunService.PREFS, Context.MODE_PRIVATE);
        boolean disableModules = sp.getBoolean(AutoRunService.PREF_DISABLE_MODULES, false);

        boolean repair = moduleLoaded() || forceRepair;
        String tag = Long.toString(System.currentTimeMillis() & 0xffffffffL, 36);
        String exp = "/data/local/tmp/dv_exp_" + tag;
        String loader = "/data/local/tmp/dv_ksl_" + tag;
        String probe = "/data/local/tmp/dv_hkd_" + tag;
        String ko = "/data/local/tmp/dv_ksu_" + tag + ".ko";
        String ksud = "/data/local/tmp/dv_ksud_" + tag;
        String setmgr = "/data/local/tmp/dv_setmgr_" + tag;
        String trig = "/data/local/tmp/dv_trig_" + tag;
        String roprot = "/data/local/tmp/dv_ro_" + tag;

        cleanupOldTmp();

        if (repair) {
            log.log("--- repair mode: kernelsu module is already loaded, skipping exploit ---");
            // su may be missing in a partial state, so repair uses one exploit root shell.
            pushPayload(ctx, prof, ProfileAssets.asset(prof, "vivo_exp"), exp, true, log);
            pushPayload(ctx, prof, "setmgr", setmgr, true, log);
            pushPayload(ctx, prof, "roprotect", roprot, true, log);
            ShizukuShell.pushFile(ctx, mgr.libPath, ksud, true);
        } else {
            log.log("--- preparing files ---");
            pushPayload(ctx, prof, ProfileAssets.asset(prof, "vivo_exp"), exp, true, log);
            pushPayload(ctx, prof, ProfileAssets.asset(prof, "ksloader"), loader, true, log);
            pushPayload(ctx, prof, ProfileAssets.asset(prof, "hkdprobe"), probe, true, log);
            pushPayload(ctx, prof, "setmgr", setmgr, true, log);
            pushPayload(ctx, prof, "trig", trig, true, log);
            pushPayload(ctx, prof, koAsset, ko, false, log);
            pushPayload(ctx, prof, "roprotect", roprot, true, log);
            ShizukuShell.pushFile(ctx, mgr.libPath, ksud, true);
        }

        String slide = null;

        if (!repair) {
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
            String pan = runtimeHex(prof.panicOnOops, slideHex);
            boolean panOk = false;
            for (int attempt = 1; attempt <= 3 && !panOk; attempt++) {
                String o = ShizukuShell.exec("FIXEDFIRST=1 POKEZERO=" + pan + " " + exp, 180000, log);
                panOk = verifiedNonZero(o, "[pz]");
                if (!panOk) log.log("WARNING: panic_on_oops write not verified, retrying (" + attempt + "/3)");
            }
            if (!panOk) log.log("WARNING: could not verify panic_on_oops=0 (continuing)");

            log.log("--- step 2: disabling vr.ko tracepoint probes ---");
            boolean ok2 = false;
            for (int attempt = 1; attempt <= 4 && !ok2; attempt++) {
                String o2 = ShizukuShell.exec("FIXEDFIRST=1 SCAN=1 SCAND=" + prof.vrScanDeltaHex + " " + exp, 180000, log);
                ok2 = verifiedNonZero(o2, "[scan]");
                if (!ok2) log.log("WARNING: vr.ko write not verified (verified=0), retrying (" + attempt + "/4)");
            }
            if (!ok2) {
                log.log("ERROR: failed to disable vr.ko sys_exit probe.");
                return false;
            }

            RootShellSession rootSession = null;
            try {
                // One exploit run gives us a persistent uid-0 shell for step 3 (hkdprobe)
                // and step 5 (ksloader). Retrying hkdprobe no longer re-runs the exploit.
                for (int attempt = 1; attempt <= 2 && rootSession == null; attempt++) {
                    try {
                        RootShellSession s = RootShellSession.start(exp);
                        RootShellSession.Result ready = s.run(
                                "test \"$(id -u)\" = 0 && echo ROOT_OK || echo ROOT_FAIL", 180000, log);
                        if (ready.output.contains("ROOT_OK")) {
                            rootSession = s;
                            log.log("Root shell ready (single exploit).");
                        } else {
                            log.log("WARNING: root shell failed (attempt " + attempt + "/2), retrying");
                            s.close();
                        }
                    } catch (Throwable t) {
                        log.log("WARNING: root shell failed (attempt " + attempt + "/2): " + t);
                    }
                }
                if (rootSession == null) {
                    log.log("ERROR: failed to obtain persistent root shell.");
                    return false;
                }

                log.log("--- step 3: finding hooks_defend hooks (kprobe read) ---");
                String probeOut = "";
                Matcher nm = null;
                for (int attempt = 1; attempt <= 3; attempt++) {
                    try {
                        probeOut = rootSession.run(
                                "KPROFILE=" + prof.id + " KSSLIDE=" + slideHex + " TRIG=" + trig
                                        + " " + probe + " neut", 90000, log).output;
                    } catch (Throwable t) {
                        log.log("WARNING: hkdprobe command failed: " + t);
                        break;
                    }
                    nm = Pattern.compile("NEUT=([0-9a-fA-F,]+)").matcher(probeOut);
                    if (nm.find()) break;
                    log.log("WARNING: hkdprobe neut failed (" + attempt + "/3), retrying");
                    try { Thread.sleep(300); } catch (InterruptedException ignored) {}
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
                if (remaining.size() != 11) {
                    log.log("ERROR: unexpected hooks_defend layout: got " + remaining.size()
                            + " targets, expected 11. Refusing to write (wrong kernel or modified hook).");
                    return false;
                }

                log.log("--- step 4: neutralizing hooks_defend + preparing module ---");
                for (int round = 0; round < 4 && !remaining.isEmpty(); round++) {
                    String joint = String.join(",", remaining);
                    String out = ShizukuShell.exec(
                            "FIXEDFIRST=1 PZ_ABORT=3 POKEZERO=" + joint + " " + exp, 240000, log);
                    java.util.Set<String> verified = new java.util.HashSet<>();
                    Matcher pm = Pattern.compile("\\[pz\\] tgt=(0x[0-9a-fA-F]+) verified=([1-9]\\d*)").matcher(out);
                    while (pm.find()) verified.add(pm.group(1).toLowerCase(java.util.Locale.US));
                    List<String> failed = new ArrayList<>();
                    for (String t : remaining) {
                        if (!verified.contains(t.toLowerCase(java.util.Locale.US))) failed.add(t);
                    }
                    remaining = failed;
                    if (!remaining.isEmpty()) log.log("retrying write for " + remaining.size() + " addresses…");
                }
                if (!remaining.isEmpty()) {
                    log.log("ERROR: " + remaining.size() + " hooks_defend writes were not confirmed. Aborting before module load.");
                    return false;
                }

                log.log("--- step 5: loading KernelSU (" + koAsset + ") ---");
                String loadOut;
                try {
                    loadOut = rootSession.run(
                            "KSU_LKM=" + lkmType + " KPROFILE=" + prof.id + " VERMAGIC=" + prof.kernelRelease
                                    + " KSSLIDE=" + slideHex + " " + loader + " " + ko + " allow_shell=1",
                            120000, log).output;
                } catch (Throwable t) {
                    log.log("ERROR: ksloader command failed: " + t);
                    return false;
                }
                if (!loadOut.contains("init_module=0")) {
                    log.log("ERROR: init_module failed.");
                    return false;
                }
                log.log("KernelSU module loaded.");
            } finally {
                if (rootSession != null) rootSession.close();
            }

            log.log("--- step 6: Permissive again (for ksud late-load) ---");
            boolean ok6 = false;
            try {
                // With the module already loaded, real root (su) can simply set enforce=0;
                // no second exploit run is needed. Keep the old SCAN fallback just in case.
                suRoot("echo 0 > /sys/fs/selinux/enforce", 15000, log);
                String svc6 = ShizukuShell.exec("service list 2>/dev/null | head -1", 15000, null);
                String enf6 = ShizukuShell.exec("getenforce", 10000, null).trim();
                if ("Permissive".equals(enf6) && !svc6.contains("Found 0 services")) {
                    ok6 = true;
                    log.log("SELinux Permissive via KernelSU su.");
                }
            } catch (Throwable t) {
                log.log("WARNING: su setenforce failed, falling back to exploit: " + t);
            }
            for (int attempt = 1; attempt <= 4 && !ok6; attempt++) {
                String out6 = ShizukuShell.exec("FIXEDFIRST=1 SCAN=1 SCAND=0 FIXINIT=1 " + exp, 180000, log);
                Matcher m6 = Pattern.compile("slide=(0x[0-9a-fA-F]+)").matcher(out6);
                if (m6.find()) slide = m6.group(1);
                boolean fixOk6 = verifiedNonZero(out6, "fixinit");
                String svc6 = ShizukuShell.exec("service list 2>/dev/null | head -1", 15000, null);
                if (svc6.contains("Found 0 services") || !fixOk6) {
                    log.log("WARNING: step 6 not verified (fixinit=" + fixOk6 + ", services: " + svc6.trim()
                            + "), retrying (" + attempt + "/4)");
                } else {
                    ok6 = true;
                }
            }
            if (!ok6) {
                log.log("ERROR: failed to restore selinux initialized in step 6.");
                return false;
            }
        }

        String uid = managerUid(mgr.packageName);
        if (uid == null) {
            log.log("ERROR: SU manager " + mgr.packageName + " is not installed.");
            return false;
        }

        if (repair) {
            log.log("--- repair step: Permissive + RO protection + ksud late-load + setmgr (single root shell) ---");
            StringBuilder sb = new StringBuilder();
            sb.append("echo 0 > /sys/fs/selinux/enforce; ");
            sb.append(roprot).append("; ");
            if (disableModules) {
                sb.append("for d in /data/adb/modules/*; do [ -d \"$d\" ] && touch \"$d/disable\"; done; ");
            }
            sb.append(ksud).append(" late-load --package-name ").append(mgr.packageName).append("; ");
            if (!official) sb.append(setmgr).append(" ").append(uid).append("; ");
            sb.append("echo __REPAIR_DONE__");
            String outR;
            if (isAlreadyRooted()) {
                outR = suRoot(sb.toString(), 120000, log);
            } else {
                outR = rootShell(exp, sb.toString(), 180000, log);
            }
            log.log("repair script output: " + outR.trim());
        } else {
            log.log("--- step 7: ksud late-load (KernelSU setup) ---");
            try {
                String roOut = suRoot(roprot, 15000, log);
                log.log("RO protection: " + roOut.trim());
            } catch (Throwable t) {
                log.log("WARNING: RO protection failed: " + t);
            }
            if (disableModules) {
                disableKsuModules(log);
            }
            String out7 = suRoot(ksud + " late-load --package-name " + mgr.packageName, 90000, log);
            log.log("ksud late-load output: " + out7.trim());
        }
        Thread.sleep(3000);

        log.log("--- step 8: SU manager (" + mgr.packageName + ") ---");
        if (!repair) {
            if (official) {
                log.log("Official KernelSU crowns its manager automatically (throne tracker); skipping setmgr.");
            } else {
                String out8 = suRoot(setmgr + " " + uid, 30000, log);
                log.log("setmgr output: " + out8.trim());
            }
        }
        restartManager(mgr.packageName, log);
        boolean fdOk = waitManagerFd(mgr.packageName, 12000);
        if (!fdOk) {
            // One more restart in case the manager was launched before setmgr took effect.
            restartManager(mgr.packageName, log);
            fdOk = waitManagerFd(mgr.packageName, 12000);
        }
        if (fdOk) {
            log.log("SU manager got driver fd (uid " + uid + ").");
        } else {
            log.log("WARNING: SU manager did not get ksu_driver fd; apps may not be able to request root.");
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
        log.log("getenforce = " + enf + " ; su: " + (rootOk ? "OK" : "NO") + " ; manager fd: " + (fdOk ? "OK" : "NO"));
        if (rootOk && fdOk) {
            log.log("DONE: KernelSU + su active (until reboot).");
            return true;
        }
        if (!rootOk) {
            log.log("ERROR: su does not work.");
        } else {
            log.log("ERROR: shell root works but SU manager did not receive the driver fd.");
        }
        return false;
    }
}
