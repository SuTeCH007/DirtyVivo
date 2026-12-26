# SU manager compatibility (tested on 2026-12-26)

Test device: vivo X200 Pro (V2413), **PD2405F_EX_A_17.2.12.1.W30**, kernel
`6.6.127-android15-8-g9219fdbf541a-ab16467006-4k`.
Bundled LKM: **KernelSU-Next v3.4.2** (`kernelsu.ko`, android15-6.6, vermagic patched).

| Manager | Package | Result | Notes |
|---|---|---|---|
| **KernelSU Next v3.4.2** | `com.rifsxd.ksunext` | ✅ **Works** | Baseline. `ksud` is staged from the manager's own `libksud.so`; manager receives `anon_inode:[ksu_driver]`, grants root to apps, `su -c id` → uid 0. Tested repeatedly incl. auto-run and repair mode. |
| **KernelSU v3.3.2** | `me.weishu.kernelsu` | ⚠️ **Not fully compatible with the bundled Next LKM** | Installed and selected live: the manager receives the `ksu_driver` fd and shows **Working [Jailbreak mode]** (`Version: 33355-5`, `Custom`, `LKM`), but displays a red **“Kernel update required”** banner because KernelSU-Next's kernel version code (`33355-5`) does not match official KernelSU manager (`v3.3.2`, `32767-7`). Not recommended as-is. Full support would require bundling the official `lkm-aarch64-android15-6.6_kernelsu.ko` + its own 227-symbol table and selecting the LKM per manager. |
| **Magisk v31.1** | `com.topjohnwu.magisk` | ❌ **Not compatible** | Magisk is a different root solution (boot-image patch + Magisk daemon), not a KernelSU LKM manager. Its APK has no `libksud.so`, so DirtyVivo's manager picker does not list it and cannot stage `ksud` from it. |

## Other KernelSU forks (untested)

DirtyVivo discovers any installed app that ships `nativeLibraryDir/libksud.so` (KowSU, BakaSU / ReSukiSU,
SukiSU, OneSU, …). They were **not tested** on this device. Compatibility depends on whether the fork's
manager protocol and `libksud.so late-load` match the bundled KernelSU-Next LKM (same KMI); use them at your
own risk and check the log for `manager fd: OK` / `DONE`.

## How managers were tested

1. Install the manager APK (official KernelSU is from `tiann/KernelSU` v3.3.2; Magisk from `topjohnwu/Magisk` v31.1).
2. For Magisk: inspect APK libs for `libksud.so` (absent) → not a candidate.
3. For official KernelSU: set the current KernelSU-Next module's manager UID to the official manager's UID
   with `setmgr`, launch the manager, and check `/proc/<pid>/fd` for `anon_inode:[ksu_driver]` and dmesg
   for `KernelSU: install fd for manager: <uid>`.
4. Restore `com.rifsxd.ksunext` as manager afterwards and verify its `ksu_driver` fd.
