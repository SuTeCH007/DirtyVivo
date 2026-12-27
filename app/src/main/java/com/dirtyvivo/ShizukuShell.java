package com.dirtyvivo;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import moe.shizuku.server.IRemoteProcess;
import moe.shizuku.server.IShizukuService;
import rikka.shizuku.Shizuku;

/** Thin wrapper around Shizuku shell processes (runs as shell uid 2000). */
public final class ShizukuShell {
    public interface Logger { void log(String s); }

    private ShizukuShell() {}

    public static boolean isRunning() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isGranted() {
        try {
            return isRunning()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    private static final String[] HELPER_PACKAGES = {
            "com.hamondev.shevery", "moe.shizuku.privileged.api"
    };

    /** First installed compatible Shizuku/Shevery helper package, or null. */
    public static String helperPackage(Context ctx) {
        try {
            PackageManager pm = ctx.getPackageManager();
            for (String pkg : HELPER_PACKAGES) {
                try {
                    if (pm.getLaunchIntentForPackage(pkg) != null) return pkg;
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    /** Human-readable label of the installed helper app (e.g. "Shevery" / "Shizuku"). */
    public static String helperAppLabel(Context ctx) {
        String pkg = helperPackage(ctx);
        if (pkg == null) return "Shizuku";
        try {
            PackageManager pm = ctx.getPackageManager();
            CharSequence label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0));
            if (label != null && label.length() > 0) return label.toString();
        } catch (Throwable ignored) {
        }
        return pkg;
    }

    /** Launch the detected Shizuku/Shevery helper app, or Developer options as fallback. */
    public static Intent helperLaunchIntent(Context ctx) {
        try {
            PackageManager pm = ctx.getPackageManager();
            String pkg = helperPackage(ctx);
            if (pkg != null) {
                Intent i = pm.getLaunchIntentForPackage(pkg);
                if (i != null) return i;
            }
        } catch (Throwable ignored) {
        }
        return new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
    }

    public static Intent developerSettingsIntent() {
        return new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
    }

    private static IShizukuService service() throws Exception {
        IBinder b = Shizuku.getBinder();
        if (b == null) throw new IOException("Shizuku is not running (binder is null)");
        return IShizukuService.Stub.asInterface(b);
    }

    /** Runs a command via Shizuku (uid 2000), returns output (stderr merged). */
    public static String exec(String command, long timeoutMs, Logger log) throws Exception {
        IShizukuService s = service();
        IRemoteProcess proc = s.newProcess(
                new String[]{"/system/bin/sh", "-c", "exec 2>&1\n" + command}, null, null);
        try {
            proc.getOutputStream().close();
        } catch (Throwable ignored) {
        }

        final ByteArrayOutputStream bo = new ByteArrayOutputStream();
        Thread t = new Thread(() -> {
            try (InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(proc.getInputStream())) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            } catch (Throwable ignored) {
            }
        });
        t.setDaemon(true);
        t.start();
        try {
            t.join(timeoutMs);
        } catch (InterruptedException ignored) {
        }
        if (t.isAlive()) {
            try {
                proc.destroy();
            } catch (Throwable ignored) {
            }
            throw new IOException("timeout: " + command);
        }
        int rc = proc.waitFor();
        String out = new String(bo.toByteArray(), "UTF-8");
        if (log != null) {
            String shown = out.length() > 4000 ? out.substring(out.length() - 4000) : out;
            log.log("$ " + command + "\n" + shown.trim() + (rc != 0 ? "\n[exit " + rc + "]" : ""));
        }
        return out;
    }

    /** Pushes a local file (e.g. libksud.so from the selected manager) to /data/local/tmp via Shizuku. */
    public static void pushFile(Context ctx, String localPath, String remote, boolean executable) throws Exception {
        byte[] data;
        try (InputStream in = new FileInputStream(localPath)) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            data = bo.toByteArray();
        }
        pushBytes(ctx, data, remote, executable);
    }

    /** Pushes an asset to /data/local/tmp via Shizuku (cat > file). */
    public static void pushAsset(Context ctx, String asset, String remote, boolean executable) throws Exception {
        byte[] data;
        try (InputStream in = ctx.getAssets().open(asset)) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            data = bo.toByteArray();
        }
        pushBytes(ctx, data, remote, executable);
    }

    private static void pushBytes(Context ctx, byte[] data, String remote, boolean executable) throws Exception {
        IShizukuService s = service();
        String cmd = "cat > " + remote
                + (executable ? " && chmod 755 " + remote : " && chmod 644 " + remote)
                + " && ls -la " + remote;
        IRemoteProcess proc = s.newProcess(new String[]{"/system/bin/sh", "-c", cmd}, null, null);

        OutputStream os = new ParcelFileDescriptor.AutoCloseOutputStream(proc.getOutputStream());
        os.write(data);
        os.flush();
        os.close();

        final ByteArrayOutputStream bo = new ByteArrayOutputStream();
        Thread t = new Thread(() -> {
            try (InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(proc.getInputStream())) {
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            } catch (Throwable ignored) {
            }
        });
        t.setDaemon(true);
        t.start();
        int rc = proc.waitFor();
        try {
            t.join(3000);
        } catch (InterruptedException ignored) {
        }
        if (rc != 0) {
            throw new IOException("push " + remote + " failed: exit=" + rc + " "
                    + new String(bo.toByteArray(), "UTF-8").trim());
        }
    }
}
