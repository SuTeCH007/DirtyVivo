# Changelog

## v1.3.2

- **X300/X500 trace-layout rework:** following `Yunnijian/CVE-2026-99491`, `vivo_exp_x300` and `vivo_exp_x500` scan the 6.12/6.18 kmem trace layout (`bytes_req`/`bytes_alloc` at `call_site+24/+32`) and validate the `prepare_creds` call-site low-21 bits (`0x19fdc4` / `0x14f4d4`). Without this the 6.6-based scan found no cred on 6.12/6.18.
- **ToolSerial OOB KASLR leak (CVE-2026-98499) enabled:** `vivo_exp_x300` (indices 2288/2289, `uhid_device_add_worker = 0xffffffc080e97d54`) and `vivo_exp_x500` (indices 2286/2287, `uhid_device_add_worker = 0xffffffc080f7febc`) use the ToolSerial OOB read as the primary KASLR slide source, with the cred call-site scan as fallback and cross-check.
- **More vr.ko tracepoints disabled:** X300 clears `__tracepoint_sys_enter.funcs`, `__tracepoint_sys_exit.funcs` and `__tracepoint_module_load.funcs` (deltas `0xfffffffffff12438`, `0xfffffffffff12488`, `0xfffffffffff18338`); X500 clears all three (deltas `0xfffffffffff0c8e0`, `0xfffffffffff0c928`, `0xfffffffffff11e18`). X500 `tracepoint.funcs` offset corrected to 6.18 `+0x38`.
- **Firmware re-verification:** X300 `PD2502F_EX_A_17.1.18.2.W20` boot.img confirms all symbols/BTF offsets; X500 `PD2602F_EX_A_17.0.13.21.W20` boot.img confirms `uhid_device_add_worker`, `__tracepoint_module_load` and all other constants.
- **Still experimental / UNTESTED on hardware:** both X300 Pro and X500 Pro Max remain `tested=false`; manual RUN requires the experimental warning, auto-run stays off. X200 Pro payloads and profiles are unchanged.
- **Version 1.3.2** (`versionCode` 18).

## v1.3.1

- **Experimental vivo X300 Pro port (UNTESTED on hardware):** profile `x300pro` for EU `V2514` / `PD2502F_EX_A_17.1.18.2.W20` / kernel `6.12.58-android16-6-g09eda8c8505a-ab15950084-4k` with dedicated payloads `vivo_exp_x300`, `hkdprobe_x300`, `ksloader_x300` and android16-6.12 LKMs `kernelsu_x300.ko` / `kernelsu_official_x300.ko`. Never run on a real device; manual RUN shows an experimental warning, auto-run stays off.
- **Experimental vivo X500 Pro Max port (UNTESTED on hardware):** profile `x500promax` for firmware `PD2602F_EX_A_17.0.13.21.W20` (the downloaded folder is named `Vivo_X500_Pro_PD2608F_...`, but the firmware props report X500 Pro Max `V2610` / `PD2602F_EX`) / kernel `6.18.21-android17-5-g9342cbc81749-ab16234377-4k` with dedicated payloads `vivo_exp_x500`, `hkdprobe_x500`, `ksloader_x500` and android17-6.18 LKMs `kernelsu_x500.ko` / `kernelsu_official_x500.ko`. Never run on a real device; manual RUN shows an experimental warning, auto-run stays off.
- **Per-profile payload routing (`ProfileAssets`):** X200 assets and feed hashes stay unchanged; X300 and X500 get their own binaries/LKMs, both bundled in the APK and listed in `profiles-v1.json` with SHA-256 hashes. `ProfileStore` refuses unknown asset names and stale metadata-only saved profiles cannot downgrade a bundled runnable profile.
- **Explicit warnings:** top-of-README warning in 7 languages, dedicated experimental dialogs (`Experimental X300 Pro port`, `Experimental X500 Pro Max port`), `UNTESTED` status pill for untested profiles and `x300pro`/`x500promax (experimental · untested)` profile value. `docs/X300PRO-PORT.md`, `docs/X500PROMAX-PORT.md`, `tools/port/*-candidates.json` and `tools/port/fetch_*_deps.py`/`gen_*_ksyms.py` document the static analysis and reproduction steps.
- **Version 1.3.1** (`versionCode` 17): includes all v1.3.0 changes plus the experimental X300/X500 ports.

## v1.3.0

