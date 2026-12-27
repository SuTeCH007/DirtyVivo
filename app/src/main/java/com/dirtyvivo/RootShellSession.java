package com.dirtyvivo;

import android.os.IBinder;
import android.os.ParcelFileDescriptor;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import moe.shizuku.server.IRemoteProcess;
import moe.shizuku.server.IShizukuService;
import rikka.shizuku.Shizuku;

/**
 * Interactive uid-0 shell created by ONE CVE-2026-99491 exploit run.
 * Keeps the root shell alive across multiple commands (hkdprobe + ksloader)
 * instead of re-running the whole exploit for every root command.
 */
final class RootShellSession {
    static final class Result {
        final String output;
        final int exitCode;

        Result(String output, int exitCode) {
            this.output = output;
            this.exitCode = exitCode;
        }
    }

    private final IRemoteProcess proc;
    private final OutputStream stdin;
    private final StringBuilder buffer = new StringBuilder();
    private final Object lock = new Object();
    private boolean eof = false;
    private boolean closed = false;

    static RootShellSession start(String exp) throws Exception {
        IBinder b = Shizuku.getBinder();
        if (b == null) throw new IOException("Shizuku is not running (binder is null)");
        IShizukuService s = IShizukuService.Stub.asInterface(b);
        String script = "exec 2>&1\nFIXEDFIRST=1 ZEROEUID=1 ROOTSH=1 ROOTSH_HOLD=1 " + exp;
        IRemoteProcess p = s.newProcess(new String[]{"/system/bin/sh", "-c", script}, null, null);
        return new RootShellSession(p);
    }

    private RootShellSession(IRemoteProcess proc) throws Exception {
        this.proc = proc;
        this.stdin = new ParcelFileDescriptor.AutoCloseOutputStream(proc.getOutputStream());
        final InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(proc.getInputStream());
        Thread reader = new Thread(() -> {
            byte[] buf = new byte[4096];
            try {
                int n;
                while ((n = in.read(buf)) > 0) {
                    String chunk = new String(buf, 0, n, StandardCharsets.UTF_8);
                    synchronized (lock) {
                        buffer.append(chunk);
                        lock.notifyAll();
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                synchronized (lock) {
                    eof = true;
                    lock.notifyAll();
                }
                try { in.close(); } catch (Throwable ignored) {}
            }
        }, "root-shell-reader");
        reader.setDaemon(true);
        reader.start();
    }

    /** Runs one shell command and waits for the exact end marker emitted by `echo`. */
    Result run(String cmd, long timeoutMs, ShizukuShell.Logger log) throws Exception {
        String marker = "__DV_" + Long.toHexString(System.nanoTime()) + "__";
        final int start;
        synchronized (lock) {
            if (eof || closed) throw new IOException("root shell is closed");
            start = buffer.length();
        }
        try {
            stdin.write((cmd + "\necho " + marker + ":$?\n").getBytes(StandardCharsets.UTF_8));
            stdin.flush();
        } catch (IOException e) {
            throw new IOException("root shell write failed: " + e, e);
        }
        String tail;
        long deadline = System.currentTimeMillis() + timeoutMs;
        // Interactive sh prints prompts such as "V2413:/ # " without a newline, so the
        // marker is not guaranteed to be at the start of a line. Match it anywhere.
        Pattern markerRe = Pattern.compile(Pattern.quote(marker) + ":(\\d+)\\r?(?:\\n|$)");
        int exitCode;
        synchronized (lock) {
            while (true) {
                tail = buffer.substring(start);
                Matcher m = markerRe.matcher(tail);
                if (m.find()) {
                    exitCode = Integer.parseInt(m.group(1));
                    tail = tail.substring(0, m.start());
                    break;
                }
                if (eof) {
                    throw new IOException("root shell closed before command finished: "
                            + (tail.length() > 600 ? tail.substring(tail.length() - 600) : tail).trim());
                }
                long remaining = deadline - System.currentTimeMillis();
                if (remaining <= 0) {
                    throw new IOException("root shell command timeout: " + cmd);
                }
                try {
                    lock.wait(Math.min(remaining, 500));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException("root shell command interrupted: " + cmd);
                }
            }
        }
        if (log != null) {
            String shown = tail.length() > 4000 ? tail.substring(tail.length() - 4000) : tail;
            log.log("$ " + cmd + "\n" + shown.trim()
                    + (exitCode != 0 ? "\n[exit " + exitCode + "]" : ""));
        }
        return new Result(tail, exitCode);
    }

    void close() {
        synchronized (lock) {
            if (closed) return;
            closed = true;
        }
        try {
            stdin.write("exit\n".getBytes(StandardCharsets.UTF_8));
            stdin.flush();
        } catch (Throwable ignored) {
        }
        try { stdin.close(); } catch (Throwable ignored) {}
        try { proc.destroy(); } catch (Throwable ignored) {}
    }
}
