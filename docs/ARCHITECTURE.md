# DirtyVivo Architecture

Target device: **vivo X200 Pro (V2413 / PD2405F)**, OriginOS 7 (arm64, 4K pages, GKI android15-6.6).

Supported profiles (selected by exact `Build.DISPLAY` + `/proc/sys/kernel/osrelease`):

| Profile | Builds | Kernel | Notes |
|---|---|---|---|
| `new` | `PD2405F_EX_A_17.2.12.1.W30` | `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k` | current kernel |
| `old` | `PD2405F_EX_A_17.2.11.3.W20`, `.W30`, `PD2405F_EX_A_16.1.18.6.W30` | `6.6.127-android15-8-g94150e51ff28-ab16242081-4k` | all three older firmware boot.imgs share the same kernel payload (`63257b17…`); **derived from firmware only — never tested on a real device** |

Data addresses used by `vivo_exp` (`selinux_state`, `panic_on_oops`, `module_notify_list`,
`kptr_restrict`, `kprobe_table`, `__tracepoint_sys_exit`) are identical between both kernels;
the `prepare_creds` return site differs by 0x1c bytes but stays in the same 2 MiB KASLR block, so
the slide formula remains valid. Function addresses differ, so `hkdprobe` and `ksloader` contain
per-profile tables (`KPROFILE=new|old`). `kernelsu.ko` is stored once (`.modinfo` copy at EOF);
`ksloader` rewrites its `vermagic` release field in memory to `VERMAGIC=<running release>` before
`init_module`. Older ksyms table: `tools/ksloader/gen_ksyms.py` from the old firmware kallsyms dump.

## Flow overview

```
DirtyVivo (Shizuku shell, uid 2000)
   │
   ├─ 1  vivo_exp SCAN=1 SCAND=0 FIXINIT=1     → SELinux Permissive + initialized=5
   ├─ 1b vivo_exp POKEZERO=<panic_on_oops>     → panic_on_oops = 0 (safety)
   ├─ 2  vivo_exp SCAN=1 SCAND=-0xa6ac0        → __tracepoint_sys_exit.funcs = 0 (vr.ko killer off)
   ├─ 3  root shell: hkdprobe neut             → kprobe read (tracefs) → target list
   ├─ 4  vivo_exp POKEZERO=<11 addresses>      → hooks_defend pre_handlers + module_notify_list.head = 0
   ├─ 5  root shell: ksloader kernelsu.ko      → init_module (227 symbols: static table + slide)
   ├─ 6  vivo_exp SCAN=1 SCAND=0 FIXINIT=1     → Permissive again (for ksud)
   ├─ 7  RO protection, optional module disable, ksud late-load (staged from selected manager libksud.so)
   └─ 8  setmgr <manager uid>                  → supercall CHANGE_MANAGER_UID → verify ksu_driver fd
```

Before any step the app checks `DeviceSupport` (exact model/build/kernel) and refuses to run on anything else. If `/proc/modules` already lists `kernelsu`, RootFlow enters **repair mode** instead of re-running the exploit.

All steps run inside `AutoRunService` (foreground service), which updates the notification with localized step labels.

### Performance refactor (v1.6.1)

Earlier versions re-ran the whole exploit for every root command (hkdprobe, ksloader, step 6), so a flaky write could turn a run into 5+ minutes. Current flow:

- `RootShellSession` keeps **one persistent uid-0 shell** (one exploit run) for step 3 (`hkdprobe`) and step 5 (`ksloader`); hkdprobe retries inside that shell without re-exploiting.
- `vivo_exp` with `ROOTSH` checks `euid==0` before exec'ing the shell (fails fast), and `ROOTSH_HOLD=1` makes the exploit parent wait for the shell so Shizuku keeps the pipes open.
- Step 4 passes `PZ_ABORT=3`: three consecutive failed `zero_store_verified` writes abort the stale UAF run, and `RootFlow` retries only the unverified targets with a fresh exploit.
- Step 6 uses KernelSU `su` (`echo 0 > /sys/fs/selinux/enforce`) instead of another exploit run, with the old `SCAN/FIXINIT` loop kept as fallback.
- Observed clean-boot auto-run (official KernelSU, `17.2.12.1.W30`): **~59 s total** (step 1: 6 s, 1b: 21 s, 2: 18 s, root shell + hkdprobe: ~1 s, POKEZERO: 9 s, loader: <1 s, ksud/manager: 4 s), ending with `DONE`, manager fd OK and `/data/local/tmp` clean. `MainActivity` shows the current step + percentage + determinate progress bar in the hero card and fades it out when the run ends.

