package com.dirtyvivo;

/**
 * Payload asset names per profile/backend.
 *
 * <p>X200 Pro (new/old) keeps the original payload file names so the published
 * feed hashes stay valid. The X300 Pro port uses its own binaries/LKMs built
 * for kernel 6.12.58 / KMI android16-6.12.</p>
 */
public final class ProfileAssets {
    public static final String[] DEFAULT = {
            "vivo_exp", "hkdprobe", "ksloader", "setmgr", "roprotect", "trig",
            "kernelsu.ko", "kernelsu_official.ko"
    };
    public static final String[] X300 = {
            "vivo_exp_x300", "hkdprobe_x300", "ksloader_x300", "setmgr", "roprotect", "trig",
            "kernelsu_x300.ko", "kernelsu_official_x300.ko"
    };
    public static final String[] X500 = {
            "vivo_exp_x500", "hkdprobe_x500", "ksloader_x500", "setmgr", "roprotect", "trig",
            "kernelsu_x500.ko", "kernelsu_official_x500.ko"
    };

    private ProfileAssets() {}

    public static boolean isX300(DeviceSupport.Profile p) {
        return p != null && "x300pro".equals(p.id);
    }

    public static boolean isX500(DeviceSupport.Profile p) {
        return p != null && "x500promax".equals(p.id);
    }

    /** Required payload asset names (also used by feed/import verification). */
    public static String[] required(DeviceSupport.Profile p) {
        if (isX300(p)) return X300;
        if (isX500(p)) return X500;
        return DEFAULT;
    }

    /** Maps a logical payload name ("vivo_exp", "kernelsu.ko", ...) to the profile's asset. */
    public static String asset(DeviceSupport.Profile p, String logical) {
        if (logical == null) return null;
        if (isX300(p)) {
            switch (logical) {
                case "vivo_exp": return "vivo_exp_x300";
                case "hkdprobe": return "hkdprobe_x300";
                case "ksloader": return "ksloader_x300";
                case "kernelsu.ko": return "kernelsu_x300.ko";
                case "kernelsu_official.ko": return "kernelsu_official_x300.ko";
                default: return logical;
            }
        }
        if (isX500(p)) {
            switch (logical) {
                case "vivo_exp": return "vivo_exp_x500";
                case "hkdprobe": return "hkdprobe_x500";
                case "ksloader": return "ksloader_x500";
                case "kernelsu.ko": return "kernelsu_x500.ko";
                case "kernelsu_official.ko": return "kernelsu_official_x500.ko";
                default: return logical;
            }
        }
        return logical;
    }

    public static String koAsset(DeviceSupport.Profile p, boolean official) {
        return asset(p, official ? "kernelsu_official.ko" : "kernelsu.ko");
    }
}
