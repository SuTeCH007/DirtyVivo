package com.dirtyvivo;

import android.content.Context;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Bundled + external/imported device profiles.
 *
 * <p>External profiles are JSON (schema 1) and must reference payload files by
 * asset name with an expected SHA-256. Payload files live in
 * {@code filesDir/profiles/<profileId>/<asset>} (feed downloads) or
 * {@code getExternalFilesDir(null)/profiles/<profileId>/<asset>} (manual/debug
 * imports, e.g. {@code adb push} to Android/data/com.dirtyvivo/files/profiles/...}).</p>
 */
public final class ProfileStore {
    public static final String SCHEMA_VERSION = "1";
    public static final String DEFAULT_FEED_BASE =
            "https://github.com/SuTeCH007/DirtyVivo/releases/latest/download/";
    public static final String[] REQUIRED_ASSETS = {
            "vivo_exp", "hkdprobe", "ksloader", "setmgr", "roprotect", "trig",
            "kernelsu.ko", "kernelsu_official.ko"
    };
    private static final Set<String> REQUIRED_SET = new HashSet<>();
    static {
        REQUIRED_SET.addAll(Arrays.asList(REQUIRED_ASSETS));
        REQUIRED_SET.addAll(Arrays.asList(ProfileAssets.X300));
        REQUIRED_SET.addAll(Arrays.asList(ProfileAssets.X500));
    }
    private static final long MAX_MANIFEST_BYTES = 2L * 1024 * 1024;
    private static final long MAX_PAYLOAD_BYTES = 32L * 1024 * 1024;

    private static boolean initialized = false;

    private ProfileStore() {}

    public static final class UpdateResult {
        public final int count;
        public final String note;
        UpdateResult(int count, String note) { this.count = count; this.note = note == null ? "" : note; }
    }

