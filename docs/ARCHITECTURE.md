# Architektúra DirtyVivo

Cieľové zariadenie: **vivo X200 Pro (V2413 / PD2405F)**, OriginOS 7, build `PD2405F_EX_A_17.2.12.1.W30`,
kernel `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k` (arm64, 4K pages, GKI android15-6.6).

## Prehľad toku

```
DirtyVivo (Shizuku shell, uid 2000)
   │
   ├─ 1  vivo_exp SCAN=1 SCAND=0 FIXINIT=1     → SELinux Permissive + initialized=5
   ├─ 1b vivo_exp POKEZERO=<panic_on_oops>     → panic_on_oops = 0 (poistka)
   ├─ 2  vivo_exp SCAN=1 SCAND=-0xa6ac0        → __tracepoint_sys_exit.funcs = 0 (vr.ko killer off)
   ├─ 3  root shell: hkdprobe neut             → kprobe read (tracefs) → zoznam cieľov
   ├─ 4  vivo_exp POKEZERO=<11 adries>         → hooks_defend pre_handlers + module_notify_list.head = 0
   ├─ 5  root shell: ksloader kernelsu.ko      → init_module (227 symbolov: statická tabuľka + slide)
   ├─ 6  vivo_exp SCAN=1 SCAND=0 FIXINIT=1     → znova Permissive (pre ksud)
   ├─ 7  root shell: ksud late-load            → /data/adb/ksud, sepolicy, features
   └─ 8  root shell: setmgr <manager uid>      → supercall CHANGE_MANAGER_UID → Manager driver fd
```

Všetky kroky bežia v `AutoRunService` (foreground service), ktorý aktualizuje notifikáciu.

## 1. Exploit — CVE-2026-99491 (`tools/exploit/vivo_exp.c`)

- UHID zariadenia „touch“ a „pad“ (Wacom VID 0x056a) zdieľajú `wacom_wac->shared`;
  po zničení touch zariadenia ostane `shared->touch_input` dangling.
- Pad report cez `wacom_report_touch_mute()` zapíše `struct input_value {type, code, value}`
  do `dev->vals[num_vals++]`. Skb spray (socket buffers) umiestni fake `input_dev` s
  `vals = cieľ`:
  - `EV_SYN` event → 8 nulových bajtov (`zero_store_verified`),
  - `EV_SW/SW_MUTE_DEVICE` event → 8 bajtov `{05 00 0e 00 00 00 00 00}` (`store_verified`).
- Cred sa nájde cez kmem trace (`prepare_creds` call_site → `g_cred_site`), z ktorého sa
  počíta KASLR slide: `slide = floor((site - 0xffffffc0800e4070) / 0x200000) * 0x200000`.
- `FIXEDFIRST`/`ZEROEUID` stampnú cred (uid/gid=0, caps `0x0005000e0005000e`,
  ambient=0, securebits=0) → dieťa execne root shell.

## 2. SELinux `initialized`

Nulový zápis na `selinux_state` (offset 0) vynuluje **aj** `enforcing` (0), `initialized` (+1) a
`policycap` (+2..9). S `initialized=0` zlyhávajú context lookupy (servicemanager skryje služby).
`FIXINIT` preto po nulovom zápise stampne fixed word na `selinux_state+1` → `initialized=0x05`
(true). Appka overí `fixinit verified=1` aj `service list` (nie „Found 0 services“) a v prípade
potreby krok zopakuje (aj po načítaní KernelSU v kroku 6).

## 3. `vr.ko`

Zero `__tracepoint_sys_exit.funcs` (`__tracepoint_sys_exit + 0x48`, runtime = `selinux_state + 1`).
Vypne sys_exit callback, ktorý zabíja uid-0 procesy. Overuje sa `verified=1`.

## 4. `hooks_defend.ko` (OriginOS 7)

