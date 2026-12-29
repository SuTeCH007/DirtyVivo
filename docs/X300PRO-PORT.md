# vivo X300 Pro (PD2502F) — static port analysis

Status: **experimental port, untested on hardware** — profile `x300pro` is
`exploitReady=true`, `tested=false` for `V2514` / `PD2502F_EX_A_17.1.18.2.W20`
only. Manual RUN EXPLOIT is allowed after the experimental warning dialog;
auto-run stays disabled for untested profiles. Nothing in this document has
been run on an X300 Pro yet — expect possible failure, kernel panic or
bootloop until a real device validates it.

Machine-readable values: [`tools/port/x300pro-candidates.json`](../tools/port/x300pro-candidates.json).

## Inputs

- Firmware dump directory:
  `PD2502F_EX_A_17.1.18.2.W20.V000L1_vivo_mtk_alps-release-main.bsp-pre350_system`
- `boot.img` (Android boot header v4, 4096-byte pages, raw ARM64 Image at
  offset 4096, size 41 306 624 bytes). SoC: MT6993.
- Product identity from firmware props: `ro.product.model=V2514`,
  `ro.product.device=V2514`, `ro.vivo.product.model=PD2502F_EX`,
  `ro.vivo.oem.name=PD2502F_EX_N_NULL_NULL`, `ro.product.country.region=N`
  (EU/EEA default OEM pack `ALL_IN_ONE_01` with `VivoBrowser_EU`;
  other regions are in `ALL_IN_ONE_02`). The profile model gate is `V2514`.
- Kernel reconstruction: `vmlinux-to-elf` (kallsyms base `0xffffffc080000000`,
  124 254 symbols), embedded `IKCONFIG` (8 085 config lines), embedded BTF blob
  at image offset `0x19ea3e4`.
- CVE check: `FirmwareVerifier/data/reports/6accf8ac7764.json`.

## Kernel identity and mitigations

- Release: `6.12.58-android16-6-g09eda8c8505a-ab15950084-4k`
- Banner: `Linux version 6.12.58-android16-6-g09eda8c8505a-ab15950084-4k (kleaf@build-host) (Android (14043575, +pgo, +bolt, +lto, +mlgo, based on r536225) clang version 19.0.1), LLD 19.0.1) #1 SMP PREEMPT Mon Jul 27 12:15:30 UTC 2026`
- 39-bit VA, 4 KB pages, KASLR.
- Mitigations enabled: `ARM64_PTR_AUTH_KERNEL`, `ARM64_BTI`, `CFI_CLANG`,
  `SHADOW_CALL_STACK`, `MODVERSIONS` + `EXTENDED_MODVERSIONS`, `MODULE_SIG` +
  `MODULE_SIG_PROTECT`, `SLAB_BUCKETS`, `MEM_ALLOC_PROFILING`.

CVE verdicts (FirmwareVerifier):

| CVE | Verdict | Confidence |
|---|---|---|
| CVE-2026-99491 (HID wacom UAF) | VULNERABLE | high |
| CVE-2026-43284 (xfrm ESP page-cache) | PATCHED | high |

## Static symbol comparison

X200 Pro (`new`, 6.6.127) addresses are from the bundled profile; X300 Pro
addresses are link-time addresses from the reconstructed 6.12.58 symtab
(KASLR slide is **not** baked in).

| Symbol | X200 Pro new | X300 Pro 6.12.58 |
|---|---|---|
| `prepare_creds` | `0xffffffc0800e408c` | `0xffffffc08019fd98` |
| `kmem_cache_alloc` / `_noprof` | `0xffffffc08037dd04` | `0xffffffc08014ad7c` (`kmem_cache_alloc_noprof`) |
| `selinux_state` | `0xffffffc08237a0e8` | `0xffffffc0827c69a0` |
| `__tracepoint_sys_exit` | `0xffffffc0822d35e0` | `0xffffffc0826d8de0` |
| `panic_on_oops` | `0xffffffc08214a8b8` | `0xffffffc08254ded0` |
| `kprobe_table` | `0xffffffc08235ebb8` | `0xffffffc08279fb68` |
| `__arm64_sys_getpid` | `0xffffffc0800cda98` | `0xffffffc080474788` |
| `wacom_remove_shared_data` | `0xffffffc080c6d354` | `0xffffffc080ed58fc` |
| `input_allocate_device` | `0xffffffc080adc89c` | `0xffffffc080d33960` |

All six symbols required by DirtyVivo `Preflight` (`wacom_remove_shared_data`,
`__tracepoint_sys_exit`, `selinux_state`, `kprobe_table`, `prepare_creds`,
`input_allocate_device`) are present in the 6.12.58 symtab.

## Candidate exploit constants (not yet verified on hardware)

1. **Cred allocation call site.** `prepare_creds` at
   `0xffffffc08019fd98` calls `kmem_cache_alloc_noprof` with `bl` at
   `0xffffffc08019fdc0`; the return address (the value `vivo_exp` reads from the
   kmem trace) is `0xffffffc08019fdc4`. Keeping the X200 convention
   (`g_cred_site = BASE + 0x40 + slide`), use
   **`CRED_SITE_BASE = 0xffffffc08019fd84`** in place of
   `0xffffffc0800e4070`.
