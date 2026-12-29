# vivo X500 Pro Max (V2610 / PD2602F) — experimental port analysis

Status: **experimental port, untested on hardware** — profile `x500promax` is
`exploitReady=true`, `tested=false`. Manual RUN EXPLOIT is allowed after the
experimental warning dialog; auto-run stays disabled for untested profiles.
Nothing here has been run on a real X500 Pro Max yet.

> **Firmware package note:** the downloaded directory is named
> `Vivo_X500_Pro_PD2608F_MT6995_EX_A_17.0.13.21.W20.V000L1_260928_MXML`, but the
> actual firmware props inside it report **vivo X500 Pro Max (V2610)**,
> `ro.vivo.product.model=PD2602F_EX`, `ro.vivo.build.version=PD2602F_EX_A_17.0.13.21.W20`.
> The profile matches the values reported by the firmware (`V2610` /
> `PD2602F_EX_A_17.0.13.21.W20`), not the directory name. A different
> `PD2608F` device/build would need its own verified profile.

## Inputs

- Firmware directory: `Vivo_X500_Pro_PD2608F_MT6995_EX_A_17.0.13.21.W20.V000L1_260928_MXML`
- `boot.img` header v4, 4096-byte pages, raw ARM64 Image at offset 4096,
  size 43 137 536 bytes. SoC: MT6995.
- Reconstructed with `vmlinux-to-elf` (kallsyms base `0xffffffc080000000`,
  138 151 symbols in the ELF symtab), embedded `IKCONFIG` and BTF parsed offline.
- Product props from `super.img`/OEM: `ro.product.model=V2610`,
  `ro.product.device=V2610`, `ro.vivo.product.release.name=X500 Pro Max`,
  `ro.vivo.product.model=PD2602F_EX`,
  `ro.vivo.oem.name=PD2602F_EX_N_NULL_NULL`, `ro.product.country.region=N`
  (EU/EEA default OEM pack `ALL_IN_ONE_01`; other regions in `ALL_IN_ONE_02`).

## Kernel identity and mitigations

- Release: `6.18.21-android17-5-g9342cbc81749-ab16234377-4k` (Android 17, KMI `android17-6.18`)
- 39-bit VA, 4 KB pages, KASLR; `MEM_ALLOC_PROFILING=y`, `SLAB_BUCKETS=y`,
  `MODVERSIONS`/`EXTENDED_MODVERSIONS`, `MODULE_SIG`, `SHADOW_CALL_STACK`,
  `ARM64_PTR_AUTH_KERNEL`.
- CVE verdicts (FirmwareVerifier on `boot.img`): **CVE-2026-99491 VULNERABLE**
  (high), **CVE-2026-43284 PATCHED** (high).

## Static symbols (link-time addresses, no KASLR slide)

| Symbol | X500 Pro Max 6.18.21 |
|---|---|
| `prepare_creds` | `0xffffffc08014f4a8` |
| `kmem_cache_alloc_noprof` | `0xffffffc0801549e0` |
| `selinux_state` | `0xffffffc082989630` |
| `__tracepoint_sys_exit` | `0xffffffc082895f20` |
| `panic_on_oops` | `0xffffffc0826fd9e8` |
| `kprobe_table` | `0xffffffc082960e00` |
| `aggr_pre_handler` | `0xffffffc0805af510` |
| `module_notify_list.head` | `0xffffffc082788688` (`module_notify_list` `0xffffffc082788648` + `0x40`) |
| `kptr_restrict` | `0xffffffc0826ed9c0` |
| `wacom_remove_shared_data` | `0xffffffc080fbe184` |
| `input_allocate_device` | `0xffffffc0803e7398` |

All six symbols required by `Preflight` are present. `complete_formation` is
not in 6.18.21 kallsyms (inlined) and is left unmatched in `hkdprobe_x500`.

## Struct layout (BTF)

`struct cred` is compatible with the exploit offsets (size `0xb8`): uid `0x08`,
euid `0x18`, fsuid `0x20`, cap_permitted `0x38`, cap_effective `0x40`,
cap_bset `0x48`, cap_ambient `0x50`.

`struct input_dev` (size `0x640`):

| Constant | X500 6.18.21 |
|---|---|
| `DEV_EVBIT` | `0x28` |
| `DEV_SWBIT` | `0xc8` |
| `DEV_SWSTATE` (`sw`) | `0x1c0` |
| `DEV_NUM` (`num_vals`) | `0x5e8` |
| `DEV_MAX` (`max_vals`) | `0x5ec` |
| `DEV_VALS` (`vals`) | `0x5f0` |
| `DEV_TS` (`timestamp[1]`) | `0x608` (`timestamp` base `0x600`) |

## Candidate exploit constants