    private static File profilesDir(Context ctx) {
        File d = new File(ctx.getFilesDir(), "profiles");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private static File manifestFile(Context ctx) {
        return new File(profilesDir(ctx), "manifest.json");
    }

    private static File payloadInternal(Context ctx, String profileId, String asset) {
        return new File(new File(profilesDir(ctx), profileId), asset);
    }

    private static File payloadExternal(Context ctx, String profileId, String asset) {
        File base = ctx.getExternalFilesDir(null);
        if (base == null) return null;
        return new File(new File(new File(base, "profiles"), profileId), asset);
    }

    /** Loads persisted external/imported profiles and applies the merged table to DeviceSupport. */
    public static synchronized void init(Context ctx) {
        initialized = true;
        applyMerged(ctx, readSavedProfiles(ctx));
    }

    private static void ensureInit(Context ctx) {
        if (!initialized) init(ctx);
    }

    private static List<DeviceSupport.Profile> readSavedProfiles(Context ctx) {
        File f = manifestFile(ctx);
        if (!f.isFile()) return new ArrayList<>();
        try {
            String text = new String(readAll(f, MAX_MANIFEST_BYTES), StandardCharsets.UTF_8);
            return parseManifest(text);
        } catch (Throwable t) {
            return new ArrayList<>();
        }
    }

    private static void applyMerged(Context ctx, List<DeviceSupport.Profile> external) {
        Map<String, DeviceSupport.Profile> merged = new LinkedHashMap<>();
        Map<String, DeviceSupport.Profile> bundled = new LinkedHashMap<>();
        for (DeviceSupport.Profile p : DeviceSupport.bundledProfiles()) {
            bundled.put(p.id, p);
            merged.put(p.id, p);
        }
        for (DeviceSupport.Profile p : external) {
            // A stale metadata-only feed/saved profile must not downgrade a bundled runnable profile.
            DeviceSupport.Profile bundledSame = bundled.get(p.id);
            if (bundledSame != null && bundledSame.exploitReady && !p.exploitReady) continue;
            List<String> problems = payloadProblems(ctx, p);
            DeviceSupport.Profile effective = p;
            if (!problems.isEmpty()) {
                // Never replace a working bundled profile with a broken external override.
                if (bundled.containsKey(p.id)) continue;
                String note = appendNote(p.note, "payload problem: " + problems.get(0));
                effective = new DeviceSupport.Profile(p.id, p.displayName, p.models, p.kernelRelease,
                        p.builds, p.panicOnOops, p.vrScanDeltaHex, false, false, note,
                        p.backend, p.payloads);
            }
            merged.put(effective.id, effective);
        }
        DeviceSupport.setProfiles(merged.values().toArray(new DeviceSupport.Profile[0]));
    }

    private static String appendNote(String note, String extra) {
        if (note == null || note.isEmpty()) return extra;
        return note + "; " + extra;
    }

    /** Returns null when the profile's payloads are all present and verified, or the problem list. */
    private static List<String> payloadProblems(Context ctx, DeviceSupport.Profile p) {
        List<String> problems = new ArrayList<>();
        if (!RootBackends.supports(p.backend)) {
            problems.add("unsupported backend " + p.backend);
        }
        if (p.payloads.isEmpty()) {
            // Metadata-only profile: allowed as a pending/override shell, but cannot run without payloads
            // unless it is a bundled profile id (which already ships its payloads in APK assets).
            boolean bundledId = false;
            for (DeviceSupport.Profile b : DeviceSupport.bundledProfiles()) {
                if (b.id.equals(p.id)) { bundledId = true; break; }
            }
            if (!bundledId && p.exploitReady) problems.add("no payload hashes supplied");
            return problems;
        }
        for (String asset : ProfileAssets.required(p)) {
            String expected = p.payloads.get(asset);
            if (expected == null || expected.isEmpty()) {
                problems.add("missing hash for " + asset);
                continue;
            }
            File f = payloadInternal(ctx, p.id, asset);
            if (!f.isFile()) f = payloadExternal(ctx, p.id, asset);
            if (f == null || !f.isFile()) {
                problems.add("missing file " + asset);
                continue;
            }
            try {
                String actual = sha256(f);
                if (!expected.equalsIgnoreCase(actual)) {
                    problems.add("hash mismatch " + asset);
                }
            } catch (Throwable t) {
                problems.add("unreadable " + asset);
            }
        }
        return problems;
    }

    /** True when the profile can execute (ready + all payload files/hashes valid). */
    public static boolean isRunnable(Context ctx, DeviceSupport.Profile p) {
        ensureInit(ctx);
        if (p == null || !p.exploitReady) return false;
        return payloadProblems(ctx, p).isEmpty();
    }

    public static List<String> describePayloadProblems(Context ctx, DeviceSupport.Profile p) {
        if (p == null) return Arrays.asList("no profile");
        return payloadProblems(ctx, p);
    }

    /** Resolved path for an external payload override, or null to fall back to bundled APK asset. */
    public static String payloadPath(Context ctx, DeviceSupport.Profile p, String asset) {
        if (p == null || p.payloads.isEmpty()) return null;
        if (!p.payloads.containsKey(asset)) return null;
        File f = payloadInternal(ctx, p.id, asset);
        if (!f.isFile()) f = payloadExternal(ctx, p.id, asset);
        return (f != null && f.isFile()) ? f.getAbsolutePath() : null;
    }

    public static void logProfilePayloadState(Context ctx, DeviceSupport.Profile p, ShizukuShell.Logger log) {
        if (log == null || p == null) return;
        if (p.payloads.isEmpty()) {
            log.log("profile " + p.id + ": no external payload overrides (bundled APK assets)");
        } else {
            log.log("profile " + p.id + ": external payloads verified ("
                    + p.payloads.size() + " files)");
        }
    }

    // ------------------------------------------------------------------
    // Feed update + local import
    // ------------------------------------------------------------------

    public static UpdateResult updateFromFeed(Context ctx, String baseUrl) throws Exception {
        String base = (baseUrl == null || baseUrl.trim().isEmpty()) ? DEFAULT_FEED_BASE : baseUrl.trim();
        if (!base.endsWith("/")) base += "/";
        String text = new String(httpGetBytes(base + "profiles-v1.json", MAX_MANIFEST_BYTES),
                StandardCharsets.UTF_8);
        List<DeviceSupport.Profile> parsed = parseManifest(text);
        if (parsed.isEmpty()) throw new IOException("manifest contains no profiles");
        List<DeviceSupport.Profile> saved = readSavedProfiles(ctx);
        Map<String, DeviceSupport.Profile> merged = new LinkedHashMap<>();
        for (DeviceSupport.Profile p : saved) merged.put(p.id, p);

        for (DeviceSupport.Profile p : parsed) {
            if (!p.payloads.isEmpty()) {
                File dir = new File(profilesDir(ctx), p.id);
                if (!dir.exists() && !dir.mkdirs()) throw new IOException("cannot create " + dir);
                for (Map.Entry<String, String> e : p.payloads.entrySet()) {
                    String asset = e.getKey();
                    if (!REQUIRED_SET.contains(asset)) {
                        throw new IOException("unknown payload asset in manifest: " + asset);
                    }
                    File tmp = new File(dir, asset + ".tmp");
                    String actual = httpDownload(base + asset, tmp, MAX_PAYLOAD_BYTES);
                    if (!e.getValue().equalsIgnoreCase(actual)) {
                        tmp.delete();
                        throw new IOException("hash mismatch for " + asset);
                    }
                    File dst = new File(dir, asset);
                    if (dst.exists()) dst.delete();
                    if (!tmp.renameTo(dst)) {
                        copyFile(tmp, dst);
                        tmp.delete();
                    }
                }
            }
            merged.put(p.id, p);
        }
        List<DeviceSupport.Profile> all = new ArrayList<>(merged.values());
        saveManifest(ctx, all);
        applyMerged(ctx, all);
        return new UpdateResult(parsed.size(), "");
    }

    public static UpdateResult importFromText(Context ctx, String text) throws Exception {
        List<DeviceSupport.Profile> parsed = parseManifest(text);
        if (parsed.isEmpty()) throw new IOException("manifest contains no profiles");
        List<DeviceSupport.Profile> saved = readSavedProfiles(ctx);
        Map<String, DeviceSupport.Profile> merged = new LinkedHashMap<>();
        for (DeviceSupport.Profile p : saved) merged.put(p.id, p);
        int blocked = 0;
        for (DeviceSupport.Profile p : parsed) {
            List<String> probs = payloadProblems(ctx, p);
            // Locally imported profiles are always untested (the user still confirms the warning dialog).
            DeviceSupport.Profile eff;
            if (!probs.isEmpty()) {
                blocked++;
                eff = new DeviceSupport.Profile(p.id, p.displayName, p.models, p.kernelRelease,
                        p.builds, p.panicOnOops, p.vrScanDeltaHex, false, false,
                        appendNote(p.note, "payload problem: " + probs.get(0)),
                        p.backend, p.payloads);
            } else if (!RootBackends.supports(p.backend)) {
                blocked++;
                eff = new DeviceSupport.Profile(p.id, p.displayName, p.models, p.kernelRelease,
                        p.builds, p.panicOnOops, p.vrScanDeltaHex, false, false,
                        appendNote(p.note, "unsupported backend"), p.backend, p.payloads);
            } else {
                eff = new DeviceSupport.Profile(p.id, p.displayName, p.models, p.kernelRelease,
                        p.builds, p.panicOnOops, p.vrScanDeltaHex, false, p.exploitReady,
                        p.note, p.backend, p.payloads);
            }
            merged.put(eff.id, eff);
        }
        List<DeviceSupport.Profile> all = new ArrayList<>(merged.values());
        saveManifest(ctx, all);
        applyMerged(ctx, all);
        String note = blocked > 0
                ? blocked + " imported profile(s) blocked (missing/invalid payloads in Android/data/com.dirtyvivo/files/profiles/<id>/)"
                : "";
        return new UpdateResult(parsed.size(), note);
    }

    public static UpdateResult importFromUri(Context ctx, Uri uri) throws Exception {
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("cannot open selected file");
            byte[] data = readAll(in, MAX_MANIFEST_BYTES);
            return importFromText(ctx, new String(data, StandardCharsets.UTF_8));
        }
    }