2. **`selinux_state` scan base.** `SELINUX_STATE = 0xffffffc0827c69a0`
   (replaces `0xffffffc08237a0e8`).
3. **`panic_on_oops`.** `0xffffffc08254ded0`.
4. **vr.ko sys_exit target.** On X200 the scan target is
   `__tracepoint_sys_exit + 0x48`; on X300 that is
   `0xffffffc0826d8de0 + 0x48 = 0xffffffc0826d8e28`.
   Relative to `selinux_state` this is **`vrScanDeltaHex = 0xfffffffffff12488`**.
   This assumes the vendor probe still zeroes `__tracepoint_sys_exit + 0x48`;
   **needs on-device confirmation** (and `vr.ko`/vendor protection presence was
   not confirmed from the available boot image).
5. **`hkdprobe` candidate table.**
   - funcs: `load_module=0xffffffc0805029e8`,
     `__arm64_sys_finit_module=0xffffffc080501940`,
     `__arm64_sys_init_module=0xffffffc080501638`,
     `do_init_module=0xffffffc080505b70`,
     `write_enabled_file_bool=0xffffffc08055347c`,
     `kprobe_seq_start=0xffffffc080553114`,
     `proc_dointvec_minmax_sysadmin=0xffffffc0804d3650`,
     `module_sect_read=0xffffffc080508d98`,
     `modules_open=0xffffffc080507e78`,
     `kallsyms_open=0xffffffc08052a834`.
   - `complete_formation` is **not present** in 6.12.58 kallsyms (inlined into
     `load_module`); that slot must be left unmatched.
   - `kprobe_table=0xffffffc08279fb68`,
     `aggr_pre_handler=0xffffffc080550c60`,
     `panic_on_oops=0xffffffc08254ded0`,
     `module_notify_list=0xffffffc0825d7728` (`head` at `+0x40` =
     `0xffffffc0825d7768`, verified via BTF `blocking_notifier_head.head`),
     `kptr_restrict=0xffffffc08253c218`.

## BTF struct layout comparison

`struct cred` is compatible with the existing exploit offsets (size `0xb8`):
`uid 0x08`, `euid 0x18`, `fsuid 0x20`, `fsgid 0x24`, `cap_permitted 0x38`,
`cap_effective 0x40`, `cap_bset 0x48`, `cap_ambient 0x50`.

`struct input_dev` **changed** on 6.12.58 (size `0x638`); `vivo_exp` must not
reuse the X200 constants:

| Constant | X200 (hardcoded) | X300 6.12.58 (BTF) |
|---|---|---|
| `DEV_EVBIT` | `0x28` | `0x28` |
| `DEV_SWBIT` | `0xc8` | `0xc8` |
| `DEV_SWSTATE` (`sw`) | `0x1d0` | `0x1c0` |
| `DEV_NUM` (`num_vals`) | `0x608` | `0x5e0` |
| `DEV_MAX` (`max_vals`) | `0x60c` | `0x5e4` |
| `DEV_VALS` (`vals`) | `0x610` | `0x5e8` |
| `DEV_TS` (`timestamp[1]`) | `0x628` | `0x600` (`timestamp` base `0x5f8`, array of 3 `ktime_t`) |

## LKM / manager blockers

- Bundled `kernelsu.ko` and `kernelsu_official.ko` are built for
  `android15-6.6` (`vermagic=6.6.127-4k-... modversions aarch64`). They must
  **not** be loaded on a 6.12.58 kernel.
- X300 needs an LKM built for `6.12.58-android16-6` (KMI `android16-6.12`)
  with matching `vermagic` and symbol CRCs.
- Of the 227 / 242 undefined imports of the two bundled LKMs, 12 are missing
  from the 6.12.58 symtab: `strscpy`, `fortify_panic`, `kmalloc_trace`,
  `anon_inode_getfile_secure`, `__kmalloc`, `strscpy_pad`, `kvmalloc_node`,
  `kvrealloc`, `vmalloc`, `kmemdup`, `krealloc`, `__alloc_pages`. 6.12 uses
  `_noprof` allocation names (`CONFIG_MEM_ALLOC_PROFILING=y`) and changed
  exports, so `ksyms_gen.h` and the module payload must be rebuilt for this KMI.
- `CONFIG_SLAB_BUCKETS=y` and `CONFIG_MEM_ALLOC_PROFILING=y` may affect the
  kmem-trace `cred` scan assumptions; verify on hardware.
- A `KernelSU`/`KernelSU Next` manager with an `android16-6.12` `libksud.so`
  must be installed on the X300 before any run (Preflight `manager` gate).

## Implemented experimental port (local, untested)

Dedicated X300 payloads are bundled next to the untouched X200 payloads; the
X200 profile assets and feed hashes stay unchanged:

