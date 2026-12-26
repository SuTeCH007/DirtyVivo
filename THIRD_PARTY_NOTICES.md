# Third-party notices

DirtyVivo is licensed under GPL-2.0-only (see `LICENSE`). It uses or adapts the following third-party work:

- **KernelSU-Next** — https://github.com/KernelSU-Next/KernelSU-Next — GPL-2.0-only.
  - `app/src/main/assets/kernelsu.ko` is the v3.4.2 `aarch64_android15-6.6_kernelsu.ko` LKM with its `.modinfo` `vermagic` patched for this kernel build.
- **KernelSU (official)** — https://github.com/tiann/KernelSU — GPL-2.0-only.
  - `app/src/main/assets/kernelsu_official.ko` is the v3.3.2 `lkm-aarch64-android15-6.6_kernelsu.ko` LKM with its `.modinfo` `vermagic` patched for this kernel build.
  - At runtime DirtyVivo stages `ksud` from the installed SU manager's own `libksud.so` (the manager APK is not bundled).
  - Source for KernelSU-Next is available at the repository above.
  - Source for official KernelSU is available at https://github.com/tiann/KernelSU (tag v3.3.2).
- **gsmchen / CVE-2026-99491-SAMSUNG-S25-POC** — https://github.com/gsmchen/CVE-2026-99491-SAMSUNG-S25-POC — the exploit `tools/exploit/vivo_exp.c` is adapted from this PoC for the vivo X200 Pro kernel.
- **ShiYue207 / vivo-gate-research** — https://github.com/ShiYue207/vivo-gate-research — analysis of vivo's `hooks_defend.ko` / `bsp_security`.
- **kailashrs / pd2454-kernelsu-runner** — https://github.com/kailashrs/pd2454-kernelsu-runner — inspiration for neutralizing `hooks_defend` and late-loading KernelSU.
- **DirtyFrag (mitschud, V4bel, diabl0w)** — https://github.com/mitschud/DirtyFrag, https://github.com/diabl0w/DFRoot, https://github.com/V4bel/dirtyfrag — GPL-2.0-only — inspiration for the UI, SU-manager picker, staging `libksud.so` from the manager, the "disable KernelSU modules" escape hatch, RO partition protection, auto-run failed-run interlock and the build/profile gate. No DirtyFrag exploit code is included; the CVE-2026-43284 path is patched on this device.
- **1Root-S26 (jonrazta89)** — https://github.com/jonrazta89/1Root-S26 — inspiration for profile/build selection and partial-state recovery.

Shizuku API / provider (dev.rikka.shizuku:api and :provider, Apache-2.0) is used to run the exploit shell and the staged binaries as uid 2000.
