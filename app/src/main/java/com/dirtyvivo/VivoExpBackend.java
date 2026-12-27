package com.dirtyvivo;

import android.content.Context;

import java.util.Arrays;
import java.util.List;

/** DirtyVivo's original CVE-2026-99491 backend for vivo X200 Pro (V2413). */
public final class VivoExpBackend implements RootBackend {
    @Override
    public String id() {
        return "vivo_exp";
    }

    @Override
    public List<String> requiredAssets() {
        return Arrays.asList(
                "vivo_exp", "hkdprobe", "ksloader", "setmgr", "roprotect", "trig",
                "kernelsu.ko", "kernelsu_official.ko");
    }

    @Override
    public boolean run(Context ctx, DeviceSupport.Profile profile, ShizukuShell.Logger log) throws Exception {
        return RootFlow.runVivoExpBackend(ctx, profile, log);
    }
}
