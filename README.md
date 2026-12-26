# DirtyVivo

**Temporary root + KernelSU Next for the vivo X200 Pro (V2413 / PD2405F) — Android 17 / OriginOS 7 (17.2.12.1).**
Root via CVE-2026-99491, neutralization of vivo's `hooks_defend` gate, and loading the KernelSU Next LKM — after that, `su` works in regular apps. Everything disappears after a reboot (temporary root).

<p align="center">
  <img src="docs/screenshots/main.png" width="300" alt="DirtyVivo main screen" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/log.png" width="300" alt="DirtyVivo log" />
</p>

---

## Features

- **One-tap exploit** — `▶ RUN EXPLOIT` runs the whole chain: SELinux Permissive → disable `vr.ko` → find and neutralize `hooks_defend.ko` → load `kernelsu.ko` → run `ksud late-load` → configure KernelSU Next Manager.
- **KernelSU + `su` for apps** — KernelSU Next Manager (`com.rifsxd.ksunext`) grants root to apps in the **Superuser** tab; `allow_shell=1` is enabled, so `su` also works for shell/Shizuku.
- **Auto-run on boot** — after unlocking, it waits for Shizuku (Shevery) and runs the whole process automatically.
- **Step notifications** — the foreground notification shows the current step (Step 1/8 … 8/8, DONE / failed).
- **7 languages** — English, German, Spanish, Simplified Chinese, French, Portuguese and Russian. Follows the system language by default; change it any time in **⋮ → Language**.
- **Log** — monospace log view with copy, save to Download, and clear.
- **No AndroidX** — plain Android framework (Java + XML), small APK (~9.5 MB).
- **Safety first** — `panic_on_oops=0` is written before risky steps (no reboots on oops), every write is verified (`verified=1`) and retried.

## Requirements

