package com.dirtyvivo;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Registry of available root backends. New CVEs/devices plug in here. */
public final class RootBackends {
    private static final Map<String, RootBackend> BACKENDS = new LinkedHashMap<>();

    static {
        register(new VivoExpBackend());
    }

    private RootBackends() {}

    public static synchronized void register(RootBackend backend) {
        if (backend != null && backend.id() != null) BACKENDS.put(backend.id(), backend);
    }

    public static synchronized RootBackend get(String id) {
        return id == null ? null : BACKENDS.get(id);
    }

    public static synchronized boolean supports(String id) {
        return id != null && BACKENDS.containsKey(id);
    }

    public static synchronized Map<String, RootBackend> all() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(BACKENDS));
    }
}
