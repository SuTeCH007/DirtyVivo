**English** | [Deutsch](README.de.md) | [Español](README.es.md) | [中文 (简体)](README.zh-CN.md) | [Français](README.fr.md) | [Português](README.pt.md) | [Русский](README.ru.md)

## ⬇️ [Download DirtyVivo — latest release](https://github.com/SuTeCH007/DirtyVivo/releases/latest)

> [!WARNING]
> **X300 Pro and X500 Pro Max support is experimental and has NOT been tested on a real device by the author.**
> Only **vivo X200 Pro (V2413)** firmware `PD2405F_EX_A_17.2.12.1.W30` is hardware-tested. The X300 Pro (`V2514`, `PD2502F_EX_A_17.1.18.2.W20`) and X500 Pro Max (`V2610`, `PD2602F_EX_A_17.0.13.21.W20`) ports were built only from firmware analysis, require manual confirmation, keep auto-run disabled, and may fail, kernel panic or boot-loop. Use them only on your own device at your own risk.

**v1.3.2:** the experimental X300 Pro and X500 Pro Max ports now use the ToolSerial OOB KASLR leak (CVE-2026-98499) and clear the vr.ko `sys_enter` / `sys_exit` / `module_load` tracepoints. Still untested on real hardware.

# DISCLAIMER

> **Tested only on firmware `PD2405F_EX_A_17.2.12.1.W30`.**
>
> The project author has **tested DirtyVivo only on the `PD2405F_EX_A_17.2.12.1.W30` firmware** (vivo X200 Pro / V2413, kernel `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k`).
>
> Support for older firmwares — **`PD2405F_EX_A_17.2.11.3.W20`**, **`PD2405F_EX_A_17.2.11.3.W30`** and **`PD2405F_EX_A_16.1.18.6.W30`** (kernel `6.6.127-android15-8-g94150e51ff28-ab16242081-4k`) — was derived **only from full firmware images** (`boot.img`, extracted kernel, kallsyms). **These older profiles have never been tested on a real device by the author.** They are provided as-is, without any guarantee that they work; running them may fail, leave the system unstable or cause a kernel panic / data loss.
>
> This is an experimental temporary-root tool for **your own device**, not a permanent unlock or a supported product. Use at your own risk. The author is not responsible for any damage, data loss, warranty or law violations. Do not use it on devices you do not own or without permission.

> **vivo X300 Pro — experimental port (untested on hardware):** build `PD2502F_EX_A_17.1.18.2.W20` (model `V2514`, kernel `6.12.58-android16-6-g09eda8c8505a-ab15950084-4k`) now has a dedicated experimental port (X300 payloads + android16-6.12 LKMs). It has never been run on a real device; manual RUN EXPLOIT requires a warning confirmation and auto-run stays disabled. It may fail, kernel panic or boot-loop — use only on your own device at your own risk.

> **vivo X500 Pro Max — experimental port (untested on hardware):** `V2610` / `PD2602F_EX_A_17.0.13.21.W20` (kernel `6.18.21-android17-5-g9342cbc81749-ab16234377-4k`) has a dedicated experimental port (X500 payloads + android17-6.18 LKMs). Manual RUN EXPLOIT warns and auto-run stays off; it has never been run on a real device — use only on your own device at your own risk.

---

# DirtyVivo

**DirtyVivo** is an experimental **temporary root + KernelSU** utility for the **vivo X200 Pro (V2413 / PD2405F)** on OriginOS 7. It uses **CVE-2026-99491** to obtain a short-lived root shell, neutralizes vivo's `hooks_defend` module gate, and late-loads a **KernelSU LKM** — either the official KernelSU v3.3.2 module or KernelSU-Next v3.4.2, matching the SU manager you selected. After that, `su` works in regular apps and your KernelSU / KernelSU Next manager can grant root to them.

The root is **ephemeral** — a reboot returns the phone to a clean, unrooted state (the bootloader stays locked). DirtyVivo also includes a build/profile gate, an SU-manager picker that stages `ksud` from the selected manager's own APK, auto-run after boot (once Shizuku/Shevery is running), a failed-run interlock, a module-disable escape hatch, RO partition protection, a step progress UI with notifications, strict `su` + manager driver-fd verification, and 7 UI languages.

> **Reality check:** despite the DirtyFrag/DFRoot inspiration, DirtyVivo is **not Shizuku-free** today. CVE-2026-99491 needs `/dev/uhid` and raw tracefs, which an untrusted app cannot access on this build, and the app-accessible CVE-2026-43284 path is already patched in this kernel. See [docs/NO-SHIZUKU.md](docs/NO-SHIZUKU.md).

