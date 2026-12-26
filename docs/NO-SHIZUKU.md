# Why Shizuku is still required (and what would remove it)

DirtyVivo currently needs Shizuku/Shevery as a shell (uid 2000) bridge. This document records the checks made on the vivo X200 Pro (V2413, 17.2.12.1, kernel `6.6.127-android15-8-g9219fdbf541a-ab16467006-4k`) for a Shizuku-free path.

## 1. Why CVE-2026-99491 cannot run from the app

`vivo_exp.c` needs:

| Resource | Mode / owner | App process groups (actual) | Result for untrusted_app |
|---|---|---|---|
| `/dev/uhid` | `0660 uhid:uhid` | `9997, 20034, 50034, 99909997` (no 3011) | open denied by DAC |
| `/sys/kernel/tracing/per_cpu/*/trace_pipe_raw` | `0440 root:readtracefs` | no 3012 | open denied by DAC |
| `/sys/kernel/tracing/trace` | `0666 root:readtracefs` | writable/readable by mode, but not useful for raw kmem records | — |

The `uhid` and `readtracefs` groups are present only for `run-as`/shell, not for the normal app process (`u:r:untrusted_app_34`). Android does not expose a normal app permission that grants `AID_UHID` or `AID_READTRACEFS` on this build (`platform.xml` has no mapping). Without `/dev/uhid`, the Wacom UAF cannot be triggered; without raw tracefs, the cred/KASLR leak cannot be read.

## 2. Why DirtyFrag/DFRoot's Shizuku-free path does not apply

Those projects use **CVE-2026-43284** (xfrm-ESP page-cache write) and can run from an untrusted app. The vivo kernel already contains the fix:

- `esp_input` (static `0xffffffc080f25f14`) checks `skb_shinfo(skb)->flags & SKBFL_SHARED_FRAG` and takes `skb_cow_data()` at `0xffffffc080f25ffc` when the flag is set (`ldrb w9, [x8]; tbnz w9, #0x1, ...` at `0xffffffc080f25fe8`).
- `esp6_input` has the same check at `0xffffffc080fbae54`.

The kernel is 6.6.127, and the fixes were backported (upstream fixed 6.6.138). **CVE-2026-43500** (RxRPC) is not available either: there are no `rxrpc` symbols in `kallsyms_12.1.txt`.

## 3. What remains for a truly Shizuku-free DirtyVivo

Only an app-domain kernel exploit (no `/dev/uhid`, no raw tracefs, no namespace/system permission) would remove Shizuku, for example:

- a new CVE reachable from `untrusted_app` on this exact kernel, or
- another local privilege bridge from untrusted app to uid 2000/root (none is bundled today).

Everything that does not depend on that exploit has already been added to DirtyVivo (build gate, manager picker + runtime `libksud.so` staging, repair mode, failed-run interlock, module-disable escape hatch, RO partition protection, manager driver-fd verification, cleanup).