- **Tester diagnostics export + cleaner menu:** the overflow menu is grouped into Profiles / Diagnostics / Settings submenus (Copy log, Save log stay at top); Diagnostics → Export diagnostics collects app/device/build/kernel/profile/payload/Shizuku/SU-manager/preflight facts + flow.log tail, saves a JSON report to Download/ and opens the share sheet.
- **X300 Pro experimental port (untested):** boot.img 17.1.18.2.W20 (6.12.58, EU `V2514`) rebuilt offline — dedicated bundled payloads `vivo_exp_x300` (X300 cred-site/`selinux_state`/`input_dev` BTF offsets), `hkdprobe_x300` (6.12.58 symbol table; `complete_formation` inlined), `ksloader_x300` (227/242 imports resolved against 6.12.58 kallsyms) and android16-6.12 LKMs `kernelsu_x300.ko` / `kernelsu_official_x300.ko` (vermagic patched to the X300 release). `ProfileAssets` routes payloads per profile while X200 assets/feed hashes stay untouched. `x300pro` is `exploitReady=true`, `tested=false`: manual RUN shows a dedicated experimental warning, auto-run stays off, and hardware validation is still required. Analysis: `docs/X300PRO-PORT.md` + `tools/port/x300pro-candidates.json`.
- **X300 Pro EU model corrected:** the `PD2502F_EX_A_17.1.18.2.W20` firmware props report `ro.product.model=V2514` (not V2502*), so the `x300pro` profile model gate and `profiles-v1.json` now use `V2514`; the profile stays `exploitReady=false` / `PORT PENDING`.
- **Back item in submenus:** Profiles / Diagnostics / Settings submenus now start with a localized **← Back** item that returns to the main menu (same v1.3.0 APK).
- **X500 Pro Max experimental port (untested):** offline analysis of the downloaded `PD2602F_EX_A_17.0.13.21.W20` firmware (props report X500 Pro Max `V2610`; directory name says PD2608F/X500 Pro) — kernel `6.18.21`, CVE-2026-99491 VULNERABLE / 43284 PATCHED; dedicated payloads `vivo_exp_x500`, `hkdprobe_x500`, `ksloader_x500` (227/242 imports resolved), android17-6.18 LKMs `kernelsu_x500.ko`/`kernelsu_official_x500.ko` (vermagic patched); candidate `panicOnOops`/`vrScanDeltaHex`, input_dev BTF offsets. `x500promax` is `exploitReady=true`, `tested=false` with the same experimental warning + disabled auto-run.
- **Version 1.3.0** (`versionCode` 16): includes all v1.2.6 features plus the Shizuku onboarding banner/dialogs, readable preflight failure dialog, return-to-DirtyVivo after a manual run, scroll-position fixes, tester diagnostics export/menu cleanup, X300 Pro static analysis and top-of-README download links.

## v1.2.6
- **Preflight + diagnostics (A):** read-only gates (profile/backend/model/build/kernel/page size/Shizuku/shell+uhid/tracefs/SELinux/symbols/manager/payloads) before every manual/auto run; failures abort before `vivo_exp`; menu → Readiness diagnostics shows/copies the table (plus last recorded error).
- **External profiles (B):** `ProfileStore` feed `profiles-v1.json` + SHA-256-verified payloads from GitHub Releases (bundled APK fallback), local JSON profile import (`Android/data/com.dirtyvivo/files/profiles/<id>/`, imported profiles forced untested/blocked when payloads are missing/invalid), `tools/profile_builder.py`, `docs/PROFILES.md`.
- **Root backends (C):** `RootBackend` interface + `RootBackends` registry; `VivoExpBackend` wraps the proven CVE-2026-99491 flow; profiles select a backend id; `Preflight` verifies the backend is registered.
- **SU managers (D):** recognized-manager table with metadata (official KernelSU, KernelSU Next, SukiSU Ultra/Nova, ReSukiSU/BakaSU, KowSU/SuperManager); tested managers use bundled LKMs, experimental/unknown managers show a yellow badge and require confirmation before running with the Next LKM.
- **Auto-run UX (E):** waiting notification now has **Open Shizuku** and **Wireless debugging** actions; tapping the status pill/subtitle while Shizuku is stopped opens the helper; last failure reason is persisted for diagnostics.
- **Tests/CI (F):** JVM unit tests (`ProfileMatch`, `VersionUtil`, `StepMapper`, `SuManager`) and GitHub Actions runs `testDebugUnitTest`.
- **Readable preflight failures:** when preflight fails, the dialog now lists only the failed checks in plain language (e.g. “No SU manager with libksud.so found. Install KernelSU or KernelSU Next…”, missing symbols, wrong model/build/kernel, Shizuku/permission, payloads) with a passed-check count and direct actions (Open helper / Wireless debugging / Grant / Update profiles / Copy); full gate table is still copied by Copy.
- **Shizuku onboarding & scroll fixes (same v1.2.6):** prominent warning banner below the top bar when Shizuku is not running or permission is missing (with dynamic helper app detection: Shevery / official Shizuku, OPEN + WIRELESS DEBUGGING + GRANT PERMISSION actions); `RUN EXPLOIT` now opens a clear Shizuku required/permission dialog before preflight instead of a small toast/table; scroll position is preserved across pause/resume and dialogs, inner log auto-scroll no longer requests focus, and rootScroll keeps focus so the page no longer jumps.
- **Return to DirtyVivo after run:** after the manual run finishes (success or failure), the foreground service brings DirtyVivo back to the foreground (launch intent + Shizuku `am start` fallback, `MainActivity` is `singleTop`) so the user sees ROOTED / result instead of staying in the SU manager window.

