package com.dirtyvivo;

import android.content.Context;
import android.os.Build;
import android.system.Os;
import android.system.OsConstants;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Read-only preflight gates checked before any exploit run (and for diagnostics). */
public final class Preflight {
    public enum State { OK, FAIL, SKIP }

    public static final class Gate {
        public final String id;
        public final State state;
        public final String detail;
        Gate(String id, State state, String detail) {
            this.id = id; this.state = state; this.detail = detail == null ? "" : detail;
        }
    }

    public static final class Result {
        public final boolean ok;
        public final List<Gate> gates;
        Result(List<Gate> gates) {
            this.gates = gates;
            boolean all = true;
            for (Gate g : gates) if (g.state == State.FAIL) all = false;
            this.ok = all;
        }
        public String toText() {
            StringBuilder sb = new StringBuilder();
            for (Gate g : gates) {
                sb.append(g.state == State.OK ? "[ OK ] " : (g.state == State.FAIL ? "[FAIL] " : "[SKIP] "))
                        .append(g.id).append(": ").append(g.detail).append('\n');
            }
            return sb.toString().trim();
        }
    }

    private static final String[] SYMBOLS = {
            "wacom_remove_shared_data", "__tracepoint_sys_exit", "selinux_state",
            "kprobe_table", "prepare_creds", "input_allocate_device"
    };

    private Preflight() {}


    private static String sh(String cmd) {
        try {
            return ShizukuShell.exec(cmd, 15000, null);
        } catch (Throwable t) {
            return null;
        }
    }