| Asset | Purpose |
|---|---|
| `vivo_exp_x300` | `vivo_exp.c` built with `-DX300_BUILD`: X300 cred-site base, `selinux_state`, `input_dev` BTF offsets; candidate `panic_on_oops` / `vrScanDeltaHex` come from the profile |
| `hkdprobe_x300` | `hkdprobe.c` built with `-DX300_BUILD`: 6.12.58 symbol table; `complete_formation` is 0 (absent/inlined) and skipped |
| `ksloader_x300` | `loader.c` built with `-DX300_BUILD` + `ksyms_x300.h`; resolves 227 (Next) / 242 (official) imports against the 6.12.58 kallsyms |
| `kernelsu_x300.ko` | KernelSU-Next v3.4.2 `aarch64_android16-6.12_kernelsu.ko`, vermagic patched to `6.12.58-android16-6-g09eda8c8505a-ab15950084-4k` |
| `kernelsu_official_x300.ko` | official KernelSU v3.3.2 `lkm-aarch64-android16-6.12_kernelsu.ko`, vermagic patched the same way |
| `setmgr`, `roprotect`, `trig` | shared with X200 (architecture-independent) |

`ProfileAssets` maps logical payload names to these X300 assets in `RootFlow`,
`Preflight` and `ProfileStore`; `profiles-v1.json` has the matching hashes.
`tools/port/gen_x300_ksyms.py` and `tools/port/fetch_x300_deps.py` reproduce
the tables and LKMs. RootFlow still expects 11 `hooks_defend` targets (as on
X200) and refuses to write if the count differs; this must be confirmed on
hardware (the log reports the actual count and the flow aborts before writing).


### Rework after Yunnijian/CVE-2026-99491 (6.12/6.18 layout findings)

The Yunnijian `CVE-2026-99491` ports show that the kmem trace record layout
changes after 6.6: on 6.12/6.18 `kmem_cache_alloc` stores
`call_site@+8, ptr@+16, __string@+24, bytes_req@+32, bytes_alloc@+40`
(relative to the trace entry) instead of `call_site@+8, ptr@+16,
bytes_req@+24, bytes_alloc@+32`. `vivo_exp_x300` now scans
`bytes_req`/`bytes_alloc` at `+24`/`+32` from `call_site` and requires the
`prepare_creds` call-site low-21 bits (`0x19fdc4`), matching the 6.12 layout;
without this the 6.6-based scan found no cred on X300. The X500 build uses the
same 6.12/6.18 scan offsets (`0x14f4d4` call-site low-21) and the corrected
`+0x38` `tracepoint.funcs` target. This is still an untested port.

## Still unverified on hardware

1. Runtime correctness of the X300 constants/offsets (`vivo_exp_x300`) and the
   SELinux/`vr.ko` scan targets.
2. Actual `hooks_defend` hook list/count on 6.12.58 (`hkdprobe_x300`).
3. LKM load via `ksloader_x300` (module CRCs against the 6.12.58 kernel) and
   `ksud late-load` / manager driver-fd setup with a 6.12-compatible manager.
4. Cold-boot test the full flow on a real `V2514` (X300 Pro EU) device. Only
   after that should `tested=true` be set and the release feed updated with
   validated results.

### ToolSerial OOB leak and additional vr tracepoints (X300)

* The X300 6.12.58 kernel image (`g09eda8c8505a-ab15950084`) is shared with
  the verified X300 Ultra chain; `uhid_device_add_worker = 0xffffffc080e97d54`
  matches our extracted `load_module`/`finit_module`/`init_module` and
  `selinux_state` symbols. `vivo_exp_x300` now performs the **ToolSerial OOB
  KASLR leak** (indices 2288/2289) as the primary slide source and falls back
  to the cred call-site scan.
* `vrScanDeltaHex` now carries three deltas relative to `selinux_state`:
  `__tracepoint_sys_enter.funcs` (`0xfffffffffff12438`),
  `__tracepoint_sys_exit.funcs` (`0xfffffffffff12488`) and
  `__tracepoint_module_load.funcs` (`0xfffffffffff18338`), so `vr.ko` cannot
  kill the agent on syscalls or observe the LKM load.

### Remaining X300 caveat

This is still untested on a V2514 device. `RootFlow` still expects 11
`hooks_defend` targets and aborts before writing if the count differs.

### Re-verified from boot.img (2026-12-29)

`PD2502F_EX_A_17.1.18.2.W20` boot.img was re-extracted and confirmed:
`uhid_device_add_worker = 0xffffffc080e97d54` (ToolSerial indices 2288/2289,
worker `+0x2400`, `work.func +0x18`, read base `+0x58`),
`__tracepoint_sys_enter = 0xffffffc0826d8d90`,
`__tracepoint_sys_exit = 0xffffffc0826d8de0`,
`__tracepoint_module_load = 0xffffffc0826dec90` (all `+0x48` funcs; deltas
`0xfffffffffff12438` / `0xfffffffffff12488` / `0xfffffffffff18338`),
`prepare_creds` return `0xffffffc08019fdc4` (`CRED_SITE_BASE`
`0xffffffc08019fd84`, low21 `0x19fdc4`), and BTF
`input_dev` size `0x638` (`sw 0x1c0`, `num_vals 0x5e0`, `max_vals 0x5e4`,
`vals 0x5e8`, `timestamp 0x5f8`). All values used by the X300 payload match.
