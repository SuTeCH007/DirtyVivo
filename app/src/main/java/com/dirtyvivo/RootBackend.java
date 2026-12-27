package com.dirtyvivo;

import android.content.Context;

import java.util.List;

/** A temporary-root exploit backend selected by {@link DeviceSupport.Profile#backend}. */
public interface RootBackend {
    /** Backend id stored in the profile (e.g. "vivo_exp"). */
    String id();

    /** Payload asset names this backend needs (verified/overridden by external profiles). */
    List<String> requiredAssets();

    /** Runs the backend for a matching, preflighted profile. */
    boolean run(Context ctx, DeviceSupport.Profile profile, ShizukuShell.Logger log) throws Exception;
}