    public static Result check(Context ctx, DeviceSupport.Profile prof) {
        List<Gate> gates = new ArrayList<>();
        String model = Build.MODEL;
        String build = Build.DISPLAY;
        String kernel = DeviceSupport.kernelRelease();

        gates.add(new Gate("profile_ready",
                prof != null && prof.exploitReady ? State.OK : State.FAIL,
                prof == null ? "no profile matches this model/build/kernel"
                        : (prof.exploitReady ? "profile " + prof.id + " is runnable"
                        : "profile " + prof.id + " is " + (prof.tested ? "not supported" : "port pending/blocked"))));
        gates.add(new Gate("backend",
                prof != null && RootBackends.supports(prof.backend) ? State.OK : State.FAIL,
                prof == null ? "no profile" : "backend=" + prof.backend
                        + (RootBackends.supports(prof.backend) ? "" : " (not registered)")));
        gates.add(new Gate("model", ProfileMatch.modelMatches(prof == null ? null : prof.models, model) ? State.OK : State.FAIL,
                "device=" + model + (prof == null ? "" : " profile=" + Arrays.toString(prof.models))));
        boolean buildOk = false;
        if (prof != null) {
            for (String b : prof.builds) if (ProfileMatch.buildMatches(build, b)) buildOk = true;
        }
        gates.add(new Gate("build", buildOk ? State.OK : State.FAIL,
                "build=" + build + (prof == null ? "" : " profile=" + Arrays.toString(prof.builds))));
        boolean kernelOk = prof != null && prof.kernelRelease.equals(kernel);
        gates.add(new Gate("kernel", kernelOk ? State.OK : State.FAIL,
                "kernel=" + kernel + (prof == null ? "" : " profile=" + prof.kernelRelease)));

        // Page size (no shell needed).
        try {
            long page = Os.sysconf(OsConstants._SC_PAGESIZE);
            gates.add(new Gate("page_size", page == 4096 ? State.OK : State.FAIL,
                    "page_size=" + page + (page == 4096 ? "" : " (expected 4096)")));
        } catch (Throwable t) {
            gates.add(new Gate("page_size", State.SKIP, "could not read page size: " + t));
        }

        boolean shRun = ShizukuShell.isRunning();
        boolean shGranted = ShizukuShell.isGranted();
        gates.add(new Gate("shizuku",
                shRun && shGranted ? State.OK : State.FAIL,
                "running=" + shRun + " granted=" + shGranted));

        if (!shRun || !shGranted) {
            for (String id : new String[]{"shell_uhid", "tracefs", "selinux", "symbols", "manager", "payloads"}) {
                gates.add(new Gate(id, State.SKIP, "requires Shizuku shell"));
            }
            return new Result(gates);
        }

        // Shell identity + /dev/uhid.
        String idOut = sh("id");
        boolean shellOk = idOut != null && idOut.contains("uid=2000");
        boolean uhidGroup = idOut != null && (idOut.contains("(uhid)") || idOut.contains("3011(uhid)"));
        String uhidTest = sh("dd if=/dev/uhid of=/dev/null bs=1 count=0 >/dev/null 2>&1; echo UHID_RC=$?");
        boolean uhidOpen = uhidTest != null && uhidTest.contains("UHID_RC=0");
        String idDetail = idOut == null ? "id failed" : idOut.trim();
        gates.add(new Gate("shell_uhid", (shellOk && uhidGroup && uhidOpen) ? State.OK : State.FAIL,
                "shell_ok=" + shellOk + " uhid_group=" + uhidGroup + " uhid_open=" + uhidOpen
                        + " | " + idDetail));

        // tracefs raw pipe must be openable by shell.
        String traceCmd = "ok=0; for f in /sys/kernel/tracing/per_cpu/cpu0/trace_pipe_raw "
                + "/sys/kernel/debug/tracing/per_cpu/cpu0/trace_pipe_raw; do "
                + "if [ -e \"$f\" ]; then dd if=\"$f\" of=/dev/null bs=1 count=0 >/dev/null 2>&1 && ok=1; fi; done; echo TRACE_RC=$ok";
        String traceOut = sh(traceCmd);
        boolean traceOk = traceOut != null && traceOut.contains("TRACE_RC=1");
        gates.add(new Gate("tracefs", traceOk ? State.OK : State.FAIL,
                traceOk ? "per_cpu/cpu0/trace_pipe_raw is openable by shell"
                        : "trace_pipe_raw is not openable (detail: " + oneLine(traceOut) + ")"));

        // SELinux is informational.
        String enf = sh("getenforce");
        gates.add(new Gate("selinux", (enf != null && !enf.trim().isEmpty()) ? State.OK : State.SKIP,
                enf == null ? "getenforce failed" : enf.trim()));

        // Kernel symbols (skip if shell cannot read kallsyms).
        String symCmd = "if [ -r /proc/kallsyms ]; then "
                + "grep -E ' (wacom_remove_shared_data|__tracepoint_sys_exit|selinux_state|kprobe_table|prepare_creds|input_allocate_device)$' "
                + "/proc/kallsyms 2>/dev/null | awk '{print $3}'; else echo __UNREADABLE__; fi";
        String symOut = sh(symCmd);
        if (symOut == null) {
            gates.add(new Gate("symbols", State.SKIP, "could not run symbol check"));
        } else if (symOut.contains("__UNREADABLE__")) {
            gates.add(new Gate("symbols", State.SKIP, "/proc/kallsyms is not readable by shell"));
        } else {
            Set<String> found = new HashSet<>();
            for (String ln : symOut.split("\\n")) {
                String s = ln.trim();
                if (!s.isEmpty()) found.add(s);
            }
            List<String> missing = new ArrayList<>();
            for (String s : SYMBOLS) if (!found.contains(s)) missing.add(s);
            gates.add(new Gate("symbols", missing.isEmpty() ? State.OK : State.FAIL,
                    missing.isEmpty() ? "all " + SYMBOLS.length + " key symbols present"
                            : "missing: " + missing));
        }

        // SU manager present.
        SuManager.Entry mgr = SuManager.selected(ctx);
        if (mgr == null) {
            gates.add(new Gate("manager", State.FAIL, "no SU manager with libksud.so found"));
        } else {
            boolean libOk = false;
            try {
                java.io.File f = new java.io.File(mgr.libPath);
                libOk = f.isFile() && f.canRead();
            } catch (Throwable ignored) {}
            SuManager.ManagerInfo mi = SuManager.info(mgr.packageName);
            String mgrState = mi == null ? "untested" : (mi.experimental ? "experimental" : "supported");
            gates.add(new Gate("manager", libOk ? State.OK : State.FAIL,
                    mgr.label + " (" + mgr.packageName + ") libksud=" + libOk + " " + mgrState));
        }

        // Payloads: external hashes if present, otherwise bundled APK assets.
        try {
            List<String> missing = new ArrayList<>();
            if (prof == null) {
                missing.add("no profile");
            } else if (!prof.payloads.isEmpty()) {
                missing.addAll(ProfileStore.describePayloadProblems(ctx, prof));
            } else {
                for (String asset : ProfileStore.REQUIRED_ASSETS) {
                    try (InputStream ignored = ctx.getAssets().open(asset)) {
                        // asset exists
                    } catch (Throwable t) {
                        missing.add(asset);
                    }
                }
            }
            gates.add(new Gate("payloads", missing.isEmpty() ? State.OK : State.FAIL,
                    missing.isEmpty()
                            ? (prof != null && !prof.payloads.isEmpty()
                                ? "external payloads verified (" + prof.payloads.size() + " files)"
                                : "bundled APK assets present")
                            : "missing/invalid: " + missing));
        } catch (Throwable t) {
            gates.add(new Gate("payloads", State.FAIL, "payload check failed: " + t));
        }

        return new Result(gates);
    }

    private static String oneLine(String s) {
        if (s == null) return "null";
        String t = s.replace('\n', ' ').trim();
        return t.length() > 160 ? t.substring(t.length() - 160) : t;
    }
}