<p align="center">
  <img src="docs/screenshots/main.png" width="200" alt="DirtyVivo main screen" />
  &nbsp;
  <img src="docs/screenshots/log.png" width="200" alt="DirtyVivo log" />
  &nbsp;
  <img src="docs/screenshots/light.png" width="200" alt="DirtyVivo light theme" />
</p>


---

## Features

- **One-tap exploit** — `▶ RUN EXPLOIT` runs the whole chain: SELinux Permissive → disable `vr.ko` → find and neutralize `hooks_defend.ko` → load `kernelsu*.ko` → run `ksud late-load` → configure the SU manager.
- **KernelSU + `su` for apps** — grants root to apps in the manager's **Superuser** tab; `allow_shell=1` is enabled, so `su` also works for shell/Shizuku.
- **Profiles + hard build gate** — refuses to run unless the device is vivo V2413 on a supported firmware profile:
  - `PD2405F_EX_A_17.2.12.1.W30` — kernel `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k` (`new`) — **tested on a real device by the author**
  - `PD2405F_EX_A_17.2.11.3.W20`, `17.2.11.3.W30`, `16.1.18.6.W30` — kernel `6.6.127-android15-8-g94150e51ff28-ab16242081-4k` (`old`) — **derived from full firmware only, NEVER tested on a real device by the author**
  Nothing is written on another build. `hkdprobe` and `ksloader` select the matching symbol table; the loader patches the module vermagic for the running kernel. (vivo X300 Pro V2514 on PD2502F_EX_A_17.1.18.2.W20 has a separate experimental, hardware-untested port.)