    // ------------------------------------------------------------------
    // Manifest parsing / writing
    // ------------------------------------------------------------------

    private static List<DeviceSupport.Profile> parseManifest(String text) throws Exception {
        JSONObject root = new JSONObject(text);
        int schema = root.optInt("schema", 1);
        if (schema != 1) throw new IOException("unsupported profile schema " + schema);
        JSONArray arr = root.optJSONArray("profiles");
        if (arr == null) throw new IOException("profiles array missing");
        List<DeviceSupport.Profile> out = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);
            String id = o.getString("id");
            if (!id.matches("[a-z0-9_-]{1,32}")) throw new IOException("invalid profile id: " + id);
            String displayName = o.optString("displayName", id);
            String kernel = o.getString("kernel");
            String[] models = stringArray(o.optJSONArray("models"));
            String[] builds = stringArray(o.optJSONArray("builds"));
            if (models.length == 0 || builds.length == 0 || kernel.trim().isEmpty()) {
                throw new IOException("profile " + id + " needs models, builds and kernel");
            }
            String backend = o.optString("backend", "vivo_exp");
            long panic = parseHex(o.optString("panicOnOops", "0"));
            String vr = o.optString("vrScanDeltaHex", "");
            boolean tested = o.optBoolean("tested", false);
            boolean ready = o.optBoolean("exploitReady", false);
            String note = o.optString("note", "");
            Map<String, String> payloads = new LinkedHashMap<>();
            JSONObject po = o.optJSONObject("payloads");
            if (po != null) {
                java.util.Iterator<String> it = po.keys();
                while (it.hasNext()) {
                    String key = it.next();
                    Object val = po.opt(key);
                    String sha = null;
                    if (val instanceof String) {
                        sha = (String) val;
                    } else if (val instanceof JSONObject) {
                        JSONObject pj = (JSONObject) val;
                        sha = pj.optString("sha256", "");
                    }
                    if (sha != null && sha.matches("[0-9a-fA-F]{64}")) {
                        payloads.put(key, sha.toLowerCase());
                    } else {
                        throw new IOException("profile " + id + " has invalid sha256 for payload " + key);
                    }
                }
            }
            out.add(new DeviceSupport.Profile(id, displayName, models, kernel, builds,
                    panic, vr, tested, ready, note, backend, payloads));
        }
        return out;
    }

    private static String[] stringArray(JSONArray a) {
        if (a == null) return new String[0];
        List<String> l = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            String s = a.optString(i, "");
            if (!s.isEmpty()) l.add(s);
        }
        return l.toArray(new String[0]);
    }

    private static long parseHex(String s) {
        if (s == null) return 0L;
        s = s.trim();
        if (s.isEmpty()) return 0L;
        try {
            if (s.startsWith("0x") || s.startsWith("0X")) return Long.parseUnsignedLong(s.substring(2), 16);
            return Long.parseUnsignedLong(s, 10);
        } catch (Throwable t) {
            return 0L;
        }
    }

    private static void saveManifest(Context ctx, List<DeviceSupport.Profile> profiles) throws Exception {
        JSONObject root = new JSONObject();
        root.put("schema", 1);
        JSONArray arr = new JSONArray();
        for (DeviceSupport.Profile p : profiles) {
            JSONObject o = new JSONObject();
            o.put("id", p.id);
            o.put("displayName", p.displayName);
            o.put("backend", p.backend);
            o.put("models", new JSONArray(Arrays.asList(p.models)));
            o.put("builds", new JSONArray(Arrays.asList(p.builds)));
            o.put("kernel", p.kernelRelease);
            o.put("panicOnOops", "0x" + Long.toHexString(p.panicOnOops));
            o.put("vrScanDeltaHex", p.vrScanDeltaHex);
            o.put("tested", p.tested);
            o.put("exploitReady", p.exploitReady);
            o.put("note", p.note);
            if (!p.payloads.isEmpty()) {
                JSONObject po = new JSONObject();
                for (Map.Entry<String, String> e : p.payloads.entrySet()) po.put(e.getKey(), e.getValue());
                o.put("payloads", po);
            }
            arr.put(o);
        }
        root.put("profiles", arr);
        File tmp = new File(profilesDir(ctx), "manifest.json.tmp");
        try (FileOutputStream fos = new FileOutputStream(tmp)) {
            fos.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
        }
        File dst = manifestFile(ctx);
        if (dst.exists()) dst.delete();
        if (!tmp.renameTo(dst)) {
            copyFile(tmp, dst);
            tmp.delete();
        }
    }

    // ------------------------------------------------------------------
    // IO helpers
    // ------------------------------------------------------------------

    private static byte[] readAll(File f, long max) throws IOException {
        try (FileInputStream in = new FileInputStream(f)) {
            return readAll(in, max);
        }
    }

    private static byte[] readAll(InputStream in, long max) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        long total = 0;
        int n;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > max) throw new IOException("file too large");
            bo.write(buf, 0, n);
        }
        return bo.toByteArray();
    }

    private static void copyFile(File src, File dst) throws IOException {
        try (InputStream in = new FileInputStream(src); OutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }

    private static String sha256(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        }
        return hex(md.digest());
    }

    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    private static byte[] httpGetBytes(String url, long max) throws IOException {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(20000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", "DirtyVivo");
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) throw new IOException("HTTP " + code + " for " + url);
            try (InputStream in = c.getInputStream()) {
                return readAll(in, max);
            }
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private static String httpDownload(String url, File dest, long max) throws IOException {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", "DirtyVivo");
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) throw new IOException("HTTP " + code + " for " + url);
            MessageDigest md;
            try { md = MessageDigest.getInstance("SHA-256"); }
            catch (Exception e) { throw new IOException("SHA-256 unavailable"); }
            long total = 0;
            try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(dest)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    total += n;
                    if (total > max) throw new IOException("payload too large: " + url);
                    out.write(buf, 0, n);
                    md.update(buf, 0, n);
                }
            }
            return hex(md.digest());
        } finally {
            if (c != null) c.disconnect();
        }
    }
}