Vivo modul drží kprobes v `.bss` + notifier v `module_notify_list` + re-pin `kptr_restrict`.
`hkdprobe neut` číta pamäť jadra cez kprobe event (`__arm64_sys_getpid v=@0xADDR:x64`,
`/sys/kernel/tracing/kprobe_events`):

- prejde `kprobe_table` (64 bucketov), vrátane agregačných `list` reťazcov,
- pre kprobes s `addr` v množine `{load_module, finit_module, init_module, complete_formation,
  do_init_module, write_enabled_file_bool, kprobe_seq_start, proc_dointvec_minmax_sysadmin,
  module_sect_read, modules_open, kallsyms_open}` (static + slide) vytlačí `pre_handler`
  adresy (`entry+0x40`),
- pridá `module_notify_list.head` (`0xffffffc0821cc368 + slide`),
  `panic_on_oops` (`0xffffffc08214a8b8 + slide`), `kptr_restrict` (`0xffffffc08213baf8 + slide`).

Appka potom `POKEZERO` (rovnaký write primitive) vynuluje všetky tieto adresy. `panic_on_oops=0`
je v zozname prvý, aby prípadný oops nespôsobil reboot. Po vyradení je `module_notify_list.head=0`
a `load_module` pre_handler je NULL.

## 5. KernelSU Next LKM (`tools/ksloader`, `tools/fetch-deps.py`)

- `kernelsu.ko` = KernelSU-Next v3.4.2 `aarch64_android15-6.6_kernelsu.ko`, `.modinfo`
  `vermagic` prepísaný na presný reťazec bežiaceho kernelu.
- `ksloader` prejde ELF symtab a 227 undefined symbolov prepíše na `SHN_ABS` =
  statická adresa (z kallsyms 12.1, `ksyms_gen.h`) + slide. Zvyšné exportované symboly
  vyrieši kernel. Potom `init_module(buf, len, "allow_shell=1")`.
- Modul v late-load režime (pid != 1) spraví `escape_to_root_for_init()` (context `u:r:ksu:s0`)
  a prepne SELinux na Enforcing (preto krok 6 vráti Permissive).

## 6. `ksud` + Manager

- `ksud` = `libksud.so` z KernelSU Next v3.4.2 manager APK; `ksud late-load` nainštaluje
  `/data/adb/ksud`, `/data/adb/ksu/bin/{busybox,bootctl}`, sepolicy a features.
- `setmgr` zavolá `reboot(0xDEADBEEF, 10006, <uid>, &reply)` → kprobe v module to zachytí
  (`CHANGE_MANAGER_UID`) a nastaví `ksu_manager_appid`; pri ďalšom štarte Manager dostane
  driver fd a `su` allowlist.

## 7. Prečo retry a `panic_on_oops=0`

UAF write primitive je štatistický (spray/reclaim), takže jednotlivé zápisy občas „missnú“
(`verified=0`); appka ich preto opakuje. `panic_on_oops` je predvolene 1 — jedna oops by
reštartovala telefón; preto ho zero-write nastaví na 0 ešte pred rizikovými krokmi.

## Súbory

| Cesta | Obsah |
|---|---|
| `tools/exploit/vivo_exp.c` | exploit + POKEZERO/FIXINIT/ROOTSH režimy |
| `tools/ksloader/` | loader pre `init_module` + `ksyms_gen.h` (227 symbolov) |
| `tools/hkdprobe/hkdprobe.c` | kprobe-based kernel read + `neut` zoznam cieľov |
| `tools/setmgr/setmgr.c` | supercall `CHANGE_MANAGER_UID` |
| `tools/build.sh` | preklad natívnych binárok do `app/src/main/assets` |
| `tools/fetch-deps.py` | stiahne a pripraví `kernelsu.ko` a `ksud` |
| `app/src/main/java/com/dirtyvivo/` | `MainActivity`, `RootFlow`, `ShizukuShell`, `AutoRunService`, `BootReceiver` |