| Item | Detail |
|---|---|
| Device | vivo X200 Pro (V2413 / PD2405F), OriginOS 7, build **17.2.12.1** |
| Kernel | **6.6.127-android15-8-g9219fdbf541a-ab16467006-4k** (the exploit addresses are for this build) |
| Shizuku | [Shevery](https://github.com/HmnDev-Tech/shevery) (Shizuku fork) installed, wireless debugging enabled, server running |
| SU Manager | [KernelSU Next](https://github.com/KernelSU-Next/KernelSU-Next/releases) **v3.4.x** (`com.rifsxd.ksunext`) installed |
| Android | 17 (API 37), minSdk 28 |

> ⚠️ **This build only!** The exploit and the `hooks_defend` neutralization use addresses and a symbol table for the specific kernel `6.6.127-android15-8-g9219fdbf541a`. They will not work on another build (and may cause a kernel panic).

## Installation

1. Install **Shevery** and **KernelSU Next Manager v3.4.x**.
2. Install the DirtyVivo APK (build it below, or download it from Releases).
3. Enable **wireless debugging** in Shevery and start the server.

## Usage

1. Open **DirtyVivo**.
2. If needed, tap the status pill / `RUN EXPLOIT` and allow the **Shizuku permission**.
3. Press **▶ RUN EXPLOIT** (or just wait if **Auto-run on boot** is enabled and Shevery is already running).
4. Watch the notification / log — the steps are:
   - `1/8` SELinux → Permissive + restore `initialized`
   - `1b` `panic_on_oops → 0` (safety)
   - `2/8` disable the `vr.ko` sys_exit probe
   - `3/8` find `hooks_defend` hooks (kprobe read)
   - `4/8` neutralize hooks + notifier
   - `5/8` load `kernelsu.ko`
   - `6/8` Permissive again (for `ksud`)
   - `7/8` `ksud late-load`
   - `8/8` configure KernelSU Next Manager
   - `verification` `getenforce = Permissive ; su: OK` → **DONE**
5. Open **KernelSU Next** → **Superuser** → allow root for the apps that need it (e.g. Root Checker Basic).
6. Test: `su -c id` → `uid=0(root)`, context `u:r:ksu:s0`.

> **Note:** Before the exploit runs, KernelSU Next Manager shows **"Not installed"** — that is normal; the `kernelsu.ko` module is only loaded in step 5/8.

### Auto-run on boot

- Enable the **Auto-run on boot** switch.
- After a reboot: **unlock the phone** (apps cannot start while locked), then start **Shevery** and the wireless debugging server.
- DirtyVivo (foreground service) waits for Shizuku and then runs all steps by itself; the notification shows progress.
- If something fails, the phone does **not** reboot (`panic_on_oops=0`) — the app retries once, or press RUN EXPLOIT and check the log.

### Language

- By default the app follows your system language (if it is one of the supported locales, otherwise English).
- To change it: **⋮ → Language** → pick one of the 7 languages → **OK**. The choice is saved for the app only.

## Troubleshooting

| Problem | Fix |
|---|---|
| KernelSU Next shows "Not installed" before the exploit | Normal — the module is loaded in step 5/8. |
| `NO SHIZUKU` / Shizuku is not running | Start Shevery → Wireless debugging → server. |
| `PERMISSION` | Tap the status pill or RUN EXPLOIT and allow the Shizuku permission. |
| The app works for a long time (2–4 min) | Exploit writes are flaky — the app verifies and retries them; let it run. |
| System is broken (`Found 0 services`, normal reboot fails) | Hold **Power + Volume Down** for ~10–15 s (hardware reboot). |
| `su` works only for shell | In KernelSU Next → Superuser, allow the specific app. |
| Root disappeared after reboot | Temporary root — run the exploit again (or enable Auto-run). |

## How it works (short version)

1. **CVE-2026-99491** — UHID fake Wacom touch+pad → `input_dev` UAF → skb spray → write primitive (8 zero bytes or a fixed word to an arbitrary kernel address).
2. **SELinux** — zero `selinux_state.enforcing` (+ restore `initialized=0x05` with a fixed word at `selinux_state+1`).
3. **`vr.ko`** — zero `__tracepoint_sys_exit.funcs` (disables the sys_exit killer for uid 0).
4. **`hooks_defend.ko`** — kprobe-based kernel read via tracefs (`@address` fetcharg) finds its kprobes/notifier; zero the `pre_handler` fields, `module_notify_list.head`, `panic_on_oops`.
5. **KernelSU Next LKM** — `kernelsu.ko` with patched vermagic; a custom loader resolves 227 non-exported symbols via a static table + KASLR slide and calls `init_module`.
6. **`ksud late-load`** — installs `/data/adb/ksud`, sepolicy, feature initialization.
7. **Manager** — supercall `CHANGE_MANAGER_UID` sets the KernelSU Next Manager UID (`com.rifsxd.ksunext`), which then receives the driver fd and manages the allowlist.

More in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Build

Requirements: JDK 17, Android SDK (compileSdk 36), Android NDK r28, Python 3.

```bash
# 1) dependencies (kernelsu.ko from KernelSU-Next v3.4.2 + vermagic patch, ksud from manager APK)
python3 tools/fetch-deps.py

# 2) native binaries into app/src/main/assets
ANDROID_NDK_HOME="$HOME/Library/Android/sdk/ndk/28.2.13676358" bash tools/build.sh

# 3) APK
JAVA_HOME=/path/to/jdk17 ./gradlew :app:assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk
```

## Credits

- **gsmchen** — [CVE-2026-99491-SAMSUNG-S25-POC](https://github.com/gsmchen/CVE-2026-99491-SAMSUNG-S25-POC), the exploit adapted in `vivo_exp.c`.
- **ShiYue207** — [vivo-gate-research](https://github.com/ShiYue207/vivo-gate-research) (analysis of `hooks_defend.ko` / `bsp_security`).
- **kailashrs** — [pd2454-kernelsu-runner](https://github.com/kailashrs/pd2454-kernelsu-runner) (inspiration for neutralizing `hooks_defend` and KernelSU late-load).
- **KernelSU-Next** — LKM `kernelsu.ko`, `ksud`, Manager (GPL-2.0).
- **Shizuku / Shevery** — shell (uid 2000) access.
- **Dirty Frag** — UI inspiration.

## License

GPL-2.0-only — see [LICENSE](LICENSE).

## Disclaimer

This project is for educational and research purposes on **your own device**. Temporary root is ephemeral (gone after reboot) and may cause system instability or data loss. The author is not responsible for any damage or for warranty/law violations. Do not use it on devices you do not own.