1. **Cred allocation call site.** `prepare_creds` calls
   `kmem_cache_alloc_noprof` with `bl` at `0xffffffc08014f4d0`; return address is
   `0xffffffc08014f4d4`. With the X200 convention
   (`g_cred_site = BASE + 0x40 + slide`), **`CRED_SITE_BASE = 0xffffffc08014f494`**.
2. **`selinux_state` scan base:** `0xffffffc082989630`.
3. **`panic_on_oops`:** `0xffffffc0826fd9e8`.
4. **vr.ko sys_exit target:** BTF on 6.18 shows `struct tracepoint.funcs` at
   `+0x38` (not `+0x48` as on 6.6/6.12); target =
   `__tracepoint_sys_exit + 0x38` = `0xffffffc082895f58`; relative to
   `selinux_state` → **`vrScanDeltaHex = 0xfffffffffff0c928`** (needs on-device
   confirmation).
5. **`hkdprobe` table:** `load_module 0xffffffc080abbed0`,
   `__arm64_sys_finit_module 0xffffffc080564d44`,
   `__arm64_sys_init_module 0xffffffc080564a30`,
   `complete_formation 0 (inlined)`,
   `do_init_module 0xffffffc080568a50`,
   `write_enabled_file_bool 0xffffffc0805b1f04`,
   `kprobe_seq_start 0xffffffc0805b1b90`,
   `proc_dointvec_minmax_sysadmin 0xffffffc080537bec`,
   `module_sect_read 0xffffffc08056bec0`,
   `modules_open 0xffffffc08056b014`,
   `kallsyms_open 0xffffffc08058bdd0`.

## Implemented experimental payloads (local, untested)

| Asset | Purpose |
|---|---|
| `vivo_exp_x500` | `vivo_exp.c` with `-DX500_BUILD` (X500 cred-site/selinux/input_dev offsets) |
| `hkdprobe_x500` | `hkdprobe.c` with `-DX500_BUILD` (6.18.21 symbol table) |
| `ksloader_x500` | `loader.c` with `-DX500_BUILD` + `ksyms_x500.h` (227 Next / 242 official imports resolved) |
| `kernelsu_x500.ko` | KernelSU-Next v3.4.2 `aarch64_android17-6.18_kernelsu.ko`, vermagic patched to `6.18.21-android17-5-g9342cbc81749-ab16234377-4k` |
| `kernelsu_official_x500.ko` | official KernelSU v3.3.2 `lkm-aarch64-android17-6.18_kernelsu.ko`, same vermagic patch |
| `setmgr`, `roprotect`, `trig` | shared with X200/X300 |

`ProfileAssets` maps logical payload names to these assets in `RootFlow`,
`Preflight` and `ProfileStore`; `profiles-v1.json` has the matching hashes.
`tools/port/gen_x500_ksyms.py` and `tools/port/fetch_x500_deps.py` reproduce
the tables and LKMs. X200/X300 assets and feed hashes are untouched.


### Rework after Yunnijian/CVE-2026-99491 (6.18 layout findings)

`vivo_exp_x500` now scans the 6.18 kmem trace layout
(`call_site@+8, ptr@+16, __string@+24, bytes_req@+32, bytes_alloc@+40`,
i.e. `bytes_req`/`bytes_alloc` at `+24`/`+32` from `call_site`) and checks the
`prepare_creds` call-site low-21 bits (`0x14f4d4`). The `__tracepoint_sys_exit`
target uses the 6.18 `funcs` offset `+0x38`. This follows the 6.18/6.12
scanner from Yunnijian/CVE-2026-99491; it is still untested on X500 hardware.

## Still unverified on hardware

1. Runtime correctness of the X500 constants/offsets and SELinux/`vr.ko` scan targets.
2. Actual `hooks_defend` hook list/count on 6.18.21 (`RootFlow` still expects 11
   targets and aborts before writing if the count differs).
3. LKM load via `ksloader_x500` (module CRCs against the 6.18.21 kernel) and
   `ksud late-load` / manager driver-fd setup with an android17-6.18-compatible manager.
4. Cold-boot validation on a real `V2610` device before marking `tested=true`.

### Api tracepoints and X500 ToolSerial status

* `vrScanDeltaHex` now clears three tracepoint funcs slots relative to
  `selinux_state`: `__tracepoint_sys_enter.funcs`
  (`0xfffffffffff0c8e0`), `__tracepoint_sys_exit.funcs`
  (`0xfffffffffff0c928`) and `__tracepoint_module_load.funcs`
  (`0xfffffffffff11e18`, link `0xffffffc08289b448`).
* **ToolSerial OOB leak is enabled** for X500 using the extracted
  `uhid_device_add_worker = 0xffffffc080f7febc` (kernel `ab16234377`),
  indices 2286/2287 (work.func at `uhid+0x2408`, read base `+0x50`), with the
  kmem cred call-site scan as fallback.
