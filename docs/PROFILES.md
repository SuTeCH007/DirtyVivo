# External device profiles, feed and preflight

DirtyVivo ships bundled profiles in APK assets. In addition, profiles can be updated from a
GitHub release asset or imported locally (debug/experimental workflow).

## Manifest (`profiles-v1.json`)

```json
{
  "schema": 1,
  "profiles": [
    {
      "id": "new",
      "displayName": "vivo X200 Pro",
      "backend": "vivo_exp",
      "models": ["V2413"],
      "builds": ["PD2405F_EX_A_17.2.12.1.W30"],
      "kernel": "6.6.127-android15-8-g9219fdbf541a-ab16467006-4k",
      "panicOnOops": "0xffffffc08214a8b8",
      "vrScanDeltaHex": "0xfffffffffff59540",
      "tested": true,
      "exploitReady": true,
      "note": "",
      "payloads": {
        "vivo_exp": "<sha256>",
        "hkdprobe": "<sha256>",
        "ksloader": "<sha256>",
        "setmgr": "<sha256>",
        "roprotect": "<sha256>",
        "trig": "<sha256>",
        "kernelsu.ko": "<sha256>",
        "kernelsu_official.ko": "<sha256>"
      }
    }
  ]
}
```

Matching is **model + exact `Build.DISPLAY` (or prefix + `.`) + exact kernel release**.
`exploitReady=false` profiles are recognized (shown as `PORT PENDING` / blocked) but never run.

The app fetches:

```
https://github.com/SuTeCH007/DirtyVivo/releases/latest/download/profiles-v1.json
https://github.com/SuTeCH007/DirtyVivo/releases/latest/download/<payload asset>
```

Payload downloads are verified by SHA-256 and stored in `filesDir/profiles/<profileId>/<asset>`.
If an asset/hash is missing or invalid, the external profile is rejected (bundled profile stays active).

## Building the feed

```bash
python3 tools/profile_builder.py \
  --boot /path/to/boot.img \
  --profile-id new --display-name "vivo X200 Pro" \
  --model V2413 --build PD2405F_EX_A_17.2.12.1.W30 \
  --panic-on-oops 0xffffffc08214a8b8 --vr-scan-delta 0xfffffffffff59540 \
  --assets-dir app/src/main/assets --tested --exploit-ready \
  --out profiles-v1.json
```

Use `--merge profiles-v1.json` to add another profile, and `--copy-payloads DIR` to copy the
payload files next to a manifest for a local/HTTP feed. Upload `profiles-v1.json` and the eight
payload files to the GitHub release, then use in-app **⋮ → Update profiles**.

## Local import (debug / experimental)

1. Push payload files to
   `/sdcard/Android/data/com.dirtyvivo/files/profiles/<profileId>/<asset>` (names exactly as
   `vivo_exp`, `hkdprobe`, `ksloader`, `setmgr`, `roprotect`, `trig`, `kernelsu.ko`,
   `kernelsu_official.ko`).
2. Copy a manifest to the phone and open in-app **⋮ → Import profile (JSON)**.
3. Imported profiles are forced **untested**; if hashes are missing/invalid the profile is stored
   as blocked (`exploitReady=false`) with the reason in its `note`.

## Preflight gates (`Preflight.java`)

Before `RUN EXPLOIT` and before every auto-run attempt the app checks:

`profile_ready`, `model`, `build`, `kernel`, `page_size` (4096), `shizuku`, `shell_uhid`
(shell uid 2000 + uhid group + openable `/dev/uhid`), `tracefs` (openable raw trace pipe),
`selinux` (informational), `symbols` (key kernel symbols via `/proc/kallsyms`, skipped if
unreadable by shell), `manager` (selected `libksud.so`), `payloads` (external SHA-256 set or
bundled APK assets).

Any `FAIL` aborts the run before the exploit starts and shows the gate table. The same table is
available any time via **⋮ → Readiness diagnostics** and can be copied.
