# SU manager compatibility (tested on 2026-12-26)

Test device: vivo X200 Pro (V2413), **PD2405F_EX_A_17.2.12.1.W30**, kernel
`6.6.127-android15-8-g9219fdbf541a-ab16467006-4k`.
Bundled LKMs: **KernelSU-Next v3.4.2** (`kernelsu.ko`) and **official KernelSU v3.3.2** (`kernelsu_official.ko`), both android15-6.6 with the release patched in memory by `ksloader`. DirtyVivo picks the LKM from the selected manager package.

| Manager | Package | Result | Notes |
|---|---|---|---|
| **KernelSU Next v3.4.2** | `com.rifsxd.ksunext` | ✅ **Works** | Baseline. `ksud` is staged from the manager's own `libksud.so`; manager receives `anon_inode:[ksu_driver]`, grants root to apps, `su -c id` → uid 0. Tested repeatedly incl. auto-run and repair mode. |
| **KernelSU v3.3.2** | `me.weishu.kernelsu` | ✅ **Works (since DirtyVivo v1.2.5)** | DirtyVivo selects `kernelsu_official.ko` (official LKM v3.3.2, 242 non-exported symbols resolved for the running profile), patches its vermagic in memory, and skips `setmgr` because the official kernel crowns `me.weishu.kernelsu` automatically via its throne tracker. Tested end-to-end on a **fresh reboot** of `17.2.12.1.W30`: loader `lkm=ksu profile=new symbols=242 resolved=242 init_module=0`, manager fd OK, `su -c id` → uid 0, official KernelSU UI shows **Working [Jailbreak mode] · Version: 32767-7** with **no “Kernel update required” banner**. |
| **Magisk v31.1** | `com.topjohnwu.magisk` | ❌ **Not compatible** | Magisk is a different root solution (boot-image patch + Magisk daemon), not a KernelSU LKM manager. Its APK has no `libksud.so`, so DirtyVivo's manager picker does not list it and cannot stage `ksud` from it. |

## Other KernelSU forks (untested)

DirtyVivo discovers any installed app that ships `nativeLibraryDir/libksud.so` (KowSU, BakaSU / ReSukiSU,
SukiSU, OneSU, …). They were **not tested** on this device. Compatibility depends on whether the fork's
manager protocol and `libksud.so late-load` match the bundled LKM for the selected manager (same KMI); use them at your
own risk and check the log for `manager fd: OK` / `DONE`.

## How managers were tested

1. Install the manager APK (official KernelSU is from `tiann/KernelSU` v3.3.2; Magisk from `topjohnwu/Magisk` v31.1).
2. For Magisk: inspect APK libs for `libksud.so` (absent) → not a candidate.
3. For official KernelSU: with the official LKM loaded, verify the manager receives `anon_inode:[ksu_driver]`,
   the official UI reports `Working [Jailbreak mode]` with matching manager/kernel version, and `su -c id` works.
   (An earlier live check with the Next LKM produced “Kernel update required” because kernel version 33355-5 ≠ manager 32767-7; this is why v1.4 bundles the official LKM.)
4. KernelSU Next remains supported with its own LKM and `setmgr`.