## v1.2.5 — consolidated release

- Preflight gates + diagnostics: read-only checks (profile/model/build/kernel/page-size/Shizuku/shell+uhid/tracefs/SELinux/symbols/manager/payloads) run before every manual or auto run; failures abort before the exploit and can be copied from menu → Readiness diagnostics.
- External profile feed + import: ProfileStore downloads `profiles-v1.json` and payloads from GitHub Releases (SHA-256 verified), falls back to bundled APK assets, supports local JSON profile import from `Android/data/com.dirtyvivo/files/profiles/<id>/` (imported profiles forced untested/blocked if payload hashes are invalid), and adds `tools/profile_builder.py` + `docs/PROFILES.md`.
- Device profiles: `DeviceSupport` now matches model + exact build + exact kernel per profile. Added a recognized **vivo X300 Pro** profile (`x300pro`, `PD2502F_EX_A_17.1.18.2.W20`, kernel `6.12.58-android16-6-g09eda8c8505a-ab15950084-4k`) marked **PORT PENDING** — the app shows the profile and blocks execution (`isSupported()` requires `exploitReady`) until the CVE-2026-99491 exploit/LKM port is implemented and validated on hardware. Inspired by Shark-en profile/device gates and Chillet's Lab profile separation.

DirtyVivo is a temporary-root + KernelSU / KernelSU Next utility for vivo X200 Pro (V2413 / PD2405F). This consolidated release replaces the earlier intermediate versioning and contains all changes in one release note.

### Root / KernelSU
- Temporary root via CVE-2026-99491 UHID/Wacom UAF → credential overwrite, SELinux `initialized` fix, `vr.ko` sys_exit probe disable, `hooks_defend` neutralization, KernelSU LKM load, ksud late-load and manager driver-fd verification.
- Supported SU managers: **KernelSU Next v3.4.x** (`com.rifsxd.ksunext`, Next LKM, `setmgr`) and **official KernelSU v3.3.x** (`me.weishu.kernelsu`, bundled `kernelsu_official.ko`, throne-tracker auto-crown, skip `setmgr`). Magisk is not compatible. Unknown managers with `libksud.so` get an untested warning and default to the Next LKM.
- Multi-firmware profiles: **tested** `PD2405F_EX_A_17.2.12.1.W30` (new kernel); **derived from firmware, never hardware-tested** `PD2405F_EX_A_17.2.11.3.W20/W30` and `PD2405F_EX_A_16.1.18.6.W30` (old kernel). Hero card shows the active profile; untested profiles require confirmation and auto-run skips them.
- Build/profile gate, RO partition protection, failed-run interlock, module-disable escape hatch, partial repair mode.
- Performance: persistent `RootShellSession` (one uid-0 shell for hkdprobe + ksloader), `PZ_ABORT=3`, `su`-based step 6; clean auto-run ~59 s.
- PARKED safety UX: partial state (module loaded but su/manager incomplete) is stored and shown as a dialog with **Repair** (ksud/manager setup via `su` when root already works), **Open manager** and **Later**.
- Cleanup: exploit debug files only with `DV_DEBUG=1`; all staged and legacy `/data/local/tmp` files are cleaned before/after every run.

### UI
- Grouped device card (SwiftUI-docs / grouped-inset inspired) with colored icon tiles for Device, Android, Kernel and Profile; labels light, values yellow.
- SU Manager card with the active manager's real app icon, package, LKM chip and tappable manager launch; manager picker with app icons, labels, packages and check mark.
- Quick actions tiles with colored icons (open manager, copy `su -c id`, clean temp files, clean KernelSU data).
- Dark, light and AMOLED-black themes; top-bar moon/sun toggle; AMOLED/light checkable menu items; theme-matched dialogs.
- Live `mm:ss` run timer, determinate step progress, logo in title bar, log filter + FULL/STEPS mode, diagnostics share, GitHub release update check, cleanup/uninstall guide, haptics, selectable log.
- 7 UI languages: English, German, Spanish, Chinese (Simplified), French, Portuguese, Russian.

### Robustness, signing and tooling
- Root status cached for 5 s (no `su` spawn every 800 ms); `flow.log` rotates after 256 KB to last 128 KB; `last_log` pref capped at 32 KB.
- Package visibility restricted via `<queries>` (official Shizuku, Shevery, KernelSU Next, official KernelSU); `QUERY_ALL_PACKAGES` removed. Shizuku texts generalized to `Shizuku (e.g. Shevery)`; fixed duplicated Shizuku strings.
- Release APK signed with the local release key (`CN=DirtyVivo Release`) instead of the Android debug certificate; see `docs/SIGNING.md`.
- Added `CHANGELOG.md`, docs, and GitHub Actions debug-APK build workflow.
