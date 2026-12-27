# Changelog

## v1.6.5
- UI refresh (grouped-inset / SwiftUI-docs inspired): device info is a grouped panel with colored icon tiles (device, Android, kernel, profile) and hairline dividers; SU Manager shows the real app icon of the active manager with a compact LKM chip; the manager picker shows app icons; Quick actions tiles have colored icons; dialogs follow the light/dark app theme; fixed duplicated "Shizuku (e.g. ...)" strings.
- Release signing: added local release keystore + `signing.properties` (ignored, not in git) and Gradle `release` signing config; Releases APK is now signed with `CN=DirtyVivo Release` instead of the debug certificate. See `docs/SIGNING.md`.
- Performance/cleanup hardening:
  - Root status cached for 5 s (no `su` spawn every 800 ms).
  - `flow.log` rotates to last 128 KB after 256 KB; `last_log` pref capped at 32 KB.
  - Known SU manager table (KernelSU Next → Next LKM, official KernelSU → official LKM); unknown managers show an untested warning.
  - Removed `QUERY_ALL_PACKAGES`; restricted package visibility through `<queries>`.
  - Shizuku texts generalized (`Shizuku (e.g. Shevery)`).
- Safety UX:
  - Untested firmware profile warning: profile shown in the hero card (`Profile: old (untested)`), confirmation dialog before running an untested profile, auto-run skipped for untested profiles.
  - PARKED state UX: partial root state (module loaded, su/manager incomplete) is stored and shown as a dialog with **Repair**, **Open manager** and **Share diagnostics** actions; Repair runs ksud/manager setup directly through `su` when root is already available.
  - Minor: log text is selectable; switching to the light theme clears AMOLED; added CHANGELOG and a debug-APK GitHub Actions workflow.

## v1.6.4
- Light theme with `ThemeHelper` + `values`/`values-night` palettes; moon/sun top-bar toggle; AMOLED black and Light theme checkable menu items (no extra checkmark glyph).
- System status/navigation bar icons adapt to light/dark.

## v1.6.3
- Yellow highlight only for values; logo in title bar; live `mm:ss` run timer; highlighted SU manager/LKM badge; Quick actions card; log filter + FULL/STEPS; diagnostics share; update check; cleanup guide; haptics.

## v1.6.2
- Removed RUN EXPLOIT hint; yellow device/build/kernel/version; highlighted active SU manager badge.

## v1.6.1
- Persistent `RootShellSession` (one exploit for hkdprobe + ksloader), POKEZERO early abort, `su`-based step 6; step progress UI works with timestamped log lines; clean-boot run ~59 s.

## v1.6
- Step progress UI fixed (timestamp strip, 64 KB log tail).

## v1.5
- Exploit debug files opt-in (`DV_DEBUG=1`); cleanup of all staged and legacy `/data/local/tmp` files before/after runs.

## v1.4
- Official KernelSU support: bundled `kernelsu_official.ko`, 242-symbol tables for new/old profiles, manager-based LKM selection, automatic crown via throne tracker.

## v1.3
- Multi-firmware profiles (`17.2.12.1.W30` tested; `17.2.11.3.W20/W30`, `16.1.18.6.W30` derived from firmware, untested); per-profile ksyms/hkdprobe tables and runtime vermagic patch; determinate progress bar.

## v1.2
- Build gate, SU manager picker + runtime `ksud` staging, partial repair mode, failed-run interlock, module-disable escape hatch, RO partition protection, manager driver-fd verification, docs/notices.

## v1.1
- English repo, 7-language UI with in-app language picker, new app icon, README translations later.

## v1.0
- Initial DirtyVivo app: CVE-2026-99491 temporary root + hooks_defend neutralization + KernelSU Next LKM.