## 1. Exploit — CVE-2026-99491 (`tools/exploit/vivo_exp.c`)

- UHID "touch" and "pad" devices (Wacom VID 0x056a) share `wacom_wac->shared`;
  after destroying the touch device, `shared->touch_input` remains dangling.
- A pad report through `wacom_report_touch_mute()` writes `struct input_value {type, code, value}`
  into `dev->vals[num_vals++]`. An skb spray (socket buffers) places a fake `input_dev` with
  `vals = target`:
  - `EV_SYN` event → 8 zero bytes (`zero_store_verified`),
  - `EV_SW/SW_MUTE_DEVICE` event → 8 bytes `{05 00 0e 00 00 00 00 00}` (`store_verified`).
- The cred is found via kmem trace (`prepare_creds` call_site → `g_cred_site`), from which the
  KASLR slide is computed: `slide = floor((site - 0xffffffc0800e4070) / 0x200000) * 0x200000`.
- `FIXEDFIRST`/`ZEROEUID` stamp the cred (uid/gid=0, caps `0x0005000e0005000e`,
  ambient=0, securebits=0) → the child execs a root shell.

## 2. SELinux `initialized`

A zero write to `selinux_state` (offset 0) clears **both** `enforcing` (0), `initialized` (+1) and
`policycap` (+2..9). With `initialized=0`, context lookups fail (servicemanager hides services).
`FIXINIT` therefore stamps a fixed word at `selinux_state+1` after the zero write → `initialized=0x05`
(true). The app verifies `fixinit verified=1` and `service list` (not "Found 0 services") and
repeats the step if needed (also after loading KernelSU in step 6).

## 3. `vr.ko`

Zero `__tracepoint_sys_exit.funcs` (`__tracepoint_sys_exit + 0x48`, runtime = `selinux_state + 1`).
Disables the sys_exit callback that kills uid-0 processes. Verified with `verified=1`.

## 4. `hooks_defend.ko` (OriginOS 7)

The vivo module keeps kprobes in `.bss` + a notifier in `module_notify_list` + re-pins `kptr_restrict`.
`hkdprobe neut` reads kernel memory through a kprobe event (`__arm64_sys_getpid v=@0xADDR:x64`,
`/sys/kernel/tracing/kprobe_events`):

- walks `kprobe_table` (64 buckets), including aggregated `list` chains,
- for kprobes whose `addr` is in `{load_module, finit_module, init_module, complete_formation,
  do_init_module, write_enabled_file_bool, kprobe_seq_start, proc_dointvec_minmax_sysadmin,
  module_sect_read, modules_open, kallsyms_open}` (static + slide), prints the `pre_handler`
  addresses (`entry+0x40`),
- appends `module_notify_list.head` (`0xffffffc0821cc368 + slide`),
  `panic_on_oops` (`0xffffffc08214a8b8 + slide`), `kptr_restrict` (`0xffffffc08213baf8 + slide`).

The app then uses `POKEZERO` (the same write primitive) to zero all these addresses. `panic_on_oops=0`
is first in the list so a possible oops does not cause a reboot. After neutralization,
`module_notify_list.head=0` and the `load_module` pre_handler is NULL.

## 5. KernelSU LKM (`tools/ksloader`, `tools/fetch-deps.py`)

- Two LKMs are bundled and selected by the chosen manager package:
  - `kernelsu.ko` = KernelSU-Next v3.4.2 `aarch64_android15-6.6_kernelsu.ko` (227 undefined symbols),
  - `kernelsu_official.ko` = official KernelSU v3.3.2 `lkm-aarch64-android15-6.6_kernelsu.ko` (242 undefined symbols).
  Both have the `.modinfo` `vermagic` rewritten to the exact running kernel string by `fetch-deps.py`.
- `ksloader` selects the symbol table via `KSU_LKM=next|ksu` and `KPROFILE=new|old`, patches the
  vermagic release field in memory to `VERMAGIC=<running release>`, walks the ELF symtab and rewrites
  every undefined symbol to `SHN_ABS` = static address + slide. Remaining exported symbols are
  resolved by the kernel. Then `init_module(buf, len, "allow_shell=1")`.
- In late-load mode (pid != 1) the module runs `escape_to_root_for_init()` (context `u:r:ksu:s0`)
  and switches SELinux to Enforcing (that is why step 6 sets Permissive again).

## 6. `ksud` + Manager

- `SuManager` scans installed apps that expose `nativeLibraryDir/libksud.so`, lets the user pick one
  (default `com.rifsxd.ksunext` if installed, otherwise official `me.weishu.kernelsu` or the first
  candidate) and stages that manager's own `libksud.so` to `/data/local/tmp`.
  No `ksud` binary is bundled in the APK anymore.