- **SU manager picker + matching LKM** — scans installed apps that ship `libksud.so`, lets you choose one, stages `ksud` from that manager's own APK, and loads the matching bundled LKM:
  - KernelSU Next (`com.rifsxd.ksunext`) → `kernelsu.ko` (KernelSU-Next v3.4.2, 227 non-exported symbols)
  - official KernelSU (`me.weishu.kernelsu`) → `kernelsu_official.ko` (KernelSU v3.3.2, 242 non-exported symbols, manager crowned automatically by the kernel's throne tracker)
  Both are tested as fully working on `17.2.12.1.W30`; Magisk is not compatible — details in [docs/MANAGERS.md](docs/MANAGERS.md).
- **Partial-state repair** — if `kernelsu` is already loaded in this boot but `su`/manager setup is incomplete, DirtyVivo skips the exploit and repairs `ksud` + manager only.
- **Auto-run on boot with failed-run interlock** — after unlocking it waits for Shizuku (Shevery); after 2 failed auto-runs it disables itself instead of looping.
- **Disable KernelSU modules** escape hatch — marks every installed `/data/adb/modules/*` disabled before `ksud` starts, in case a module breaks root.
- **RO partition protection** — marks `super`, `misc`, `steady` and `*_a`/`*_b` block devices read-only for the current boot.
- **Step progress UI** — the hero progress box shows the current step, a percentage and a determinate lime progress bar (0 → 100 %), crossfading as steps advance and fading out when the run ends. The notification shows the same step.
- **Strict verification** — DONE requires both `su -c id` = uid 0 **and** the manager process actually owning an `anon_inode:[ksu_driver]` fd. A green status can no longer hide a broken manager.
- **7 languages** — English, German, Spanish, Simplified Chinese, French, Portuguese and Russian. Follows the system language by default; change it any time in **⋮ → Language**.
- **Log** — monospace log view with copy, save to Download, and clear.
- **No AndroidX** — plain Android framework (Java + XML), small APK (~4 MB).

- **UI & tools** — live run timer, yellow value highlights, grouped device card with colored icons, logo in the title bar, active SU manager card with the real app icon + LKM chip (tap opens manager), app icons in the manager picker, Quick actions when rooted, log filter + FULL/STEPS mode, dark/light theme toggle and AMOLED black, diagnostics share, GitHub update check and cleanup/uninstall guide.
- **Preflight & external profiles** — read-only readiness gates (profile/model/build/kernel/page size/Shizuku/uhid/tracefs/SELinux/symbols/manager/payloads) run before every exploit; menu → Readiness diagnostics; external `profiles-v1.json` feed with SHA-256-verified payloads and local JSON profile import. See [docs/PROFILES.md](docs/PROFILES.md). Also includes the Shizuku requirement banner/dialogs with helper-app detection, readable preflight failure summaries, scroll-position fixes, and automatic return to DirtyVivo after a manual run. The overflow menu is grouped into Profiles / Diagnostics / Settings; Diagnostics → Export diagnostics saves a JSON report (device, kernel, profile, payloads, Shizuku, SU manager, preflight gates, log tail) in Download and opens the share sheet. X300 Pro static port analysis is in [docs/X300PRO-PORT.md](docs/X300PRO-PORT.md) (profile remains blocked).

## Requirements

| Item | Detail |
|---|---|
| Device | vivo X200 Pro (V2413 / PD2405F), OriginOS 7 |
| Firmware (tested) | **PD2405F_EX_A_17.2.12.1.W30** — the only firmware tested on a real device by the author |
| Firmware (untested) | **17.2.11.3.W20 / W30**, **16.1.18.6.W30** — profiles derived from full firmware images, never tested on hardware by the author |
| Kernel | `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k` (new) or `6.6.127-android15-8-g94150e51ff28-ab16242081-4k` (old) |
| Shizuku | [Shevery](https://github.com/HmnDev-Tech/shevery) (Shizuku fork) installed, wireless debugging enabled, server running |
| SU Manager | **KernelSU Next v3.4.x** (`com.rifsxd.ksunext`) or **official KernelSU v3.3.x** (`me.weishu.kernelsu`) — both tested as fully working on `17.2.12.1.W30`. Magisk is not supported. See [docs/MANAGERS.md](docs/MANAGERS.md). |
| Android | 17 (API 37), minSdk 28 |

> ⚠️ **These profiles only!** The exploit and the `hooks_defend` neutralization use addresses and a symbol table for the kernels listed above. They will not work on another build (and may cause a kernel panic). DirtyVivo enforces this in the app and refuses to run elsewhere.

> ℹ️ **Shizuku is still required.** CVE-2026-99491 needs `/dev/uhid` and raw tracefs, which an untrusted app cannot access on this build; the Shizuku-free DirtyFrag path (CVE-2026-43284) is already patched in this kernel. Details: [docs/NO-SHIZUKU.md](docs/NO-SHIZUKU.md).

## Installation

1. Install **Shevery** and either **official KernelSU v3.3.x** (`me.weishu.kernelsu`) or **KernelSU Next v3.4.x** (`com.rifsxd.ksunext`).
2. Install the DirtyVivo APK — **[download the latest APK from Releases](https://github.com/SuTeCH007/DirtyVivo/releases/latest)** (or build it below).
3. Enable **wireless debugging** in Shevery and start the server.

## Usage

1. Open **DirtyVivo**.
2. If needed, tap the status pill / `RUN EXPLOIT` and allow the **Shizuku permission**.
3. Press **▶ RUN EXPLOIT** (or just wait if **Auto-run on boot** is enabled and Shevery is already running).
4. Watch the notification / log — the steps are:
   - `1/8` SELinux → Permissive + restore `initialized`
   - `1b` `panic_on_oops → 0` (safety)
   - `2/8` disable the `vr.ko` sys_exit probe
   - `3/8` find `hooks_defend` hooks (kprobe read; expects 11 targets)
   - `4/8` neutralize hooks + notifier
   - `5/8` load `kernelsu*.ko`
   - `6/8` Permissive again (for `ksud`)
   - `7/8` RO protection, optional module disable, `ksud late-load`
   - `8/8` configure SU manager + verify it received the `ksu_driver` fd
   - `verification` `su: OK ; manager fd: OK` → **DONE**
5. Open your SU manager (**KernelSU** or **KernelSU Next**) → **Superuser** → allow root for the apps that need it (e.g. Root Checker Basic).
6. Test: `su -c id` → `uid=0(root)`, context `u:r:ksu:s0`.

> **Note:** Before the exploit runs, your SU manager shows **"Not installed"** — that is normal; the matching `kernelsu*.ko` module is only loaded in step 5/8.

### Auto-run on boot

- Enable the **Auto-run on boot** switch.
- After a reboot: **unlock the phone** (apps cannot start while locked), then start **Shevery** and the wireless debugging server.
- DirtyVivo (foreground service) waits for Shizuku and then runs all steps by itself; the notification shows progress.
- If something fails, the phone does **not** reboot (`panic_on_oops=0`) — the app retries once, or press RUN EXPLOIT and check the log.
- **Failed-run interlock:** two failed auto-runs disable Auto-run automatically and show a notification, so a bad state cannot boot-loop you. Turn it back on manually after checking the log.

### Language

- By default the app follows your system language (if it is one of the supported locales, otherwise English).
- To change it: **⋮ → Language** → pick one of the 7 languages → **OK**. The choice is saved for the app only.

## Troubleshooting

| Problem | Fix |
|---|---|
| SU manager shows "Not installed" before the exploit | Normal — the kernel module is loaded in step 5/8. |
| `NO SHIZUKU` / Shizuku is not running | Start Shevery → Wireless debugging → server. |
| `PERMISSION` | Tap the status pill or RUN EXPLOIT and allow the Shizuku permission. |
| The app works for a long time (2–4 min) | Exploit writes are flaky — the app verifies and retries them; let it run. |
| System is broken (`Found 0 services`, normal reboot fails) | Hold **Power + Volume Down** for ~10–15 s (hardware reboot). |
| `su` works only for shell | In KernelSU / KernelSU Next → Superuser, allow the specific app. |
| Root disappeared after reboot | Temporary root — run the exploit again (or enable Auto-run). |
| Older firmware profile | **Not tested on hardware by the author.** Profiles for `17.2.11.3.W20/W30` and `16.1.18.6.W30` are derived only from full firmware `boot.img` + kallsyms dumps (the app auto-detects `old` and uses its own `hkdprobe`/`ksloader` tables and vermagic). Flash at your own risk; if `hooks_defend` differs, the app aborts at the `targets: 11` check before writing. |
| Unsupported build | DirtyVivo refuses to run on other builds/kernels. Supported: `17.2.12.1.W30` (new kernel), `17.2.11.3.W20/W30`, `16.1.18.6.W30` (old kernel). |
| `hooks_defend` target count is not 11 | Wrong kernel or changed vendor hook. The run aborts before any write. |
| Manager shows "Not installed" after run | Check the log for `manager fd: NO`; try CHANGE SU MANAGER and select the installed manager. |

## How it works (short version)

1. **CVE-2026-99491** — UHID fake Wacom touch+pad → `input_dev` UAF → skb spray → write primitive (8 zero bytes or a fixed word to an arbitrary kernel address).
2. **SELinux** — zero `selinux_state.enforcing` (+ restore `initialized=0x05` with a fixed word at `selinux_state+1`).
3. **`vr.ko`** — zero `__tracepoint_sys_exit.funcs` (disables the sys_exit killer for uid 0).
4. **`hooks_defend.ko`** — kprobe-based kernel read via tracefs (`@address` fetcharg) finds its kprobes/notifier; zero the `pre_handler` fields, `module_notify_list.head`, `panic_on_oops`.
5. **KernelSU LKM** — `kernelsu.ko` (KernelSU-Next v3.4.2, 227 non-exported symbols) for KernelSU Next, or `kernelsu_official.ko` (official KernelSU v3.3.2, 242 symbols) for official KernelSU. A custom loader resolves the symbols via per-profile static tables + KASLR slide, patches the vermagic in memory, and calls `init_module`.
6. **`ksud late-load`** — installs `/data/adb/ksud`, sepolicy, feature initialization.
7. **Manager** — for KernelSU Next, supercall `CHANGE_MANAGER_UID` sets the manager UID (`com.rifsxd.ksunext`). Official KernelSU crowns its compiled-in manager (`me.weishu.kernelsu`) automatically via its kernel throne tracker, so `setmgr` is skipped. In both cases the manager then receives the driver fd and manages the allowlist.

More in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Build

Requirements: JDK 17, Android SDK (compileSdk 36), Android NDK r28, Python 3.

```bash
# 1) dependencies (kernelsu.ko from KernelSU-Next v3.4.2 + kernelsu_official.ko from KernelSU v3.3.2 + vermagic patch;
#    ksud is staged at runtime from the selected manager's own libksud.so;
#    ksloader patches the vermagic in memory for the running profile)
python3 tools/fetch-deps.py

# 2) native binaries into app/src/main/assets (vivo_exp, ksloader, hkdprobe, setmgr, trig, roprotect)
ANDROID_NDK_HOME="$HOME/Library/Android/sdk/ndk/28.2.13676358" bash tools/build.sh

# 3) APK
JAVA_HOME=/path/to/jdk17 ./gradlew :app:assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk
```

## Credits

- **gsmchen** — [CVE-2026-99491-SAMSUNG-S25-POC](https://github.com/gsmchen/CVE-2026-99491-SAMSUNG-S25-POC), the exploit adapted in `vivo_exp.c`.
- **ShiYue207** — [vivo-gate-research](https://github.com/ShiYue207/vivo-gate-research) (analysis of `hooks_defend.ko` / `bsp_security`).
- **kailashrs** — [pd2454-kernelsu-runner](https://github.com/kailashrs/pd2454-kernelsu-runner) (inspiration for neutralizing `hooks_defend` and KernelSU late-load).
- **KernelSU-Next** — LKM `kernelsu.ko`, `libksud.so` from the manager APK, Manager (GPL-2.0).
- **KernelSU (official)** — LKM `kernelsu_official.ko`, `libksud.so` from the manager APK, Manager (GPL-2.0).
- **Shizuku / Shevery** — shell (uid 2000) access.
- **Dirty Frag / DFRoot / 1Root-S26** — UI, manager picker, module-disable escape hatch, RO partition protection, failed-run interlock and profile-gate inspiration. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## License

GPL-2.0-only — see [LICENSE](LICENSE).

## Disclaimer

This project is for educational and research purposes on **your own device**. Temporary root is ephemeral (gone after reboot) and may cause system instability or data loss. The author is not responsible for any damage or for warranty/law violations. Do not use it on devices you do not own.