- `ksud late-load --package-name <manager>` installs `/data/adb/ksud`, `/data/adb/ksu/bin/{busybox,bootctl}`,
  sepolicy and features. Before that, `roprotect` sets boot-critical block devices read-only and, if the
  user enabled it, every `/data/adb/modules/*/disable` marker is created.
- For KernelSU-Next, `setmgr` calls `reboot(0xDEADBEEF, 10006, <uid>, &reply)` → a kprobe in the module
  intercepts it (`CHANGE_MANAGER_UID`) and sets `ksu_manager_appid`. For official KernelSU, `setmgr` is
  skipped: the official module crowns its compiled-in manager package (`me.weishu.kernelsu`) automatically
  from `/data/system/packages.list` (throne tracker) during late-load.
- The manager is restarted, then DirtyVivo waits until `/proc/<pid>/fd` of the manager process contains
  `anon_inode:[ksu_driver]`. DONE requires both `su -c id` = uid 0 and this fd check.
- `AutoRunService` counts failed auto-runs in `autorun_fail_count`; after two failures it disables
  `autorun` and posts a notification (failed-run interlock).

## 8. Why Shizuku is still needed

See [NO-SHIZUKU.md](NO-SHIZUKU.md): the CVE-2026-99491 path needs `/dev/uhid` and raw tracefs (not
accessible to `untrusted_app`), and the app-accessible DirtyFrag path CVE-2026-43284 is patched in
`esp_input`/`esp6_input` on this kernel. DirtyVivo therefore uses Shizuku/Shevery as the uid-2000
bridge for the current exploit.

## 6b. Temporary files and cleanup

Every run stages `vivo_exp`, `ksloader`, `hkdprobe`, the selected LKM, the manager's `libksud.so`
copy and helper binaries under `/data/local/tmp/dv_*_<tag>`. `RootFlow` removes all `dv_*` files and
legacy debug files (`kslide`, `raw_dump.bin`, `child_state.txt`, `root_result.txt`, `trace_dump.txt`,
`audit_x`, `boot_a.bin`) both **before** and **after** every run (in `finally`), so uninstalling
DirtyVivo does not leave its staged files behind. `vivo_exp` only writes debug dumps when
`DV_DEBUG=1` is set explicitly; normal runs write none. Persistent KernelSU data (`/data/adb/ksud`,
`/data/adb/ksu`, `/data/adb/modules`) is owned by KernelSU and is intentionally not removed by
DirtyVivo.

## 7. Why retries and `panic_on_oops=0`

The UAF write primitive is statistical (spray/reclaim), so individual writes occasionally "miss"
(`verified=0`); the app retries them. `panic_on_oops` defaults to 1 — a single oops would reboot
the phone, so a zero write sets it to 0 before the risky steps.

## UI and localization

- `MainActivity` uses plain framework views (`res/layout/activity_main.xml`) and a dark DirtyFrag-inspired theme.
- `LocaleHelper` wraps `attachBaseContext` for `MainActivity` and `AutoRunService`: the app follows the system
  language by default, or a saved override (`app_lang` preference) from **⋮ → Language**.
- Supported locales: `values` (English), `values-de`, `values-es`, `values-zh-rCN`, `values-fr`,
  `values-pt`, `values-ru`.
- `StepMapper` converts RootFlow log markers to localized step labels for notifications and the in-app progress box.

## Files

| Path | Contents |
|---|---|
| `tools/exploit/vivo_exp.c` | exploit + POKEZERO/FIXINIT/ROOTSH modes |
| `tools/ksloader/` | loader for `init_module` + `ksyms_gen.h` (227 symbols × new/old) + `gen_ksyms.py` |
| `tools/hkdprobe/hkdprobe.c` | kprobe-based kernel read + `neut` target list (new/old profiles) |
| `tools/setmgr/setmgr.c` | supercall `CHANGE_MANAGER_UID` |
| `tools/roprotect/roprotect.c` | `BLKROSET` read-only protection for boot-critical partitions |
| `tools/build.sh` | compiles native binaries into `app/src/main/assets` |
| `tools/fetch-deps.py` | downloads and prepares `kernelsu.ko` and `ksud` |
| `app/src/main/java/com/dirtyvivo/` | `MainActivity`, `RootFlow`, `ShizukuShell`, `AutoRunService`, `BootReceiver`, `SuManager`, `DeviceSupport`, `LocaleHelper`, `StepMapper` |
| `app/src/main/res/values*/strings.xml` | English + 6 translations |
